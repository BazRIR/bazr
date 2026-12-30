# Tasks: BazR (بازآر) MVP

**Input**: [spec.md](./spec.md), [plan.md](./plan.md)

## Phase 1: Catalog Schema, Curated Apps & Automation
- [x] T001 Create `catalog/schema/app-entry.schema.json`
- [x] T002 Create 9 curated Android TV app entries in `catalog/apps/*.json` (SmartTube, VLC, Jellyfin, Kodi, TV Bro, LocalSend, NewPipe, Aerial Views, RetroArch)
- [x] T003 Create `scripts/validate_catalog.py` with full URL, ID, category, and uniqueness checks
- [x] T004 Create `scripts/build_catalog.py` supporting live GitHub API enrichment + `--offline` snapshot generation
- [x] T005 Create `scripts/tests/test_catalog.py` covering URL parsing, ABI inference, validation, and offline build
- [x] T006 Create `.github/ISSUE_TEMPLATE/submit-app.yml`, `.github/PULL_REQUEST_TEMPLATE.md`, and workflows (`catalog-build.yml`, `validate-submission.yml`, `android-ci.yml`)

## Phase 2: Android TV Project Foundation
- [x] T007 Configure Gradle files (`settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/proguard-rules.pro`)
- [x] T008 Configure `AndroidManifest.xml`, `res/xml/file_paths.xml`, `res/values/{strings,colors,themes}.xml`, TV banner & app icon drawables
- [x] T009 Copy `catalog/dist/catalog.json` to `app/src/main/assets/catalog.json` for offline fallback

## Phase 3: Domain Logic & Data Layer
- [x] T010 Implement `CatalogModels.kt` (Kotlinx Serialization models aligned with `catalog.json`)
- [x] T011 Implement pure domain modules: `AbiSelector.kt`, `VersionComparator.kt`, `GitHubUrlParser.kt`, `ProxyUrlRewriter.kt`, `Sha256Verifier.kt`
- [x] T012 Write JUnit unit tests for domain modules (`AbiSelectorTest`, `VersionComparatorTest`, `GitHubUrlParserTest`, `ProxyUrlRewriterTest`)
- [x] T013 Implement `SettingsStore.kt`, `CustomRepoStore.kt`, `BazrApiClient.kt`, `CatalogRepository.kt`
- [x] T014 Implement `ApkDownloader.kt` (streaming + progress + SHA-256) and `ApkInstaller.kt` (FileProvider + unknown sources check)

## Phase 4: TV UI, Theme & Navigation
- [x] T015 Implement `BazrTheme.kt` (dark cinema emerald/teal palette, RTL-ready typography)
- [x] T016 Implement reusable TV components: `AppCard.kt`, `SideNavRail.kt`, `QrCodeImage.kt`, `StatusBanner.kt`
- [x] T017 Implement `BazrViewModel.kt` managing catalog, search, installed packages, updates, self-update, personal repos, downloads, and settings
- [x] T018 Implement screens: `HomeScreen.kt`, `SearchScreen.kt`, `UpdatesScreen.kt`, `AddAppScreen.kt`, `SettingsScreen.kt`, `AppDetailScreen.kt`
- [x] T019 Wire `BazrApp.kt`, `MainActivity.kt`, and `BazrApplication.kt`

## Phase 5: Docs, Verification & Indexing
- [x] T020 Create `README.md` (Persian), `CONTRIBUTING.md`, `LICENSE`, and `.gitignore`
- [x] T021 Run `scripts/validate_catalog.py`, `scripts/build_catalog.py --offline`, and Python unit tests (8/8 PASSED)
- [ ] T022 Run Gradle check/compile/test (`gradle testDebugUnitTest` requires online download of AGP 8.7.3 & Kotlin 2.0.21; not cached offline yet)
- [x] T023 Re-index `codebase-memory-mcp` (`mode="full"`) and summarize results (900 nodes, 2096 edges)
