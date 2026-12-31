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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
fun SearchScreen(
    uiState: BazrUiState,
    onQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onAppClick: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(AppSortMode.STARS) }
    val suggestedTags = remember(uiState.allApps) {
        uiState.allApps
            .flatMap { it.tags }
            .groupingBy { it.lowercase() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
            .map { it.key }
    }

    val results = remember(
        uiState.allApps,
        uiState.searchQuery,
        selectedCategory,
        sortMode,
        uiState.installedStatuses,
    ) {
        AppSorter.filterAndSort(
            apps = uiState.allApps,
            query = uiState.searchQuery,
            categoryId = selectedCategory,
            sortMode = sortMode,
            installedStatuses = uiState.installedStatuses,
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 22.dp),
    ) {
        Text(
            text = "جستجو در بازآر",
            color = BazrColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("نام فارسی، انگلیسی، سازنده یا مخزن گیت‌هاب…", color = BazrColors.TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BazrColors.Emerald,
                    unfocusedBorderColor = BazrColors.BorderSubtle,
                    focusedTextColor = BazrColors.TextPrimary,
                    unfocusedTextColor = BazrColors.TextPrimary,
                    cursorColor = BazrColors.Emerald,
                ),
                modifier = Modifier.weight(1f),
            )
            if (uiState.searchQuery.isNotBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                BazrButton(
                    label = "پاک کردن",
                    onClick = { onQueryChange("") },
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                BazrFilterChip(
                    label = "همه دسته‌ها",
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                )
            }
            items(uiState.categories, key = { "search-cat-${it.id}" }) { cat ->
                BazrFilterChip(
                    label = cat.nameFa,
                    selected = selectedCategory == cat.id,
                    onClick = { selectedCategory = if (selectedCategory == cat.id) null else cat.id },
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSortMode.entries.forEach { mode ->
                    BazrFilterChip(
                        label = mode.labelFa,
                        selected = sortMode == mode,
                        onClick = { sortMode = mode },
                    )
                }
            }
            Text(
                text = "${results.size} نتیجه",
                color = BazrColors.TextSecondary,
                fontSize = 12.sp,
            )
        }

        if (uiState.searchQuery.isBlank() && (uiState.recentSearches.isNotEmpty() || suggestedTags.isNotEmpty())) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (uiState.recentSearches.isNotEmpty()) {
                    items(uiState.recentSearches, key = { "recent-$it" }) { recent ->
                        BazrFilterChip(
                            label = "↺ $recent",
                            selected = false,
                            onClick = { onQueryChange(recent) },
                        )
                    }
                    item {
                        BazrFilterChip(
                            label = "پاک‌کردن تاریخچه",
                            selected = false,
                            onClick = onClearRecentSearches,
                        )
                    }
                } else {
                    items(suggestedTags, key = { "tag-$it" }) { tag ->
                        BazrFilterChip(
                            label = "#$tag",
                            selected = false,
                            onClick = {
                                onQueryChange(tag)
                                onCommitSearch(tag)
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (results.isEmpty()) {
            EmptyStateCard(
                title = "برنامه‌ای با این عبارت پیدا نشد",
                subtitle = "فیلتر دسته‌بندی را تغییر دهید یا عبارت کوتاه‌تری امتحان کنید.",
                icon = Icons.Rounded.SearchOff,
                actionLabel = "نمایش همه",
                onAction = {
                    onQueryChange("")
                    selectedCategory = null
                },
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(results, key = { it.id }) { app ->
                    AppCard(
                        app = app,
                        installedStatus = uiState.installedStatuses[app.id] ?: InstalledAppStatus(),
                        onClick = {
                            if (uiState.searchQuery.isNotBlank()) {
                                onCommitSearch(uiState.searchQuery)
                            }
                            onAppClick(app)
                        },
                    )
                }
            }
        }
    }
}
