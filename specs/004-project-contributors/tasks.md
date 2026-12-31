# Tasks: Project Contributors Leaderboard

- [x] T001 Create `specs/004-project-contributors/{spec.md,plan.md,tasks.md}`
- [x] T002 Implement `aggregate_project_contributors` and `fetch_project_contributors` in `scripts/build_catalog.py`
- [x] T003 Add Python unit tests in `scripts/tests/test_catalog.py`
- [x] T004 Add `ProjectContributor` model and `projectContributors` field to `CatalogModels.kt`
- [x] T005 Add `sortProjectContributors` to `AppSorter.kt` and tests in `AppSorterTest.kt`
- [x] T006 Add `fetchProjectContributors` fallback to `BazrApiClient.kt` and wire in `BazrViewModel.kt`
- [x] T007 Add contributors section UI in `AboutScreen.kt`, update `BazrApp.kt`, `CreatorProfileScreen.kt`, and `strings.xml`
- [x] T008 Run verification tests and offline catalog build
- [x] T009 Add direct `BazrDestination.CREATORS` ("سازندگان") navigation item in `SideNavRail.kt` and wire in `BazrApp.kt`
- [x] T010 Add `ProjectCreatorDefaults.kt` founder spotlight metadata & unit tests (`ProjectCreatorDefaultsTest.kt`)
- [x] T011 Upgrade `AboutScreen.kt` with hero header, Founder Spotlight card with QR code, deduplicated PR leaderboard, and `CreatorProfileScreen.kt` primary badge
