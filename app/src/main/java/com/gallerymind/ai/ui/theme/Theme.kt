package com.gallerymind.ai.ui.theme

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System default")
}

private val LightColorScheme = lightColorScheme(
    primary = BluePrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TintBlueLight,
    onPrimaryContainer = InkLight,
    secondary = PurpleAILight,
    onSecondary = Color.White,
    secondaryContainer = LavenderLight,
    onSecondaryContainer = InkLight,
    tertiary = CyanAccent,
    background = CanvasLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = TintBlueLight,
    onSurfaceVariant = CaptionLight,
    outline = DividerLight,
    error = DangerLight,
    onError = Color.White,
    errorContainer = AlertRedBgLight,
    onErrorContainer = DangerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = BluePrimaryDark,
    onPrimary = Color(0xFF0F172A),
    primaryContainer = TintBlueDark,
    onPrimaryContainer = InkDark,
    secondary = PurpleAIDark,
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = LavenderDark,
    onSecondaryContainer = InkDark,
    tertiary = CyanAccent,
    background = CanvasDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = TintBlueDark,
    onSurfaceVariant = CaptionDark,
    outline = DividerDark,
    error = DangerDark,
    onError = Color(0xFF0F172A),
    errorContainer = AlertRedBgDark,
    onErrorContainer = DangerDark
)

val GalleryMindShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun GalleryMindTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    forceDarkStatusBarIconsLight: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val gmColors = if (isDark) DarkGalleryMindColors else LightGalleryMindColors
    val m3Scheme = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            val useLightStatusIcons = isDark || forceDarkStatusBarIconsLight
            insetsController.isAppearanceLightStatusBars = !useLightStatusIcons
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalGalleryMindColors provides gmColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = GalleryMindTypography,
            shapes = GalleryMindShapes,
            content = content
        )
    }
}

object GalleryMindTokens {
    val colors: GalleryMindColors
        @Composable get() = LocalGalleryMindColors.current

    val ScreenHorizontalPadding = 20.dp
    val CardRadius = 18.dp
    val AICardRadius = 24.dp
    val ImageRadius = 16.dp
    val GridImageRadius = 14.dp
    val ThumbRadius = 12.dp
    val PrimaryButtonHeight = 54.dp
    val SearchBarHeight = 52.dp
    val SearchBarRadius = 24.dp
    val FabSize = 56.dp
    val BottomNavHeight = 88.dp
    val Spacing = 12.dp
    val GridSpacing = 6.dp
    val MinTouchTarget = 48.dp
}
