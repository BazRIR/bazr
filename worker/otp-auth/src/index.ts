/**
 * BazR OTP Auth Cloudflare Worker (SMS.ir Verify API)
 *
 * Required Wrangler secrets:
 * - SMS_IR_API_KEY      : API key from sms.ir panel (sent in x-api-key header)
 * - SMS_IR_TEMPLATE_ID  : Numeric Verify template ID from sms.ir panel
 * - OTP_SESSION_SECRET  : Random >= 32-byte secret for signing session tokens
 */

export interface KVStore {
  get(key: string): Promise<string | null>;
  put(key: string, value: string, options?: { expirationTtl?: number }): Promise<void>;
  delete(key: string): Promise<void>;
}

export interface Env {
  OTP_KV: KVStore;
  SMS_IR_API_KEY: string;
  SMS_IR_TEMPLATE_ID: string;
  OTP_SESSION_SECRET: string;
  OTP_LENGTH?: string;
  OTP_TTL_SEC?: string;
  OTP_RESEND_COOLDOWN_SEC?: string;
  OTP_MAX_ATTEMPTS?: string;
  OTP_HOURLY_PHONE_LIMIT?: string;
  OTP_HOURLY_IP_LIMIT?: string;
  SMS_IR_CODE_PARAM?: string;
  ALLOWED_ORIGIN?: string;
}

interface ChallengeRecord {
  challengeId: string;
  phone: string;
  salt: string;
  codeHash: string;
  attemptsLeft: number;
  createdAtMs: number;
  expiresAtMs: number;
}

interface RateLimitRecord {
  count: number;
  resetAtMs: number;
}

const DEFAULT_OTP_LENGTH = 5;
const DEFAULT_OTP_TTL_SEC = 120;
const DEFAULT_RESEND_COOLDOWN_SEC = 60;
const DEFAULT_MAX_ATTEMPTS = 5;
const DEFAULT_HOURLY_PHONE_LIMIT = 5;
const DEFAULT_HOURLY_IP_LIMIT = 15;
const ONE_HOUR_MS = 60 * 60 * 1000;
const ONE_HOUR_SEC = 60 * 60;

const PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹";
const ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩";

export function toAsciiDigits(input: string): string {
  let out = "";
  for (const ch of input) {
    const pIdx = PERSIAN_DIGITS.indexOf(ch);
    if (pIdx !== -1) {
      out += String(pIdx);
      continue;
    }
    const aIdx = ARABIC_DIGITS.indexOf(ch);
    if (aIdx !== -1) {
      out += String(aIdx);
      continue;
    }
    out += ch;
  }
  return out;
}

/**
 * Normalizes Iranian mobile numbers to E.164 (+989xxxxxxxxx) or returns null if invalid.
 */
export function normalizeIranMobile(raw: string): string | null {
  if (typeof raw !== "string") return null;
  const cleaned = toAsciiDigits(raw).replace(/[\s\-()]/g, "");

  let national: string;
  if (cleaned.startsWith("+98")) {
    national = cleaned.slice(3);
  } else if (cleaned.startsWith("0098")) {
    national = cleaned.slice(4);
  } else if (cleaned.startsWith("98") && cleaned.length === 12) {
    national = cleaned.slice(2);
  } else if (cleaned.startsWith("0")) {
    national = cleaned.slice(1);
  } else {
    national = cleaned;
  }

  if (!/^9\d{9}$/.test(national)) {
    return null;
  }
  return `+98${national}`;
}

export function toSmsIrLocalMobile(e164: string): string {
  return `0${e164.slice(3)}`;
}

export function maskIranMobile(e164: string): string {
  const local = toSmsIrLocalMobile(e164);
  if (local.length !== 11) return "***";
  return `${local.slice(0, 4)}***${local.slice(7)}`;
}

function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}

function randomHex(byteLength: number): string {
  const buf = new Uint8Array(byteLength);
  crypto.getRandomValues(buf);
  return bytesToHex(buf);
}

export function generateOtpCode(length: number): string {
  const max = 10 ** length;
  const limit = Math.floor(0xffffffff / max) * max;
  const buf = new Uint32Array(1);
  let value = 0;
  do {
    crypto.getRandomValues(buf);
    value = buf[0];
  } while (value >= limit);
  return String(value % max).padStart(length, "0");
}

