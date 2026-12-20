package com.odysseum04.avcontrol.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.ui.theme.Hifi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

// ---------------------------------------------------------------- haptics

/** A light "click" for every discrete step (knob detents, repeated presses). */
@Composable
fun rememberTick(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) } }
}

/** A firmer press, for buttons that change something on the receiver. */
@Composable
fun rememberPress(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) } }
}

// ---------------------------------------------------------------- layout

/** A grouped block on the panel colour. Not every section needs a title. */
@Composable
fun Section(
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Hifi.Panel)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        if (title != null || trailing != null) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 32.dp).padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (title != null) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = Hifi.Muted, modifier = Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                trailing?.invoke(this)
            }
        }
        content()
    }
}

/** Title for a run of settings rows, outside any panel. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = Hifi.Phosphor,
        modifier = modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
}

// ---------------------------------------------------------------- buttons

@Composable
fun PowerButton(
    on: Boolean?,
    enabled: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    onClick: () -> Unit,
) {
    val press = rememberPress()
    val ring by animateColorAsState(
        when {
            !enabled -> Hifi.Line
            on == true -> Hifi.Coral
            else -> Hifi.Muted
        },
        label = "powerRing",
    )
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (on == true && enabled) Hifi.CoralDim else Hifi.Raised)
            .border(1.5.dp, ring, CircleShape)
            .clickable(enabled = enabled, role = Role.Switch) { press(); onClick() }
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = if (on == true) "on" else "off"
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size * 0.42f)) {
            val sw = 2.4.dp.toPx()
            drawArc(
                color = ring,
                startAngle = -55f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(sw / 2, sw / 2),
                size = Size(this.size.width - sw, this.size.height - sw),
                style = Stroke(width = sw, cap = StrokeCap.Round),
            )
            drawLine(ring, Offset(center.x, 0f), Offset(center.x, center.y), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }
}

/** Round button that keeps stepping while held (volume, tuning). */
@Composable
fun StepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 60.dp,
    onStep: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    val tick = rememberTick()
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(Hifi.Raised)
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
                if (enabled) onClick { step(); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onPress = {
                    val job = scope.launch {
                        tick(); step()
                        delay(420.milliseconds)
                        while (true) {
                            tick(); step()
                            delay(140.milliseconds)
                        }
                    }
                    try {
                        awaitRelease()
                    } finally {
                        job.cancel()
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) Hifi.Text else Hifi.Faint, modifier = Modifier.size(size * 0.42f))
    }
}

/** Plain round icon button on the raised colour. */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    active: Boolean = false,
    activeColor: Color = Hifi.Phosphor,
    onClick: () -> Unit,
) {
    val press = rememberPress()
    val bg by animateColorAsState(if (active && enabled) activeColor.copy(alpha = 0.16f) else Hifi.Raised, label = "roundBg")
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button) { press(); onClick() }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = when {
                !enabled -> Hifi.Faint
                active -> activeColor
                else -> Hifi.Text
            },
            modifier = Modifier.size(size * 0.44f),
        )
    }
}

/** Wide pill used for secondary actions. */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    emphasis: Boolean = false,
    onClick: () -> Unit,
) {
    val press = rememberPress()
    val bg = if (emphasis) Hifi.Phosphor else Hifi.Raised
    val fg = if (emphasis) Hifi.Ink else Hifi.Text
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (enabled) bg else bg.copy(alpha = 0.35f))
            .clickable(enabled = enabled, role = Role.Button) { press(); onClick() }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) fg else fg.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) fg else fg.copy(alpha = 0.5f), maxLines = 1)
    }
}

// ---------------------------------------------------------------- selection

/** A row of mutually exclusive options sharing one track. */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    val press = rememberPress()
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Hifi.Raised)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val isSel = i == selected
            val bg by animateColorAsState(if (isSel) Hifi.Ink else Color.Transparent, label = "segBg")
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .selectable(selected = isSel, enabled = enabled, role = Role.Tab) { press(); onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        !enabled -> Hifi.Faint
                        isSel -> Hifi.Phosphor
                        else -> Hifi.Muted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Grid of small choices (listening modes, presets…). */
@Composable
fun <T> ChoiceGrid(
    items: List<Pair<T, String>>,
    selected: T?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    columns: Int = 3,
    onPick: (T) -> Unit,
) {
    val press = rememberPress()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, label) ->
                    val isSel = id == selected
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSel) Hifi.PhosphorDim else Hifi.Raised)
                            .then(if (isSel) Modifier.border(1.dp, Hifi.Phosphor.copy(alpha = 0.6f), RoundedCornerShape(14.dp)) else Modifier)
                            .selectable(selected = isSel, enabled = enabled, role = Role.RadioButton) { press(); onPick(id) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = when {
                                !enabled -> Hifi.Faint
                                isSel -> Hifi.Phosphor
                                else -> Hifi.Text
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (enabled) Hifi.Text else Hifi.Faint)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Hifi.Ink,
                checkedTrackColor = Hifi.Phosphor,
                checkedBorderColor = Hifi.Phosphor,
                uncheckedThumbColor = Hifi.Muted,
                uncheckedTrackColor = Hifi.Raised,
                uncheckedBorderColor = Hifi.Line,
            ),
        )
    }
}

/** Tappable settings row with a value on the right. */
@Composable
fun NavRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Hifi.Muted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Hifi.Text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
        }
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- the display window

/**
 * Recessed "glass" mirroring the receiver's own front panel: dot-matrix type with a soft glow.
 */
@Composable
fun VfdWindow(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF081012), Hifi.Glass, Color(0xFF0E1719))))
            .border(1.dp, Color(0xFF22303A), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        content = content,
    )
}

/** Small status dot. */
@Composable
fun Dot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

// ---------------------------------------------------------------- material wrappers

/** Value-driven slider on top of the state-based Material 3 API. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValueSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    colors: SliderColors,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    state.value = value
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = colors,
    )
}

/** A sheet that opens fully expanded (no half-open step). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberFullSheetState(): SheetState =
    rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
