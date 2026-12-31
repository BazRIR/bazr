# Implementation Plan: Project Contributors Leaderboard

## Architecture

1. **Python Catalog Builder (`scripts/build_catalog.py`)**:
   - Add `aggregate_project_contributors(pulls, user_names=None)` pure helper for deterministic aggregation, bot filtering, and sorting.
   - Add `fetch_project_contributors(repo, token=None, max_pages=5)` with pagination via GitHub `per_page=100` and `Link` header detection.
   - Resolve `name` via `GET /users/{login}` with in-memory cache and graceful fallback to `login`.
   - Include `"project_contributors"` in `build_catalog()` output.

2. **Android TV Client**:
   - `CatalogModels.kt`: Add `ProjectContributor` data class + `toCreatorInfo()` helper, add `projectContributors` field to `CatalogDocument`.
   - `AppSorter.kt`: Add `sortProjectContributors(list)`.
   - `BazrApiClient.kt`: Add `GitHubPullRequestResponse`, `GitHubUserResponse`, and `fetchProjectContributors(repo, proxyPrefix)`.
   - `BazrViewModel.kt`: Add `projectContributors: List<ProjectContributor>` to `BazrUiState`; populate from `catalog.document.projectContributors` (or fallback fetch if empty and online).
   - `BazrApp.kt`: Wire `onCreatorClick` from `AboutScreen` to push `BazrOverlay.CreatorProfile`.
   - `AboutScreen.kt`: Add ranked **سازندگان و مشارکت‌کنندگان پروژه** cards with rank badge, avatar, name, `@login`, and PR count.
   - `CreatorProfileScreen.kt`: Show PR count badge when `creator.contributions > 0` and the profile represents a project contributor.
   - `strings.xml`: Add string resources for project contributors UI.

3. **Verification**:
   - Add Python unit tests for `aggregate_project_contributors` in `scripts/tests/test_catalog.py`.
   - Add Kotlin unit tests for `AppSorter.sortProjectContributors` in `AppSorterTest.kt`.
   - Run `python3 -m unittest discover -s scripts/tests -v`, `python3 scripts/validate_catalog.py`, `python3 scripts/build_catalog.py --offline`, and Gradle unit tests/compile if SDK is configured.
