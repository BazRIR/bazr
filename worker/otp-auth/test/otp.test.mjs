import test from "node:test";
import assert from "node:assert/strict";
import {
  handleRequest,
  normalizeIranMobile,
  maskIranMobile,
  constantTimeEqual,
} from "../src/index.ts";

class InMemoryKV {
  store = new Map();
  async get(key) {
    return this.store.has(key) ? this.store.get(key) : null;
  }
  async put(key, value) {
    this.store.set(key, value);
  }
  async delete(key) {
    this.store.delete(key);
  }
}

function makeEnv(kv) {
  return {
    OTP_KV: kv,
    SMS_IR_API_KEY: "test-sms-ir-key",
    SMS_IR_TEMPLATE_ID: "123456",
    OTP_SESSION_SECRET: "super-secret-signing-key-at-least-32-bytes",
    OTP_LENGTH: "5",
    OTP_TTL_SEC: "120",
    OTP_RESEND_COOLDOWN_SEC: "60",
    OTP_MAX_ATTEMPTS: "5",
    OTP_HOURLY_PHONE_LIMIT: "5",
    OTP_HOURLY_IP_LIMIT: "15",
    SMS_IR_CODE_PARAM: "CODE",
  };
}

test("normalizeIranMobile handles Persian/Arabic digits and formats", () => {
  assert.equal(normalizeIranMobile("09123456789"), "+989123456789");
  assert.equal(normalizeIranMobile("۰۹۱۲-۳۴۵-۶۷۸۹"), "+989123456789");
  assert.equal(normalizeIranMobile("+98 912 345 6789"), "+989123456789");
  assert.equal(normalizeIranMobile("00989123456789"), "+989123456789");
  assert.equal(normalizeIranMobile("٠٩١٢٣٤٥٦٧٨٩"), "+989123456789");
  assert.equal(normalizeIranMobile("9123456789"), "+989123456789");
  assert.equal(normalizeIranMobile("02112345678"), null);
  assert.equal(normalizeIranMobile("+14155551234"), null);
  assert.equal(normalizeIranMobile("0912345"), null);
});

test("maskIranMobile masks middle digits", () => {
  assert.equal(maskIranMobile("+989123456789"), "0912***6789");
});

test("constantTimeEqual works correctly", () => {
  assert.equal(constantTimeEqual("abc123", "abc123"), true);
  assert.equal(constantTimeEqual("abc123", "abc124"), false);
  assert.equal(constantTimeEqual("abc", "abcd"), false);
});

test("full OTP request -> cooldown -> wrong code -> verify flow", async () => {
  const kv = new InMemoryKV();
  const env = makeEnv(kv);
  let sentCode = "";
  let currentNow = 1_700_000_000_000;

  const mockFetch = async (url, init) => {
    assert.equal(url, "https://api.sms.ir/v1/send/verify");
    assert.equal(init.headers["x-api-key"], "test-sms-ir-key");
    const payload = JSON.parse(init.body);
    assert.equal(payload.mobile, "09123456789");
    assert.equal(payload.templateId, 123456);
    sentCode = payload.parameters[0].value;
    assert.match(sentCode, /^\d{5}$/);
    return new Response(JSON.stringify({ status: 1, data: { messageId: 99 } }), { status: 200 });
  };

  // 1. Request OTP
  const req1 = new Request("https://otp.example/v1/auth/otp/request", {
    method: "POST",
    headers: { "Content-Type": "application/json", "CF-Connecting-IP": "1.2.3.4" },
    body: JSON.stringify({ phone: "۰۹۱۲۳۴۵۶۷۸۹" }),
  });
  const res1 = await handleRequest(req1, env, { fetchImpl: mockFetch, nowMs: () => currentNow });
  assert.equal(res1.status, 200);
  const body1 = await res1.json();
  assert.equal(body1.otp_length, 5);
  assert.equal(body1.resend_after_sec, 60);
  assert.equal(body1.masked_phone, "0912***6789");
  assert.ok(body1.challenge_id.startsWith("ch_"));

  // 2. Immediate resend blocked by 60s cooldown
  const reqCooldown = new Request("https://otp.example/v1/auth/otp/request", {
    method: "POST",
    headers: { "Content-Type": "application/json", "CF-Connecting-IP": "1.2.3.4" },
    body: JSON.stringify({ phone: "09123456789" }),
  });
  const resCooldown = await handleRequest(reqCooldown, env, {
    fetchImpl: mockFetch,
    nowMs: () => currentNow + 10_000,
  });
  assert.equal(resCooldown.status, 429);
  const bodyCooldown = await resCooldown.json();
  assert.equal(bodyCooldown.error, "RATE_LIMITED");
  assert.equal(bodyCooldown.retry_after_sec, 50);

  // 3. Wrong code decrements remaining attempts
  const wrongCode = sentCode === "00000" ? "11111" : "00000";
  const reqWrong = new Request("https://otp.example/v1/auth/otp/verify", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      challenge_id: body1.challenge_id,
      phone: "09123456789",
      code: wrongCode,
    }),
  });
  const resWrong = await handleRequest(reqWrong, env, { nowMs: () => currentNow + 15_000 });
  assert.equal(resWrong.status, 400);
  const bodyWrong = await resWrong.json();
  assert.equal(bodyWrong.error, "INVALID_CODE");
  assert.equal(bodyWrong.attempts_remaining, 4);

  // 4. Correct code succeeds and issues token
  const reqOk = new Request("https://otp.example/v1/auth/otp/verify", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      challenge_id: body1.challenge_id,
      phone: "09123456789",
      code: sentCode,
    }),
  });
  const resOk = await handleRequest(reqOk, env, { nowMs: () => currentNow + 20_000 });
  assert.equal(resOk.status, 200);
  const bodyOk = await resOk.json();
  assert.equal(bodyOk.verified, true);
  assert.equal(bodyOk.masked_phone, "0912***6789");
  assert.ok(bodyOk.session_token.split(".").length === 3);

  // 5. Reusing same challenge fails (single-use)
  const reqReuse = new Request("https://otp.example/v1/auth/otp/verify", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      challenge_id: body1.challenge_id,
      phone: "09123456789",
      code: sentCode,
    }),
  });
  const resReuse = await handleRequest(reqReuse, env, { nowMs: () => currentNow + 25_000 });
  assert.equal(resReuse.status, 410);
});
