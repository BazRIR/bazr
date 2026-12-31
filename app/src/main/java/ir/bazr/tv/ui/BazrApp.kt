package ir.bazr.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CategoryEntry
import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.domain.SelfUpdatePolicy
import ir.bazr.tv.ui.components.AnnouncementDialog
import ir.bazr.tv.ui.components.OtpVerificationDialog
import ir.bazr.tv.ui.components.BazrDestination
import ir.bazr.tv.ui.components.SideNavRail
import ir.bazr.tv.ui.screens.AboutScreen
import ir.bazr.tv.ui.screens.AddAppScreen
import ir.bazr.tv.ui.screens.AppDetailScreen
import ir.bazr.tv.ui.screens.CategoryBrowseScreen
import ir.bazr.tv.ui.screens.CreatorProfileScreen
import ir.bazr.tv.ui.screens.HomeScreen
import ir.bazr.tv.ui.screens.InstalledAppsScreen
import ir.bazr.tv.ui.screens.OnboardingScreen
import ir.bazr.tv.ui.screens.SearchScreen
import ir.bazr.tv.ui.screens.SettingsScreen
import ir.bazr.tv.ui.screens.UpdatesScreen
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrViewModel

private sealed interface BazrOverlay {
    data class AppDetail(val app: CatalogApp) : BazrOverlay
    data class CategoryBrowse(val category: CategoryEntry) : BazrOverlay
    data class CreatorProfile(val creator: CreatorInfo) : BazrOverlay
    data object About : BazrOverlay
    data object Onboarding : BazrOverlay
}

