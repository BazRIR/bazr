# Implementation Plan: BazR UI/UX Expansion

**Feature**: `003-ui-ux-expansion`

## Architecture Decisions
1. **Navigation**: Keep lightweight state-based navigation in `BazrApp.kt` with a clean `ScreenOverlay` stack (`AppDetail`, `CategoryBrowse`, `CreatorProfile`, `About`, `Onboarding`) + `BackHandler` to preserve zero-overhead TV performance and avoid unnecessary Fragment/NavGraph complexity.
2. **Typography**: Download Vazirmatn TTF weights from the official `rastikerdar/vazirmatn` GitHub release (MIT/OFL) into `app/src/main/res/font/` and configure `BazrTypography` in `BazrTheme.kt`. If offline, fall back gracefully to system sans-serif while still exposing the `FontFamily` abstraction.
3. **Persistence**: Extend `SettingsStore.kt` with `onboardingCompleted`, `recentSearches`, and `stableOnly`.
4. **Download Management**: Add coroutine `Job` cancellation support in `BazrViewModel.kt` so users can cancel active downloads cleanly.
5. **App Management & Cache**: Add `uninstallApp(packageName)` in `ApkInstaller.kt` and `getCacheSizeBytes()` / `clearApkCache()` in `ApkDownloader.kt`, plus a lightweight `testProxyConnection(proxyPrefix)` in `BazrApiClient.kt`.
6. **Domain Helpers**: Add pure Kotlin `AppFilterSorter` / extend `AppSorter.kt` for category filtering, sorting (`STARS`, `NAME`, `INSTALLED`), creator lookup, and human-readable byte/date formatting so they are easily unit-tested with JUnit.
