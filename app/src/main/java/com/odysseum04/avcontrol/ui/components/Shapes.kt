package com.odysseum04.avcontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.odysseum04.avcontrol.MomentIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Soft scalloped shape, r = 1 + amp·cos(n·θ + rot): a cookie, a clover, a flower… Each moment wears
 * one of them behind its icon, as in Material 3 Expressive.
 */
@Immutable
class PolarShape(private val lobes: Int, private val amplitude: Float, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(cx, cy)
        val steps = 144
        for (k in 0..steps) {
            val t = (2 * PI * k / steps).toFloat()
            val r = radius * (1 + amplitude * cos(lobes * t + rotation)) / (1 + amplitude)
            val x = cx + r * cos(t)
            val y = cy + r * sin(t)
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }

    override fun equals(other: Any?) =
        other is PolarShape && other.lobes == lobes && other.amplitude == amplitude && other.rotation == rotation

    override fun hashCode() = (lobes * 31 + amplitude.hashCode()) * 31 + rotation.hashCode()
}

/** The shapes a moment can pick, in the order the editor shows them. */
val MomentShapes: List<PolarShape> = listOf(
    PolarShape(9, 0.07f),
    PolarShape(4, 0.16f, 0.8f),
    PolarShape(6, 0.10f, 0.5f),
    PolarShape(5, 0.13f, 0.3f),
    PolarShape(8, 0.08f),
    PolarShape(3, 0.16f, 0.5f),
)

fun momentShape(index: Int): PolarShape = MomentShapes[index.mod(MomentShapes.size)]

/** Scalloped disc used for album art and the menu pad. */
val CookieShape = PolarShape(12, 0.045f)
val FlowerShape = PolarShape(10, 0.05f)
val BadgeShape = PolarShape(8, 0.07f)

fun MomentIcon.vector(): ImageVector = when (this) {
    MomentIcon.MOVIE -> Icons.Rounded.Movie
    MomentIcon.MUSIC -> Icons.Rounded.MusicNote
    MomentIcon.TV -> Icons.Rounded.Tv
    MomentIcon.GAME -> Icons.Rounded.SportsEsports
    MomentIcon.RADIO -> Icons.Rounded.Radio
    MomentIcon.DRINK -> Icons.Rounded.LocalBar
    MomentIcon.PARTY -> Icons.Rounded.Celebration
    MomentIcon.NIGHT -> Icons.Rounded.Bedtime
    MomentIcon.SPEAKER -> Icons.Rounded.Speaker
    MomentIcon.STAR -> Icons.Rounded.Star
}

/** A moment's shape filled with [fill], its icon on top in [iconTint]. */
@Composable
fun MomentGlyph(
    shape: Int,
    icon: MomentIcon,
    fill: Color,
    iconTint: Color,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.size(size).clip(momentShape(shape)).background(fill), contentAlignment = Alignment.Center) {
        Icon(icon.vector(), null, tint = iconTint, modifier = Modifier.size(iconSize))
    }
}
