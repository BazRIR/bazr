# Tasks: GitHub-Backed BazR Self-Update

- [x] T001 Audit self-update check, download, verification, installer, and UI code paths
- [x] T002 Create `specs/009-self-update-github/{spec.md,plan.md,tasks.md}`
- [x] T003 Add Self-Update card & states screen in Stitch project `16765995708104267659` and render
- [x] T004 Implement `Sha256Verifier.parseSha256File`, `SelfUpdatePolicy.kt`, and unit tests
- [x] T005 Upgrade `BazrApiClient.kt` (`.sha256` fallback), `CatalogRepository.kt` (`Result`), and `ApkInstaller.kt` (`InstallLaunchResult`)
- [x] T006 Upgrade `BazrViewModel.kt` (`SelfUpdateState`, `checkSelfUpdate`, `pendingInstallAppId` resume, error propagation)
- [x] T007 Upgrade `UpdatesScreen.kt`, `SettingsScreen.kt`, `BazrApp.kt`, and `strings.xml`
- [x] T008 Run Android unit tests, debug build, Python catalog tests, re-index `codebase-memory-mcp`
- [ ] T009 Commit, push to `origin main`, and confirm CI + automated `v0.1.0-build.2` GitHub Release
