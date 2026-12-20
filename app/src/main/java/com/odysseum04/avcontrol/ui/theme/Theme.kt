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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.odysseum04.avcontrol.MomentColor
import com.odysseum04.avcontrol.R

/**
 * Every moment has a colour, and the whole app takes the colour of the moment in progress: the
 * background is tinted with it, the big title and the volume are painted with it. Without a moment
 * the app is indigo; in standby or offline it turns graphite.
 */
@Immutable
data class AvColors(
    val isDark: Boolean,
    /** Page background, lightly tinted with the moment's colour. */
    val bg: Color,
    /** Sheets, dock, list rows. */
    val surface: Color,
    /** Quiet buttons (− and +, close), icon wells. */
    val raised: Color,
    /** Outlines of chips and empty buttons. */
    val line: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    /** The moment's colour: filled controls, selection, the power button. */
    val hue: Color,
    /** Text and icons on [hue]. */
    val onHue: Color,
    /** Large titles and text on [tint] or [container]. */
    val deep: Color,
    /** Tracks, pills, segmented buttons. */
    val tint: Color,
    /** Pastel container of the moment's tile when it is not in progress. */
    val container: Color,
    val danger: Color,
)

/** Light palette of one colour; the dark one is derived from [strong]. */
@Immutable
data class Tones(
    val bg: Color,
    val strong: Color,
    val deep: Color,
    val tint: Color,
    val raised: Color,
    val container: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
)

fun MomentColor.light(): Tones = when (this) {
    MomentColor.INDIGO -> Tones(Color(0xFFF1EFFA), Color(0xFF4936E8), Color(0xFF2A1FB0), Color(0xFFE2DEF6), Color(0xFFEEEBFB), Color(0xFFD9D5FF), Color(0xFFCFCAE6), Color(0xFF1A1830), Color(0xFF5F5C78))
    MomentColor.PINK -> Tones(Color(0xFFFBEFF4), Color(0xFFC2185B), Color(0xFF6B0F3A), Color(0xFFF6D9E5), Color(0xFFFBE7EF), Color(0xFFFFD0E1), Color(0xFFEBC3D3), Color(0xFF2A1420), Color(0xFF7A4A5E))
    MomentColor.BLUE -> Tones(Color(0xFFEEF4FC), Color(0xFF1565D8), Color(0xFF0D3B73), Color(0xFFD6E6FA), Color(0xFFE6F0FC), Color(0xFFCFE4FF), Color(0xFFBCD3F0), Color(0xFF0F1B2C), Color(0xFF4D6280))
    MomentColor.GREEN -> Tones(Color(0xFFF2F7E8), Color(0xFF4F7A00), Color(0xFF2E4A00), Color(0xFFDCEDB8), Color(0xFFE8F3D0), Color(0xFFDDF3AE), Color(0xFFC8DDA0), Color(0xFF18220A), Color(0xFF56653F))
    MomentColor.ORANGE -> Tones(Color(0xFFFCF2E8), Color(0xFFB35500), Color(0xFF6A3500), Color(0xFFF7DFC6), Color(0xFFFBEBDB), Color(0xFFFFDDB8), Color(0xFFEDCDAE), Color(0xFF2A1804), Color(0xFF7A5A3A))
    MomentColor.TEAL -> Tones(Color(0xFFEAF6F3), Color(0xFF00806F), Color(0xFF004D43), Color(0xFFCFEAE4), Color(0xFFE0F2EE), Color(0xFFB7EBE0), Color(0xFFB5DAD2), Color(0xFF0B1F1C), Color(0xFF4A6A64))
    MomentColor.GRAPHITE -> Tones(Color(0xFFEFEEF3), Color(0xFF3B3850), Color(0xFF2A2838), Color(0xFFE0DEE8), Color(0xFFE8E7EE), Color(0xFFDCDAE6), Color(0xFFD0CEDA), Color(0xFF1C1B24), Color(0xFF65637A))
}

/** sRGB mix: [t] is the share of [a]. */
fun mix(a: Color, b: Color, t: Float) = Color(
    red = a.red * t + b.red * (1 - t),
    green = a.green * t + b.green * (1 - t),
    blue = a.blue * t + b.blue * (1 - t),
)

