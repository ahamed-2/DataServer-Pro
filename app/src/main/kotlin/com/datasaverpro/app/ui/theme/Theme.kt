package com.datasaverpro.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * Data Saver Pro brand palette — Premium Neon Green AMOLED Liquid Glass.
 *
 * Pure black canvas (#000000), vivid neon green accents (#39FF14), deep green
 * (#00A82D), glossy translucent black/green glass surfaces with subtle neon
 * gradient borders, emerald ambient lighting and high-contrast typography.
 * Gold is reserved for warnings only; pink-red for blocked/error states.
 */
object DspColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF040806)
    val SurfaceRaised = Color(0xFF07110A)

    // ---- Brand / status -----------------------------------------------------
    val Neon = Color(0xFF39FF14)
    val NeonBright = Color(0xFF8CFF72)
    val NeonSoft = Color(0xFFC6FFB8)
    val DeepGreen = Color(0xFF00A82D)
    val Warning = Color(0xFFFFD166)
    val Error = Color(0xFFFF5C7A)

    // ---- Typography ---------------------------------------------------------
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB8C7BC)
    val Outline = Color(0xFF1E3A26)
    val OnNeon = Color(0xFF001A05)

    // ---- Liquid glass -------------------------------------------------------
    val GlassTop = Color(0x1F39FF14)         // translucent neon tint (top)
    val GlassMid = Color(0x0F00A82D)         // translucent deep green (middle)
    val GlassBottom = Color(0x0A00A82D)      // translucent deep green (bottom)
    val GlassBorderStart = Color(0x9939FF14) // neon gradient border start
    val GlassBorderMid = Color(0x4D00A82D)   // deep green gradient border middle
    val GlassBorderEnd = Color(0x1AFFFFFF)   // faint white gradient border end
    val GlassPressed = Color(0x2639FF14)
    val GlassFill = Color(0x14FFFFFF)
    val GlassEdge = Color(0x24FFFFFF)

    val NeonGlow = Color(0x4D39FF14)
    val EmeraldGlow = Color(0x3300A82D)
    val Track = Color(0x1FFFFFFF)
    val TrackDark = Color(0xFF122018)

    // Backwards-compatible aliases mapped onto the neon-green palette so older
    // call sites stay consistent without reintroducing mint/ice-blue.
    val Mint = Neon
    val MintBright = NeonBright
    val MintDeep = DeepGreen
    val Ice = NeonBright
    val Gold = Warning
    val Rose = Error
    val OnMint = OnNeon
    val OnIce = OnNeon
    val MintGlow = NeonGlow
    val IceGlow = EmeraldGlow
}

private val DarkColors = darkColorScheme(
    primary = DspColors.Neon,
    onPrimary = DspColors.OnNeon,
    primaryContainer = Color(0xFF0A3A12),
    onPrimaryContainer = DspColors.NeonSoft,
    secondary = DspColors.NeonBright,
    onSecondary = DspColors.OnNeon,
    secondaryContainer = Color(0xFF123A18),
    onSecondaryContainer = Color(0xFFD6FFCC),
    tertiary = DspColors.Warning,
    onTertiary = Color(0xFF231800),
    tertiaryContainer = Color(0xFF3A2A06),
    onTertiaryContainer = Color(0xFFFFE7A8),
    error = DspColors.Error,
    onError = Color(0xFF2B0008),
    errorContainer = Color(0xFF3D0A16),
    onErrorContainer = Color(0xFFFFD9DF),
    background = DspColors.Black,
    onBackground = DspColors.TextPrimary,
    surface = DspColors.Black,
    onSurface = DspColors.TextPrimary,
    surfaceVariant = DspColors.SurfaceRaised,
    onSurfaceVariant = DspColors.TextSecondary,
    surfaceTint = Color.Transparent,
    inverseSurface = DspColors.TextPrimary,
    inverseOnSurface = Color(0xFF04100A),
    inversePrimary = DspColors.DeepGreen,
    outline = DspColors.Outline,
    outlineVariant = Color(0xFF14261A),
    scrim = Color(0xCC000000),
    surfaceDim = DspColors.Black,
    surfaceBright = Color(0xFF0C1D11),
    surfaceContainerLowest = DspColors.Black,
    surfaceContainerLow = Color(0xFF030805),
    surfaceContainer = Color(0xFF050D07),
    surfaceContainerHigh = Color(0xFF08140B),
    surfaceContainerHighest = Color(0xFF0B1B0E),
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.3.sp),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * The app is AMOLED-first: pure black regardless of system theme. The parameter
 * exists for previews and future work.
 */
@Composable
fun DataSaverTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION") darkTheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = DspColors.Black.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    MaterialTheme(colorScheme = DarkColors, typography = AppTypography, shapes = AppShapes, content = content)
}
