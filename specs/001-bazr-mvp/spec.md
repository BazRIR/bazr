# Feature Specification: BazR (بازآر) MVP — Open-Source Android TV App Store

**Feature Branch**: `001-bazr-mvp`  
**Created**: 2026-12-30  
**Status**: Approved (from `/grill-me` design interview)  
**Input**: Open-source Cafe Bazaar / Myket style app store specifically for Android TV / Android Box devices where anyone can submit a GitHub repository URL and the latest release APK is automatically added and kept updated.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Browse & Discover Curated TV Apps (Priority: P1)

As an Android Box user, I launch **بازآر**, navigate with my TV remote (D-Pad), browse curated open-source Android TV apps grouped by category (ویدیو و رسانه، ابزارها، مرورگر و شبکه، بازی و شبیه‌ساز), search by Persian or English name, and view an app's detail screen showing icon, description, latest version, APK size, SHA-256 checksum, and GitHub repository info.

**Why this priority**: Core store discovery experience — delivers immediate value on first launch with zero configuration.

**Independent Test**: Load `catalog.json` (or bundled fallback snapshot), verify RTL home screen renders categories and cards, D-Pad moves focus with visible focus ring, search filters results, and selecting a card opens the detail screen.

**Acceptance Scenarios**:

1. **Given** the app opens with network access, **When** `https://bazrir.github.io/bazr/catalog.json` loads, **Then** curated apps appear grouped by category in RTL Persian layout with Vazirmatn font.
2. **Given** a user presses D-Pad left/right/up/down, **When** focus moves between navigation rail, category rows, and cards, **Then** every focusable item shows a clear emerald focus indicator and scales smoothly.
3. **Given** the catalog is temporarily unreachable, **When** the app launches, **Then** it gracefully falls back to the last cached or bundled `catalog.json` snapshot and displays a subtle offline banner with retry action.

---

### User Story 2 - Smart ABI Selection, Download, SHA-256 Verification & Install (Priority: P1)

As an Android Box user, I press **نصب** on an app detail page; **بازآر** automatically picks the best APK asset matching my box's CPU architecture (`arm64-v8a` / `armeabi-v7a` / `universal`), downloads it with live progress (using my optional custom mirror/proxy if configured), verifies its SHA-256 digest when available, and triggers the Android PackageInstaller.

**Why this priority**: Without reliable, safe APK installation, the store cannot fulfill its primary purpose.

**Independent Test**: Unit-test ABI selection across `arm64-v8a`, `armeabi-v7a`, and `universal` asset lists; unit-test SHA-256 verification pass/mismatch handling; unit-test proxy URL rewriting.

**Acceptance Scenarios**:

1. **Given** a GitHub release contains `arm64-v8a`, `armeabi-v7a`, and `universal` APKs on an `arm64-v8a` box, **When** the user taps **نصب**, **Then** the `arm64-v8a` APK is automatically selected (with an option to view/pick another asset manually).
2. **Given** a downloaded APK's SHA-256 matches the expected digest, **When** verification finishes, **Then** the system install intent is launched cleanly.
3. **Given** a SHA-256 mismatch occurs, **When** verification finishes, **Then** installation is blocked, the partial/corrupt file is deleted, and a clear Persian error message is shown.

---

### User Story 3 - Automated GitHub Catalog Pipeline & Community Submission (Priority: P1)

As an open-source developer or user, I can submit a GitHub repository link via a **GitHub Issue Form** (or PR). A GitHub Actions workflow validates the repository URL and checks for APK release assets. Approved entries live in `catalog/apps/*.json`, and a scheduled GitHub Actions workflow automatically fetches the latest release metadata and publishes `catalog.json` to GitHub Pages. Inside the TV app, a **QR Code** lets any user open the submission form directly on their phone without typing on a TV remote.

**Why this priority**: Fulfills the core requirement that anyone can add their GitHub link and automatically receive latest releases.

**Independent Test**: Run `scripts/validate_catalog.py` and `scripts/build_catalog.py --offline` against `catalog/apps/*.json`, confirm valid `catalog/dist/catalog.json` output, and verify Issue Form YAML and workflow YAML syntax.

**Acceptance Scenarios**:

1. **Given** a valid entry in `catalog/apps/*.json`, **When** `scripts/build_catalog.py` runs against GitHub API, **Then** it extracts latest release tag, release notes, APK assets, inferred ABI, file size, and SHA-256 digest (if present in release API or `.sha256` asset).
2. **Given** an invalid or malformed entry (bad GitHub URL, missing required fields, duplicate ID), **When** `scripts/validate_catalog.py` runs, **Then** it exits non-zero with actionable error messages.
3. **Given** a user opens the **افزودن برنامه** tab on their TV, **When** the screen renders, **Then** it displays a scannable QR code pointing to `https://github.com/BazRIR/bazr/issues/new?template=submit-app.yml`.

---

### User Story 4 - Personal Custom GitHub Repositories (Local Tracking) (Priority: P2)

As an Android Box user, I can add any GitHub repository URL (`owner/repo` or full `https://github.com/owner/repo`) directly to my local **ریپوهای شخصی** list inside **بازآر** so I can track and install its latest release immediately without waiting for catalog review.

**Why this priority**: Gives instant self-service flexibility while keeping the public catalog curated and safe.

**Independent Test**: Parse valid/invalid GitHub repo inputs (`owner/repo`, HTTPS URLs with trailing slash or `/releases`), persist custom entries in DataStore, and fetch live release data from GitHub API.

**Acceptance Scenarios**:

1. **Given** a user enters `yuliskov/SmartTube` or `https://github.com/yuliskov/SmartTube`, **When** they submit it, **Then** **بازآر** normalizes it, saves it locally, fetches its latest GitHub release, and shows it inside the personal repos list.
2. **Given** a user enters a non-GitHub URL or invalid string, **When** they submit it, **Then** a clear Persian validation error appears without crashing or saving garbage data.

---

### User Story 5 - Updates Tab & Self-Update for BazR (Priority: P2)

As an Android Box user, I open the **به‌روزرسانی‌ها** tab to see installed apps that have a newer version available in the catalog (or personal repos), as well as any newer release of **بازآر** (`BazRIR/bazr`) itself, and update them with one click.

**Why this priority**: Keeps Android TV boxes secure and up to date with minimal effort.

**Independent Test**: Unit-test semantic/tag version comparison (`v24.10` vs `24.9`, `1.2.0` vs `1.1.9`, etc.) and verify self-update detection against `BazRIR/bazr`.

**Acceptance Scenarios**:

1. **Given** an installed app has version `1.0.0` and the catalog lists `1.2.0`, **When** the user opens **به‌روزرسانی‌ها**, **Then** the app appears under available updates with a **به‌روزرسانی** button.
2. **Given** `BazRIR/bazr` has a release newer than `BuildConfig.VERSION_NAME`, **When** updates are checked, **Then** a prominent self-update banner for **بازآر** is displayed.

---

### User Story 6 - Custom Proxy / Mirror Settings for Restricted Networks (Priority: P2)

As a user on a restricted or slow network (e.g., Iran), I can configure an optional GitHub proxy/mirror prefix URL in **تنظیمات** (e.g., `https://mirror.example.com/`) so APK downloads and catalog/API fetches route through my chosen mirror when needed.

**Why this priority**: Essential for reliable downloads on restricted networks.

**Independent Test**: Unit-test URL rewriting with empty proxy (direct), trailing-slash proxy, non-trailing-slash proxy, and invalid proxy URLs.

**Acceptance Scenarios**:

1. **Given** a user sets a valid HTTPS proxy prefix in Settings and saves it, **When** an APK download or catalog refresh runs, **Then** the request routes through the configured prefix.
2. **Given** the proxy field is blank, **When** requests run, **Then** direct GitHub URLs are used.

---

### Edge Cases

