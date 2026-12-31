# Tasks: Automated GitHub Releases

- [x] T001 Inspect repository workflows, `app/build.gradle.kts`, self-update verification, and baseline release build
- [x] T002 Create `specs/008-automated-release/{spec.md,plan.md,tasks.md}`
- [x] T003 Implement `scripts/resolve_release_version.py` and unit tests in `scripts/tests/test_release_version.py`
- [x] T004 Add optional `-PversionCode`/`-PversionName` overrides and env-based release signing config in `app/build.gradle.kts`
- [x] T005 Update `.github/workflows/release.yml` for automatic releases on `main`, `v*` tags, and `workflow_dispatch` with signing detection, checksums, and cleanup
- [x] T006 Update `BUILD.md` with automated release and signing secret documentation
- [x] T007 Run Python tests, Gradle unit tests, and release build verification
- [ ] T008 Re-index `codebase-memory-mcp`, push to `origin main`, and verify the live GitHub Release on `BazRIR/bazr`
