package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.Moment
import com.odysseum04.avcontrol.MomentColor
import com.odysseum04.avcontrol.MomentIcon
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.AvSheet
import com.odysseum04.avcontrol.ui.components.AvSwitch
import com.odysseum04.avcontrol.ui.components.BackButton
import com.odysseum04.avcontrol.ui.components.Group
import com.odysseum04.avcontrol.ui.components.MomentGlyph
import com.odysseum04.avcontrol.ui.components.MomentShapes
import com.odysseum04.avcontrol.ui.components.NavRow
import com.odysseum04.avcontrol.ui.components.PageTitle
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PillStyle
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.RowIcon
import com.odysseum04.avcontrol.ui.components.SwitchRow
import com.odysseum04.avcontrol.ui.components.ThinSlider
import com.odysseum04.avcontrol.ui.components.iconOf
import com.odysseum04.avcontrol.ui.components.momentShape
import com.odysseum04.avcontrol.ui.components.momentSummary
import com.odysseum04.avcontrol.ui.components.palette
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.components.vector
import com.odysseum04.avcontrol.ui.modeLabel
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvTheme
import com.odysseum04.avcontrol.ui.theme.AvType
import com.odysseum04.avcontrol.ui.theme.avColors
import com.odysseum04.avcontrol.ui.volumeLabel
import java.util.UUID
import kotlin.math.roundToInt

private enum class Picker { SOURCE, MODE, ZONE2_SOURCE }

/**
 * Creates or edits a moment. The page takes the colour being picked, and the card at the top shows
 * the tile as it will look.
 */
