# Feature Specification: Supply-Chain & APK Security Hardening

**Feature Branch**: `006-supply-chain-security`  
**Created**: 2026-12-31  
**Status**: Approved  
**Input**: Prevent malicious GitHub repositories, tampered release assets, spoofed APK packages, or insecure redirects from being cataloged or installed on Android TV devices via BazR.

## User Stories

### US1: Strict Catalog & Submission Validation (Priority: P1)
As a BazR maintainer, I want automated checks on catalog PRs and GitHub Issue submissions to reject malformed repo paths, duplicate `package_name` entries, non-GitHub/non-HTTPS download URLs, and flag risky repositories (very new, zero-star, archived, or forked repos, or assets missing SHA-256 digests).

### US2: Strict Download Origin & HTTPS Enforcement (Priority: P1)
As an Android TV user, I want BazR to only download APKs over HTTPS from allowed GitHub release hosts (unless I explicitly configure an HTTPS proxy prefix) and to reject non-HTTPS redirects so a compromised catalog entry or MITM cannot redirect downloads to arbitrary malware servers.

### US3: APK Package Identity & Integrity Verification (Priority: P1)
As an Android TV user, I want BazR to verify before installation that:
1. The downloaded file matches the expected `SHA-256` digest when provided (and always rejects mismatches).
2. The downloaded APK is a valid Android package archive whose `packageName` matches the catalog's `package_name` (when specified).
3. An update APK does not silently replace an installed app signed with a different certificate.

### US4: Android Platform Hardening (Priority: P2)
As an Android TV user, I want cleartext HTTP traffic disabled by default (via `network_security_config.xml`) and `allowBackup="false"` on the app manifest so local data and traffic remain protected even on Android 7.0–8.1 (`minSdk 24`).

### US5: Transparent Security Governance (Priority: P2)
As a contributor or user, I want a clear `SECURITY.md` and an updated PR template checklist detailing how to report vulnerabilities and verify submitted repositories.

## Requirements

- **FR-001**: `scripts/validate_catalog.py` MUST reject `repo` values containing `..` or empty owner/repo segments, reject duplicate `package_name` values (case-insensitive) across `catalog/apps/*.json`, and validate `icon_url`/`banner_url` use `https://`.
- **FR-002**: `scripts/build_catalog.py` MUST only emit APK assets whose `browser_download_url` uses `https://github.com/<repo>/releases/` (case-insensitive on host and owner/repo).
- **FR-003**: `.github/workflows/validate-submission.yml` MUST inspect submitted repository metadata (`created_at`, `stargazers_count`, `archived`, `fork`, `license`) and APK `digest` presence, warning maintainers of risk signals (new repo < 30 days, < 10 stars, archived, fork, missing license, missing SHA-256 digests).
- **FR-004**: `ApkDownloadUrlValidator` (Android domain) MUST allow direct downloads only from `https://github.com`, `https://objects.githubusercontent.com`, or `https://release-assets.githubusercontent.com` (and require `https://` for proxied downloads).
- **FR-005**: `ApkDownloader` MUST enforce URL validation on initial request, enforce HTTPS-only redirects, verify SHA-256 when provided, and verify APK package archive identity (`packageName` match against expected `package_name` when provided) and signing certificate consistency against already-installed packages (when installed).
- **FR-006**: `AndroidManifest.xml` MUST set `android:allowBackup="false"` and reference `@xml/network_security_config` with `cleartextTrafficPermitted="false"`.
- **FR-007**: `SECURITY.md` and `.github/PULL_REQUEST_TEMPLATE.md` MUST document security review and reporting procedures.
