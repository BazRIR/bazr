# Feature Specification: BazR UI/UX Expansion & Complete TV Pages

**Feature Branch**: `003-ui-ux-expansion`
**Created**: 2026-12-31
**Status**: Approved
**Input**: User requested adding all identified missing pages, UI sections, design system elements, and Android TV UX improvements.

## Scope

### 1. Design System & TV UX Foundation
- **Vazirmatn Typography**: Bundle Vazirmatn font files (`Regular`, `Medium`, `Bold`, `ExtraBold`) in `app/src/main/res/font/` and wire a complete `Typography` in `BazrTheme.kt`.
- **Brand Logo in SideNavRail**: Display `ic_bazr_logo` in `SideNavRail.kt` and add a destination for **برنامه‌های نصب‌شده**.
- **Remote Control `BackHandler`**: Properly handle D-Pad/remote Back button from overlay screens (App Detail, Category Browse, Creator Profile, About/Diagnostics, Onboarding) back to the previous view instead of exiting the app.
- **Screen Transitions**: Smooth `Crossfade` / `AnimatedContent` transitions between screens.
- **Skeleton Loading & Reusable Empty/Error States**: Shimmer/skeleton placeholders while loading catalog and clean empty/error cards with retry actions.
- **Centralized Strings**: Update `res/values/strings.xml` with new labels and reuse string resources where practical.

### 2. Missing Screens & Dialogs
- **Category Browse Screen (`CategoryBrowseScreen.kt`)**: Full-grid view for any category triggered from a "مشاهده همه" action on HomeScreen or filter chips.
- **Installed Apps / Library Screen (`InstalledAppsScreen.kt`)**: Dedicated tab showing all catalog/custom apps installed on the TV box with quick **باز کردن**, **به‌روزرسانی**, **نصب مجدد**, and **حذف** actions, plus empty state.
- **Creator Profile Screen (`CreatorProfileScreen.kt`)**: Triggered by clicking a creator/contributor on AppDetailScreen; shows avatar, GitHub link, QR code to open their GitHub profile, and all apps in BazR associated with that creator.
- **Onboarding & Permission Prompt Screen (`OnboardingScreen.kt`)**: First-run welcome screen (can also be re-opened from Settings) explaining BazR, optional proxy setup, and direct button to grant `REQUEST_INSTALL_PACKAGES` permission (using `unknown_sources_hint`).
- **About & Diagnostics Screen (`AboutScreen.kt`)**: Opened from Settings; displays catalog sync timestamp (`generatedAt`), online/offline state, app count, ABI list, source repo QR code, open-source license info, and contribution guide QR.
- **Confirmation & Error Dialogs (`BazrDialogs.kt`)**: Reusable TV-friendly D-Pad focusable confirmation dialog (e.g., confirm removing a custom repo or clearing APK cache).

### 3. Upgrades to Existing Screens
- **HomeScreen**:
  - Cinematic **Hero / Spotlight Banner** for the top featured app (uses `bannerUrl` or styled gradient fallback, icon, stars, description, and quick "مشاهده و نصب" / "جزئیات" actions).
  - Quick category filter chips / shortcuts.
  - "مشاهده همه" button on every category row navigating to `CategoryBrowseScreen`.
  - Skeleton loading state and proper empty/error state with retry.
- **AppDetailScreen**:
  - Star count (`★`), category badge, tags (`FlowRow`), release publish date (`publishedAt`), and changelog / release notes section (`changelog`).
  - Optional banner/screenshot preview card (`bannerUrl`) when available.
  - Highlighted "پیشنهادی برای باکس شما" badge on the best matching ABI asset in the manual asset picker.
  - Download **لغو** (cancel) button while downloading.
  - **حذف برنامه** (Uninstall) button for installed apps.
  - Clickable creator & contributor items opening `CreatorProfileScreen`.
  - QR Code card to open the app's GitHub repository on a phone.
- **SearchScreen**:
  - Category filter chips (`همه` + all categories).
  - Sort chips (`بیشترین استار`, `نام`, `نصب‌شده`).
  - Suggested popular search tag chips (for low-typing TV remote discovery) and recent searches stored locally.
  - Clear search button.
- **UpdatesScreen**:
  - App icon and short release note snippet on each update row.
  - **به‌روزرسانی همه** button.
  - Inline download progress bar for self-update and app updates.
- **AddAppScreen**:
  - Proper error vs success message coloring (`Danger` vs `Emerald`).
  - Loading indicator when adding a repo.
  - Empty state card when no custom repos exist.
  - Confirmation dialog before removing a custom repo.
- **SettingsScreen**:
  - Vertically scrollable (`verticalScroll`) for 720p/small TV screens.
  - **تست اتصال پروکسی** button with status feedback.
  - **مدیریت حافظه / پاک‌سازی کش APK** displaying current cache size and confirmation dialog.
  - Toggle for showing **فقط ریلیزهای پایدار** (stored in DataStore) or reopening onboarding guide.
  - Navigation buttons to **درباره بازآر و وضعیت کاتالوگ** and **راهنمای شروع / مجوز نصب**.

## Acceptance Criteria
1. All new screens and existing screen upgrades render cleanly in RTL Persian with D-Pad focus rings.
2. Back button navigates cleanly through stacked overlay views (`detail` -> `creator` -> `category` -> `tab`).
3. Gradle compile and all unit tests (existing + new) pass without errors.
