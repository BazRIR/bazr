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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.ui.components.AppCard
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.StatusBanner
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun HomeScreen(
    uiState: BazrUiState,
    onAppClick: (CatalogApp) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "خوش آمدید به بازآر",
                        color = BazrColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = "آخرین نسخه برنامه‌های اوپن‌سورس اندروید تی‌وی مستقیم از گیت‌هاب",
                        color = BazrColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
                BazrButton(label = "به‌روزرسانی لیست", onClick = onRefresh)
            }
        }

        if (uiState.isOfflineFallback) {
            item {
                StatusBanner(
                    message = "حالت آفلاین: نمایش آخرین لیست ذخیره‌شده",
                    actionLabel = "تلاش مجدد",
                    onAction = onRefresh,
                )
            }
        }

        if (uiState.isLoading && uiState.apps.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator(color = BazrColors.Emerald)
                }
            }
        } else {
            val featured = AppSorter.sortByStars(uiState.apps.filter { it.featured })
            if (featured.isNotEmpty()) {
                item {
                    AppRowSection(
                        title = "پیشنهاد بازآر",
                        apps = featured,
                        installedStatuses = uiState.installedStatuses,
                        onAppClick = onAppClick,
                    )
                }
            }

            if (uiState.customApps.isNotEmpty()) {
                item {
                    AppRowSection(
                        title = "ریپوهای شخصی شما",
                        apps = AppSorter.sortByStars(uiState.customApps),
                        installedStatuses = uiState.installedStatuses,
                        onAppClick = onAppClick,
                    )
                }
            }

            uiState.categories.forEach { category ->
                val catApps = AppSorter.sortByStars(uiState.apps.filter { it.category == category.id })
                if (catApps.isNotEmpty()) {
                    item(key = "cat-${category.id}") {
                        AppRowSection(
                            title = category.nameFa,
                            apps = catApps,
                            installedStatuses = uiState.installedStatuses,
                            onAppClick = onAppClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRowSection(
    title: String,
    apps: List<CatalogApp>,
    installedStatuses: Map<String, InstalledAppStatus>,
    onAppClick: (CatalogApp) -> Unit,
) {
    Column {
        Text(
            text = title,
            color = BazrColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(apps, key = { it.id }) { app ->
                AppCard(
                    app = app,
                    installedStatus = installedStatuses[app.id] ?: InstalledAppStatus(),
                    onClick = { onAppClick(app) },
                )
            }
        }
    }
}
