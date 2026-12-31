# Feature Specification: Phone Number & OTP Verification for Adding Apps

**Feature Branch**: `007-otp-app-submission`
**Created**: 2026-12-31
**Status**: Approved — Ready for Implementation

## Background & Constitution Impact

BazR Constitution Principle I currently mandates a **Zero-Server Open Catalog** where the Android TV client requires no proprietary backend server or account.

Adding **SMS OTP verification** introduces a mandatory server-side component (e.g., Cloudflare Worker or external REST API) because SMS provider credentials, OTP generation/hashing, expiry, and rate limiting **MUST NEVER** live inside the Android APK.

> **Governance Note**: Upon approval, `.specify/memory/constitution.md` Principle I should be amended (bump to `1.1.0`) to clarify that browsing/downloading/updating stays zero-server, while **adding software** may optionally or mandatorily require an external OTP verification endpoint.

## User Story

As a BazR user adding software on Android TV (`AddAppScreen`), I want to verify my phone number via a one-time SMS code (OTP) before submitting/adding an app so that app additions are tied to a verified phone number and protected against spam/abuse.

## Scope & Open Clarifications

- **[RESOLVED: Scope]** Applies strictly to **public catalog submissions** (`ثبت برنامه در کاتالوگ عمومی`). Local custom repo additions (`افزودن فوری ریپوی شخصی`) remain unaffected and open.
- **[RESOLVED: Session Persistence]** Permanent on the device (`ماندگاری همیشگی`): once verified, the device remains verified across app restarts until the user explicitly changes phone number / signs out or clears app data.
- **[RESOLVED: SMS Provider]** `sms.ir` (Verify/Template API: `https://api.sms.ir/v1/send/verify`). Secrets (`SMS_IR_API_KEY`, `SMS_IR_TEMPLATE_ID`) are configured strictly on the backend as environment secrets — never inside the APK or git repository.
- **[RESOLVED: Backend Host & Action After Verify]** Scaffold a **Cloudflare Worker** (`worker/otp-auth/`) backed by Cloudflare KV and `sms.ir` Verify API (`https://api.sms.ir/v1/send/verify`). On Android TV, verifying the phone number permanently unlocks the public catalog submission QR code (`BuildConfig.SUBMIT_APP_URL`) and displays the verified masked number badge with an option to change number.
- **[RESOLVED: Resend Cooldown]** `60` seconds wait before the user can request a new OTP code.
- **[RESOLVED: Phone Format]** Iranian mobile numbers only (`09xxxxxxxxx` / `+989xxxxxxxxx` / `00989xxxxxxxxx`, normalized to `+989xxxxxxxxx` internally).
- **[RESOLVED: OTP Digits]** `5` digits. Default expiry TTL proposed: `120` seconds (configurable on server).

## Functional Requirements

- **FR-001 (Step-by-Step TV D-Pad Flow)**: Inside `AddAppScreen` (or a dedicated modal/dialog launched when an unverified user clicks «افزودن»):
  1. **Step 1 — Phone Entry**: RTL screen with LTR phone input (`09123456789`), client-side normalization (`۰-۹` / `٠-٩` → ASCII digits, spaces/dashes stripped), inline validation error, and a focused primary button «دریافت کد تأیید».
  2. **Step 2 — OTP Entry**: Shows masked phone number (e.g. `0912***6789`), digit boxes (4–6 digits) supporting both D-Pad remote number entry and on-screen numeric keypad, countdown timer for resend, «تغییر شماره» button, and focused «تأیید و ادامه» button.
  3. **Step 3 — Verified State**: Displays verified badge (`✓ شماره تأیید شده`) with masked number and unlocks app submission / adding immediately. Option to sign out / change number.
- **FR-002 (Secure Backend Separation)**: All SMS dispatching, OTP generation (CSPRNG), hashing, expiry, attempt limits, and rate limiting execute strictly on the server. The Android client only calls HTTPS endpoints.
- **FR-003 (Error & Edge Case Handling)**: Clear Persian messages for invalid phone format, network/timeout error, rate-limit (429), expired OTP, wrong OTP with remaining attempts, and optional proxy prefix compatibility.
- **FR-004 (Session Storage)**: If session persistence is enabled, store only the short-lived opaque/signed token and masked phone number in DataStore (never raw OTP or SMS secrets).
- **FR-005 (Pure Domain Validation & Unit Tests)**: Add `PhoneNumberValidator.kt` and `OtpValidator.kt` with unit tests covering Persian/Arabic digits, `+98`/`0098`/`09` normalization, invalid inputs, and masking.

## Proposed API Contract (Backend / Worker)

### 1. Request OTP
`POST /v1/auth/otp/request`
```json
{
  "phone": "+989123456789",
  "purpose": "add_app"
}
```
Response `200 OK`:
```json
{
  "challenge_id": "ch_abc123",
  "expires_in_sec": 120,
  "resend_after_sec": 60,
  "otp_length": 5,
  "masked_phone": "0912***6789"
}
```
Error codes: `400 INVALID_PHONE`, `429 RATE_LIMITED` (includes `retry_after_sec`), `502 SMS_SEND_FAILED`.

### 2. Verify OTP
`POST /v1/auth/otp/verify`
```json
{
  "challenge_id": "ch_abc123",
  "phone": "+989123456789",
  "code": "12345"
}
```
Response `200 OK`:
```json
{
  "verified": true,
  "session_token": "<short-lived-signed-token>",
  "expires_in_sec": 2592000,
  "masked_phone": "0912***6789"
}
```
Error codes: `400 INVALID_CODE` (includes `attempts_remaining`), `410 CODE_EXPIRED`, `429 TOO_MANY_ATTEMPTS`.

## Client Architecture Plan (Android TV)

- `domain/PhoneNumberValidator.kt`: Normalize Persian/Arabic digits, validate E.164 / Iranian mobile, mask number for UI.
- `data/model/OtpModels.kt`: Serializable request/response models and `OtpFlowState` (`Idle`, `PhoneEntry`, `SendingOtp`, `OtpEntry`, `VerifyingOtp`, `Verified`, `Error`).
- `data/remote/OtpApiClient.kt`: OkHttp HTTPS calls with timeouts and optional proxy prefix support.
- `data/local/OtpSessionStore.kt`: DataStore Preferences for `session_token`, `masked_phone`, `expires_at_epoch_ms`.
- `ui/components/OtpVerificationDialog.kt`: TV-first RTL dialog (Vazirmatn, `#0E1116` / `#161B22` surface, `#10B981` emerald accent, D-Pad focus rings, optional on-screen numeric keypad for remotes without number keys).
- Integration into `BazrViewModel.kt` and `AddAppScreen.kt`.

## Security Checklist

- Zero SMS API keys or signing secrets inside the APK or git repo.
- Server stores only salted hash (`SHA-256` / HMAC) of OTP, never plaintext.
- Per-phone AND per-IP rate limiting (e.g., max 5 OTP requests/hour, 5 verify attempts per challenge).
- Single-use challenge: invalidated immediately upon successful verification or max attempts.
- HTTPS-only endpoints; redact phone/OTP values from logs.
