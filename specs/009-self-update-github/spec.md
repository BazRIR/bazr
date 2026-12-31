# Feature Specification: GitHub-Backed BazR Self-Update Check & Install

**Feature Branch**: `009-self-update-github`  
**Created**: 2026-12-31  
**Status**: Approved  
**Input**: Check for BazR self-updates directly from GitHub Releases (`BazRIR/bazr`), display real check/download/verify/install/error states transparently, and install updates reliably on Android TV.

## User Stories

### US1: Reliable GitHub Release Check (Priority: P1)
As an Android TV user, BazR MUST check `https://api.github.com/repos/BazRIR/bazr/releases/latest` (honoring any configured HTTPS proxy) on launch, on manual refresh, and via a dedicated "Check BazR Update" action in `UpdatesScreen` and `SettingsScreen`. Failures (offline, HTTP 403/429 rate limit, HTTP 404, bad proxy) MUST be reported explicitly instead of falsely claiming the app is up to date.

### US2: Safe Asset Selection & SHA-256 Verification (Priority: P1)
As an Android TV user, BazR MUST pick the self-update APK matching the installed build variant (`ir.bazr.tv` vs `ir.bazr.tv.debug`) and device ABIs, verify the SHA-256 checksum from GitHub's `digest` field or fallback sibling `.sha256` release asset, validate package identity and signing certificate via `ApkPackageVerifier`, and never silently ignore missing APK assets or verification failures.

### US3: Transparent Download, Verification & Install UX (Priority: P1)
As an Android TV user, `UpdatesScreen` MUST surface every self-update lifecycle state:
- Checking GitHub
- Up to date (showing latest GitHub tag)
- Update available (version, build size, asset name, SHA-256 indicator, changelog snippet, Download & Install CTA)
- Downloading (progress bar, bytes downloaded, Cancel)
- Verifying (SHA-256 + package/signature verification)
- Ready to install (Install button; if "Install unknown apps" permission is off, open Settings and auto-resume install on return once granted)
- Error (clear Persian message + Retry + Dismiss)

### US4: Self-Update Entry Point in Settings (Priority: P2)
As an Android TV user, `SettingsScreen` MUST show the live GitHub self-update status next to BazR's current version and provide a D-Pad focusable button to check GitHub or jump straight to update/install.

## Requirements

- **FR-001**: Add `SelfUpdateState` (`Idle`, `Checking`, `UpToDate`, `UpdateAvailable`, `Error`) as the single source of truth on `BazrUiState` (deriving `selfUpdateRelease`).
- **FR-002**: Add pure `SelfUpdatePolicy` helper in `domain/SelfUpdatePolicy.kt` for variant-aware APK selection and human-readable GitHub error mapping, plus `Sha256Verifier.parseSha256File(...)` for sibling `.sha256` checksum fallback.
- **FR-003**: Update `BazrApiClient.fetchLatestRelease(...)` to support sibling `.sha256` fallback when `asset.digest` is absent (validated by `ApkDownloadUrlValidator`).
- **FR-004**: Update `CatalogRepository.checkLatestReleaseResult(...)` to preserve failure reasons (`Result<ReleaseInfo?>`).
- **FR-005**: Update `ApkInstaller.installApk(...)` to return a clear result distinguishing launched, permission-required, and launch failure instead of crashing on `ActivityNotFoundException` or `SecurityException`.
- **FR-006**: Track `pendingInstallAppId` in `BazrViewModel` so returning from unknown-sources Settings (`ON_RESUME`) automatically resumes installing the verified APK once permission is enabled.
- **FR-007**: Surface all self-update states in `UpdatesScreen` and `SettingsScreen` with centralized string resources where appropriate and clear D-Pad focus rings, designed in Stitch first.
- **FR-008**: Add unit tests for `SelfUpdatePolicy`, `Sha256Verifier.parseSha256File`, and `VersionComparator` (`-build.N` progression).
