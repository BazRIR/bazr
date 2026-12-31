# Tasks: Phone Number & OTP Verification (`007-otp-app-submission`)

- [x] **T001**: Finalize `spec.md`, create `plan.md` & `tasks.md`, amend `.specify/memory/constitution.md` to v1.1.0.
- [x] **T002**: Scaffold Cloudflare Worker `worker/otp-auth/` (`wrangler.jsonc`, `package.json`, `tsconfig.json`, `src/index.ts`, `README.md`) targeting `sms.ir` Verify API.
- [x] **T003**: Write and run Node unit tests for Worker (`worker/otp-auth/test/otp.test.mjs`).
- [x] **T004**: Add `OTP_API_BASE_URL` `BuildConfig` field to `app/build.gradle.kts`.
- [x] **T005**: Implement Android domain (`PhoneNumberValidator.kt`), models (`OtpModels.kt`), remote client (`OtpApiClient.kt`), and persistent store (`OtpSessionStore.kt`).
- [x] **T006**: Implement `OtpVerificationDialog.kt` with TV D-Pad focus, RTL layout, and on-screen numeric keypad.
- [x] **T007**: Integrate OTP flow into `BazrViewModel.kt`, `BazrApp.kt`, and `AddAppScreen.kt` (public catalog card only).
- [x] **T008**: Add Android unit tests (`PhoneNumberValidatorTest.kt`), run Gradle unit tests, Python catalog tests, and re-index `codebase-memory-mcp`.