- GitHub release contains no `.apk` assets (source-only or desktop release) → skip gracefully with clear status in catalog builder and show Persian notice in app.
- GitHub release contains split APKs or debug APKs (`*-debug.apk`, `*-unsigned.apk`) → prefer non-debug, non-unsigned release APKs during ABI selection.
- GitHub API rate limit (60 req/hr unauthenticated on client) → catalog reads from static GitHub Pages JSON first; client only hits GitHub API directly for personal custom repos and explicit refreshes.
- App lacks `description_fa` → fall back to `description` from catalog or GitHub repository description.
- Missing `REQUEST_INSTALL_PACKAGES` permission → prompt user with clear Persian explanation and launch system unknown-sources settings screen.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Monorepo MUST live at `https://github.com/BazRIR/bazr` containing catalog, automation, and Android TV client.
- **FR-002**: Catalog source entries MUST live in `catalog/apps/<id>.json` and validate against `catalog/schema/app-entry.schema.json`.
- **FR-003**: GitHub Actions MUST automatically build `catalog/dist/catalog.json` on schedule and on changes to `catalog/apps/**`, publishing to GitHub Pages.
- **FR-004**: A GitHub Issue Form (`.github/ISSUE_TEMPLATE/submit-app.yml`) and validation workflow MUST let anyone submit a GitHub repository URL.
- **FR-005**: The Android TV client MUST support `minSdk 24`+, RTL Persian UI, Vazirmatn font, dark cinema theme (`#0E1116` background, `#10B981` emerald accent), and full D-Pad navigation.
- **FR-006**: The Android TV client MUST include an initial curated list of popular open-source Android TV apps (SmartTube, VLC, Jellyfin, Kodi, TV Bro, LocalSend, NewPipe, Aerial Views, RetroArch).
- **FR-007**: The Android TV client MUST auto-select the best APK for the device ABI and verify SHA-256 checksums before invoking installation.
- **FR-008**: The Android TV client MUST include a **به‌روزرسانی‌ها** tab detecting updates for installed apps and **بازآر** itself.
- **FR-009**: The Android TV client MUST include a **ریپوهای شخصی** flow allowing users to add/remove custom GitHub repos locally.
- **FR-010**: The Android TV client MUST include an **افزودن برنامه** QR Code linking to the GitHub Issue submission form.
- **FR-011**: The Android TV client MUST include a **تنظیمات** screen with an optional custom GitHub proxy/mirror URL.
- **FR-012**: Catalog builder and client MUST store GitHub `stargazers_count` (`stars`) for each app and sort displayed apps **descending by star count** on both the Home screen (featured, custom, and category rows) and Search results (tie-break: `featured` then `name_fa`).
- **FR-013**: Each app MUST expose its **primary creator** (`creator`, derived from the GitHub repository owner or metadata) and top **contributors** (`contributors`), clearly highlighting who the primary creator is on the App Detail screen (and showing the primary creator on cards).

### Key Entities

- **CatalogEntry** (source file in `catalog/apps/<id>.json`): `id`, `name_fa`, `name_en`, `repo`, `package_name`, `category`, `description_fa`, `description_en`, `icon_url`, `featured`, `tags`, `asset_regex`.
- **PublishedCatalog** (`catalog/dist/catalog.json`): `schema_version`, `generated_at`, `categories`, `apps` (enriched with `latest_release`).
- **ReleaseInfo**: `tag`, `version`, `name`, `published_at`, `changelog`, `html_url`, `assets`.
- **ApkAsset**: `name`, `download_url`, `size_bytes`, `abi`, `sha256`.
- **CustomRepo**: local DataStore entry (`repo`, `added_at`, optional cached release).
- **InstalledAppState**: `package_name`, `installed_version`, `installed_version_code`, `update_available`.

## Success Criteria *(mandatory)*

- **SC-001**: `scripts/validate_catalog.py` passes with 0 errors across all curated apps.
- **SC-002**: `scripts/build_catalog.py --offline` produces a valid `catalog/dist/catalog.json` matching the Android client's Kotlinx Serialization model.
- **SC-003**: All Python catalog unit tests and Kotlin core unit tests pass cleanly.
- **SC-004**: Android TV project compiles cleanly with Gradle (debug APK or full compile verification if network allows dependency download; otherwise documented cleanly with offline check).
- **SC-005**: Repository includes complete Persian + English contributor documentation (`README.md`, `CONTRIBUTING.md`, `LICENSE`) ready to push to `https://github.com/BazRIR/bazr`.

## Assumptions

- Persian (RTL) is the only UI language for MVP; English strings can be added in v2 using the centralized `strings.xml`.
- GitHub Pages will be enabled on `BazRIR/bazr` (branch `gh-pages` or GitHub Actions Pages artifact deployment).
- Users install **بازآر** via sideloading the release APK from `https://github.com/BazRIR/bazr/releases`.