@Composable
fun MomentEditorScreen(vm: AvrViewModel, momentId: String?, onClose: () -> Unit) {
    val s by vm.client.state.collectAsStateWithLifecycle()
    val existing = vm.moments.firstOrNull { it.id == momentId }
    val maxVolume = vm.activeProfile?.maxVolume ?: Catalog.MAIN_VOLUME_ZERO_DB
    val usedColors = vm.moments.map { it.color }.toSet()

    val id by rememberSaveable { mutableStateOf(existing?.id ?: UUID.randomUUID().toString()) }
    val nameState = rememberTextFieldState(existing?.name.orEmpty())
    val name = nameState.text.toString()
    var input by rememberSaveable {
        mutableStateOf(existing?.input ?: s.input ?: vm.visibleSources(Zone.MAIN).firstOrNull()?.id ?: Catalog.sources.first().id)
    }
    var mode by rememberSaveable { mutableStateOf(existing?.listeningMode) }
    var setVolume by rememberSaveable { mutableStateOf(existing?.volume != null) }
    var volume by rememberSaveable {
        mutableIntStateOf((existing?.volume ?: s.volume ?: DEFAULT_VOLUME).coerceIn(0, maxVolume))
    }
    var zone2 by rememberSaveable { mutableStateOf(existing?.zone2 ?: false) }
    var zone2Input by rememberSaveable { mutableStateOf(existing?.zone2Input) }
    var color by rememberSaveable {
        mutableStateOf(existing?.color ?: MomentColor.entries.firstOrNull { it !in usedColors && it != MomentColor.GRAPHITE } ?: MomentColor.INDIGO)
    }
    var icon by rememberSaveable { mutableStateOf(existing?.icon ?: MomentIcon.STAR) }
    var shape by rememberSaveable { mutableIntStateOf(existing?.shape ?: (vm.moments.size % MomentShapes.size)) }
    var picker by remember { mutableStateOf<Picker?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val draft = Moment(
        id = id,
        name = name.trim(),
        input = input,
        listeningMode = mode,
        volume = if (setVolume) volume else null,
        zone2 = zone2,
        zone2Input = if (zone2) zone2Input else null,
        color = color,
        icon = icon,
        shape = shape,
    )

    AvTheme(dark = Av.dark, color = color) {
        val c = Av.colors
        Box(Modifier.fillMaxSize().background(c.bg)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoundButton(
                        Icons.Rounded.Close,
                        stringResource(R.string.close),
                        enabled = true,
                        size = 48.dp,
                        container = Color.Transparent,
                        content = c.text,
                        onClick = onClose,
                    )
                    Text(
                        stringResource(if (existing == null) R.string.new_moment else R.string.edit_moment),
                        style = MaterialTheme.typography.titleLarge,
                        color = c.text,
                        modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
                    )
                    if (existing != null) {
                        RoundButton(
                            Icons.Rounded.DeleteOutline,
                            stringResource(R.string.delete_moment),
                            enabled = true,
                            size = 48.dp,
                            container = Color.Transparent,
                            content = c.muted,
                        ) { confirmDelete = true }
                    }
                }

                Preview(draft, momentSummary(vm, draft))
                NameField(nameState)

                PickerRow(stringResource(R.string.moment_shape)) {
                    MomentShapes.indices.forEach { i ->
                        val label = stringResource(R.string.moment_shape_n, i + 1)
                        Choice(selected = i == shape, description = label, onClick = { shape = i }) {
                            Box(Modifier.size(30.dp).clip(momentShape(i)).background(c.deep))
                        }
                    }
                }
                PickerRow(stringResource(R.string.moment_color)) {
                    MomentColor.entries.forEach { mc ->
                        val sel = mc == color
                        val label = colorName(mc)
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .selectable(selected = sel, role = Role.RadioButton) { color = mc }
                                .semantics { contentDescription = label },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (sel) Box(Modifier.size(40.dp).border(2.dp, c.hue, CircleShape))
                            Box(Modifier.size(30.dp).clip(CircleShape).background(avColors(Av.dark, mc).hue))
                        }
                    }
                }
                PickerRow(stringResource(R.string.moment_icon)) {
                    MomentIcon.entries.forEach { mi ->
                        Choice(selected = mi == icon, description = iconName(mi), onClick = { icon = mi }) {
                            Icon(mi.vector(), null, tint = c.deep, modifier = Modifier.size(24.dp))
                        }
                    }
                }

                Group(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                    NavRow(
                        stringResource(R.string.source),
                        subtitle = vm.sourceName(input),
                        icon = iconOf(input),
                    ) { picker = Picker.SOURCE }
                    NavRow(
                        stringResource(R.string.section_listening_mode),
                        subtitle = mode?.let { modeLabel(it) } ?: stringResource(R.string.keep_current),
                        icon = Icons.Rounded.SurroundSound,
                    ) { picker = Picker.MODE }
                    VolumeChoice(setVolume, volume, maxVolume, onToggle = { setVolume = it }, onVolume = { volume = it })
                    SwitchRow(
                        stringResource(R.string.moment_zone2),
                        checked = zone2,
                        subtitle = stringResource(if (zone2) R.string.moment_zone2_on else R.string.moment_zone2_off),
                        icon = Icons.Rounded.MeetingRoom,
                    ) { zone2 = it }
                    if (zone2) {
                        NavRow(
                            stringResource(R.string.moment_zone2_source),
                            subtitle = zone2Input?.let(vm::sourceName) ?: stringResource(R.string.keep_current),
                            icon = iconOf(zone2Input),
                        ) { picker = Picker.ZONE2_SOURCE }
                    }
                }
                Text(
                    stringResource(R.string.moment_editor_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.muted,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
                )
                Spacer(Modifier.navigationBarsPadding().height(120.dp))
            }

            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(c.bg)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp),
            ) {
                PillButton(
                    stringResource(R.string.save_moment),
                    style = PillStyle.HUE,
                    height = 64.dp,
                    enabled = draft.name.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    vm.saveMoment(draft)
                    onClose()
                }
            }
        }

        when (picker) {
            Picker.SOURCE -> {
                val sources = vm.visibleSources(Zone.MAIN).map { it.id }.let { if (input in it) it else listOf(input) + it }
                ChoiceSheet(stringResource(R.string.source), sources.map { it to vm.sourceName(it) }, input, { input = it }) { picker = null }
            }
            Picker.MODE -> {
                val modes = listOf<Pair<String?, String>>(null to stringResource(R.string.keep_current)) +
                    (Catalog.standardModes + Catalog.advancedModes).map { (code, _) -> code to modeLabel(code) }
                ChoiceSheet(stringResource(R.string.section_listening_mode), modes, mode, { mode = it }) { picker = null }
            }
            Picker.ZONE2_SOURCE -> {
                val sources = listOf<Pair<String?, String>>(null to stringResource(R.string.keep_current)) +
                    vm.visibleSources(Zone.ZONE2).map { it.id to vm.sourceName(it.id) }
                ChoiceSheet(stringResource(R.string.moment_zone2_source), sources, zone2Input, { zone2Input = it }) { picker = null }
            }
            null -> {}
        }

        if (confirmDelete && existing != null) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                containerColor = c.surface,
                title = { Text(stringResource(R.string.delete_moment_title, existing.name), color = c.text) },
                text = { Text(stringResource(R.string.delete_moment_body), color = c.muted) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        vm.deleteMoment(existing.id)
                        onClose()
                    }) { Text(stringResource(R.string.delete), color = c.danger) }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel), color = c.muted) } },
            )
        }
    }
}

