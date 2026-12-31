# Feature Specification: One-Time App Announcement (اطلاعیه یک‌بار نمایش)

**Feature Branch**: `005-announcements`
**Created**: 2026-12-31
**Status**: Approved

## User Story

As the BazR maintainer, I want a zero-server announcement section in the repository so that whenever I write and enable a message, every BazR Android TV user sees it **once** upon launching the app.

## Functional Requirements

- **FR-001 (Zero-Server Source)**: Announcements live in `catalog/announcement.json` inside the repository, validated against `catalog/schema/announcement.schema.json`.
- **FR-002 (Automated Publishing)**: `scripts/build_catalog.py` validates and embeds the active announcement (`announcement` object or `null` when disabled/missing) into `catalog/dist/catalog.json`.
- **FR-003 (CI Trigger)**: `.github/workflows/catalog-build.yml` rebuilds and publishes `catalog.json` when `catalog/announcement.json` changes.
- **FR-004 (Unique ID & One-Time Display)**: Each announcement carries a unique `id`. The Android TV client stores seen announcement IDs in `DataStore Preferences` (`seen_announcement_ids`). An enabled announcement is shown automatically **once** on app launch only if its `id` has not yet been seen.
- **FR-005 (Onboarding Safe)**: The announcement dialog MUST NOT overlap the first-run onboarding flow; it appears only after onboarding is completed.
- **FR-006 (TV D-Pad & RTL Persian UX)**: The modal dialog uses Vazirmatn RTL layout, a severity badge (`info`, `update`, `warning`, `important`), scrollable body text, optional date (`created_at`), and a focused primary dismiss button (`متوجه شدم`). Pressing OK or Back dismisses the dialog and marks the announcement ID as seen.
- **FR-007 (Opt-In URL Handling)**: Optional `action_label` / `action_url` (HTTPS only) may be attached; when provided, a QR code preview is shown on TV for scanning with a phone rather than assuming an installed TV browser.
- **FR-008 (Offline Tolerance)**: Because the announcement is embedded in `catalog.json`, offline cached catalogs continue to work safely and never re-display an already-seen announcement.

## Edge Cases

- Missing `catalog/announcement.json` → `build_catalog.py` outputs `"announcement": null`.
- `enabled: false` → `build_catalog.py` outputs `"announcement": null` (and client also ignores `enabled == false`).
- Blank `id`, `title`, or `message` → rejected by validator and ignored by client.
- User dismisses announcement, restarts app → NOT shown again.
- Maintainer changes `id` to a new value and enables it → shown once to all users on next launch.
- Existing cached `catalog.json` without `announcement` field → deserializes safely to `null`.
