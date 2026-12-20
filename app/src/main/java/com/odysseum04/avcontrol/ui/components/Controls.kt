package com.odysseum04.avcontrol.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

// ---------------------------------------------------------------- haptics

/** A light "click" for every discrete step (volume, tone, repeated presses). */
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

// ---------------------------------------------------------------- titles

/** Large title of a tab (Sound, Settings) with an optional line under it. */
@Composable
fun PageTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    val c = Av.colors
    Column(modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
        Text(title, style = AvType.page, color = c.deep, modifier = Modifier.semantics { heading() })
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Back arrow at the top left of a page. */
@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.padding(top = 8.dp)) {
        RoundButton(
            Icons.AutoMirrored.Rounded.ArrowBack,
            stringResource(R.string.back),
            enabled = true,
            size = 48.dp,
            container = Color.Transparent,
            content = Av.colors.text,
            onClick = onBack,
        )
    }
}

/** Title above a block, with room for one action on the right. */
@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(top = 24.dp, bottom = 10.dp).heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            style = AvType.section,
            color = Av.colors.text,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke(this)
    }
}

/** Small muted label above a settings group. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
        color = Av.colors.muted,
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
    )
}

// ---------------------------------------------------------------- grouped lists

/**
 * Rows stacked as one segmented list: each row on its own surface, 3 dp apart, the outer corners
 * rounder than the inner ones. Rows that measure zero (hidden by an animation) get no surface.
 */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val c = Av.colors
    val rows = remember { RowHolder() }
    Layout(
        content = content,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val outer = CornerRadius(22.dp.toPx())
                val inner = CornerRadius(6.dp.toPx())
                val list = rows.list
                list.forEachIndexed { i, (top, height) ->
                    val first = i == 0
                    val last = i == list.lastIndex
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                Rect(0f, top, size.width, top + height),
                                topLeft = if (first) outer else inner,
                                topRight = if (first) outer else inner,
                                bottomLeft = if (last) outer else inner,
                                bottomRight = if (last) outer else inner,
                            )
                        )
                    }
                    drawPath(path, c.surface)
                }
            },
    ) { measurables, constraints ->
        val gap = 3.dp.roundToPx()
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val visible = placeables.count { it.height > 0 }
        val height = placeables.sumOf { it.height } + gap * (visible - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height) {
            val list = ArrayList<Pair<Float, Float>>()
            var y = 0
            placeables.forEach { p ->
                if (p.height > 0) {
                    if (list.isNotEmpty()) y += gap
                    list += y.toFloat() to p.height.toFloat()
                }
                p.place(0, y)
                y += p.height
            }
            rows.list = list
        }
    }
}

private class RowHolder {
    var list: List<Pair<Float, Float>> = emptyList()
}

/** Plain block inside a [Group]: a title, an optional line, then any control. */
@Composable
fun GroupBlock(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Av.colors
    Column(modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) c.text else c.faint)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(top = 2.dp))
                }
            }
            trailing?.invoke(this)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** Icon in a soft well, at the start of a settings row. */
@Composable
fun RowIcon(icon: ImageVector, modifier: Modifier = Modifier, well: Color = Av.colors.raised, tint: Color = Av.colors.deep) {
    Box(
        modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(well),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) { press(); onChange(it) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            RowIcon(icon)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) c.text else c.faint)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        AvSwitch(checked, enabled)
    }
}

@Composable
fun AvSwitch(checked: Boolean, enabled: Boolean = true) {
    val c = Av.colors
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onHue,
            checkedTrackColor = c.hue,
            checkedBorderColor = c.hue,
            uncheckedThumbColor = c.muted,
            uncheckedTrackColor = c.tint,
            uncheckedBorderColor = c.line,
            disabledCheckedThumbColor = c.surface,
            disabledCheckedTrackColor = c.hue.copy(alpha = 0.38f),
            disabledCheckedBorderColor = Color.Transparent,
            disabledUncheckedThumbColor = c.faint.copy(alpha = 0.5f),
            disabledUncheckedTrackColor = c.raised,
            disabledUncheckedBorderColor = c.faint.copy(alpha = 0.4f),
        ),
    )
}

/** Tappable settings row, with a chevron unless [trailing] says otherwise. */
@Composable
fun NavRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = { Chevron() },
    onClick: (() -> Unit)?,
) {
    val c = Av.colors
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            RowIcon(icon)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (enabled) c.text else c.faint)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun Chevron() {
    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Av.colors.faint, modifier = Modifier.size(22.dp))
}

/** Short label on a tint, such as "Connected". */
@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    val c = Av.colors
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = c.onHue,
        maxLines = 1,
        modifier = modifier.clip(CircleShape).background(c.hue).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

// ---------------------------------------------------------------- buttons

@Composable
fun PowerButton(
    on: Boolean?,
    enabled: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    onClick: () -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val lit = on == true && enabled
    val tint by animateColorAsState(
        when {
            !enabled -> c.faint
            lit -> c.onHue
            else -> c.deep
        },
        label = "powerTint",
    )
    val bg by animateColorAsState(if (lit) c.hue else c.surface, label = "powerBg")
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .then(if (!lit) Modifier.border(1.5.dp, c.line, CircleShape) else Modifier)
            .clickable(enabled = enabled, role = Role.Switch) { press(); onClick() }
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = if (on == true) "on" else "off"
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.PowerSettingsNew, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Round icon button. [active] fills it with the hue (mute on, play). */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    active: Boolean = false,
    container: Color = Av.colors.raised,
    content: Color = Av.colors.deep,
    iconSize: Dp = (size * 0.46f).coerceAtMost(28.dp),
    onClick: () -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val bg by animateColorAsState(if (active && enabled) c.hue else container, label = "roundBg")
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
                !enabled -> c.faint
                active -> c.onHue
                else -> content
            },
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Steps once on tap, then keeps stepping while the finger stays down (volume, tuning, presets).
 * TalkBack gets a plain click.
 */
