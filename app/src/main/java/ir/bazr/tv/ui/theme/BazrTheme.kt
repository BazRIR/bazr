package ir.bazr.tv.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import ir.bazr.tv.R

object BazrColors {
    val Background = Color(0xFF0E1116)
    val Surface = Color(0xFF161B22)
    val SurfaceElevated = Color(0xFF1E2631)
    val SurfaceFocused = Color(0xFF21343B)
    val CardFocused = Color(0xFF203039)
    val Emerald = Color(0xFF10B981)
    val EmeraldFocused = Color(0xFF34D399)
    val EmeraldPressed = Color(0xFF059669)
    val EmeraldDark = Color(0xFF047857)
    val Teal = Color(0xFF2DD4BF)
    val TealFocused = Color(0xFF5EEAD4)
    val TextPrimary = Color(0xFFF3F6F9)
    val TextSecondary = Color(0xFF9CA8B8)
    val OnAccent = Color(0xFF052017)
    val Warning = Color(0xFFF59E0B)
    val WarningFocused = Color(0xFFFBBF24)
    val Danger = Color(0xFFEF4444)
    val DangerFocused = Color(0xFFF87171)
    val DangerRing = Color(0xFFFFE4E6)
    val FocusRing = Color(0xFFE6FFF5)
    val BorderSubtle = Color(0xFF2A3442)
}

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val BazrTypography = Typography(
    displaySmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp),
    headlineLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp),
    headlineMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodySmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
)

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
        typography = BazrTypography,
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides TextStyle(
                fontFamily = VazirmatnFontFamily,
                color = BazrColors.TextPrimary,
            ),
            content = content,
        )
    }
}