export async function hashOtp(code: string, salt: string, secret: string): Promise<string> {
  const enc = new TextEncoder();
  const data = enc.encode(`${salt}:${code}:${secret}`);
  const digest = await crypto.subtle.digest("SHA-256", data);
  return bytesToHex(new Uint8Array(digest));
}

export function constantTimeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function base64UrlEncode(input: string | Uint8Array): string {
  const bytes = typeof input === "string" ? new TextEncoder().encode(input) : input;
  let binary = "";
  for (const b of bytes) binary += String.fromCharCode(b);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

export async function signSessionToken(
  phone: string,
  maskedPhone: string,
  secret: string,
  nowMs: number,
): Promise<string> {
  const header = base64UrlEncode(JSON.stringify({ alg: "HS256", typ: "JWT" }));
  const payload = base64UrlEncode(
    JSON.stringify({
      sub: phone,
      mp: maskedPhone,
      purpose: "catalog_submit",
      iat: Math.floor(nowMs / 1000),
    }),
  );
  const signingInput = `${header}.${payload}`;
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const sig = new Uint8Array(
    await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(signingInput)),
  );
  return `${signingInput}.${base64UrlEncode(sig)}`;
}

function parsePositiveInt(raw: string | undefined, fallback: number): number {
  const parsed = Number.parseInt(raw ?? "", 10);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : fallback;
}

function corsHeaders(env: Env): HeadersInit {
  return {
    "Access-Control-Allow-Origin": env.ALLOWED_ORIGIN || "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization",
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
  };
}

function jsonResponse(body: unknown, status: number, env: Env): Response {
  return new Response(JSON.stringify(body), { status, headers: corsHeaders(env) });
}

async function consumeRateLimit(
  kv: KVStore,
  key: string,
  limit: number,
  nowMs: number,
): Promise<{ allowed: boolean; retryAfterSec: number }> {
  const raw = await kv.get(key);
  let record: RateLimitRecord;
  if (raw) {
    const parsed = JSON.parse(raw) as RateLimitRecord;
    record = nowMs >= parsed.resetAtMs ? { count: 0, resetAtMs: nowMs + ONE_HOUR_MS } : parsed;
  } else {
    record = { count: 0, resetAtMs: nowMs + ONE_HOUR_MS };
  }

  if (record.count >= limit) {
    return {
      allowed: false,
      retryAfterSec: Math.max(1, Math.ceil((record.resetAtMs - nowMs) / 1000)),
    };
  }

  record.count += 1;
  await kv.put(key, JSON.stringify(record), { expirationTtl: ONE_HOUR_SEC });
  return { allowed: true, retryAfterSec: 0 };
}

async function sendSmsIrVerify(
  phoneE164: string,
  code: string,
  env: Env,
  fetchImpl: typeof fetch,
): Promise<boolean> {
  const templateId = Number.parseInt(env.SMS_IR_TEMPLATE_ID, 10);
  if (!env.SMS_IR_API_KEY || !Number.isFinite(templateId) || templateId <= 0) {
    console.error(JSON.stringify({ event: "sms_ir_config_missing" }));
    return false;
  }

  const paramName = (env.SMS_IR_CODE_PARAM || "CODE").trim();
  const res = await fetchImpl("https://api.sms.ir/v1/send/verify", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "text/plain",
      "x-api-key": env.SMS_IR_API_KEY,
    },
    body: JSON.stringify({
      mobile: toSmsIrLocalMobile(phoneE164),
      templateId,
      parameters: [{ name: paramName, value: code }],
    }),
  });

  if (!res.ok) {
    console.error(JSON.stringify({ event: "sms_ir_http_error", status: res.status }));
    return false;
  }

  const data = (await res.json().catch(() => null)) as { status?: number } | null;
  if (data && typeof data.status === "number" && data.status !== 1) {
    console.error(JSON.stringify({ event: "sms_ir_api_error", smsStatus: data.status }));
    return false;
  }

  return true;
}

