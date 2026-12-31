package ir.bazr.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CategoryEntry
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.ui.components.AppCard
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.BazrFilterChip
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.components.SkeletonAppCard
import ir.bazr.tv.ui.components.StatusBanner
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun HomeScreen(
    uiState: BazrUiState,
    onAppClick: (CatalogApp) -> Unit,
    onCategoryClick: (CategoryEntry) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val featured = remember(uiState.apps) {
        AppSorter.sortByStars(uiState.apps.filter { it.featured })
    }
    val heroApp = featured.firstOrNull() ?: remember(uiState.apps) {
        AppSorter.sortByStars(uiState.apps).firstOrNull()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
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

        if (uiState.categories.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(uiState.categories, key = { "chip-${it.id}" }) { cat ->
                        BazrFilterChip(
                            label = cat.nameFa,
                            selected = false,
                            onClick = { onCategoryClick(cat) },
                        )
                    }
                }
            }
        }

        if (uiState.isLoading && uiState.apps.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "در حال دریافت کاتالوگ…",
                        color = BazrColors.TextSecondary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(4) { SkeletonAppCard() }
                    }
                }
            }
        } else if (uiState.apps.isEmpty() && uiState.customApps.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "کاتالوگی برای نمایش وجود ندارد",
                    subtitle = "اتصال اینترنت را بررسی کنید یا روی دکمه تلاش مجدد بزنید.",
                    icon = Icons.Rounded.CloudOff,
                    actionLabel = "تلاش مجدد",
                    onAction = onRefresh,
                )
            }
        } else {
            if (heroApp != null) {
                item(key = "hero-${heroApp.id}") {
                    HeroSpotlightBanner(
                        app = heroApp,
                        installedStatus = uiState.installedStatuses[heroApp.id] ?: InstalledAppStatus(),
                        onClick = { onAppClick(heroApp) },
                    )
                }
            }

            if (featured.isNotEmpty()) {
                item(key = "row-featured") {
                    AppRowSection(
                        title = "پیشنهاد بازآر",
                        apps = featured,
                        installedStatuses = uiState.installedStatuses,
                        onAppClick = onAppClick,
                    )
                }
            }

            if (uiState.customApps.isNotEmpty()) {
                item(key = "row-custom") {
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
                            onSeeAll = { onCategoryClick(category) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightBanner(
    app: CatalogApp,
    installedStatus: InstalledAppStatus,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(shape)
            .background(BazrColors.Surface)
            .border(1.dp, BazrColors.Emerald.copy(alpha = 0.45f), shape),
    ) {
        if (!app.bannerUrl.isNullOrBlank()) {
            AsyncImage(
                model = app.bannerUrl,
                contentDescription = app.nameFa,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                BazrColors.Background.copy(alpha = 0.94f),
                                BazrColors.Background.copy(alpha = 0.78f),
                                BazrColors.Background.copy(alpha = 0.35f),
                            )
                        )
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF0D2821),
                                BazrColors.Surface,
                                BazrColors.SurfaceElevated,
                            )
                        )
                    ),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(BazrColors.SurfaceElevated)
                    .border(1.dp, BazrColors.Emerald.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (!app.iconUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = app.iconUrl,
                        contentDescription = app.nameFa,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = BazrColors.Teal,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "ویژه بازآر",
                        color = BazrColors.Emerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (app.stars > 0) {
                        Text(
                            text = "★ ${AppSorter.formatStars(app.stars)}",
                            color = BazrColors.Warning,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    app.latestRelease?.version?.let { ver ->
                        Text(
                            text = "نسخه $ver",
                            color = BazrColors.Teal,
                            fontSize = 11.sp,
                        )
                    }
                }
                Text(
                    text = app.nameFa,
                    color = BazrColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = app.displayDescription,
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
            BazrButton(
                label = when {
                    installedStatus.hasUpdate -> "مشاهده و آپدیت"
                    installedStatus.isInstalled -> "مشاهده جزئیات"
                    else -> "مشاهده و نصب"
                },
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun AppRowSection(
    title: String,
    apps: List<CatalogApp>,
    installedStatuses: Map<String, InstalledAppStatus>,
    onAppClick: (CatalogApp) -> Unit,
    onSeeAll: (() -> Unit)? = null,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = BazrColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            if (onSeeAll != null) {
                BazrFilterChip(
                    label = "مشاهده همه (${apps.size})",
                    selected = false,
                    onClick = onSeeAll,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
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
