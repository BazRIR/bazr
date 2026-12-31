package ir.bazr.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.install.DownloadState
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.QrCodeImage
import ir.bazr.tv.ui.components.StatusBanner
import ir.bazr.tv.ui.theme.BazrColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailScreen(
    app: CatalogApp,
    installedStatus: InstalledAppStatus,
    bestAsset: ApkAsset?,
    downloadState: DownloadState,
    categoryName: String?,
    onBack: () -> Unit,
    onInstall: (ApkAsset?) -> Unit,
    onCancelDownload: () -> Unit,
    onOpenApp: () -> Unit,
    onUninstallApp: () -> Unit,
    onCreatorClick: (CreatorInfo) -> Unit,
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
    val repoUrl = "https://github.com/${app.repo}"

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
                    .size(88.dp)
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

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(app.nameFa, color = BazrColors.TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text("${app.nameEn} • ${app.repo}", color = BazrColors.Teal, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (app.stars > 0) {
                        MetaPill("★ ${AppSorter.formatStars(app.stars)}", BazrColors.Warning)
                    }
                    if (!categoryName.isNullOrBlank()) {
                        MetaPill(categoryName, BazrColors.Teal)
                    }
                    if (release != null && release.publishedAt.isNotBlank()) {
                        MetaPill("انتشار: ${AppSorter.formatIsoDate(release.publishedAt)}", BazrColors.TextSecondary)
                    }
                    if (installedStatus.isInstalled) {
                        MetaPill("نصب‌شده: ${installedStatus.installedVersion}", BazrColors.Emerald)
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                if (!app.packageName.isNullOrBlank()) {
                    BazrButton(
                        label = "حذف برنامه",
                        onClick = onUninstallApp,
                        containerColor = BazrColors.Danger.copy(alpha = 0.2f),
                        contentColor = BazrColors.Danger,
                    )
                }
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BazrColors.Surface)
                            .border(1.dp, BazrColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val pct = (downloadState.progress * 100).toInt()
                            val received = AppSorter.formatBytes(downloadState.receivedBytes)
                            val total = AppSorter.formatBytes(downloadState.totalBytes)
                            Text(
                                text = "در حال دانلود… $pct٪ ($received از $total)",
                                color = BazrColors.TextPrimary,
                                fontSize = 13.sp,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { downloadState.progress },
                                color = BazrColors.Emerald,
                                trackColor = BazrColors.SurfaceElevated,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        BazrButton(
                            label = "لغو",
                            onClick = onCancelDownload,
                            containerColor = BazrColors.Danger.copy(alpha = 0.2f),
                            contentColor = BazrColors.Danger,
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
                    StatusBanner(
                        message = downloadState.message,
                        accent = BazrColors.Danger,
                        actionLabel = if (bestAsset != null) "تلاش مجدد" else null,
                        onAction = if (bestAsset != null) ({ onInstall(bestAsset) }) else null,
                    )
                }
                DownloadState.Idle -> Unit
            }
        }

        if (!app.bannerUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                AsyncImage(
                    model = app.bannerUrl,
                    contentDescription = "پیش‌نمایش ${app.nameFa}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.72f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("درباره برنامه", color = BazrColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(app.displayDescription, color = BazrColors.TextSecondary, fontSize = 14.sp, lineHeight = 22.sp)

                if (app.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        app.tags.forEach { tag ->
                            MetaPill("#$tag", BazrColors.TextSecondary)
                        }
                    }
                }

                if (bestAsset != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "فایل پیشنهادی برای باکس شما: ${bestAsset.name} (${bestAsset.abi}) • ${AppSorter.formatBytes(bestAsset.sizeBytes)}",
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

            Column(
                modifier = Modifier
                    .weight(0.28f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("صفحه گیت‌هاب", color = BazrColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                QrCodeImage(content = repoUrl, size = 110.dp)
                Text("اسکن با گوشی", color = BazrColors.TextSecondary, fontSize = 11.sp)
            }
        }

        if (release != null && release.changelog.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "تغییرات نسخه ${release.version}",
                    color = BazrColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = release.changelog.take(800),
                    color = BazrColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                )
            }
        }

        CreatorSection(
            primaryCreator = app.primaryCreator,
            contributors = app.contributors,
            onCreatorClick = onCreatorClick,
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
                    val isRecommended = bestAsset?.downloadUrl == asset.downloadUrl
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isRecommended) BazrColors.SurfaceElevated else BazrColors.Background)
                            .border(
                                1.dp,
                                if (isRecommended) BazrColors.Emerald.copy(alpha = 0.5f) else BazrColors.BorderSubtle,
                                RoundedCornerShape(12.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(asset.name, color = BazrColors.TextPrimary, fontSize = 13.sp)
                                if (isRecommended) {
                                    MetaPill("پیشنهادی برای باکس شما", BazrColors.Emerald)
                                }
                            }
                            Text(
                                text = "${asset.abi} • ${AppSorter.formatBytes(asset.sizeBytes)}",
                                color = BazrColors.TextSecondary,
                                fontSize = 11.sp,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        BazrButton(
                            label = "دانلود و نصب",
                            onClick = { onInstall(asset) },
                            containerColor = if (isRecommended) BazrColors.Emerald else BazrColors.SurfaceElevated,
                            contentColor = if (isRecommended) BazrColors.Background else BazrColors.TextPrimary,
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
    onCreatorClick: (CreatorInfo) -> Unit,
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
            text = "سازنده و مشارکت‌کنندگان (برای مشاهده برنامه‌ها انتخاب کنید)",
            color = BazrColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )

        val primaryInteraction = remember { MutableInteractionSource() }
        val primaryIsFocused by primaryInteraction.collectIsFocusedAsState()
        val primaryIsHovered by primaryInteraction.collectIsHoveredAsState()
        val primaryFocused = primaryIsFocused || primaryIsHovered
        val primaryBg by animateColorAsState(
            targetValue = if (primaryFocused) BazrColors.SurfaceFocused else BazrColors.SurfaceElevated,
            animationSpec = tween(140),
            label = "primaryCreatorBg",
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(primaryBg)
                .border(
                    BorderStroke(
                        if (primaryFocused) 2.dp else 1.dp,
                        if (primaryFocused) BazrColors.EmeraldFocused else BazrColors.Emerald.copy(alpha = 0.55f),
                    ),
                    RoundedCornerShape(12.dp),
                )
                .clickable(
                    interactionSource = primaryInteraction,
                    indication = null,
                ) { onCreatorClick(primaryCreator) }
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
                    MetaPill("سازنده اصلی", BazrColors.Emerald)
                }
                Text(
                    text = primaryCreator.htmlUrl.ifBlank { "https://github.com/${primaryCreator.login}" },
                    color = BazrColors.Teal,
                    fontSize = 12.sp,
                )
            }
            Text("مشاهده پروفایل ←", color = BazrColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                    val personInteraction = remember(person.login) { MutableInteractionSource() }
                    val isFocused by personInteraction.collectIsFocusedAsState()
                    val isHovered by personInteraction.collectIsHoveredAsState()
                    val focused = isFocused || isHovered
                    val chipBg by animateColorAsState(
                        targetValue = if (focused) BazrColors.SurfaceFocused else BazrColors.SurfaceElevated,
                        animationSpec = tween(140),
                        label = "contributorChipBg",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(chipBg)
                            .border(
                                width = if (focused) 2.dp else 1.dp,
                                color = if (focused) BazrColors.EmeraldFocused else BazrColors.BorderSubtle,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable(
                                interactionSource = personInteraction,
                                indication = null,
                            ) { onCreatorClick(person) }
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
private fun MetaPill(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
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
