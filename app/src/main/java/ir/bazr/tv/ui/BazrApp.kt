package ir.bazr.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.ui.components.BazrDestination
import ir.bazr.tv.ui.components.SideNavRail
import ir.bazr.tv.ui.screens.AddAppScreen
import ir.bazr.tv.ui.screens.AppDetailScreen
import ir.bazr.tv.ui.screens.HomeScreen
import ir.bazr.tv.ui.screens.SearchScreen
import ir.bazr.tv.ui.screens.SettingsScreen
import ir.bazr.tv.ui.screens.UpdatesScreen
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrViewModel

@Composable
fun BazrApp(viewModel: BazrViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var currentTab by remember { mutableStateOf(BazrDestination.HOME) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(BazrColors.Background),
        ) {
            SideNavRail(
                current = currentTab,
                updateCount = uiState.updateBadgeCount,
                onSelect = {
                    viewModel.selectApp(null)
                    currentTab = it
                },
            )

            Box(modifier = Modifier.weight(1f)) {
                val selected = uiState.selectedApp
                if (selected != null) {
                    AppDetailScreen(
                        app = selected,
                        installedStatus = uiState.installedStatuses[selected.id] ?: InstalledAppStatus(),
                        bestAsset = viewModel.bestAssetFor(selected),
                        downloadState = uiState.downloadState,
                        onBack = { viewModel.selectApp(null) },
                        onInstall = { asset -> viewModel.downloadAndInstall(selected, asset) },
                        onOpenApp = { viewModel.openInstalledApp(selected) },
                    )
                } else {
                    when (currentTab) {
                        BazrDestination.HOME -> HomeScreen(
                            uiState = uiState,
                            onAppClick = { viewModel.selectApp(it) },
                            onRefresh = { viewModel.refreshAll() },
                        )
                        BazrDestination.SEARCH -> SearchScreen(
                            uiState = uiState,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onAppClick = { viewModel.selectApp(it) },
                        )
                        BazrDestination.UPDATES -> UpdatesScreen(
                            uiState = uiState,
                            onUpdateApp = { viewModel.selectApp(it) },
                            onSelfUpdate = { viewModel.downloadSelfUpdate() },
                            onRefresh = { viewModel.refreshAll() },
                        )
                        BazrDestination.ADD -> AddAppScreen(
                            uiState = uiState,
                            onInputChange = { viewModel.updateAddRepoInput(it) },
                            onAddRepo = { viewModel.addCustomRepo() },
                            onRemoveRepo = { viewModel.removeCustomRepo(it) },
                            onAppClick = { viewModel.selectApp(it) },
                        )
                        BazrDestination.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onSaveProxy = { viewModel.saveProxyPrefix(it) },
                        )
                    }
                }
            }
        }
    }
}