/** WCAG contrast ratio between two colours, from 1 to 21. */
fun contrast(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/** The lightest tint of [strong] on which white text still reads at 4.5:1, so dark mode stays vivid. */
private fun nightHue(strong: Color): Color {
    var t = 0.70f
    while (t < 1f && contrast(Color.White, mix(strong, Color.White, t)) < 4.5f) t += 0.02f
    return mix(strong, Color.White, t.coerceAtMost(1f))
}

private val Night = Color(0xFF0E0E16)
private val NightSurface = Color(0xFF16161E)
private val NightLine = Color(0xFF2A2A36)

fun avColors(dark: Boolean, color: MomentColor): AvColors {
    val t = color.light()
    return if (dark) {
        val h = nightHue(t.strong)
        AvColors(
            isDark = true,
            bg = mix(h, Night, 0.12f),
            surface = mix(h, NightSurface, 0.16f),
            raised = mix(h, NightSurface, 0.20f),
            line = mix(h, NightLine, 0.30f),
            text = Color(0xFFF2F1F8),
            muted = mix(h, Color(0xFFA8A7B8), 0.12f),
            faint = mix(h, Color(0xFF6E6D80), 0.10f),
            hue = h,
            onHue = Color.White,
            deep = mix(h, Color.White, 0.30f),
            tint = mix(h, NightSurface, 0.28f),
            container = mix(t.strong, NightSurface, 0.32f),
            danger = Color(0xFFFF7A7A),
        )
    } else {
        AvColors(
            isDark = false,
            bg = t.bg,
            surface = Color.White,
            raised = t.raised,
            line = t.line,
            text = t.text,
            muted = t.muted,
            faint = mix(t.muted, Color.White, 0.6f),
            hue = t.strong,
            onHue = Color.White,
            deep = t.deep,
            tint = t.tint,
            container = t.container,
            danger = Color(0xFFC62828),
        )
    }
}

/** Starting another moment cross-fades the whole palette instead of snapping. */
@Composable
private fun animated(target: AvColors): AvColors {
    val spec = tween<Color>(500)
    val bg by animateColorAsState(target.bg, spec, label = "bg")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val raised by animateColorAsState(target.raised, spec, label = "raised")
    val line by animateColorAsState(target.line, spec, label = "line")
    val hue by animateColorAsState(target.hue, spec, label = "hue")
    val deep by animateColorAsState(target.deep, spec, label = "deep")
    val tint by animateColorAsState(target.tint, spec, label = "tint")
    val container by animateColorAsState(target.container, spec, label = "container")
    val muted by animateColorAsState(target.muted, spec, label = "muted")
    return target.copy(
        bg = bg, surface = surface, raised = raised, line = line, hue = hue, deep = deep, tint = tint,
        container = container, muted = muted,
    )
}

private val LocalAvColors = compositionLocalOf { avColors(dark = false, color = MomentColor.INDIGO) }
private val LocalDark = compositionLocalOf { false }

object Av {
    val colors: AvColors
        @Composable @ReadOnlyComposable get() = LocalAvColors.current

    /** Whether the dark theme is on, for palettes of other moments (tiles, chips). */
    val dark: Boolean
        @Composable @ReadOnlyComposable get() = LocalDark.current
}

// ---------------------------------------------------------------- type

/** Google Sans Flex cut for text sizes. */
val GoogleSansText = FontFamily(
    Font(R.font.google_sans_text_regular, FontWeight.Normal),
    Font(R.font.google_sans_text_medium, FontWeight.Medium),
    Font(R.font.google_sans_text_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_text_bold, FontWeight.Bold),
)

/** Google Sans Flex cut for big sizes: tighter spacing, finer details. */
val GoogleSansDisplay = FontFamily(
    Font(R.font.google_sans_display_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_display_bold, FontWeight.Bold),
)

/** Styles that the Material scale has no slot for. */
object AvType {
    /** Line height and tracking in em, so that they follow the size when text shrinks to fit. */
    private fun display(size: Int, line: Int, spacing: Float = 0f, weight: FontWeight = FontWeight.Bold) = TextStyle(
        fontFamily = GoogleSansDisplay,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = (line.toFloat() / size).em,
        letterSpacing = (spacing / size).em,
        fontFeatureSettings = "tnum",
    )

    /** Name of the moment in progress, frequency. */
    val hero = display(96, 90, -3f)
    /** Same, on narrow phones or for long names. */
    val heroSmall = display(64, 64, -2f)
    /** Track title. */
    val track = display(40, 44, -1f)
    /** Settings title. */
    val page = display(48, 52, -1.5f)
    /** Sheet titles. */
    val sheet = display(30, 36, -0.5f)
    /** Moment preview in the editor. */
    val preview = display(30, 34, -0.5f)
    /** Name on the large tile. */
    val tileLarge = TextStyle(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 28.sp)
    /** Name on the other tiles. */
    val tile = TextStyle(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 22.sp)
    /** Section titles. */
    val section = TextStyle(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp)
    /** Small numbers (tone values, limits). */
    val number = TextStyle(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, fontFeatureSettings = "tnum")
}

private val base = Typography()

private val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold),
    displayMedium = base.displayMedium.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold),
    displaySmall = base.displaySmall.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = GoogleSansDisplay, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = base.titleMedium.copy(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    titleSmall = base.titleSmall.copy(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.sp),
    bodyLarge = base.bodyLarge.copy(fontFamily = GoogleSansText, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = GoogleSansText, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
    bodySmall = base.bodySmall.copy(fontFamily = GoogleSansText, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.sp),
    labelLarge = base.labelLarge.copy(fontFamily = GoogleSansText, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.sp),
    labelMedium = base.labelMedium.copy(fontFamily = GoogleSansText, fontWeight = FontWeight.Medium, fontSize = 13.sp, letterSpacing = 0.sp),
    labelSmall = base.labelSmall.copy(fontFamily = GoogleSansText, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.sp),
)

private fun AvColors.toScheme(): ColorScheme {
    val scheme = if (isDark) darkColorScheme() else lightColorScheme()
    return scheme.copy(
        primary = hue,
        onPrimary = onHue,
        primaryContainer = container,
        onPrimaryContainer = deep,
        secondary = hue,
        onSecondary = onHue,
        secondaryContainer = tint,
        onSecondaryContainer = deep,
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
 * @param dark light or dark theme
 * @param color the colour of the moment in progress
 */
@Composable
fun AvTheme(dark: Boolean, color: MomentColor, content: @Composable () -> Unit) {
    val colors = animated(avColors(dark, color))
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
    CompositionLocalProvider(LocalAvColors provides colors, LocalDark provides dark) {
        MaterialTheme(colorScheme = colors.toScheme(), typography = AppTypography, content = content)
    }
}
