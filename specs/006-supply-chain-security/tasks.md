# Tasks: Supply-Chain & APK Security Hardening

- [x] T001 Audit existing catalog, workflow, and Android APK install pipelines
- [x] T002 Create Spec-Kit artifacts (`spec.md`, `plan.md`, `tasks.md`)
- [x] T003 Harden `scripts/validate_catalog.py` (reject `..`, empty segments, duplicate `package_name`)
- [x] T004 Harden `scripts/build_catalog.py` (strict `https://github.com/<repo>/releases/` asset URL check)
- [x] T005 Update `.github/workflows/validate-submission.yml` with repo risk signals and digest coverage check
- [x] T006 Add `SECURITY.md` and update `.github/PULL_REQUEST_TEMPLATE.md`
- [x] T007 Add `ApkDownloadUrlValidator.kt` and `ApkPackageVerifier.kt`
- [x] T008 Integrate URL validation, HTTPS redirect enforcement, and package/signature checks into `ApkDownloader.kt` and `BazrViewModel.kt`
- [x] T009 Add `network_security_config.xml` and update `AndroidManifest.xml` (`allowBackup="false"`)
- [x] T010 Add Python and Kotlin unit tests and run all verification suites (Python 17/17 + Android `testDebugUnitTest` passed)
