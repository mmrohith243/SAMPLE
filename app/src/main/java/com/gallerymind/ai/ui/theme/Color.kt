package com.gallerymind.ai.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Exact Figma light palette tokens from code.js
val BluePrimaryLight = Color(0xFF2563EB)
val BluePressed = Color(0xFF1946B9)
val PurpleAILight = Color(0xFF7C3AED)
val InkLight = Color(0xFF0F172A)
val CaptionLight = Color(0xFF52627A)
val SurfaceLight = Color(0xFFFFFFFF)
val CanvasLight = Color(0xFFF8FAFC)
val TintBlueLight = Color(0xFFEAF1FF)
val LavenderLight = Color(0xFFF3EDFF)
val PositiveLight = Color(0xFF08775A)
val DangerLight = Color(0xFFB42332)
val WarningLight = Color(0xFF994C05)

// Shared semantic accents
val CyanAccent = Color(0xFF06B6D4)
val GreenAccent = Color(0xFF22C55E)
val OrangeAccent = Color(0xFFF59E0B)
val RedAccent = Color(0xFFEF4444)
val SlateAccent = Color(0xFF64748B)
val DisabledButton = Color(0xFFCBD5E1)
val TrackLight = Color(0xFFDFE7F3)
val DividerLight = Color(0xFFDCE3F0)
val ViewerDarkBackground = Color(0xFF101522)

// Pastel card surfaces (light)
val StatGreenBgLight = Color(0xFFE3F8EF)
val StatOrangeBgLight = Color(0xFFFFF1DB)
val AlertRedBgLight = Color(0xFFFFECEE)
val OverlapRedBgLight = Color(0xFFFFDAD7)
val AlertAmberBgLight = Color(0xFFFFF3DC)
val AlertGreenBgLight = Color(0xFFE2F7EE)
val RevisedGreenBgLight = Color(0xFFDCF8EC)
val DocBlueBgLight = Color(0xFFEDF3FF)
val HighlightBlueLight = Color(0xFFDDEAFE)
val HighlightBlueStrongLight = Color(0xFFCDE3FF)
val HighlightAmberLight = Color(0xFFFFE6AD)

// Exact Figma dark palette tokens from code.js
val BluePrimaryDark = Color(0xFF82ADFF)
val PurpleAIDark = Color(0xFFB69AFF)
val InkDark = Color(0xFFF8FAFC)
val CaptionDark = Color(0xFFCBD5E1)
val SurfaceDark = Color(0xFF1E293B)
val CanvasDark = Color(0xFF0F172A)
val TintBlueDark = Color(0xFF23365D)
val LavenderDark = Color(0xFF392862)
val DangerDark = Color(0xFFFDA4AF)
val PositiveDark = Color(0xFF6EE7B7)
val WarningDark = Color(0xFFFDBA74)

val StatGreenBgDark = Color(0xFF11352C)
val StatOrangeBgDark = Color(0xFF3B2A14)
val AlertRedBgDark = Color(0xFF3E1B24)
val OverlapRedBgDark = Color(0xFF562128)
val AlertAmberBgDark = Color(0xFF3D2E14)
val AlertGreenBgDark = Color(0xFF11362B)
val RevisedGreenBgDark = Color(0xFF143C30)
val DocBlueBgDark = Color(0xFF1D2D4E)
val HighlightBlueDark = Color(0xFF243B69)
val HighlightBlueStrongDark = Color(0xFF2E4B85)
val HighlightAmberDark = Color(0xFF5A4212)
val TrackDark = Color(0xFF334155)
val DividerDark = Color(0xFF334155)

