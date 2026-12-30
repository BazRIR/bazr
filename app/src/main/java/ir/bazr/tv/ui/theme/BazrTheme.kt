package ir.bazr.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object BazrColors {
    val Background = Color(0xFF0E1116)
    val Surface = Color(0xFF161B22)
    val SurfaceElevated = Color(0xFF1E2631)
    val CardFocused = Color(0xFF22303C)
    val Emerald = Color(0xFF10B981)
    val EmeraldDark = Color(0xFF047857)
    val Teal = Color(0xFF2DD4BF)
    val TextPrimary = Color(0xFFF3F6F9)
    val TextSecondary = Color(0xFF9CA8B8)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val BorderSubtle = Color(0xFF2A3442)
}

@OptIn(ExperimentalTvMaterial3Api::class)
private val BazrColorScheme = darkColorScheme(
    primary = BazrColors.Emerald,
    onPrimary = Color(0xFF062118),
    secondary = BazrColors.Teal,
    onSecondary = Color(0xFF062421),
    background = BazrColors.Background,
    onBackground = BazrColors.TextPrimary,
    surface = BazrColors.Surface,
    onSurface = BazrColors.TextPrimary,
    surfaceVariant = BazrColors.SurfaceElevated,
    onSurfaceVariant = BazrColors.TextSecondary,
    error = BazrColors.Danger,
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun BazrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BazrColorScheme,
        content = content,
    )
}