export async function handleRequest(
  request: Request,
  env: Env,
  deps: { fetchImpl?: typeof fetch; nowMs?: () => number } = {},
): Promise<Response> {
  const fetchImpl = deps.fetchImpl ?? fetch;
  const nowMs = (deps.nowMs ?? Date.now)();
  const url = new URL(request.url);

  if (request.method === "OPTIONS") {
    return new Response(null, { status: 204, headers: corsHeaders(env) });
  }

  if (request.method === "GET" && url.pathname === "/v1/health") {
    return jsonResponse({ ok: true, service: "bazr-otp-auth", provider: "sms.ir" }, 200, env);
  }

  const otpLength = parsePositiveInt(env.OTP_LENGTH, DEFAULT_OTP_LENGTH);
  const otpTtlSec = parsePositiveInt(env.OTP_TTL_SEC, DEFAULT_OTP_TTL_SEC);
  const resendCooldownSec = parsePositiveInt(env.OTP_RESEND_COOLDOWN_SEC, DEFAULT_RESEND_COOLDOWN_SEC);
  const maxAttempts = parsePositiveInt(env.OTP_MAX_ATTEMPTS, DEFAULT_MAX_ATTEMPTS);
  const hourlyPhoneLimit = parsePositiveInt(env.OTP_HOURLY_PHONE_LIMIT, DEFAULT_HOURLY_PHONE_LIMIT);
  const hourlyIpLimit = parsePositiveInt(env.OTP_HOURLY_IP_LIMIT, DEFAULT_HOURLY_IP_LIMIT);

  if (request.method === "POST" && url.pathname === "/v1/auth/otp/request") {
    let body: { phone?: string };
    try {
      body = (await request.json()) as { phone?: string };
    } catch {
      return jsonResponse({ error: "INVALID_JSON", message: "درخواست نامعتبر است." }, 400, env);
    }

    const phone = normalizeIranMobile(body.phone ?? "");
    if (!phone) {
      return jsonResponse(
        { error: "INVALID_PHONE", message: "شماره موبایل ایران نامعتبر است." },
        400,
        env,
      );
    }

    const cooldownKey = `cooldown:${phone}`;
    const cooldownRaw = await env.OTP_KV.get(cooldownKey);
    if (cooldownRaw) {
      const unlockAt = Number.parseInt(cooldownRaw, 10);
      const retryAfterSec = Math.max(1, Math.ceil((unlockAt - nowMs) / 1000));
      if (nowMs < unlockAt) {
        return jsonResponse(
          {
            error: "RATE_LIMITED",
            message: `لطفاً ${retryAfterSec} ثانیه دیگر دوباره تلاش کنید.`,
            retry_after_sec: retryAfterSec,
          },
          429,
          env,
        );
      }
    }

    const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
    const ipLimit = await consumeRateLimit(env.OTP_KV, `rl:ip:${clientIp}`, hourlyIpLimit, nowMs);
    if (!ipLimit.allowed) {
      return jsonResponse(
        {
          error: "RATE_LIMITED",
          message: "تعداد درخواست‌های این اینترنت زیاد بوده است. کمی بعد تلاش کنید.",
          retry_after_sec: ipLimit.retryAfterSec,
        },
        429,
        env,
      );
    }

    const phoneLimit = await consumeRateLimit(env.OTP_KV, `rl:phone:${phone}`, hourlyPhoneLimit, nowMs);
    if (!phoneLimit.allowed) {
      return jsonResponse(
        {
          error: "RATE_LIMITED",
          message: "سقف ارسال کد برای این شماره پر شده است. ساعتی دیگر تلاش کنید.",
          retry_after_sec: phoneLimit.retryAfterSec,
        },
        429,
        env,
      );
    }

    const challengeId = `ch_${randomHex(16)}`;
    const salt = randomHex(16);
    const code = generateOtpCode(otpLength);
    const codeHash = await hashOtp(code, salt, env.OTP_SESSION_SECRET);

    const smsSent = await sendSmsIrVerify(phone, code, env, fetchImpl);
    if (!smsSent) {
      return jsonResponse(
        { error: "SMS_SEND_FAILED", message: "ارسال پیامک با خطا مواجه شد." },
        502,
        env,
      );
    }

    const record: ChallengeRecord = {
      challengeId,
      phone,
      salt,
      codeHash,
      attemptsLeft: maxAttempts,
      createdAtMs: nowMs,
      expiresAtMs: nowMs + otpTtlSec * 1000,
    };

    await env.OTP_KV.put(`challenge:${challengeId}`, JSON.stringify(record), {
      expirationTtl: otpTtlSec,
    });
    await env.OTP_KV.put(cooldownKey, String(nowMs + resendCooldownSec * 1000), {
      expirationTtl: resendCooldownSec,
    });

    const maskedPhone = maskIranMobile(phone);
    console.log(JSON.stringify({ event: "otp_requested", maskedPhone, challengeId }));

    return jsonResponse(
      {
        challenge_id: challengeId,
        expires_in_sec: otpTtlSec,
        resend_after_sec: resendCooldownSec,
        otp_length: otpLength,
        masked_phone: maskedPhone,
      },
      200,
      env,
    );
  }

  if (request.method === "POST" && url.pathname === "/v1/auth/otp/verify") {
    let body: { challenge_id?: string; phone?: string; code?: string };
    try {
      body = (await request.json()) as { challenge_id?: string; phone?: string; code?: string };
    } catch {
      return jsonResponse({ error: "INVALID_JSON", message: "درخواست نامعتبر است." }, 400, env);
    }

    const challengeId = (body.challenge_id ?? "").trim();
    const phone = normalizeIranMobile(body.phone ?? "");
    const code = toAsciiDigits(body.code ?? "").trim();

    if (!challengeId || !phone || !new RegExp(`^\\d{${otpLength}}$`).test(code)) {
      return jsonResponse(
        { error: "INVALID_CODE", message: `کد تأیید باید ${otpLength} رقم باشد.` },
        400,
        env,
      );
    }

    const challengeKey = `challenge:${challengeId}`;
    const raw = await env.OTP_KV.get(challengeKey);
    if (!raw) {
      return jsonResponse(
        { error: "CODE_EXPIRED", message: "کد تأیید منقضی شده است. دوباره درخواست دهید." },
        410,
        env,
      );
    }

    const record = JSON.parse(raw) as ChallengeRecord;
    if (nowMs >= record.expiresAtMs || record.phone !== phone) {
      await env.OTP_KV.delete(challengeKey);
      return jsonResponse(
        { error: "CODE_EXPIRED", message: "کد تأیید منقضی شده است. دوباره درخواست دهید." },
        410,
        env,
      );
    }

    const computedHash = await hashOtp(code, record.salt, env.OTP_SESSION_SECRET);
    if (!constantTimeEqual(computedHash, record.codeHash)) {
      const remaining = record.attemptsLeft - 1;
      if (remaining <= 0) {
        await env.OTP_KV.delete(challengeKey);
        return jsonResponse(
          { error: "TOO_MANY_ATTEMPTS", message: "تعداد تلاش مجاز تمام شد. کد جدید بگیرید." },
          429,
          env,
        );
      }
      record.attemptsLeft = remaining;
      const ttlLeft = Math.max(1, Math.ceil((record.expiresAtMs - nowMs) / 1000));
      await env.OTP_KV.put(challengeKey, JSON.stringify(record), { expirationTtl: ttlLeft });
      return jsonResponse(
        {
          error: "INVALID_CODE",
          message: `کد اشتباه است. ${remaining} تلاش باقی مانده.`,
          attempts_remaining: remaining,
        },
        400,
        env,
      );
    }

    await env.OTP_KV.delete(challengeKey);
    const maskedPhone = maskIranMobile(phone);
    const sessionToken = await signSessionToken(phone, maskedPhone, env.OTP_SESSION_SECRET, nowMs);

    console.log(JSON.stringify({ event: "otp_verified", maskedPhone }));

    return jsonResponse(
      {
        verified: true,
        session_token: sessionToken,
        expires_in_sec: null,
        masked_phone: maskedPhone,
      },
      200,
      env,
    );
  }

  return jsonResponse({ error: "NOT_FOUND", message: "مسیر یافت نشد." }, 404, env);
}

export default {
  fetch(request: Request, env: Env): Promise<Response> {
    return handleRequest(request, env);
  },
};