// Signature diagonal blue -> purple gradient from Figma
val BrandGradientBrush: Brush = Brush.linearGradient(
    colors = listOf(BluePrimaryLight, PurpleAILight),
    start = Offset(0f, 0f),
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

fun brandGradient(width: Float = 400f, height: Float = 200f): Brush = Brush.linearGradient(
    colors = listOf(BluePrimaryLight, PurpleAILight),
    start = Offset(0f, 0f),
    end = Offset(width, height)
)

@Immutable
data class GalleryMindColors(
    val isDark: Boolean,
    val primaryBlue: Color,
    val aiPurple: Color,
    val ink: Color,
    val caption: Color,
    val surface: Color,
    val canvas: Color,
    val tintBlue: Color,
    val lavender: Color,
    val positive: Color,
    val danger: Color,
    val warning: Color,
    val cyan: Color,
    val green: Color,
    val orange: Color,
    val red: Color,
    val slate: Color,
    val track: Color,
    val divider: Color,
    val statGreenBg: Color,
    val statOrangeBg: Color,
    val alertRedBg: Color,
    val overlapRedBg: Color,
    val alertAmberBg: Color,
    val alertGreenBg: Color,
    val revisedGreenBg: Color,
    val docBlueBg: Color,
    val highlightBlue: Color,
    val highlightBlueStrong: Color,
    val highlightAmber: Color,
    val disabledBg: Color,
    val viewerBg: Color,
)

val LightGalleryMindColors = GalleryMindColors(
    isDark = false,
    primaryBlue = BluePrimaryLight,
    aiPurple = PurpleAILight,
    ink = InkLight,
    caption = CaptionLight,
    surface = SurfaceLight,
    canvas = CanvasLight,
    tintBlue = TintBlueLight,
    lavender = LavenderLight,
    positive = PositiveLight,
    danger = DangerLight,
    warning = WarningLight,
    cyan = CyanAccent,
    green = GreenAccent,
    orange = OrangeAccent,
    red = RedAccent,
    slate = SlateAccent,
    track = TrackLight,
    divider = DividerLight,
    statGreenBg = StatGreenBgLight,
    statOrangeBg = StatOrangeBgLight,
    alertRedBg = AlertRedBgLight,
    overlapRedBg = OverlapRedBgLight,
    alertAmberBg = AlertAmberBgLight,
    alertGreenBg = AlertGreenBgLight,
    revisedGreenBg = RevisedGreenBgLight,
    docBlueBg = DocBlueBgLight,
    highlightBlue = HighlightBlueLight,
    highlightBlueStrong = HighlightBlueStrongLight,
    highlightAmber = HighlightAmberLight,
    disabledBg = DisabledButton,
    viewerBg = ViewerDarkBackground,
)

val DarkGalleryMindColors = GalleryMindColors(
    isDark = true,
    primaryBlue = BluePrimaryDark,
    aiPurple = PurpleAIDark,
    ink = InkDark,
    caption = CaptionDark,
    surface = SurfaceDark,
    canvas = CanvasDark,
    tintBlue = TintBlueDark,
    lavender = LavenderDark,
    positive = PositiveDark,
    danger = DangerDark,
    warning = WarningDark,
    cyan = CyanAccent,
    green = GreenAccent,
    orange = OrangeAccent,
    red = RedAccent,
    slate = Color(0xFF94A3B8),
    track = TrackDark,
    divider = DividerDark,
    statGreenBg = StatGreenBgDark,
    statOrangeBg = StatOrangeBgDark,
    alertRedBg = AlertRedBgDark,
    overlapRedBg = OverlapRedBgDark,
    alertAmberBg = AlertAmberBgDark,
    alertGreenBg = AlertGreenBgDark,
    revisedGreenBg = RevisedGreenBgDark,
    docBlueBg = DocBlueBgDark,
    highlightBlue = HighlightBlueDark,
    highlightBlueStrong = HighlightBlueStrongDark,
    highlightAmber = HighlightAmberDark,
    disabledBg = Color(0xFF334155),
    viewerBg = ViewerDarkBackground,
)

val LocalGalleryMindColors = staticCompositionLocalOf { LightGalleryMindColors }
