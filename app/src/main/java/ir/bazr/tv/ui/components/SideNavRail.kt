package ir.bazr.tv.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.bazr.tv.R
import ir.bazr.tv.ui.theme.BazrColors

enum class BazrDestination(val label: String, val icon: ImageVector) {
    HOME("خانه", Icons.Rounded.Home),
    SEARCH("جستجو", Icons.Rounded.Search),
    INSTALLED("نصب‌شده‌ها", Icons.Rounded.Apps),
    UPDATES("به‌روزرسانی‌ها", Icons.Rounded.SystemUpdate),
    ADD("افزودن برنامه", Icons.Rounded.AddCircleOutline),
    SETTINGS("تنظیمات", Icons.Rounded.Settings),
    CREATORS("سازندگان", Icons.Rounded.Groups),
}

@Composable
fun SideNavRail(
    current: BazrDestination,
    updateCount: Int,
    installedCount: Int,
    onSelect: (BazrDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(214.dp)
            .fillMaxHeight()
            .background(BazrColors.Surface)
            .padding(horizontal = 14.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_bazr_logo),
                contentDescription = "لوگوی بازآر",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Column {
                Text(
                    text = "بازآر",
                    color = BazrColors.Emerald,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "استور اوپن‌سورس TV",
                    color = BazrColors.TextSecondary,
                    fontSize = 11.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        BazrDestination.entries.forEach { dest ->
            val badge = when (dest) {
                BazrDestination.UPDATES -> updateCount
                BazrDestination.INSTALLED -> installedCount
                else -> 0
            }
            val badgeColor = if (dest == BazrDestination.UPDATES) BazrColors.Warning else BazrColors.SurfaceElevated
            val badgeTextColor = if (dest == BazrDestination.UPDATES) Color.Black else BazrColors.Teal

            NavRailItem(
                destination = dest,
                selected = dest == current,
                badgeCount = badge,
                badgeColor = badgeColor,
                badgeTextColor = badgeTextColor,
                onClick = { onSelect(dest) },
            )
        }
    }
}

@Composable
private fun NavRailItem(
    destination: BazrDestination,
    selected: Boolean,
    badgeCount: Int,
    badgeColor: Color,
    badgeTextColor: Color,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isHighlighted = isFocused || isHovered

    val bgColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> BazrColors.SurfaceFocused
            selected -> BazrColors.SurfaceElevated
            else -> Color.Transparent
        },
        animationSpec = tween(140),
        label = "navBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> BazrColors.Emerald
            selected -> BazrColors.Emerald.copy(alpha = 0.35f)
            else -> Color.Transparent
        },
        animationSpec = tween(140),
        label = "navBorder",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> BazrColors.EmeraldFocused
            selected -> BazrColors.TextPrimary
            else -> BazrColors.TextSecondary
        },
        animationSpec = tween(140),
        label = "navContent",
    )
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(
                BorderStroke(if (isHighlighted) 2.dp else if (selected) 1.dp else 0.dp, borderColor),
                shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.label,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = destination.label,
                color = contentColor,
                fontSize = 14.sp,
                fontWeight = if (selected || isHighlighted) FontWeight.Bold else FontWeight.Medium,
            )
        }

        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeColor)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = badgeTextColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
