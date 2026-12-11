package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

data class KingExtendedColors(
    val neonPurple: Color,
    val electricBlue: Color,
    val onlineGreen: Color,
    val cardGlowStart: Color,
    val cardGlowEnd: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val isDark: Boolean,
)

val LocalKingColors = staticCompositionLocalOf {
    KingExtendedColors(
        neonPurple = NeonPurple,
        electricBlue = ElectricBlue,
        onlineGreen = EmeraldOnline,
        cardGlowStart = Color(0xFF9333EA),
        cardGlowEnd = Color(0xFF38BDF8),
        cardBorder = DarkOutline,
        subtleSurface = ObsidianSurfaceHigh,
        isDark = true,
    )
}

private val KingDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = PureWhite,
    primaryContainer = DeepViolet,
    onPrimaryContainer = VividViolet,
    secondary = ElectricBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = Color(0xFF0E2947),
    onSecondaryContainer = SkyGlow,
    tertiary = VividViolet,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2238),
    error = RoseAlert,
    onError = PureWhite,
)

private val KingLightColorScheme = lightColorScheme(
    primary = RoyalViolet,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFF3E8FF),
    onPrimaryContainer = DeepViolet,
    secondary = CobaltBlue,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = NeonPurple,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = LightTextPrimary,
    surface = PorcelainSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = PorcelainSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLow = PureWhite,
    surfaceContainer = PorcelainSurface,
    surfaceContainerHigh = PorcelainSurfaceHigh,
    outline = LightOutline,
    outlineVariant = PorcelainSurfaceHighest,
    error = RoseAlert,
    onError = PureWhite,
)

val KingShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KingAiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) KingDarkColorScheme else KingLightColorScheme
    val extendedColors = if (useDark) {
        KingExtendedColors(
            neonPurple = NeonPurple,
            electricBlue = ElectricBlue,
            onlineGreen = EmeraldOnline,
            cardGlowStart = Color(0xFFA855F7),
            cardGlowEnd = Color(0xFF38BDF8),
            cardBorder = Color(0xFF2B2E4A),
            subtleSurface = ObsidianSurfaceHigh,
            isDark = true,
        )
    } else {
        KingExtendedColors(
            neonPurple = RoyalViolet,
            electricBlue = CobaltBlue,
            onlineGreen = EmeraldOnline,
            cardGlowStart = Color(0xFF7C3AED),
            cardGlowEnd = Color(0xFF2563EB),
            cardBorder = Color(0xFFD9DDF2),
            subtleSurface = PorcelainSurfaceHigh,
            isDark = false,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalKingColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = KingShapes,
            content = content
        )
    }
}
