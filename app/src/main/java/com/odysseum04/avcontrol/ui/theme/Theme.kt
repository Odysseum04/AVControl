package com.odysseum04.avcontrol.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.R

/**
 * "Hi-fi faceplate" palette. Slate tones come from the app icon's speakers, the phosphor teal
 * from Pioneer front-panel displays, and the coral from the icon's floor: it is kept for things
 * that are live or hot (power on, mute, volume above 0 dB).
 */
object Hifi {
    val Ink = Color(0xFF14161D)        // window background
    val Panel = Color(0xFF1C1F28)      // grouped sections
    val Raised = Color(0xFF262A35)     // buttons, tiles
    val Line = Color(0xFF343947)       // hairlines, inactive tracks
    val Glass = Color(0xFF0C1214)      // recessed display window
    val Text = Color(0xFFECEEF4)
    val Muted = Color(0xFF9096A9)
    val Faint = Color(0xFF5E6477)
    val Phosphor = Color(0xFF5FD9CF)
    val PhosphorDim = Color(0xFF1D3A3B)
    val Coral = Color(0xFFF2895C)
    val CoralDim = Color(0xFF3F2A24)
    val Danger = Color(0xFFFF6B6B)
}

val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_bold, FontWeight.Bold),
)

/** Narrower cut for numbers and titles: reads like the silkscreen on a front panel. */
val BarlowCondensed = FontFamily(Font(R.font.barlow_semicondensed_semibold, FontWeight.SemiBold))

/** Dot-matrix face for anything that mirrors the receiver's own display. */
val Vfd = FontFamily(Font(R.font.doto_bold, FontWeight.Bold))

fun vfdStyle(size: Int, color: Color = Hifi.Phosphor) = TextStyle(
    fontFamily = Vfd,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    letterSpacing = 1.sp,
    color = color,
    shadow = Shadow(color = color.copy(alpha = 0.55f), blurRadius = 14f),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

private val base = Typography()

private val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.SemiBold),
    displayMedium = base.displayMedium.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.SemiBold),
    displaySmall = base.displaySmall.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.SemiBold),
    headlineLarge = base.headlineLarge.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.SemiBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.SemiBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = BarlowCondensed, fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
    titleSmall = base.titleSmall.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = base.bodyLarge.copy(fontFamily = Barlow, fontSize = 16.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = Barlow, fontSize = 15.sp),
    bodySmall = base.bodySmall.copy(fontFamily = Barlow, fontSize = 13.sp),
    labelLarge = base.labelLarge.copy(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    labelMedium = base.labelMedium.copy(fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelSmall = base.labelSmall.copy(fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = 12.sp),
)

private val Scheme = darkColorScheme(
    primary = Hifi.Phosphor,
    onPrimary = Hifi.Ink,
    primaryContainer = Hifi.PhosphorDim,
    onPrimaryContainer = Hifi.Phosphor,
    secondary = Hifi.Coral,
    onSecondary = Hifi.Ink,
    secondaryContainer = Hifi.Raised,
    onSecondaryContainer = Hifi.Text,
    background = Hifi.Ink,
    onBackground = Hifi.Text,
    surface = Hifi.Ink,
    onSurface = Hifi.Text,
    surfaceVariant = Hifi.Raised,
    onSurfaceVariant = Hifi.Muted,
    surfaceContainerLowest = Hifi.Ink,
    surfaceContainerLow = Hifi.Panel,
    surfaceContainer = Hifi.Panel,
    surfaceContainerHigh = Hifi.Panel,
    surfaceContainerHighest = Hifi.Raised,
    outline = Hifi.Line,
    outlineVariant = Hifi.Line,
    error = Hifi.Danger,
    onError = Hifi.Ink,
    inverseSurface = Hifi.Text,
    inverseOnSurface = Hifi.Ink,
)

@Composable
fun HifiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}
