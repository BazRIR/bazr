# Implementation Plan: Phone Number & OTP Verification for Public Catalog Submission

**Feature Branch**: `007-otp-app-submission`
**Spec**: [spec.md](spec.md)

## Architecture Summary

1. **Cloudflare Worker (`worker/otp-auth/`)**
   - `GET /v1/health`: Health check JSON endpoint.
   - `POST /v1/auth/otp/request`: Validates Iranian mobile (`+989xxxxxxxxx`), enforces 60s resend cooldown and hourly per-phone/per-IP limits in KV, generates CSPRNG 5-digit OTP, stores salted SHA-256 hash with 120s TTL, sends via `https://api.sms.ir/v1/send/verify`, returns masked phone & timings.
   - `POST /v1/auth/otp/verify`: Constant-time hash comparison, max 5 attempts per challenge, invalidates challenge on success/exhaustion, mints HMAC-SHA256 signed session token (permanent/long-lived on device).
   - Observability enabled (`observability.enabled = true`, `observability.traces.enabled = true`), no raw OTPs or API keys logged.

2. **Android TV Client (`app/`)**
   - `BuildConfig.OTP_API_BASE_URL` configurable via Gradle property `otpApiBaseUrl` (default empty string so misconfigured builds fail cleanly with an informative Persian message instead of silently calling a fake server).
   - `domain/PhoneNumberValidator.kt`: Pure Kotlin Iranian mobile normalizer (Persian/Arabic digits → ASCII, `09` / `989` / `00989` / `+989` → `+989xxxxxxxxx`), validator, masker (`0912***6789`), and 5-digit OTP validator.
   - `data/model/OtpModels.kt`: Serializable DTOs + `OtpStep` / `OtpUiState`.
   - `data/remote/OtpApiClient.kt`: OkHttp HTTPS client with optional proxy prefix rewriting & Persian error mapping.
   - `data/local/OtpSessionStore.kt`: DataStore Preferences (`bazr_otp_session`) persisting `session_token`, `masked_phone`, and `verified_at_epoch_ms` permanently until user resets/changes number.
   - `ui/components/OtpVerificationDialog.kt`: TV-first RTL Persian dialog (Vazirmatn, D-Pad focus rings, on-screen numeric keypad for remotes without number keys, 60s countdown timer, masked phone display).
   - `viewmodel/BazrViewModel.kt`: Orchestrates OTP request, 60s resend timer, verification, session persistence, and reset/change-number.
   - `ui/screens/AddAppScreen.kt`: Locks only the left card (**ثبت برنامه در کاتالوگ عمومی**) behind verified phone state; unlocks QR code + green verified badge once verified. Right card (**افزودن فوری ریپوی شخصی**) remains untouched and open.

3. **Security & Constitution Alignment**
   - Secrets (`SMS_IR_API_KEY`, `SMS_IR_TEMPLATE_ID`, `OTP_SESSION_SECRET`) exist strictly as Cloudflare Worker secrets.
   - Client never stores raw OTPs.
   - Existing catalog browsing, downloading, SHA-256 verification, and local custom repos remain zero-server.
