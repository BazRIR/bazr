# Feature Specification: Automated GitHub Releases

**Feature Branch**: `008-automated-release`  
**Created**: 2026-12-31  
**Status**: Approved  
**Input**: Automatically build and publish the BazR Android TV APK to GitHub Releases (`https://github.com/BazRIR/bazr/releases`) without requiring manual tagging or uploads.

## User Stories

### US1: Automatic Release Publishing on `main` (Priority: P1)
As a BazR maintainer, whenever Android app or build files are pushed to `main`, I want GitHub Actions to run unit tests, resolve an immutable version tag, build the APK with a SHA-256 checksum, and automatically publish it to GitHub Releases so users always find the latest build at `https://github.com/BazRIR/bazr/releases`.

### US2: Manual Tag & Dispatch Releases (Priority: P1)
As a BazR maintainer, pushing a `v*` tag (e.g., `v0.2.0`) or running the workflow manually via `workflow_dispatch` MUST also publish the built APK and checksums to GitHub Releases (never silently skipping release creation).

### US3: Signed Production Release Readiness (Priority: P1)
As a BazR maintainer, when Android release signing secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) are configured in repository Secrets, CI MUST build an R8-minified, signed `release` APK (`ir.bazr.tv`) and verify its signature with `apksigner`. When those secrets are absent, CI MUST fall back honestly to a clearly labeled debug-signed preview APK (`bazr-tv-debug-universal.apk`) with an explicit notice in the release notes so an installable build is still published without disguising a debug build as a production release.

### US4: Accurate Self-Update Version Alignment (Priority: P2)
As an Android TV user, the released APK's internal `BuildConfig.VERSION_NAME` MUST match the GitHub Release tag so BazR's self-update check (`UpdatesScreen`) does not report a false permanent update after installing an automated build.

## Requirements

- **FR-001**: `.github/workflows/release.yml` MUST trigger on `push` to `main` (for app, Gradle, release script, and release workflow paths), `push` tags matching `v*`, and `workflow_dispatch`.
- **FR-002**: `.github/workflows/release.yml` MUST declare `permissions: contents: write` and a `concurrency` group to prevent racing release publications.
- **FR-003**: `scripts/resolve_release_version.py` MUST compute deterministic, immutable tags:
  - Explicit `v*` tag push or `workflow_dispatch` tag input uses that tag (validated against invalid characters and `..`).
  - Automatic `main` push uses `v<base_versionName>` when that tag does not yet exist, or `v<base_versionName>-build.<run_number>` (incrementing suffix on collision) when it already exists.
  - `version_code` MUST be `max(base_version_code, run_number)` (or at least `base_version_code`) for monotonic upgrade safety.
- **FR-004**: `app/build.gradle.kts` MUST accept optional `-PversionCode` and `-PversionName` overrides and optional `BAZR_KEYSTORE_*` environment variables for `release` signing without requiring secrets for local builds.
- **FR-005**: The release workflow MUST run `gradle testDebugUnitTest --no-daemon`, publish a `.sha256` checksum asset alongside the APK, verify release APK signatures when signed, delete decoded keystores in an `if: always()` step, and include transparent release notes and SHA-256 digest in the release body.
- **FR-006**: `scripts/resolve_release_version.py` MUST have unit tests under `scripts/tests/`.
- **FR-007**: `BUILD.md` MUST document automatic GitHub Releases and how to configure the optional signing secrets for production R8 APKs.
