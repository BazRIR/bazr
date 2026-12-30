package ir.bazr.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.install.DownloadState
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.StatusBanner
import ir.bazr.tv.ui.theme.BazrColors

@Composable
fun AppDetailScreen(
    app: CatalogApp,
    installedStatus: InstalledAppStatus,
    bestAsset: ApkAsset?,
    downloadState: DownloadState,
    onBack: () -> Unit,
    onInstall: (ApkAsset?) -> Unit,
    onOpenApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val release = app.latestRelease
    val isThisApp = when (downloadState) {
        is DownloadState.Downloading -> downloadState.appId == app.id
        is DownloadState.Verifying -> downloadState.appId == app.id
        is DownloadState.ReadyToInstall -> downloadState.appId == app.id
        is DownloadState.Error -> downloadState.appId == app.id
        DownloadState.Idle -> false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(18.dp))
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
                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = BazrColors.Teal, modifier = Modifier.size(44.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(app.nameFa, color = BazrColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("${app.nameEn} • ${app.repo}", color = BazrColors.Teal, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                if (installedStatus.isInstalled) {
                    Text(
                        text = "نسخه نصب‌شده: ${installedStatus.installedVersion}",
                        color = BazrColors.Emerald,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (release != null && bestAsset != null) {
                val primaryLabel = when {
                    installedStatus.hasUpdate -> "به‌روزرسانی به ${release.version}"
                    installedStatus.isInstalled -> "نصب مجدد (${release.version})"
                    else -> "نصب (${release.version})"
                }
                BazrButton(label = primaryLabel, onClick = { onInstall(bestAsset) })
            }
            if (installedStatus.isInstalled) {
                BazrButton(
                    label = "باز کردن",
                    onClick = onOpenApp,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
            }
            BazrButton(
                label = "بازگشت",
                onClick = onBack,
                containerColor = BazrColors.SurfaceElevated,
                contentColor = BazrColors.TextPrimary,
            )
        }

        if (isThisApp) {
            when (downloadState) {
                is DownloadState.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BazrColors.Surface)
                            .padding(14.dp),
                    ) {
                        val pct = (downloadState.progress * 100).toInt()
                        Text("در حال دانلود… $pct٪", color = BazrColors.TextPrimary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { downloadState.progress },
                            color = BazrColors.Emerald,
                            trackColor = BazrColors.SurfaceElevated,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                is DownloadState.Verifying -> {
                    StatusBanner("در حال بررسی امنیت فایل (SHA-256)…", accent = BazrColors.Teal)
                }
                is DownloadState.ReadyToInstall -> {
                    StatusBanner("فایل آماده نصب است. لطفاً در پنجره سیستم تأیید کنید.", accent = BazrColors.Emerald)
                }
                is DownloadState.Error -> {
                    StatusBanner(downloadState.message, accent = BazrColors.Danger)
                }
                DownloadState.Idle -> Unit
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("درباره برنامه", color = BazrColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(app.displayDescription, color = BazrColors.TextSecondary, fontSize = 14.sp, lineHeight = 22.sp)

            if (bestAsset != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "فایل پیشنهادی برای باکس شما: ${bestAsset.name} (${bestAsset.abi}) • ${formatSize(bestAsset.sizeBytes)}",
                    color = BazrColors.Teal,
                    fontSize = 12.sp,
                )
                if (!bestAsset.sha256.isNullOrBlank()) {
                    Text(
                        text = "SHA-256: ${bestAsset.sha256.take(24)}…",
                        color = BazrColors.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            } else {
                Text(
                    text = "در آخرین ریلیز این مخزن فایل APK پیدا نشد.",
                    color = BazrColors.Warning,
                    fontSize = 13.sp,
                )
            }
        }

        CreatorSection(
            primaryCreator = app.primaryCreator,
            contributors = app.contributors,
        )

        if (release != null && release.assets.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("انتخاب دستی نسخه APK", color = BazrColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                release.assets.forEach { asset ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.name, color = BazrColors.TextPrimary, fontSize = 13.sp)
                            Text("${asset.abi} • ${formatSize(asset.sizeBytes)}", color = BazrColors.TextSecondary, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        BazrButton(
                            label = "دانلود و نصب",
                            onClick = { onInstall(asset) },
                            containerColor = BazrColors.SurfaceElevated,
                            contentColor = BazrColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreatorSection(
    primaryCreator: CreatorInfo,
    contributors: List<CreatorInfo>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BazrColors.Surface)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "سازنده و مشارکت‌کنندگان",
            color = BazrColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(BazrColors.SurfaceElevated)
                .border(1.dp, BazrColors.Emerald.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                .padding(12.dp),
        ) {
            CreatorAvatar(avatarUrl = primaryCreator.avatarUrl, sizeDp = 44)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = primaryCreator.displayName,
                        color = BazrColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BazrColors.Emerald.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "سازنده اصلی",
                            color = BazrColors.Emerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = primaryCreator.htmlUrl.ifBlank { "https://github.com/${primaryCreator.login}" },
                    color = BazrColors.Teal,
                    fontSize = 12.sp,
                )
            }
        }

        if (contributors.isNotEmpty()) {
            Text(
                text = "سایر مشارکت‌کنندگان (${contributors.size})",
                color = BazrColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                contributors.forEach { person ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(BazrColors.SurfaceElevated)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        CreatorAvatar(avatarUrl = person.avatarUrl, sizeDp = 26)
                        Text(
                            text = if (person.contributions > 0) {
                                "${person.displayName} (${person.contributions})"
                            } else {
                                person.displayName
                            },
                            color = BazrColors.TextPrimary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorAvatar(avatarUrl: String?, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(BazrColors.CardFocused),
        contentAlignment = Alignment.Center,
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = BazrColors.Teal,
                modifier = Modifier.size((sizeDp * 0.6f).dp),
            )
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return "نامشخص"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format("%.1f MB", mb)
}
