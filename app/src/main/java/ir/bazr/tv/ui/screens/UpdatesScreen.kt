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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.install.DownloadState
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.components.StatusBanner
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun UpdatesScreen(
    uiState: BazrUiState,
    onUpdateApp: (CatalogApp) -> Unit,
    onSelfUpdate: () -> Unit,
    onCancelDownload: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val updates = uiState.updatesList
    val downloadState = uiState.downloadState
    val isSelfDownloading = downloadState is DownloadState.Downloading && downloadState.appId == "bazr-self-update"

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
                    text = "به‌روزرسانی‌ها",
                    color = BazrColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (updates.isNotEmpty()) {
                    Text(
                        text = "${updates.size} برنامه دارای نسخه جدیدتر هستند",
                        color = BazrColors.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (updates.size > 1) {
                    BazrButton(
                        label = "به‌روزرسانی اولین مورد",
                        onClick = { onUpdateApp(updates.first()) },
                    )
                }
                BazrButton(
                    label = "بررسی مجدد",
                    onClick = onRefresh,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.selfUpdateRelease != null) {
            StatusBanner(
                message = "نسخه جدید بازآر (${uiState.selfUpdateRelease.version}) آماده است — نسخه فعلی: ${BuildConfig.VERSION_NAME}",
                accent = BazrColors.Emerald,
                actionLabel = if (isSelfDownloading) "لغو" else "به‌روزرسانی بازآر",
                onAction = if (isSelfDownloading) onCancelDownload else onSelfUpdate,
            )
            if (isSelfDownloading) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (downloadState as DownloadState.Downloading).progress },
                    color = BazrColors.Emerald,
                    trackColor = BazrColors.SurfaceElevated,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (updates.isEmpty() && uiState.selfUpdateRelease == null) {
            EmptyStateCard(
                title = "همه برنامه‌های شما به‌روز هستند",
                subtitle = "نسخه جدیدی برای برنامه‌های نصب‌شده یا خودِ بازآر در دسترس نیست.",
                icon = Icons.Rounded.CheckCircleOutline,
                actionLabel = "بررسی مجدد",
                onAction = onRefresh,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(updates, key = { it.id }) { app ->
                    val installed = uiState.installedStatuses[app.id]?.installedVersion ?: "؟"
                    val latest = app.latestRelease?.version ?: "؟"
                    val changelogSnippet = app.latestRelease?.changelog
                        ?.lineSequence()
                        ?.map { it.trim() }
                        ?.firstOrNull { it.isNotBlank() }
                        .orEmpty()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BazrColors.Surface)
                            .border(1.dp, BazrColors.Warning.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(app.nameFa, color = BazrColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "نسخه نصب‌شده: $installed  ←  نسخه جدید: $latest",
                                color = BazrColors.Teal,
                                fontSize = 12.sp,
                            )
                            if (changelogSnippet.isNotBlank()) {
                                Text(
                                    text = changelogSnippet,
                                    color = BazrColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        BazrButton(label = "به‌روزرسانی", onClick = { onUpdateApp(app) })
                    }
                }
            }
        }
    }
}
