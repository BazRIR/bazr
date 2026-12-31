package ir.bazr.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import ir.bazr.tv.ui.theme.BazrColors

@Composable
fun BazrFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHighlighted = isFocused || isHovered

    val shape = RoundedCornerShape(10.dp)
    val bgColor by animateColorAsState(
        targetValue = when {
            isPressed && selected -> BazrColors.EmeraldPressed
            isHighlighted && selected -> BazrColors.EmeraldFocused
            selected -> BazrColors.Emerald
            isPressed -> BazrColors.EmeraldDark.copy(alpha = 0.5f)
            isHighlighted -> BazrColors.SurfaceFocused
            else -> BazrColors.SurfaceElevated
        },
        animationSpec = tween(140),
        label = "chipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isHighlighted && selected -> BazrColors.FocusRing
            isHighlighted -> BazrColors.Emerald
            selected -> BazrColors.Emerald
            else -> BazrColors.BorderSubtle
        },
        animationSpec = tween(140),
        label = "chipBorder",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            selected -> BazrColors.OnAccent
            isHighlighted -> BazrColors.TextPrimary
            else -> BazrColors.TextSecondary
        },
        animationSpec = tween(140),
        label = "chipText",
    )
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isHighlighted -> 1.05f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "chipScale",
    )

    Box(
        modifier = modifier
            .zIndex(if (isHighlighted) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(if (isHighlighted) 2.dp else 1.dp, borderColor), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected || isHighlighted) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
fun SkeletonAppCard(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeletonAlpha",
    )
    val shimmer = BazrColors.SurfaceElevated.copy(alpha = alpha)

    Column(
        modifier = modifier
            .width(220.dp)
            .height(176.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BazrColors.Surface)
            .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(shimmer),
            )
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(shimmer),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmer),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer),
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer),
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BazrColors.Surface)
            .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(16.dp))
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BazrColors.Teal,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = title,
            color = BazrColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            color = BazrColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            BazrButton(label = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun BazrConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String = "انصراف",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(BazrColors.Surface)
                .border(1.dp, BazrColors.BorderSubtle, RoundedCornerShape(18.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                color = BazrColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = message,
                color = BazrColors.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            ) {
                BazrButton(
                    label = cancelLabel,
                    onClick = onDismiss,
                    containerColor = BazrColors.SurfaceElevated,
                    contentColor = BazrColors.TextPrimary,
                )
                BazrButton(
                    label = confirmLabel,
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    containerColor = if (isDestructive) BazrColors.Danger else BazrColors.Emerald,
                    contentColor = if (isDestructive) BazrColors.TextPrimary else Color(0xFF062118),
                )
            }
        }
    }
}
