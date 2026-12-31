package ir.bazr.tv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import ir.bazr.tv.ui.theme.BazrColors

@Composable
fun StatusBanner(
    message: String,
    accent: Color = BazrColors.Warning,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.5f), shape)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            color = BazrColors.TextPrimary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null && onAction != null) {
            BazrButton(label = actionLabel, onClick = onAction, containerColor = accent)
        }
    }
}

@Composable
fun BazrButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = BazrColors.Emerald,
    contentColor: Color = BazrColors.OnAccent,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHighlighted = enabled && (isFocused || isHovered)

    val isSoftDestructive = contentColor == BazrColors.Danger && containerColor != BazrColors.Danger
    val isSolidDestructive = containerColor == BazrColors.Danger
    val isSolidEmerald = containerColor == BazrColors.Emerald
    val isSolidWarning = containerColor == BazrColors.Warning
    val isSolidTeal = containerColor == BazrColors.Teal
    val isDarkSurface = !isSoftDestructive && !isSolidDestructive && containerColor.luminance() < 0.12f

    val targetBg = when {
        !enabled -> BazrColors.SurfaceElevated.copy(alpha = 0.55f)
        isPressed && isSolidEmerald -> BazrColors.EmeraldPressed
        isPressed && (isSolidDestructive || isSoftDestructive) -> Color(0xFFDC2626)
        isPressed && isSolidWarning -> Color(0xFFD97706)
        isPressed && isSolidTeal -> Color(0xFF14B8A6)
        isPressed -> BazrColors.EmeraldDark.copy(alpha = 0.55f)
        isHighlighted && isSolidEmerald -> BazrColors.EmeraldFocused
        isHighlighted && (isSolidDestructive || isSoftDestructive) -> BazrColors.Danger
        isHighlighted && isSolidWarning -> BazrColors.WarningFocused
        isHighlighted && isSolidTeal -> BazrColors.TealFocused
        isHighlighted && isDarkSurface -> BazrColors.SurfaceFocused
        isHighlighted -> containerColor
        else -> containerColor
    }

    val targetContent = when {
        !enabled -> BazrColors.TextSecondary.copy(alpha = 0.55f)
        isHighlighted && (isSolidDestructive || isSoftDestructive) -> Color.White
        isHighlighted && isDarkSurface -> if (contentColor == BazrColors.Teal) BazrColors.TealFocused else BazrColors.TextPrimary
        isSoftDestructive -> BazrColors.DangerFocused
        isSolidEmerald || isSolidWarning || isSolidTeal -> BazrColors.OnAccent
        else -> contentColor
    }

    val targetBorder = when {
        !enabled -> BazrColors.BorderSubtle.copy(alpha = 0.4f)
        isHighlighted && (isSolidDestructive || isSoftDestructive) -> BazrColors.DangerRing
        isHighlighted && isDarkSurface -> if (contentColor == BazrColors.Teal) BazrColors.Teal else BazrColors.Emerald
        isHighlighted -> BazrColors.FocusRing
        isSoftDestructive -> BazrColors.Danger.copy(alpha = 0.45f)
        isDarkSurface -> BazrColors.BorderSubtle
        else -> Color.Transparent
    }

    val bg by animateColorAsState(targetValue = targetBg, animationSpec = tween(140), label = "btnBg")
    val fg by animateColorAsState(targetValue = targetContent, animationSpec = tween(140), label = "btnFg")
    val borderColor by animateColorAsState(targetValue = targetBorder, animationSpec = tween(140), label = "btnBorder")
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.97f
            isHighlighted -> 1.045f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "btnScale",
    )

    val shape = RoundedCornerShape(10.dp)
    val borderWidth = when {
        isHighlighted -> 2.dp
        isSoftDestructive || isDarkSurface -> 1.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier
            .zIndex(if (isHighlighted) 1f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