@Composable
fun BazrApp(viewModel: BazrViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(BazrDestination.HOME) }
    val overlayStack = remember { mutableStateListOf<BazrOverlay>() }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val topOverlay = overlayStack.lastOrNull()
    val showOnboarding = !uiState.onboardingCompleted || topOverlay is BazrOverlay.Onboarding
    val isInitialOnboarding = !uiState.onboardingCompleted && topOverlay !is BazrOverlay.Onboarding

    BackHandler(enabled = overlayStack.isNotEmpty()) {
        overlayStack.removeAt(overlayStack.lastIndex)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (showOnboarding) {
            OnboardingScreen(
                uiState = uiState,
                autoAdvanceOnPermission = isInitialOnboarding,
                onOpenUnknownSources = { viewModel.openUnknownSourcesSettings() },
                onRefreshPermission = { viewModel.refreshPermissionState() },
                onFinish = {
                    viewModel.completeOnboarding()
                    if (topOverlay is BazrOverlay.Onboarding) {
                        overlayStack.removeAt(overlayStack.lastIndex)
                    }
                },
            )
            return@CompositionLocalProvider
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(BazrColors.Background),
        ) {
            SideNavRail(
                current = currentTab,
                updateCount = uiState.updateBadgeCount,
                installedCount = uiState.installedAppsList.size,
                onSelect = {
                    overlayStack.clear()
                    currentTab = it
                },
            )

            Box(modifier = Modifier.weight(1f)) {
                Crossfade(
                    targetState = topOverlay ?: currentTab,
                    label = "screenTransition",
                ) { target ->
                    when (target) {
                        is BazrOverlay.AppDetail -> {
                            val app = uiState.allApps.find { it.id == target.app.id } ?: target.app
                            val catName = uiState.categories.find { it.id == app.category }?.nameFa
                            AppDetailScreen(
                                app = app,
                                installedStatus = uiState.installedStatuses[app.id] ?: InstalledAppStatus(),
                                bestAsset = viewModel.bestAssetFor(app),
                                downloadState = uiState.downloadState,
                                categoryName = catName,
                                onBack = { if (overlayStack.isNotEmpty()) overlayStack.removeAt(overlayStack.lastIndex) },
                                onInstall = { asset -> viewModel.downloadAndInstall(app, asset) },
                                onCancelDownload = { viewModel.cancelDownload() },
                                onOpenApp = { viewModel.openInstalledApp(app) },
                                onUninstallApp = { viewModel.uninstallApp(app) },
                                onCreatorClick = { creator -> overlayStack.add(BazrOverlay.CreatorProfile(creator)) },
                            )
                        }
                        is BazrOverlay.CategoryBrowse -> {
                            CategoryBrowseScreen(
                                category = target.category,
                                uiState = uiState,
                                onBack = { if (overlayStack.isNotEmpty()) overlayStack.removeAt(overlayStack.lastIndex) },
                                onAppClick = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                            )
                        }
                        is BazrOverlay.CreatorProfile -> {
                            CreatorProfileScreen(
                                creator = target.creator,
                                uiState = uiState,
                                onBack = { if (overlayStack.isNotEmpty()) overlayStack.removeAt(overlayStack.lastIndex) },
                                onAppClick = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                            )
                        }
                        BazrOverlay.About -> {
                            AboutScreen(
                                uiState = uiState,
                                onBack = { if (overlayStack.isNotEmpty()) overlayStack.removeAt(overlayStack.lastIndex) },
                                onCreatorClick = { creator -> overlayStack.add(BazrOverlay.CreatorProfile(creator)) },
                                showBackButton = true,
                            )
                        }
                        BazrOverlay.Onboarding -> Unit
                        BazrDestination.HOME -> HomeScreen(
                            uiState = uiState,
                            onAppClick = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                            onCategoryClick = { overlayStack.add(BazrOverlay.CategoryBrowse(it)) },
                            onRefresh = { viewModel.refreshAll() },
                        )
                        BazrDestination.SEARCH -> SearchScreen(
                            uiState = uiState,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onCommitSearch = { viewModel.commitRecentSearch(it) },
                            onClearRecentSearches = { viewModel.clearRecentSearches() },
                            onAppClick = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                        )
                        BazrDestination.INSTALLED -> InstalledAppsScreen(
                            uiState = uiState,
                            onOpenApp = { viewModel.openInstalledApp(it) },
                            onInspectApp = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                            onUninstallApp = { viewModel.uninstallApp(it) },
                            onGoHome = {
                                overlayStack.clear()
                                currentTab = BazrDestination.HOME
                            },
                            onRefresh = { viewModel.refreshAll() },
                        )
                        BazrDestination.UPDATES -> UpdatesScreen(
                            uiState = uiState,
                            onUpdateApp = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                            onSelfUpdate = { viewModel.downloadSelfUpdate() },
                            onCheckSelfUpdate = { viewModel.checkSelfUpdate() },
                            onInstallReadySelfUpdate = {
                                viewModel.installReadyDownload(SelfUpdatePolicy.SELF_UPDATE_APP_ID)
                            },
                            onOpenUnknownSources = { viewModel.openUnknownSourcesSettings() },
                            onCancelDownload = { viewModel.cancelDownload() },
                            onDismissDownloadError = { viewModel.clearDownloadError() },
                            onRefresh = { viewModel.refreshAll() },
                        )
                        BazrDestination.ADD -> AddAppScreen(
                            uiState = uiState,
                            onInputChange = { viewModel.updateAddRepoInput(it) },
                            onAddRepo = { viewModel.addCustomRepo() },
                            onRemoveRepo = { viewModel.removeCustomRepo(it) },
                            onAppClick = { overlayStack.add(BazrOverlay.AppDetail(it)) },
                            onOpenOtpVerification = { viewModel.openOtpDialog() },
                            onResetVerifiedPhone = { viewModel.resetVerifiedPhone() },
                        )
                        BazrDestination.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onSaveProxy = { viewModel.saveProxyPrefix(it) },
                            onTestProxy = { viewModel.testProxyConnection(it) },
                            onClearCache = { viewModel.clearApkCache() },
                            onOpenAbout = { overlayStack.add(BazrOverlay.About) },
                            onOpenOnboarding = { overlayStack.add(BazrOverlay.Onboarding) },
                            onOpenUnknownSources = { viewModel.openUnknownSourcesSettings() },
                            onCheckSelfUpdate = { viewModel.checkSelfUpdate() },
                            onOpenUpdates = {
                                overlayStack.clear()
                                currentTab = BazrDestination.UPDATES
                            },
                        )
                        BazrDestination.CREATORS -> AboutScreen(
                            uiState = uiState,
                            onBack = {
                                overlayStack.clear()
                                currentTab = BazrDestination.HOME
                            },
                            onCreatorClick = { creator -> overlayStack.add(BazrOverlay.CreatorProfile(creator)) },
                            showBackButton = false,
                        )
                    }
                }
            }
        }

        val activeAnnouncement = uiState.activeAnnouncement
        if (activeAnnouncement != null) {
            AnnouncementDialog(
                announcement = activeAnnouncement,
                onDismiss = { viewModel.dismissAnnouncement(activeAnnouncement.id) },
            )
        }

        if (uiState.otpUiState.isDialogVisible) {
            OtpVerificationDialog(
                state = uiState.otpUiState,
                onPhoneInputChange = { viewModel.updateOtpPhoneInput(it) },
                onOtpInputChange = { viewModel.updateOtpCodeInput(it) },
                onRequestOtp = { viewModel.requestOtp() },
                onVerifyOtp = { viewModel.verifyOtp() },
                onChangePhone = { viewModel.changeOtpPhone() },
                onDismiss = { viewModel.dismissOtpDialog() },
            )
        }
    }
}
