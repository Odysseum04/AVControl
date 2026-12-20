package com.odysseum04.avcontrol.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.SourceKind

/**
 * The interface takes the colour of the source being played: one hue at a time, on neutral
 * backgrounds. Each family of sources has a hue for the dark theme and a deeper one for the light
 * theme, so that text in that hue stays readable on white.
 */
enum class Family(val dark: Color, val light: Color) {
    SCREEN(Color(0xFF7FA0FF), Color(0xFF3157E0)),   // TV, HDMI, Blu-ray, DVD, satellite, recorder
    RADIO(Color(0xFFFFB547), Color(0xFFB26A00)),    // FM/AM tuner
    MUSIC(Color(0xFFC590FF), Color(0xFF7E3FDB)),    // network audio, iPod/USB
    WIRELESS(Color(0xFF43D6C4), Color(0xFF08857A)), // Bluetooth adapter
    DISC(Color(0xFFFF88B3), Color(0xFFC8336E)),     // CD
    NONE(Color(0xFFA2A6B4), Color(0xFF5D6170)),     // standby, not connected
}

fun SourceKind?.family(): Family = when (this) {
    SourceKind.DISC, SourceKind.TV, SourceKind.BOX, SourceKind.HDMI -> Family.SCREEN
    SourceKind.CD -> Family.DISC
    SourceKind.TUNER -> Family.RADIO
    SourceKind.USB, SourceKind.NETWORK -> Family.MUSIC
    SourceKind.BLUETOOTH -> Family.WIRELESS
    null -> Family.NONE
}

@Immutable
data class AvColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val raised: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    /** Hue of the current source: filled controls, selection, accents. */
    val hue: Color,
    /** Text and icons drawn on top of [hue]. */
    val onHue: Color,
    /** Background of the "now playing" card. */
    val stage: Color,
    /** Selected tiles, badges, icon wells. */
    val tint: Color,
    /** Stronger tint: navigation indicator, icon wells in the dark theme. */
    val tint2: Color,
    val danger: Color,
) {
    /** Hue of any family in this theme (source tiles show their own family's colour). */
    fun hueOf(f: Family): Color = if (isDark) f.dark else f.light

    /** Icon well behind a source of family [f]. */
    fun wellOf(f: Family): Color = if (isDark) mix(f.dark, DarkBase.surface, 0.30f) else mix(f.light, Color.White, 0.11f)
}

private object DarkBase {
    val bg = Color(0xFF131418)
    val surface = Color(0xFF1C1E24)
    val raised = Color(0xFF272A33)
    val line = Color(0xFF30333D)
    val text = Color(0xFFF4F5F8)
    val muted = Color(0xFFA2A6B4)
    val faint = Color(0xFF6E7282)
}

private object LightBase {
    val bg = Color(0xFFF2F3F6)
    val surface = Color(0xFFFFFFFF)
    val raised = Color(0xFFE9EBF0)
    val line = Color(0xFFDDE0E7)
    val text = Color(0xFF14161C)
    val muted = Color(0xFF5D6170)
    val faint = Color(0xFF9094A3)
}

/** sRGB mix: [t] is the share of [a]. */
private fun mix(a: Color, b: Color, t: Float) = Color(
    red = a.red * t + b.red * (1 - t),
    green = a.green * t + b.green * (1 - t),
    blue = a.blue * t + b.blue * (1 - t),
)

fun avColors(dark: Boolean, family: Family): AvColors = if (dark) {
    val h = family.dark
    AvColors(
        isDark = true,
        bg = mix(h, DarkBase.bg, 0.07f),
        surface = mix(h, DarkBase.surface, 0.05f),
        raised = mix(h, DarkBase.raised, 0.06f),
        line = DarkBase.line,
        text = DarkBase.text,
        muted = DarkBase.muted,
        faint = DarkBase.faint,
        hue = h,
        onHue = Color(0xFF101216),
        stage = mix(h, DarkBase.surface, 0.18f),
        tint = mix(h, DarkBase.surface, 0.20f),
        tint2 = mix(h, DarkBase.surface, 0.30f),
        danger = Color(0xFFFF6B6B),
    )
} else {
    val h = family.light
    AvColors(
        isDark = false,
        bg = mix(h, LightBase.bg, 0.04f),
        surface = LightBase.surface,
        raised = mix(h, LightBase.raised, 0.04f),
        line = LightBase.line,
        text = LightBase.text,
        muted = LightBase.muted,
        faint = LightBase.faint,
        hue = h,
        onHue = Color.White,
        stage = mix(h, Color.White, 0.10f),
        tint = mix(h, Color.White, 0.11f),
        tint2 = mix(h, Color.White, 0.18f),
        danger = Color(0xFFD13438),
    )
}

