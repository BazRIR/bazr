# Implementation Plan: Supply-Chain & APK Security Hardening

## Approach
Defense-in-depth across all 4 trust boundaries of BazR:
1. **GitHub Submission & Catalog CI**:
   - Tighten `scripts/validate_catalog.py` (`..` check, empty segments, duplicate `package_name` detection).
   - Tighten `scripts/build_catalog.py` (`is_allowed_release_url()` verifying `https://github.com/<repo>/releases/`).
   - Upgrade `.github/workflows/validate-submission.yml` to fetch repo metadata (`get`) and report risk indicators (age, stars, archived, fork, license, SHA-256 digest coverage).
2. **Android Network & Download Boundary**:
   - Add `app/src/main/java/ir/bazr/tv/domain/ApkDownloadUrlValidator.kt` with unit tests.
   - Add `app/src/main/res/xml/network_security_config.xml` disabling cleartext HTTP globally.
   - Set `android:allowBackup="false"` and `android:networkSecurityConfig="@xml/network_security_config"` in `AndroidManifest.xml`.
3. **Android APK Verification Boundary**:
   - Add `app/src/main/java/ir/bazr/tv/install/ApkPackageVerifier.kt` to validate APK archive integrity, expected `package_name` match, and signing certificate continuity against already-installed app (API 24+ compatible).
   - Integrate `ApkDownloadUrlValidator`, HTTPS redirect guard, and `ApkPackageVerifier` into `ApkDownloader.kt`, and pass `expectedPackageName` from `BazrViewModel.kt`.
4. **Governance**:
   - Add `SECURITY.md` and strengthen `.github/PULL_REQUEST_TEMPLATE.md`.

## Verification
- `python3 scripts/validate_catalog.py`
- `python3 -m unittest discover -s scripts/tests -v`
- `./gradlew testDebugUnitTest` (if Gradle/JDK/Android SDK is available locally)
