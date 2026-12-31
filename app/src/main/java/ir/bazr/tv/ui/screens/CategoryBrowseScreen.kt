package ir.bazr.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CategoryEntry
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.domain.AppSortMode
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.ui.components.AppCard
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.BazrFilterChip
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun CategoryBrowseScreen(
    category: CategoryEntry,
    uiState: BazrUiState,
    onBack: () -> Unit,
    onAppClick: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    var sortMode by remember { mutableStateOf(AppSortMode.STARS) }
    val apps = remember(uiState.allApps, category.id, sortMode, uiState.installedStatuses) {
        AppSorter.filterAndSort(
            apps = uiState.allApps,
            categoryId = category.id,
            sortMode = sortMode,
            installedStatuses = uiState.installedStatuses,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = category.nameFa,
                    color = BazrColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "${apps.size} برنامه اوپن‌سورس در این دسته‌بندی",
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
            BazrButton(
                label = "بازگشت",
                onClick = onBack,
                containerColor = BazrColors.SurfaceElevated,
                contentColor = BazrColors.TextPrimary,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppSortMode.entries.forEach { mode ->
                BazrFilterChip(
                    label = mode.labelFa,
                    selected = sortMode == mode,
                    onClick = { sortMode = mode },
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (apps.isEmpty()) {
            EmptyStateCard(
                title = "برنامه‌ای در این دسته‌بندی نیست",
                subtitle = "می‌توانید از بخش «افزودن برنامه» مخزن جدیدی برای این دسته ثبت کنید.",
                icon = Icons.Rounded.Category,
                actionLabel = "بازگشت",
                onAction = onBack,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(apps, key = { it.id }) { app ->
                    AppCard(
                        app = app,
                        installedStatus = uiState.installedStatuses[app.id] ?: InstalledAppStatus(),
                        onClick = { onAppClick(app) },
                    )
                }
            }
        }
    }
}
