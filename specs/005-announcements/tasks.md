# Tasks: One-Time App Announcement

- [ ] T001 Create `catalog/schema/announcement.schema.json` and `catalog/announcement.json` (disabled template)
- [ ] T002 Add announcement validation to `scripts/validate_catalog.py`
- [ ] T003 Embed active announcement in `scripts/build_catalog.py`
- [ ] T004 Add `catalog/announcement.json` path trigger in `.github/workflows/catalog-build.yml`
- [ ] T005 Add `CatalogAnnouncement` model to `CatalogModels.kt`
- [ ] T006 Add `seenAnnouncementIds` persistence to `SettingsStore.kt`
- [ ] T007 Add pure `AnnouncementPolicy.kt` helper
- [ ] T008 Wire `activeAnnouncement` and `dismissAnnouncement` into `BazrViewModel.kt`
- [ ] T009 Add centralized announcement strings in `strings.xml`
- [ ] T010 Create TV-native `AnnouncementDialog.kt` and integrate into `BazrApp.kt`
- [ ] T011 Add Python unit tests in `scripts/tests/test_catalog.py`
- [ ] T012 Add Kotlin unit tests in `AnnouncementPolicyTest.kt`
- [ ] T013 Document announcement publishing in `README.md`
- [ ] T014 Run Python tests, rebuild offline catalog, sync Android asset catalog, run Gradle unit tests if available, and re-index `codebase-memory-mcp`
