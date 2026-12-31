# Implementation Plan: One-Time App Announcement

**Feature**: `005-announcements`

## Architecture Overview

1. **Repository / Catalog Layer**:
   - `catalog/schema/announcement.schema.json`: JSON Schema for `catalog/announcement.json`.
   - `catalog/announcement.json`: Maintainer-editable announcement file (`enabled: false` by default).
   - `scripts/validate_catalog.py`: Add `validate_announcement(data)` and `validate_announcement_file(path)` called from `main()`.
   - `scripts/build_catalog.py`: Add `load_active_announcement(path)` and include `"announcement"` in the built `catalog.json`.
   - `.github/workflows/catalog-build.yml`: Trigger on `catalog/announcement.json`.

2. **Android Client Layer**:
   - `app/src/main/java/ir/bazr/tv/data/model/CatalogModels.kt`: Add `CatalogAnnouncement` model and `val announcement: CatalogAnnouncement? = null` on `CatalogDocument`.
   - `app/src/main/java/ir/bazr/tv/data/local/SettingsStore.kt`: Persist `seenAnnouncementIds: Flow<Set<String>>` using `stringSetPreferencesKey("seen_announcement_ids")` and `markAnnouncementSeen(id: String)`.
   - `app/src/main/java/ir/bazr/tv/domain/AnnouncementPolicy.kt`: Pure Kotlin helper `resolveVisibleAnnouncement(announcement, seenIds)` for clean unit testing.
   - `app/src/main/java/ir/bazr/tv/viewmodel/BazrViewModel.kt`: Load `seenAnnouncementIds`, expose `activeAnnouncement` in `BazrUiState`, and add `dismissAnnouncement(id: String)`.
   - `app/src/main/java/ir/bazr/tv/ui/components/AnnouncementDialog.kt`: RTL TV-native modal dialog with severity badge, scrollable body, optional date, optional QR code for `action_url`, and auto-focused dismiss button.
   - `app/src/main/java/ir/bazr/tv/ui/BazrApp.kt`: Display `AnnouncementDialog` when `!showOnboarding && uiState.activeAnnouncement != null`.
   - `app/src/main/res/values/strings.xml`: Centralized Persian strings for announcement types and dismiss action.

3. **Documentation & Tests**:
   - `scripts/tests/test_catalog.py`: Unit tests for announcement validation and `build_catalog()` embedding (`enabled=true`, `enabled=false`, missing file, invalid fields).
   - `app/src/test/java/ir/bazr/tv/domain/AnnouncementPolicyTest.kt`: Unit tests for visibility resolution (disabled, blank fields, unseen, already seen, new id).
   - `README.md`: Brief section documenting how the maintainer publishes a one-time announcement.

## Constitution Check

- Zero-Server Open Catalog: PASS (stored in Git, published in `catalog.json`).
- TV-First D-Pad & RTL Persian UX: PASS (auto-focused button, BackHandler support, Vazirmatn RTL).
- Verifiable Integrity & Security: PASS (HTTPS-only optional `action_url`, schema validated).
- Lightweight Native Performance: PASS (no background services or extra dependencies).
