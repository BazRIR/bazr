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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.domain.ProjectCreatorDefaults
import ir.bazr.tv.ui.components.AppCard
import ir.bazr.tv.ui.components.BazrButton
import ir.bazr.tv.ui.components.EmptyStateCard
import ir.bazr.tv.ui.components.QrCodeImage
import ir.bazr.tv.ui.theme.BazrColors
import ir.bazr.tv.viewmodel.BazrUiState

@Composable
fun CreatorProfileScreen(
    creator: CreatorInfo,
    uiState: BazrUiState,
    onBack: () -> Unit,
    onAppClick: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val creatorApps = remember(uiState.allApps, creator.login) {
        AppSorter.appsByCreator(uiState.allApps, creator.login)
    }
    val profileUrl = creator.htmlUrl.ifBlank { "https://github.com/${creator.login}" }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(BazrColors.CardFocused),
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
                        modifier = Modifier.size(38.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = creator.displayName,
                        color = BazrColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    if (ProjectCreatorDefaults.isFounder(creator.login) || creator.isPrimary) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BazrColors.Emerald.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "سازنده اصلی",
                                color = BazrColors.EmeraldFocused,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Text(
                    text = profileUrl,
                    color = BazrColors.Teal,
                    fontSize = 13.sp,
                )
                if (creator.contributions > 0) {
                    Text(
                        text = "${creator.contributions} مشارکت / Pull Request",
                        color = BazrColors.Emerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = "${creatorApps.size} برنامه مرتبط در کاتالوگ بازآر",
                    color = BazrColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }

            QrCodeImage(content = profileUrl, size = 84.dp)

            BazrButton(
                label = "بازگشت",
                onClick = onBack,
                containerColor = BazrColors.SurfaceElevated,
                contentColor = BazrColors.TextPrimary,
            )
        }

        Text(
            text = "برنامه‌های ${creator.displayName}",
            color = BazrColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )

        if (creatorApps.isEmpty()) {
            EmptyStateCard(
                title = "برنامه‌ای پیدا نشد",
                subtitle = "این کاربر هنوز پروژه دیگری در کاتالوگ بازآر ندارد.",
                icon = Icons.Rounded.Person,
                actionLabel = "بازگشت",
                onAction = onBack,
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(creatorApps, key = { it.id }) { app ->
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
