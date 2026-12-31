# Feature Specification: Project Contributors Leaderboard (by PR Count)

**Feature Branch**: `004-project-contributors`
**Created**: 2026-12-31
**Status**: Approved
**Input**: User requested displaying the list of creators/contributors of the BazR project inside the app, ranked by the number of Pull Requests (PRs) they submitted, showing their avatar image and name.

## User Requirements & Acceptance Criteria

1. **Zero-Server Catalog Generation (`scripts/build_catalog.py`)**:
   - Fetch pull requests from the project repository (`BazRIR/bazr`) using GitHub REST API (`/repos/{repo}/pulls?state=all&per_page=100`, with pagination).
   - Exclude bot accounts (`type == "Bot"` or login ending in `[bot]`).
   - Aggregate each human contributor's total submitted PR count (`pr_count`) and merged PR count (`merged_pr_count`).
   - Resolve each contributor's display name via `/users/{login}` (cached per build run; fallback to `login`), along with `avatar_url` and `html_url`.
   - Sort contributors descending by `pr_count`, then `merged_pr_count`, then `login` alphabetically (case-insensitive).
   - Emit as top-level `project_contributors` array in `catalog.json` (backwards-compatible with `schema_version: 1`).
   - In `--offline` mode, emit `project_contributors: []`.

2. **Android Data Layer & Fallback**:
   - Add `ProjectContributor` `@Serializable` model in `CatalogModels.kt` and `projectContributors: List<ProjectContributor> = emptyList()` on `CatalogDocument`.
   - Keep `AppSorter.sortProjectContributors(...)` pure and unit-tested.
   - In `BazrApiClient`, provide `fetchProjectContributors(repo, proxyPrefix)` as a lightweight fallback used only when `catalog.json` contains an empty `project_contributors` list and the app is online.

3. **Android TV UI (`AboutScreen.kt` & `CreatorProfileScreen.kt`)**:
   - Display a dedicated **"سازندگان و مشارکت‌کنندگان پروژه"** section in `AboutScreen`.
   - Render each contributor in a D-Pad focusable card showing:
     - Rank badge (`#1`, `#2`, `#3`, ...)
     - Circular avatar image (`AsyncImage` with `Person` icon fallback)
     - Display name (`name` or `login`) and `@login`
     - PR count badge (and merged count when different from total)
   - Clicking a contributor card navigates to `CreatorProfileScreen`, preserving their profile info, GitHub link, QR code, and showing their PR count.
   - Handle empty state cleanly when no contributor data is available (e.g., offline first run).

4. **Constitution Compliance**:
   - Principle I (Zero-Server): Data is precomputed into static `catalog.json` by GitHub Actions.
   - Principle II (TV-First RTL Persian): Full RTL layout, Vazirmatn typography, clear D-Pad focus rings, centralized strings in `strings.xml`.
   - Principle IV (Lightweight Native): Reuses Coil, OkHttp, and existing Compose components with zero new dependencies.
