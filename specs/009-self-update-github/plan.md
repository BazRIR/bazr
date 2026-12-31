# Implementation Plan: GitHub-Backed BazR Self-Update

## Approach
1. **Stitch Design**: Add a focused 1920×1080 dark TV screen mockup to Stitch project `16765995708104267659` depicting the upgraded Self-Update card states inside `UpdatesScreen` and the Settings update status row.
2. **Domain Layer**:
   - `Sha256Verifier.parseSha256File(content: String, expectedFileName: String? = null): String?`
   - `SelfUpdatePolicy.kt`: `selectSelfUpdateAsset(...)`, `resolveCheckState(...)`, `formatCheckError(...)`, `isDebugApplicationId(...)`, `findChecksumAsset(...)`
   - Unit tests: `SelfUpdatePolicyTest.kt`, `Sha256VerifierTest.kt`, extend `VersionComparatorTest.kt`.
3. **Data & Install Layer**:
   - `BazrApiClient.fetchLatestRelease(...)`: fallback to sibling `.sha256` asset when `digest` is missing (HTTPS + `ApkDownloadUrlValidator` enforced).
   - `CatalogRepository.checkLatestReleaseResult(...)`: return `Result<ReleaseInfo?>` without swallowing exceptions.
   - `ApkInstaller.kt`: add `InstallLaunchResult` (`Launched`, `PermissionRequired`, `Failed(reason)`), keep `installApk` clean and safe against `ActivityNotFoundException` / `SecurityException`.
4. **ViewModel & UI**:
   - Add `SelfUpdateState` to `BazrUiState`; keep `selfUpdateRelease` as derived property.
   - Add `checkSelfUpdate()`, `installReadySelfUpdate()`, and `pendingInstallAppId` auto-resume on `ON_RESUME` in `BazrViewModel`.
   - Fix silent returns in `downloadSelfUpdate()` and expose explicit `DownloadState.Error` on missing APK or installer failure.
   - Upgrade `UpdatesScreen` with a dedicated GitHub Self-Update card showing every state (Checking, UpToDate, UpdateAvailable, Downloading, Verifying, ReadyToInstall, Error) and retry/cancel/install buttons.
   - Upgrade `SettingsScreen` info card with GitHub self-update status row and "بررسی آپدیت بازآر" / "نصب آپدیت جدید" button wired through `BazrApp`.

## Verification
- `python3 scripts/validate_catalog.py` & `python3 -m unittest discover -s scripts/tests -v`
- `gradle testDebugUnitTest assembleDebug --no-daemon`
- Re-index `codebase-memory-mcp`
- Push to `origin main` and verify `Android TV CI` + `Release Android TV APK` (which will automatically publish `v0.1.0-build.2` to GitHub Releases — proving both the automated release pipeline and self-update progression!).