/** Changing source cross-fades the whole palette instead of snapping. */
@Composable
private fun animated(target: AvColors): AvColors {
    val spec = tween<Color>(450)
    val bg by animateColorAsState(target.bg, spec, label = "bg")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val raised by animateColorAsState(target.raised, spec, label = "raised")
    val hue by animateColorAsState(target.hue, spec, label = "hue")
    val stage by animateColorAsState(target.stage, spec, label = "stage")
    val tint by animateColorAsState(target.tint, spec, label = "tint")
    val tint2 by animateColorAsState(target.tint2, spec, label = "tint2")
    return target.copy(bg = bg, surface = surface, raised = raised, hue = hue, stage = stage, tint = tint, tint2 = tint2)
}

private val LocalAvColors = compositionLocalOf { avColors(dark = true, family = Family.NONE) }

object Av {
    val colors: AvColors
        @Composable @ReadOnlyComposable get() = LocalAvColors.current
}

// ---------------------------------------------------------------- type

/** Display cut: receiver name, source, big numbers. */
val FunnelDisplay = FontFamily(
    Font(R.font.funnel_display_medium, FontWeight.Medium),
    Font(R.font.funnel_display_semibold, FontWeight.SemiBold),
    Font(R.font.funnel_display_bold, FontWeight.Bold),
)

/** Text cut: everything else. */
val FunnelSans = FontFamily(
    Font(R.font.funnel_sans_regular, FontWeight.Normal),
    Font(R.font.funnel_sans_medium, FontWeight.Medium),
    Font(R.font.funnel_sans_semibold, FontWeight.SemiBold),
    Font(R.font.funnel_sans_bold, FontWeight.Bold),
)

/** Styles that the Material scale has no slot for. */
object AvType {
    private fun display(size: Int, line: Int, spacing: Float = 0f, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
        fontFamily = FunnelDisplay,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = spacing.sp,
        fontFeatureSettings = "tnum",
    )

    /** Volume readout. */
    val volume = display(56, 60, -1f)
    /** Tuner frequency. */
    val frequency = display(64, 68, -1f)
    /** Title of the Sound and Settings pages. */
    val page = display(34, 40, -0.4f)
    /** Receiver name in the header. */
    val receiver = display(30, 36, -0.3f)
    /** Track title on the stage. */
    val track = display(30, 36, -0.3f)
    /** Source name on the stage. */
    val stage = display(28, 34, -0.3f)
    /** Standby card title. */
    val standby = display(26, 32, -0.2f)
    /** Section titles. */
    val section = display(19, 24, weight = FontWeight.Medium)
    /** Small numbers (tone values, MCACC memories). */
    val number = display(18, 22)
}

private val base = Typography()

private val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold),
    displayMedium = base.displayMedium.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold),
    displaySmall = base.displaySmall.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold),
    headlineLarge = base.headlineLarge.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = base.titleMedium.copy(fontFamily = FunnelSans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    titleSmall = base.titleSmall.copy(fontFamily = FunnelSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.sp),
    bodyLarge = base.bodyLarge.copy(fontFamily = FunnelSans, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = FunnelSans, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    bodySmall = base.bodySmall.copy(fontFamily = FunnelSans, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.sp),
    labelLarge = base.labelLarge.copy(fontFamily = FunnelSans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.sp),
    labelMedium = base.labelMedium.copy(fontFamily = FunnelSans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.sp),
    labelSmall = base.labelSmall.copy(fontFamily = FunnelSans, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.sp),
)

private fun AvColors.toScheme(): ColorScheme {
    val scheme = if (isDark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = hue,
        onPrimary = onHue,
        primaryContainer = tint,
        onPrimaryContainer = text,
        secondary = hue,
        onSecondary = onHue,
        secondaryContainer = tint2,
        onSecondaryContainer = text,
        background = bg,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = raised,
        onSurfaceVariant = muted,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = raised,
        outline = faint,
        outlineVariant = line,
        error = danger,
        inverseSurface = text,
        inverseOnSurface = bg,
        scrim = Color.Black,
    )
}

/**
 * @param dark light or dark neutrals
 * @param family the hue to paint with, usually the family of the source being played
 */
@Composable
fun AvTheme(dark: Boolean, family: Family, content: @Composable () -> Unit) {
    val colors = animated(avColors(dark, family))
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalAvColors provides colors) {
        MaterialTheme(colorScheme = colors.toScheme(), typography = AppTypography, content = content)
    }
}