private const val MAX_NAME = 24

/** Starting volume offered for a new moment when the receiver has not reported one: −20 dB. */
private const val DEFAULT_VOLUME = 121

/** The tile as it will look while the moment plays. */
@Composable
private fun Preview(m: Moment, summary: String) {
    val c = Av.colors
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 10.dp)
            .fillMaxWidth()
            .heightIn(min = 118.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(c.hue)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MomentGlyph(m.shape, m.icon, fill = Color.White, iconTint = c.hue, size = 64.dp, iconSize = 28.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                m.name.ifEmpty { stringResource(R.string.new_moment) },
                style = AvType.preview,
                color = c.onHue.copy(alpha = if (m.name.isEmpty()) 0.6f else 1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = AvType.preview.fontSize, stepSize = 1.sp),
            )
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = c.onHue.copy(alpha = 0.88f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun NameField(state: TextFieldState) {
    val c = Av.colors
    val label = stringResource(R.string.field_name)
    val placeholder = stringResource(R.string.moment_name_placeholder)
    BasicTextField(
        state = state,
        inputTransformation = InputTransformation.maxLengthTrim(MAX_NAME),
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium, color = c.text),
        cursorBrush = SolidColor(c.hue),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier
            .padding(start = 20.dp, end = 20.dp, top = 18.dp)
            .fillMaxWidth()
            .semantics { contentDescription = label },
        decorator = { inner ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(c.surface)
                    .border(2.dp, c.hue, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = c.hue)
                Box(Modifier.padding(top = 2.dp)) {
                    if (state.text.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp), color = c.faint)
                    }
                    inner()
                }
            }
        },
    )
}

