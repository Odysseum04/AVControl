package com.odysseum04.avcontrol.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.ui.theme.Av
import kotlin.math.roundToInt

/**
 * A thick bar filled with the hue up to the current level.
 *
 * With [relative] (the volume), the value only moves by how far the finger slides: a stray touch
 * can never jump the receiver to full volume. Without it, a tap or drag sets the value under the
 * finger (settings).
 */
@Composable
fun LevelBar(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    accessibilityLabel: String,
    readout: String,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    relative: Boolean = true,
    muted: Boolean = false,
    container: Color = Av.colors.surface,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val c = Av.colors
    val tick = rememberTick()
    val span = (range.endInclusive - range.start).coerceAtLeast(1f)
    val target = ((value - range.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    val animated by animateFloatAsState(target, spring(stiffness = 500f), label = "level")
    val fraction = if (dragging) target else animated

    val latestValue by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    var working by remember { mutableFloatStateOf(0f) }

    val fill = when {
        !enabled -> c.faint
        muted -> c.muted
        else -> c.hue
    }
    val mark = if (muted || !enabled) c.surface else c.onHue

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(container)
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
            .pointerInput(enabled, relative, range) {
                if (!enabled) return@pointerInput
                val h = size.height.toFloat()
                fun valueAt(x: Float): Float =
                    range.start + ((x - h / 2f) / (size.width - h).coerceAtLeast(1f)).coerceIn(0f, 1f) * span
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        dragging = true
                        working = if (relative) latestValue else valueAt(start.x)
                        if (!relative) change(working)
                    },
                    onDragEnd = { dragging = false; finish() },
                    onDragCancel = { dragging = false; finish() },
                    onHorizontalDrag = { pointer, dx ->
                        pointer.consume()
                        val before = working.roundToInt()
                        working = if (relative) (working + dx / size.width * span).coerceIn(range) else valueAt(pointer.position.x)
                        if (working.roundToInt() != before) {
                            tick()
                            change(working)
                        }
                    },
                )
            }
            .then(
                if (enabled && !relative) {
                    Modifier.pointerInput(range) {
                        val h = size.height.toFloat()
                        detectTapGestures { p ->
                            tick()
                            change(range.start + ((p.x - h / 2f) / (size.width - h).coerceAtLeast(1f)).coerceIn(0f, 1f) * span)
                            finish()
                        }
                    }
                } else Modifier,
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val h = size.height
            val w = (h + fraction * (size.width - h)).coerceIn(h, size.width)
            drawRoundRect(fill, size = Size(w, h), cornerRadius = CornerRadius(h / 2f))
            val markW = 4.dp.toPx()
            val markH = (h * 0.43f).coerceAtMost(24.dp.toPx())
            val inset = if (h >= 48.dp.toPx()) 14.dp.toPx() else 10.dp.toPx()
            drawRoundRect(
                mark.copy(alpha = 0.55f),
                topLeft = Offset(w - inset - markW, (h - markH) / 2f),
                size = Size(markW, markH),
                cornerRadius = CornerRadius(markW / 2f),
            )
        }
    }
}

/**
 * Slider centred on zero (bass and treble): the fill grows from the middle mark towards the knob.
 */
@Composable
fun BipolarSlider(
    value: Int,
    range: IntRange,
    enabled: Boolean,
    accessibilityLabel: String,
    readout: String,
    modifier: Modifier = Modifier,
    onValueChange: (Int) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val c = Av.colors
    val tick = rememberTick()
    val span = (range.last - range.first).coerceAtLeast(1)
    val animated by animateFloatAsState((value - range.first) / span.toFloat(), spring(stiffness = 700f), label = "bipolar")
    val latest by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)

    fun valueAt(x: Float, width: Int, knob: Float): Int {
        val f = ((x - knob / 2f) / (width - knob).coerceAtLeast(1f)).coerceIn(0f, 1f)
        return range.first + (f * span).roundToInt()
    }

    val hue = if (enabled) c.hue else c.faint
    Box(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = readout
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), steps = span - 1)
                if (enabled) setProgress { v ->
                    change(v.roundToInt().coerceIn(range))
                    finish()
                    true
                }
            }
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(range) {
                            detectTapGestures { p ->
                                val v = valueAt(p.x, size.width, size.height.toFloat())
                                if (v != latest) tick()
                                change(v)
                                finish()
                            }
                        }
                        .pointerInput(range) {
                            var current = latest
                            detectHorizontalDragGestures(
                                onDragStart = { current = latest },
                                onDragEnd = { finish() },
                                onDragCancel = { finish() },
                                onHorizontalDrag = { pointer, _ ->
                                    pointer.consume()
                                    val v = valueAt(pointer.position.x, size.width, size.height.toFloat())
                                    if (v != current) {
                                        current = v
                                        tick()
                                        change(v)
                                    }
                                },
                            )
                        }
                } else Modifier,
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val h = size.height
            val r = h / 2f
            drawRoundRect(c.raised, size = size, cornerRadius = CornerRadius(r))
            val zero = r + ((0 - range.first) / span.toFloat()) * (size.width - h)
            val knobX = r + animated * (size.width - h)
            drawRect(hue.copy(alpha = 0.35f), topLeft = Offset(minOf(zero, knobX), 0f), size = Size(kotlin.math.abs(knobX - zero), h))
            val markH = 20.dp.toPx()
            drawRoundRect(
                c.faint,
                topLeft = Offset(zero - 1.dp.toPx(), (h - markH) / 2f),
                size = Size(2.dp.toPx(), markH),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
            drawCircle(c.surface, radius = r, center = Offset(knobX, r))
            drawCircle(hue, radius = r - 4.dp.toPx(), center = Offset(knobX, r))
        }
    }
}
