package ir.bazr.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun InstalledAppsScreen(
    uiState: BazrUiState,
    onOpenApp: (CatalogApp) -> Unit,
    onInspectApp: (CatalogApp) -> Unit,
    onUninstallApp: (CatalogApp) -> Unit,
    onGoHome: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val installed = uiState.installedAppsList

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
                    text = "برنامه‌های نصب‌شده",
                    color = BazrColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${installed.size} برنامه از کاتالوگ بازآر روی این دستگاه نصب شده است",
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
            BazrButton(
                label = "بررسی مجدد",
                onClick = onRefresh,
                containerColor = BazrColors.SurfaceElevated,
                contentColor = BazrColors.TextPrimary,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (installed.isEmpty()) {
            EmptyStateCard(
                title = "هنوز برنامه‌ای از بازآر نصب نشده",
                subtitle = "از بخش خانه یا جستجو برنامه‌های اوپن‌سورس اندروید تی‌وی را نصب کنید تا اینجا مدیریت شوند.",
                icon = Icons.Rounded.Apps,
                actionLabel = "رفتن به خانه",
                onAction = onGoHome,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(installed, key = { it.id }) { app ->
                    val status = uiState.installedStatuses[app.id]
                    val version = status?.installedVersion ?: "نامشخص"
                    val hasUpdate = status?.hasUpdate == true

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BazrColors.Surface)
                            .border(
                                width = 1.dp,
                                color = if (hasUpdate) BazrColors.Warning.copy(alpha = 0.55f) else BazrColors.BorderSubtle,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(BazrColors.SurfaceElevated),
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
                                Icon(Icons.Rounded.Apps, contentDescription = null, tint = BazrColors.Teal)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.nameFa,
                                color = BazrColors.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (hasUpdate) {
                                    "نسخه نصب‌شده: $version  •  نسخه جدید: ${app.latestRelease?.version.orEmpty()}"
                                } else {
                                    "نسخه نصب‌شده: $version  •  به‌روز"
                                },
                                color = if (hasUpdate) BazrColors.Warning else BazrColors.Teal,
                                fontSize = 12.sp,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BazrButton(label = "باز کردن", onClick = { onOpenApp(app) })
                            BazrButton(
                                label = if (hasUpdate) "آپدیت" else "جزئیات",
                                onClick = { onInspectApp(app) },
                                containerColor = if (hasUpdate) BazrColors.Warning else BazrColors.SurfaceElevated,
                                contentColor = if (hasUpdate) Color.Black else BazrColors.TextPrimary,
                            )
                            if (!app.packageName.isNullOrBlank()) {
                                BazrButton(
                                    label = "حذف",
                                    onClick = { onUninstallApp(app) },
                                    containerColor = BazrColors.Danger.copy(alpha = 0.2f),
                                    contentColor = BazrColors.Danger,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
