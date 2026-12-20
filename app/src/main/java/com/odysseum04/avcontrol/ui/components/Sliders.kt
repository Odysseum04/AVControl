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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
    container: Color = Av.colors.tint,
    /** Text drawn inside the fill (the volume in dB). */
    label: String? = null,
    corner: Dp = 20.dp,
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
    val handle = if (!enabled) c.faint else c.deep
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.titleMedium.copy(fontSize = if (height >= 48.dp) 17.sp else 15.sp, color = c.onHue)
    val labelOutside = labelStyle.copy(color = c.deep)

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(corner))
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
            val outer = CornerRadius(corner.toPx())
            val inner = CornerRadius(minOf(8.dp.toPx(), corner.toPx()))
            val handleW = 4.dp.toPx()
            val gap = 3.dp.toPx()
            val min = corner.toPx() * 1.2f
            val w = (min + fraction * (size.width - min - gap - handleW)).coerceIn(min, size.width)
            val path = Path().apply {
                addRoundRect(RoundRect(Rect(0f, 0f, w, h), topLeft = outer, bottomLeft = outer, topRight = inner, bottomRight = inner))
            }
            drawPath(path, fill)
            val inset = (h * 0.18f).coerceAtMost(10.dp.toPx())
            drawRoundRect(
                handle,
                topLeft = Offset(w + gap, inset),
                size = Size(handleW, h - 2 * inset),
                cornerRadius = CornerRadius(handleW / 2f),
            )
            if (label != null) {
                val text = measurer.measure(label, labelStyle)
                val pad = 16.dp.toPx()
                val inside = text.size.width + 2 * pad <= w
                val x = if (inside) pad else w + gap + handleW + 12.dp.toPx()
                drawText(text, color = if (inside) labelStyle.color else labelOutside.color, topLeft = Offset(x, (h - text.size.height) / 2f))
            }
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
            val track = 16.dp.toPx()
            val top = (h - track) / 2f
            val knobW = 6.dp.toPx()
            drawRoundRect(c.tint, topLeft = Offset(0f, top), size = Size(size.width, track), cornerRadius = CornerRadius(track / 2f))
            val usable = size.width - knobW
            val zero = knobW / 2f + ((0 - range.first) / span.toFloat()) * usable
            val knobX = knobW / 2f + animated * usable
            drawRoundRect(
                hue,
                topLeft = Offset(minOf(zero, knobX), top),
                size = Size(kotlin.math.abs(knobX - zero), track),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            drawRoundRect(
                c.line,
                topLeft = Offset(zero - 1.dp.toPx(), (h - 28.dp.toPx()) / 2f),
                size = Size(2.dp.toPx(), 28.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
            drawRoundRect(
                if (enabled) c.deep else c.faint,
                topLeft = Offset(knobX - knobW / 2f, 0f),
                size = Size(knobW, h),
                cornerRadius = CornerRadius(knobW / 2f),
            )
        }
    }
}

/** Thin slider for settings inside a list row: a 6 dp track and an upright knob. */
@Composable
fun ThinSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accessibilityLabel: String,
    readout: String,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val c = Av.colors
    val tick = rememberTick()
    val span = (range.endInclusive - range.start).coerceAtLeast(1f)
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    Box(
        modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics {
                contentDescription = accessibilityLabel
                stateDescription = readout
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                setProgress { v ->
                    change(v.coerceIn(range))
                    finish()
                    true
                }
            }
            .pointerInput(range) {
                val knob = 6.dp.toPx()
                fun valueAt(x: Float) = range.start + ((x - knob / 2f) / (size.width - knob).coerceAtLeast(1f)).coerceIn(0f, 1f) * span
                detectTapGestures { p -> tick(); change(valueAt(p.x)); finish() }
            }
            .pointerInput(range) {
                val knob = 6.dp.toPx()
                fun valueAt(x: Float) = range.start + ((x - knob / 2f) / (size.width - knob).coerceAtLeast(1f)).coerceIn(0f, 1f) * span
                var last = 0
                detectHorizontalDragGestures(
                    onDragStart = { last = valueAt(it.x).roundToInt() },
                    onDragEnd = { finish() },
                    onDragCancel = { finish() },
                    onHorizontalDrag = { pointer, _ ->
                        pointer.consume()
                        val v = valueAt(pointer.position.x)
                        if (v.roundToInt() != last) {
                            last = v.roundToInt()
                            tick()
                        }
                        change(v)
                    },
                )
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val track = 6.dp.toPx()
            val knobW = 6.dp.toPx()
            val knobH = 22.dp.toPx()
            val top = (size.height - track) / 2f
            val x = knobW / 2f + fraction * (size.width - knobW)
            drawRoundRect(c.tint, topLeft = Offset(0f, top), size = Size(size.width, track), cornerRadius = CornerRadius(track / 2f))
            drawRoundRect(c.hue, topLeft = Offset(0f, top), size = Size(x, track), cornerRadius = CornerRadius(track / 2f))
            drawRoundRect(c.deep, topLeft = Offset(x - knobW / 2f, (size.height - knobH) / 2f), size = Size(knobW, knobH), cornerRadius = CornerRadius(knobW / 2f))
        }
    }
}
