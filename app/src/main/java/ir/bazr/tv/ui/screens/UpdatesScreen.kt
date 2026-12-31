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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.R
import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.domain.SelfUpdatePolicy
import ir.bazr.tv.domain.SelfUpdateState
import ir.bazr.tv.install.DownloadState
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun UpdatesScreen(
    uiState: BazrUiState,
    onUpdateApp: (CatalogApp) -> Unit,
    onSelfUpdate: () -> Unit,
    onCheckSelfUpdate: () -> Unit,
    onInstallReadySelfUpdate: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismissDownloadError: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val updates = uiState.updatesList
    val selfState = uiState.selfUpdateState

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
                Text(
                    text = if (updates.isNotEmpty()) {
                        "${updates.size} برنامه دارای نسخه جدیدتر هستند • مخزن بازآر: ${BuildConfig.SELF_REPO}"
                    } else {
                        "بررسی مستقیم بازآر از GitHub Releases (${BuildConfig.SELF_REPO})"
                    },
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BazrButton(
                    label = stringResource(R.string.self_update_check_action),
                    onClick = onCheckSelfUpdate,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.Teal,
                    enabled = selfState !is SelfUpdateState.Checking,
                )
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

        SelfUpdateCard(
            state = selfState,
            selectedAsset = (selfState as? SelfUpdateState.UpdateAvailable)?.let {
                SelfUpdatePolicy.selectAsset(it.release.assets, uiState.supportedAbis, BuildConfig.APPLICATION_ID)
            },
            downloadState = uiState.downloadState,
            installNotice = uiState.installNotice,
            canInstallUnknownApps = uiState.canInstallUnknownApps,
            onCheck = onCheckSelfUpdate,
            onDownload = onSelfUpdate,
            onInstallReady = onInstallReadySelfUpdate,
            onOpenUnknownSources = onOpenUnknownSources,
            onCancel = onCancelDownload,
            onDismissError = onDismissDownloadError,
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (updates.isEmpty() && selfState is SelfUpdateState.UpToDate) {
            EmptyStateCard(
                title = "همه برنامه‌های شما به‌روز هستند",
                subtitle = "نسخه جدیدی برای برنامه‌های نصب‌شده یا خودِ بازآر در گیت‌هاب پیدا نشد.",
                icon = Icons.Rounded.CheckCircleOutline,
                actionLabel = "بررسی مجدد",
                onAction = onRefresh,
            )
        } else if (updates.isNotEmpty()) {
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

@Composable
private fun SelfUpdateCard(
    state: SelfUpdateState,
    selectedAsset: ApkAsset?,
    downloadState: DownloadState,
    installNotice: String?,
    canInstallUnknownApps: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstallReady: () -> Unit,
    onOpenUnknownSources: () -> Unit,
    onCancel: () -> Unit,
    onDismissError: () -> Unit,
) {
    val selfAppId = SelfUpdatePolicy.SELF_UPDATE_APP_ID
    val isSelfDownloading = downloadState is DownloadState.Downloading && downloadState.appId == selfAppId
    val isSelfVerifying = downloadState is DownloadState.Verifying && downloadState.appId == selfAppId
    val isSelfReady = downloadState is DownloadState.ReadyToInstall && downloadState.appId == selfAppId
    val selfError = (downloadState as? DownloadState.Error)?.takeIf { it.appId == selfAppId }

    val accentColor = when {
        selfError != null || state is SelfUpdateState.Error -> BazrColors.Danger
        isSelfReady -> BazrColors.Warning
        isSelfDownloading || isSelfVerifying || state is SelfUpdateState.Checking -> BazrColors.Teal
        state is SelfUpdateState.UpdateAvailable -> BazrColors.Emerald
        else -> BazrColors.BorderSubtle
    }
    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (state is SelfUpdateState.UpdateAvailable || selfError != null || state is SelfUpdateState.Error) {
                    accentColor.copy(alpha = 0.09f)
                } else {
                    BazrColors.Surface
                }
            )
            .border(1.dp, accentColor.copy(alpha = 0.65f), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (state) {
            SelfUpdateState.Idle -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "وضعیت به‌روزرسانی بازآر",
                            color = BazrColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "نسخه فعلی: ${BuildConfig.VERSION_NAME} • برای بررسی مستقیم از گیت‌هاب دکمه مقابل را بزنید.",
                            color = BazrColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                    BazrButton(label = stringResource(R.string.self_update_check_action), onClick = onCheck)
                }
            }
            SelfUpdateState.Checking -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        color = BazrColors.Teal,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(R.string.self_update_checking),
                        color = BazrColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            is SelfUpdateState.UpToDate -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${stringResource(R.string.self_update_up_to_date)} (${BuildConfig.VERSION_NAME})",
                            color = BazrColors.Emerald,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        val detail = if (!state.latestTag.isNullOrBlank()) {
                            "آخرین ریلیز منتشرشده در گیت‌هاب: ${state.latestTag}"
                        } else {
                            "مخزن گیت‌هاب بررسی شد و ریلیز جدیدتری در دسترس نیست."
                        }
                        Text(text = detail, color = BazrColors.TextSecondary, fontSize = 12.sp)
                    }
                    BazrButton(
                        label = "بررسی مجدد",
                        onClick = onCheck,
                        containerColor = BazrColors.SurfaceElevated,
                        contentColor = BazrColors.Teal,
                    )
                }
            }
            is SelfUpdateState.Error -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "بررسی نسخه جدید بازآر ناموفق بود",
                            color = BazrColors.DangerFocused,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(text = state.message, color = BazrColors.TextPrimary, fontSize = 12.sp)
                    }
                    BazrButton(
                        label = "تلاش مجدد",
                        onClick = onCheck,
                        containerColor = BazrColors.Danger.copy(alpha = 0.2f),
                        contentColor = BazrColors.Danger,
                    )
                }
            }
            is SelfUpdateState.UpdateAvailable -> {
                val release = state.release
                val changelogSnippet = release.changelog
                    .lineSequence()
                    .map { it.trim() }
                    .firstOrNull { it.isNotBlank() && !it.startsWith("|") && !it.startsWith("##") }
                    .orEmpty()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.self_update_title),
                            color = BazrColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        StatusPill(
                            text = release.tag,
                            color = if (isSelfReady) BazrColors.Warning else BazrColors.Emerald,
                        )
                    }
                    when {
                        isSelfDownloading -> {
                            BazrButton(
                                label = "لغو",
                                onClick = onCancel,
                                containerColor = BazrColors.SurfaceElevated,
                                contentColor = BazrColors.TextPrimary,
                            )
                        }
                        isSelfVerifying -> Unit
                        selfError != null -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BazrButton(
                                    label = "تلاش مجدد",
                                    onClick = onDownload,
                                    containerColor = BazrColors.Danger.copy(alpha = 0.2f),
                                    contentColor = BazrColors.Danger,
                                )
                                BazrButton(
                                    label = "بستن",
                                    onClick = onDismissError,
                                    containerColor = BazrColors.SurfaceElevated,
                                    contentColor = BazrColors.TextPrimary,
                                )
                            }
                        }
                        isSelfReady -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BazrButton(
                                    label = stringResource(R.string.self_update_install_ready),
                                    onClick = onInstallReady,
                                    containerColor = BazrColors.Warning,
                                )
                                if (!canInstallUnknownApps) {
                                    BazrButton(
                                        label = "باز کردن مجوز نصب",
                                        onClick = onOpenUnknownSources,
                                        containerColor = BazrColors.SurfaceElevated,
                                        contentColor = BazrColors.TextPrimary,
                                    )
                                }
                                BazrButton(
                                    label = "دانلود مجدد",
                                    onClick = onDownload,
                                    containerColor = BazrColors.SurfaceElevated,
                                    contentColor = BazrColors.TextPrimary,
                                )
                            }
                        }
                        else -> {
                            BazrButton(
                                label = stringResource(R.string.self_update_install_now),
                                onClick = onDownload,
                                enabled = selectedAsset != null,
                            )
                        }
                    }
                }

                val assetSummary = if (selectedAsset != null) {
                    val hashTag = if (!selectedAsset.sha256.isNullOrBlank()) "دارای SHA-256" else "بررسی امضا"
                    "نسخه فعلی: ${BuildConfig.VERSION_NAME} ← ${release.version} • فایل: ${selectedAsset.name} • حجم: ${AppSorter.formatBytes(selectedAsset.sizeBytes)} • $hashTag"
                } else {
                    "نسخه فعلی: ${BuildConfig.VERSION_NAME} ← ${release.version} • فایل APK در این ریلیز پیدا نشد."
                }
                Text(text = assetSummary, color = BazrColors.TextSecondary, fontSize = 12.sp)

                if (changelogSnippet.isNotBlank() && selfError == null && !isSelfDownloading && !isSelfVerifying) {
                    Text(
                        text = changelogSnippet,
                        color = BazrColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isSelfDownloading) {
                    val dl = downloadState as DownloadState.Downloading
                    LinearProgressIndicator(
                        progress = { dl.progress },
                        color = BazrColors.Emerald,
                        trackColor = BazrColors.SurfaceElevated,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val pct = (dl.progress * 100).toInt().coerceIn(0, 100)
                    val totalText = if (dl.totalBytes > 0) AppSorter.formatBytes(dl.totalBytes) else "نامشخص"
                    Text(
                        text = "دریافت از GitHub Releases: ${AppSorter.formatBytes(dl.receivedBytes)} از $totalText ($pct%)",
                        color = BazrColors.Teal,
                        fontSize = 12.sp,
                    )
                } else if (isSelfVerifying) {
                    LinearProgressIndicator(
                        color = BazrColors.Teal,
                        trackColor = BazrColors.SurfaceElevated,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(R.string.self_update_verifying),
                        color = BazrColors.Teal,
                        fontSize = 12.sp,
                    )
                } else if (isSelfReady) {
                    Text(
                        text = installNotice
                            ?: "فایل دانلودشده با SHA-256 و امضای بسته تأیید شد و آماده نصب است.",
                        color = BazrColors.Warning,
                        fontSize = 12.sp,
                    )
                } else if (selfError != null) {
                    Text(
                        text = selfError.message,
                        color = BazrColors.DangerFocused,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
