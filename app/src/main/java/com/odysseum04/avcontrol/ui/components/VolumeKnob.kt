package com.odysseum04.avcontrol.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.ui.theme.BarlowCondensed
import com.odysseum04.avcontrol.ui.theme.Hifi
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val START_ANGLE = 135f
private const val SWEEP = 270f
private const val TICKS = 45

/**
 * A machined volume knob. Turning is relative: wherever the finger lands, the value only moves
 * by how far it rotates, so a stray touch can never jump the volume to maximum.
 *
 * @param value raw receiver value currently shown
 * @param hotFrom raw value from which the scale turns coral (0 dB), or null
 */
@Composable
fun VolumeKnob(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    muted: Boolean,
    readout: String,
    unitLabel: String,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    hotFrom: Float? = null,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val tick = rememberTick()
    val span = (range.endInclusive - range.start).coerceAtLeast(1f)
    val target = ((value - range.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    val animated by animateFloatAsState(target, spring(stiffness = 400f), label = "knob")
    val fraction = if (dragging) target else animated

    val latestValue by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var working by remember { mutableFloatStateOf(0f) }

    val hotFraction = hotFrom?.let { ((it - range.start) / span).coerceIn(0f, 1f) }

    Box(
        modifier
            .aspectRatio(1f)
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = readout
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                if (enabled) setProgress { v ->
                    change(v.coerceIn(range))
                    finish()
                    true
                }
            }
            .pointerInput(enabled, range) {
                if (!enabled) return@pointerInput
                fun angleOf(p: Offset): Float {
                    val deg = Math.toDegrees(atan2((p.y - size.height / 2f).toDouble(), (p.x - size.width / 2f).toDouble())).toFloat()
                    return if (deg < 0) deg + 360f else deg
                }
                detectDragGestures(
                    onDragStart = { start ->
                        dragging = true
                        lastAngle = angleOf(start)
                        working = latestValue
                    },
                    onDrag = { pointer, _ ->
                        pointer.consume()
                        val a = angleOf(pointer.position)
                        var delta = a - lastAngle
                        if (delta > 180f) delta -= 360f
                        if (delta < -180f) delta += 360f
                        lastAngle = a
                        val before = working.roundToInt()
                        working = (working + delta / SWEEP * span).coerceIn(range)
                        if (working.roundToInt() != before) {
                            tick()
                            change(working)
                        }
                    },
                    onDragEnd = { dragging = false; finish() },
                    onDragCancel = { dragging = false; finish() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val outer = size.minDimension / 2f
            val tickOuter = outer - 2.dp.toPx()
            val tickInnerShort = tickOuter - 8.dp.toPx()
            val tickInnerLong = tickOuter - 14.dp.toPx()
            val knobR = tickInnerLong - 10.dp.toPx()

            // Scale
            for (i in 0..TICKS) {
                val f = i / TICKS.toFloat()
                val rad = Math.toRadians((START_ANGLE + f * SWEEP).toDouble())
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                val major = i % 5 == 0
                val inner = if (major) tickInnerLong else tickInnerShort
                val lit = enabled && f <= fraction + 0.0001f
                val hot = hotFraction != null && f > hotFraction + 0.0001f
                val color = when {
                    !lit -> if (hot) Hifi.Coral.copy(alpha = 0.22f) else Hifi.Line
                    muted -> Hifi.Muted
                    hot -> Hifi.Coral
                    else -> Hifi.Phosphor
                }
                drawLine(
                    color,
                    Offset(c.x + inner * cosA, c.y + inner * sinA),
                    Offset(c.x + tickOuter * cosA, c.y + tickOuter * sinA),
                    strokeWidth = (if (major) 3f else 2f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Knob body: brushed metal from a soft top-left light
            drawCircle(Color.Black.copy(alpha = 0.45f), radius = knobR + 4.dp.toPx(), center = c + Offset(0f, 4.dp.toPx()))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFF3A3F4D), Color(0xFF262A35), Color(0xFF1B1E27)),
                    center = c + Offset(-knobR * 0.35f, -knobR * 0.45f),
                    radius = knobR * 1.6f,
                ),
                radius = knobR,
                center = c,
            )
            // Knurled rim
            val knurls = 72
            for (i in 0 until knurls) {
                val rad = Math.toRadians(i * 360.0 / knurls)
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                drawLine(
                    Color.White.copy(alpha = if (i % 2 == 0) 0.06f else 0.02f),
                    Offset(c.x + (knobR - 7.dp.toPx()) * cosA, c.y + (knobR - 7.dp.toPx()) * sinA),
                    Offset(c.x + (knobR - 1.dp.toPx()) * cosA, c.y + (knobR - 1.dp.toPx()) * sinA),
                    strokeWidth = 1.5.dp.toPx(),
                )
            }
            drawCircle(Color.White.copy(alpha = 0.07f), radius = knobR, center = c, style = Stroke(1.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.25f), radius = knobR - 8.dp.toPx(), center = c, style = Stroke(1.dp.toPx()))

            // Indicator groove
            val rad = Math.toRadians((START_ANGLE + fraction * SWEEP).toDouble())
            val cosA = cos(rad).toFloat()
            val sinA = sin(rad).toFloat()
            val indColor = when {
                !enabled -> Hifi.Faint
                muted -> Hifi.Muted
                hotFraction != null && fraction > hotFraction -> Hifi.Coral
                else -> Hifi.Phosphor
            }
            drawLine(
                indColor,
                Offset(c.x + (knobR - 22.dp.toPx()) * cosA, c.y + (knobR - 22.dp.toPx()) * sinA),
                Offset(c.x + (knobR - 11.dp.toPx()) * cosA, c.y + (knobR - 11.dp.toPx()) * sinA),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                readout,
                fontFamily = BarlowCondensed,
                fontSize = 46.sp,
                lineHeight = 46.sp,
                color = when {
                    !enabled -> Hifi.Faint
                    muted -> Hifi.Muted
                    else -> Hifi.Text
                },
            )
            Text(
                unitLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (muted && enabled) Hifi.Coral else Hifi.Muted,
            )
        }
    }
}