@Composable
fun Modifier.repeatOnHold(enabled: Boolean, contentDescription: String, onStep: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    val tick = rememberTick()
    return this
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
        }
}

/** Round or rounded button that keeps stepping while held. */
@Composable
fun StepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    height: Dp = size,
    shape: Shape = CircleShape,
    container: Color = Av.colors.raised,
    onStep: () -> Unit,
) {
    val c = Av.colors
    Box(
        modifier
            .size(size, height)
            .clip(shape)
            .background(container)
            .repeatOnHold(enabled, contentDescription, onStep),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) c.deep else c.faint, modifier = Modifier.size((size * 0.5f).coerceAtMost(26.dp)))
    }
}

enum class PillStyle { SURFACE, RAISED, HUE, INVERSE }

/** Wide rounded button for actions that need words. */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    style: PillStyle = PillStyle.SURFACE,
    height: Dp = 52.dp,
    onClick: () -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val (bg, fg) = when (style) {
        PillStyle.SURFACE -> Color.Transparent to c.deep
        PillStyle.RAISED -> c.raised to c.deep
        PillStyle.HUE -> c.hue to c.onHue
        PillStyle.INVERSE -> c.deep to c.bg
    }
    Row(
        modifier
            .heightIn(min = height)
            .clip(CircleShape)
            .background(if (enabled) bg else c.raised.copy(alpha = 0.6f))
            .then(if (style == PillStyle.SURFACE) Modifier.border(1.5.dp, c.line, CircleShape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button) { press(); onClick() }
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val tint = if (enabled) fg else c.faint
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = if (height >= 60.dp) MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp) else MaterialTheme.typography.labelLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Text-only action in the hue ("Edit", "Reset"). */
@Composable
fun TextAction(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit,
) {
    val c = Av.colors
    val color = if (enabled) c.hue else c.faint
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

// ---------------------------------------------------------------- selection

/**
 * Mutually exclusive options as a connected button group: each option on its own tint, 3 dp apart,
 * the selected one filled with the hue and fully rounded.
 */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
    onSelect: (Int) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val full = height / 2
    val inner = 6.dp
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { i, label ->
            val isSel = i == selected
            val bg by animateColorAsState(if (isSel && enabled) c.hue else c.tint, label = "segBg")
            val shape = when {
                isSel -> RoundedCornerShape(full)
                options.size == 1 -> RoundedCornerShape(full)
                i == 0 -> RoundedCornerShape(topStart = full, bottomStart = full, topEnd = inner, bottomEnd = inner)
                i == options.lastIndex -> RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = full, bottomEnd = full)
                else -> RoundedCornerShape(inner)
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(bg)
                    .selectable(selected = isSel, enabled = enabled, role = Role.Tab) { press(); onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = textStyle,
                    color = when {
                        !enabled -> c.faint
                        isSel -> c.onHue
                        else -> c.deep
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Rounded chips that wrap onto several lines (listening modes). */
@Composable
fun <T> ChipFlow(
    items: List<Pair<T, String>>,
    selected: T?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onPick: (T) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { (id, label) ->
            val isSel = id == selected
            val bg by animateColorAsState(if (isSel && enabled) c.hue else Color.Transparent, label = "chipBg")
            val shape = RoundedCornerShape(if (isSel) 20.dp else 12.dp)
            Box(
                Modifier
                    .heightIn(min = 40.dp)
                    .clip(shape)
                    .background(bg)
                    .then(if (!isSel) Modifier.border(1.5.dp, c.line, shape) else Modifier)
                    .selectable(selected = isSel, enabled = enabled, role = Role.RadioButton) { press(); onPick(id) }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = when {
                        !enabled -> c.faint
                        isSel -> c.onHue
                        else -> c.deep
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/** Equal-width numbered choices (MCACC memories). */
@Composable
fun <T> NumberRow(
    items: List<Pair<T, String>>,
    selected: T?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onPick: (T) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (id, label) ->
            val isSel = id == selected
            val bg by animateColorAsState(if (isSel && enabled) c.hue else c.tint, label = "numBg")
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(if (isSel) 22.dp else 12.dp))
                    .background(bg)
                    .selectable(selected = isSel, enabled = enabled, role = Role.RadioButton) { press(); onPick(id) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = AvType.number,
                    color = when {
                        !enabled -> c.faint
                        isSel -> c.onHue
                        else -> c.deep
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Small status dot. */
@Composable
fun Dot(color: Color, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    Box(modifier.size(size).clip(CircleShape).background(color))
}

// ---------------------------------------------------------------- text input

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supporting: String? = null,
    isError: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    val c = Av.colors
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = c.faint) } },
        supportingText = supporting?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.hue,
            unfocusedBorderColor = c.line,
            focusedLabelColor = c.hue,
            unfocusedLabelColor = c.muted,
            cursorColor = c.hue,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            focusedSupportingTextColor = c.muted,
            unfocusedSupportingTextColor = c.muted,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------- sheets

/** A sheet that opens fully expanded (no half-open step). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberFullSheetState(): SheetState =
    rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))

/**
 * Bottom sheet of the remote: rounded top, a short handle, a large title with a line under it and
 * a close button. The content scrolls when it is taller than the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Av.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 6.dp).size(36.dp, 4.dp).clip(CircleShape).background(c.line))
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = AvType.sheet, color = c.deep, modifier = Modifier.semantics { heading() })
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                RoundButton(Icons.Rounded.Close, stringResource(R.string.close), enabled = true, size = 44.dp, iconSize = 22.dp, onClick = onDismiss)
            }
            content()
        }
    }
}
