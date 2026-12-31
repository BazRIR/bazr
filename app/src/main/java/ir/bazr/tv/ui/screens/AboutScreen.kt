package ir.bazr.tv.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.R
import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.ProjectContributor
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.domain.ProjectCreatorDefaults
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.components.QrCodeImage
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun AboutScreen(
    uiState: BazrUiState,
    onBack: () -> Unit,
    onCreatorClick: (CreatorInfo) -> Unit = {},
    showBackButton: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val repoUrl = "https://github.com/${BuildConfig.SELF_REPO}"
    val founderStats = remember(uiState.projectContributors) {
        ProjectCreatorDefaults.findFounderStats(uiState.projectContributors)
    }
    val founderInfo = remember(founderStats) {
        val base = ProjectCreatorDefaults.founderCreatorInfo(contributions = founderStats?.prCount ?: 0)
        if (founderStats != null) {
            base.copy(
                name = founderStats.displayName,
                avatarUrl = founderStats.avatarUrl ?: base.avatarUrl,
                htmlUrl = founderStats.htmlUrl.ifBlank { base.htmlUrl },
            )
        } else {
            base
        }
    }
    val otherContributors = remember(uiState.projectContributors) {
        ProjectCreatorDefaults.otherContributors(uiState.projectContributors)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Hero Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF132622), BazrColors.Surface),
                    ),
                )
                .border(1.dp, BazrColors.Emerald.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_bazr_logo),
                    contentDescription = "لوگوی بازآر",
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = stringResource(R.string.creators_hero_title),
                        color = BazrColors.TextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(R.string.creators_hero_subtitle),
                        color = BazrColors.Teal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (showBackButton) {
                BazrButton(
                    label = stringResource(R.string.action_back),
                    onClick = onBack,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
            }
        }

        // Section 1: Founder & Primary Developer Spotlight
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = BazrColors.Emerald,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.founder_section_title),
                    color = BazrColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            FounderSpotlightCard(
                creator = founderInfo,
                prCount = founderStats?.prCount ?: 0,
                mergedPrCount = founderStats?.mergedPrCount ?: 0,
                onClick = { onCreatorClick(founderInfo) },
            )
        }

        // Section 2: Project Contributors Leaderboard (by PR Count)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.contributors_title),
                        color = BazrColors.TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.contributors_subtitle),
                        color = BazrColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                if (otherContributors.isNotEmpty()) {
                    Text(
                        text = "${otherContributors.size} نفر",
                        color = BazrColors.Teal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            if (otherContributors.isEmpty()) {
                EmptyStateCard(
                    title = stringResource(R.string.contributors_empty_title),
                    subtitle = stringResource(R.string.contributors_empty_subtitle),
                    icon = Icons.Rounded.Groups,
                )
            } else {
                otherContributors.chunked(2).forEachIndexed { rowIndex, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        rowItems.forEachIndexed { colIndex, contributor ->
                            val rank = rowIndex * 2 + colIndex + 1
                            ProjectContributorCard(
                                rank = rank,
                                contributor = contributor,
                                onClick = { onCreatorClick(contributor.toCreatorInfo()) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Section 3: Diagnostics & Open-Source Repo QR Code
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "وضعیت کاتالوگ و دستگاه",
                    color = BazrColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                DiagRow("نسخه بازآر", BuildConfig.VERSION_NAME)
                DiagRow("وضعیت اتصال", if (uiState.isOfflineFallback) "آفلاین (ذخیره‌شده)" else "آنلاین")
                DiagRow("آخرین همگام‌سازی کاتالوگ", AppSorter.formatIsoDate(uiState.catalogGeneratedAt).ifBlank { "نامشخص" })
                DiagRow("برنامه‌های کاتالوگ عمومی", "${uiState.apps.size}")
                DiagRow("ریپوهای شخصی", "${uiState.customApps.size}")
                DiagRow("برنامه‌های نصب‌شده", "${uiState.installedAppsList.size}")
                DiagRow("معماری پردازنده باکس", uiState.supportedAbis.joinToString("، "))
                DiagRow("حجم کش فایل‌های APK", AppSorter.formatBytes(uiState.cacheSizeBytes))
                DiagRow(
                    "مجوز نصب از منابع ناشناخته",
                    if (uiState.canInstallUnknownApps) "فعال" else "غیرفعال",
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BazrColors.Surface)
                    .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = BazrColors.Teal,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.contribute_title),
                        color = BazrColors.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = stringResource(R.string.contribute_subtitle),
                    color = BazrColors.TextSecondary,
                    fontSize = 12.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                QrCodeImage(content = repoUrl, size = 134.dp)
                Text(text = repoUrl, color = BazrColors.Teal, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun FounderSpotlightCard(
    creator: CreatorInfo,
    prCount: Int,
    mergedPrCount: Int,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val focused = isFocused || isHovered
    val shape = RoundedCornerShape(18.dp)
    val bgColor by animateColorAsState(
        targetValue = if (focused) BazrColors.SurfaceFocused else BazrColors.Surface,
        animationSpec = tween(150),
        label = "founderBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) BazrColors.EmeraldFocused else BazrColors.Emerald.copy(alpha = 0.45f),
        animationSpec = tween(150),
        label = "founderBorder",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(if (focused) 2.dp else 1.dp, borderColor), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(BazrColors.SurfaceElevated)
                .border(2.dp, if (focused) BazrColors.EmeraldFocused else BazrColors.Emerald.copy(alpha = 0.6f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!creator.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = creator.avatarUrl,
                    contentDescription = creator.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = BazrColors.Teal,
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = creator.displayName,
                    color = BazrColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BazrColors.Emerald.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.founder_role_badge),
                        color = BazrColors.EmeraldFocused,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (prCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BazrColors.Teal.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = if (mergedPrCount in 1 until prCount) {
                                "$prCount PR ($mergedPrCount ادغام‌شده)"
                            } else {
                                "$prCount PR"
                            },
                            color = BazrColors.Teal,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Text(
                text = "@${creator.login} • ${creator.htmlUrl}",
                color = BazrColors.Teal,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(R.string.founder_bio),
                color = BazrColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            QrCodeImage(content = creator.htmlUrl, size = 84.dp)
            Text(
                text = stringResource(R.string.founder_qr_caption),
                color = BazrColors.TextSecondary,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun ProjectContributorCard(
    rank: Int,
    contributor: ProjectContributor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val focused = isFocused || isHovered
    val shape = RoundedCornerShape(14.dp)
    val bgColor by animateColorAsState(
        targetValue = if (focused) BazrColors.SurfaceFocused else BazrColors.SurfaceElevated,
        animationSpec = tween(140),
        label = "contributorCardBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (focused) BazrColors.EmeraldFocused else BazrColors.BorderSubtle,
        animationSpec = tween(140),
        label = "contributorCardBorder",
    )
    val rankColor = when (rank) {
        1 -> Color(0xFFFACC15)
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFF59E0B)
        else -> BazrColors.Teal
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(if (focused) 2.dp else 1.dp, borderColor), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(rankColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "#$rank",
                color = rankColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(BazrColors.Surface)
                .border(1.dp, if (focused) BazrColors.Emerald else BazrColors.BorderSubtle, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!contributor.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = contributor.avatarUrl,
                    contentDescription = contributor.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = BazrColors.Teal,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = contributor.displayName,
                color = BazrColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "@${contributor.login}",
                color = BazrColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(BazrColors.Emerald.copy(alpha = 0.18f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${contributor.prCount} PR",
                    color = BazrColors.Emerald,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (contributor.mergedPrCount in 1 until contributor.prCount) {
                Text(
                    text = "${contributor.mergedPrCount} ادغام‌شده",
                    color = BazrColors.TextSecondary,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = BazrColors.TextSecondary, fontSize = 13.sp)
        Text(value, color = BazrColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