@Composable
private fun PickerRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = Av.colors.muted,
            modifier = Modifier.width(64.dp),
        )
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
private fun Choice(selected: Boolean, description: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(44.dp)
            .clip(shape)
            .background(if (selected) c.container else Color.Transparent)
            .then(if (selected) Modifier.border(2.dp, c.hue, shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton) { press(); onClick() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Starting volume: off keeps whatever the receiver plays at; on sets it, never above the limit. */
@Composable
private fun VolumeChoice(on: Boolean, volume: Int, max: Int, onToggle: (Boolean) -> Unit, onVolume: (Int) -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    val title = stringResource(R.string.moment_volume)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = on, role = Role.Switch) { press(); onToggle(it) }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowIcon(Icons.AutoMirrored.Rounded.VolumeUp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(
                    if (on) volumeLabel(true, volume) else stringResource(R.string.moment_volume_keep),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (on) c.deep else c.muted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            AvSwitch(on)
        }
        if (on) {
            ThinSlider(
                value = volume.toFloat(),
                range = 0f..max.toFloat(),
                accessibilityLabel = title,
                readout = volumeLabel(true, volume),
                modifier = Modifier.padding(start = 72.dp, end = 18.dp, bottom = 12.dp),
                onValueChange = { onVolume(it.roundToInt()) },
                onValueChangeFinished = {},
            )
        }
    }
}

/** A list of options in a sheet; picking one closes it. */
@Composable
private fun <T> ChoiceSheet(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Av.colors
    AvSheet(title = title, onDismiss = onDismiss) {
        Spacer(Modifier.height(12.dp))
        options.forEach { (value, label) ->
            val sel = value == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (sel) c.tint else Color.Transparent)
                    .selectable(selected = sel, role = Role.RadioButton) {
                        onPick(value)
                        onDismiss()
                    }
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (sel) c.deep else c.text,
                    modifier = Modifier.weight(1f),
                )
                if (sel) Icon(Icons.Rounded.Check, null, tint = c.hue, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun colorName(c: MomentColor): String = stringResource(
    when (c) {
        MomentColor.INDIGO -> R.string.color_indigo
        MomentColor.PINK -> R.string.color_pink
        MomentColor.BLUE -> R.string.color_blue
        MomentColor.GREEN -> R.string.color_green
        MomentColor.ORANGE -> R.string.color_orange
        MomentColor.TEAL -> R.string.color_teal
        MomentColor.GRAPHITE -> R.string.color_graphite
    }
)

@Composable
private fun iconName(i: MomentIcon): String = stringResource(
    when (i) {
        MomentIcon.MOVIE -> R.string.icon_movie
        MomentIcon.MUSIC -> R.string.icon_music
        MomentIcon.TV -> R.string.icon_tv
        MomentIcon.GAME -> R.string.icon_game
        MomentIcon.RADIO -> R.string.icon_radio
        MomentIcon.DRINK -> R.string.icon_drink
        MomentIcon.PARTY -> R.string.icon_party
        MomentIcon.NIGHT -> R.string.icon_night
        MomentIcon.SPEAKER -> R.string.icon_speaker
        MomentIcon.STAR -> R.string.icon_star
    }
)

// ---------------------------------------------------------------- list

/** All moments in the order of the home screen: edit, reorder, create. */
@Composable
fun MomentsScreen(vm: AvrViewModel, onBack: () -> Unit, onEdit: (String?) -> Unit) {
    val c = Av.colors
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
    ) {
        BackButton(onBack)
        PageTitle(stringResource(R.string.moments_title), Modifier.padding(horizontal = 4.dp), subtitle = stringResource(R.string.moments_hint))
        Spacer(Modifier.height(16.dp))
        if (vm.moments.isNotEmpty()) {
            Group {
                vm.moments.forEachIndexed { i, m ->
                    MomentRow(
                        vm = vm,
                        m = m,
                        canUp = i > 0,
                        canDown = i < vm.moments.lastIndex,
                        onEdit = { onEdit(m.id) },
                        onMove = { by -> vm.moveMoment(m.id, by) },
                    )
                }
            }
        } else {
            Text(stringResource(R.string.moments_empty), style = MaterialTheme.typography.bodyLarge, color = c.muted, modifier = Modifier.padding(horizontal = 4.dp))
        }
        PillButton(
            stringResource(R.string.create_moment),
            icon = Icons.Rounded.Add,
            style = PillStyle.HUE,
            height = 56.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        ) { onEdit(null) }
    }
}

@Composable
private fun MomentRow(vm: AvrViewModel, m: Moment, canUp: Boolean, canDown: Boolean, onEdit: () -> Unit, onMove: (Int) -> Unit) {
    val c = Av.colors
    val p = m.palette()
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.edit_moment), onClick = onEdit)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MomentGlyph(m.shape, m.icon, fill = p.deep, iconTint = if (p.isDark) p.container else Color.White, size = 44.dp, iconSize = 22.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(momentSummary(vm, m), style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        RoundButton(
            Icons.Rounded.KeyboardArrowUp,
            stringResource(R.string.move_up, m.name),
            enabled = canUp,
            size = 44.dp,
            container = Color.Transparent,
            content = c.muted,
        ) { onMove(-1) }
        RoundButton(
            Icons.Rounded.KeyboardArrowDown,
            stringResource(R.string.move_down, m.name),
            enabled = canDown,
            size = 44.dp,
            container = Color.Transparent,
            content = c.muted,
        ) { onMove(1) }
    }
}
