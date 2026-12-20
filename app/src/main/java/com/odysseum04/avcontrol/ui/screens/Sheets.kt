package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.AvSheet
import com.odysseum04.avcontrol.ui.components.AvSwitch
import com.odysseum04.avcontrol.ui.components.BadgeShape
import com.odysseum04.avcontrol.ui.components.BipolarSlider
import com.odysseum04.avcontrol.ui.components.ChipFlow
import com.odysseum04.avcontrol.ui.components.FlowerShape
import com.odysseum04.avcontrol.ui.components.NumberRow
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PillStyle
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.VolumeSlider
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.components.repeatOnHold
import com.odysseum04.avcontrol.ui.localDecimal
import com.odysseum04.avcontrol.ui.modeLabel
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

// ---------------------------------------------------------------- sound

/** Everything that shapes the sound of the main room, as the receiver reports it. */
@Composable
fun SoundSheet(vm: AvrViewModel, s: AvrState, onDismiss: () -> Unit) {
    val c = Av.colors
    val enabled = s.mainReady
    val client = vm.client
    val standard = Catalog.standardModes.map { (id, _) -> id to modeLabel(id) }
    val advanced = Catalog.advancedModes.map { (id, _) -> id to modeLabel(id) }
    val listed = (standard + advanced).any { it.first == s.listeningMode }

    AvSheet(
        title = stringResource(R.string.tab_sound),
        subtitle = when {
            !enabled -> stringResource(R.string.sound_turn_on)
            s.listeningMode != null && !listed -> stringResource(R.string.current_mode, modeLabel(s.listeningMode))
            else -> stringResource(R.string.sound_subtitle)
        },
        onDismiss = onDismiss,
    ) {
        SheetSection(stringResource(R.string.section_listening_mode))
        ChipFlow(standard, s.listeningMode, enabled) { client.setListeningMode(it) }
        Text(
            stringResource(R.string.advanced_surround),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = c.muted,
            modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
        )
        ChipFlow(advanced, s.listeningMode, enabled) { client.setListeningMode(it) }

        val toneOn = s.toneOn == true
        SheetSwitch(
            stringResource(R.string.tone_control),
            checked = toneOn,
            enabled = enabled,
            title = true,
        ) { client.setTone(it) }
        ToneRow(stringResource(R.string.bass), s.bass, enabled && toneOn) { client.setBass(it) }
        ToneRow(stringResource(R.string.treble), s.treble, enabled && toneOn) { client.setTreble(it) }
        val flat = (s.bass ?: 6) == 6 && (s.treble ?: 6) == 6
        SheetLink(stringResource(R.string.tone_reset), Icons.Rounded.RestartAlt, enabled = enabled && toneOn && !flat) {
            client.setBass(Catalog.toneDbToParam(0))
            client.setTreble(Catalog.toneDbToParam(0))
        }

        SheetSection(stringResource(R.string.dialog_enhancement))
        Segmented(
            options = listOf(stringResource(R.string.off), stringResource(R.string.flat), "+1", "+2", "+3", "+4"),
            selected = Catalog.dialogEnhancementCodes.indexOf(s.dialogEnhancement),
            enabled = enabled,
        ) { client.setDialogEnhancement(Catalog.dialogEnhancementCodes[it]) }

        SheetSwitch(
            stringResource(R.string.sound_retriever),
            checked = s.soundRetriever == true,
            subtitle = stringResource(R.string.sound_retriever_hint),
            enabled = enabled,
        ) { client.setSoundRetriever(it) }
        SheetSwitch(
            stringResource(R.string.phase_control),
            checked = s.phaseControl == Catalog.phaseControlCodes[1],
            subtitle = stringResource(R.string.phase_control_hint),
            enabled = enabled,
        ) { client.setPhaseControl(Catalog.phaseControlCodes[if (it) 1 else 0]) }
        SheetSwitch(
            stringResource(R.string.mcacc_eq),
            checked = s.mcaccEq == true,
            subtitle = stringResource(R.string.mcacc_eq_hint),
            enabled = enabled,
        ) { client.setMcaccEq(it) }
        SheetSwitch(
            stringResource(R.string.loudness_management),
            checked = s.loudnessManagement == true,
            subtitle = stringResource(R.string.loudness_management_hint),
            enabled = enabled,
        ) { client.setLoudnessManagement(it) }

        SheetSection(stringResource(R.string.mcacc_memory))
        NumberRow(Catalog.mcaccMemories.map { it to "M$it" }, s.mcaccMemory, enabled) { client.setMcaccMemory(it) }

        Text(
            stringResource(R.string.sound_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(top = 22.dp),
        )
    }
}

@Composable
private fun SheetSection(text: String) {
    Text(
        text,
        style = AvType.section,
        color = Av.colors.text,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp).semantics { heading() },
    )
}

/** A switch on the sheet's surface, without a row background. */
@Composable
private fun SheetSwitch(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    subtitle: String? = null,
    title: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = if (title) 14.dp else 10.dp)
            .clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch) { press(); onChange(it) }
            .heightIn(min = 48.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = if (title) AvType.section else MaterialTheme.typography.titleMedium,
                color = if (enabled) c.text else c.faint,
                modifier = if (title) Modifier.semantics { heading() } else Modifier,
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        AvSwitch(checked, enabled)
    }
}

@Composable
private fun SheetLink(text: String, icon: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Av.colors
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (enabled) c.hue else c.faint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), color = if (enabled) c.hue else c.faint)
    }
}

@Composable
private fun ToneRow(label: String, param: Int?, enabled: Boolean, onSet: (Int) -> Unit) {
    val c = Av.colors
    var drag by remember { mutableStateOf<Int?>(null) }
    val db = drag ?: Catalog.toneParamToDb(param ?: 6)
    val readout = Catalog.formatToneDb(db).replace('-', '−')
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (enabled) c.muted else c.faint,
            modifier = Modifier.width(64.dp),
        )
        BipolarSlider(
            value = db,
            range = -6..6,
            enabled = enabled,
            accessibilityLabel = label,
            readout = readout,
            modifier = Modifier.weight(1f),
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onSet(Catalog.toneDbToParam(it)) }
                drag = null
            },
        )
        Text(
            localDecimal(readout),
            style = AvType.number,
            color = if (enabled) c.deep else c.faint,
            textAlign = TextAlign.End,
            modifier = Modifier.width(60.dp),
        )
    }
}

// ---------------------------------------------------------------- receiver menu

/** Arrows, OK, Back and Home for the setup menu the receiver shows on the TV. */
@Composable
fun MenuSheet(vm: AvrViewModel, s: AvrState, onDismiss: () -> Unit) {
    val c = Av.colors
    val client = vm.client
    AvSheet(
        title = stringResource(R.string.receiver_menu),
        subtitle = stringResource(R.string.receiver_menu_hint),
        onDismiss = onDismiss,
    ) {
        val press = rememberPress()
        val okLabel = stringResource(R.string.menu_ok)
        Box(
            Modifier
                .padding(top = 18.dp)
                .size(286.dp)
                .align(Alignment.CenterHorizontally)
                .clip(FlowerShape)
                .background(c.tint),
        ) {
            PadArrow(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.menu_up), Modifier.align(Alignment.TopCenter).padding(top = 12.dp), client::cursorUp)
            PadArrow(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.menu_down), Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp), client::cursorDown)
            PadArrow(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.menu_left), Modifier.align(Alignment.CenterStart).padding(start = 12.dp), client::cursorLeft)
            PadArrow(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.menu_right), Modifier.align(Alignment.CenterEnd).padding(end = 12.dp), client::cursorRight)
            Box(
                Modifier
                    .align(Alignment.Center)
                    .size(112.dp)
                    .clip(BadgeShape)
                    .background(c.hue)
                    .clickable(role = Role.Button) { press(); client.cursorEnter() }
                    .semantics { contentDescription = okLabel },
                contentAlignment = Alignment.Center,
            ) {
                Text("OK", style = AvType.sheet.copy(fontSize = 24.sp), color = c.onHue)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(
                stringResource(R.string.menu_back),
                icon = Icons.AutoMirrored.Rounded.Undo,
                style = PillStyle.RAISED,
                height = 56.dp,
                modifier = Modifier.weight(1f),
                onClick = client::cursorReturn,
            )
            PillButton(
                stringResource(R.string.menu_home),
                icon = Icons.Rounded.Home,
                style = PillStyle.RAISED,
                height = 56.dp,
                modifier = Modifier.weight(1f),
                onClick = client::homeMenu,
            )
        }
        SheetLink(
            stringResource(R.string.refresh_state),
            Icons.Rounded.Refresh,
            enabled = s.connected,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp),
        ) { client.refreshAll() }
    }
}

@Composable
private fun PadArrow(icon: ImageVector, description: String, modifier: Modifier, onStep: () -> Unit) {
    Box(
        modifier.size(56.dp).clip(CircleShape).repeatOnHold(true, description, onStep),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = Av.colors.deep, modifier = Modifier.size(36.dp))
    }
}

// ---------------------------------------------------------------- rooms

/** The main room and Zone 2 side by side: power, volume, and what Zone 2 plays. */
@Composable
fun RoomsSheet(vm: AvrViewModel, s: AvrState, onDismiss: () -> Unit) {
    val name = vm.activeProfile?.name?.ifBlank { null } ?: stringResource(R.string.default_receiver_name)
    AvSheet(
        title = stringResource(R.string.rooms),
        subtitle = stringResource(R.string.rooms_subtitle, name),
        onDismiss = onDismiss,
    ) {
        RoomCard(
            vm = vm,
            s = s,
            zone = Zone.MAIN,
            icon = Icons.Rounded.Weekend,
            title = name,
            status = when {
                s.power != true -> stringResource(R.string.room_main_off)
                else -> stringResource(R.string.room_main_on, s.input?.let(vm::sourceName) ?: "—")
            },
        )
        RoomCard(
            vm = vm,
            s = s,
            zone = Zone.ZONE2,
            icon = Icons.Rounded.MeetingRoom,
            title = stringResource(R.string.zone_2),
            status = when {
                s.zone2Power != true -> stringResource(R.string.room_zone2_off)
                else -> stringResource(R.string.room_zone2_on, s.zone2Input?.let(vm::sourceName) ?: "—")
            },
        )
        PillButton(
            stringResource(R.string.turn_all_off),
            icon = Icons.Rounded.PowerSettingsNew,
            enabled = s.connected && (s.power == true || s.zone2Power == true),
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        ) {
            if (s.zone2Power == true) vm.client.zone2PowerOff()
            if (s.power == true) vm.client.powerOff()
        }
    }
}

@Composable
private fun RoomCard(vm: AvrViewModel, s: AvrState, zone: Zone, icon: ImageVector, title: String, status: String) {
    val c = Av.colors
    val press = rememberPress()
    val main = zone == Zone.MAIN
    val on = (if (main) s.power else s.zone2Power) == true
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(c.raised)
            .padding(14.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .toggleable(value = on, enabled = s.connected, role = Role.Switch) { press(); vm.togglePower(zone) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.hue else c.tint),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = if (on) c.onHue else c.deep, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp), color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(status, style = MaterialTheme.typography.bodySmall, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(12.dp))
            AvSwitch(on, s.connected)
        }
        if (on) {
            VolumeSlider(vm, s, zone, Modifier.padding(top = 12.dp), height = 48.dp, corner = 16.dp)
            if (!main) Zone2Source(vm, s)
        }
    }
}

@Composable
private fun Zone2Source(vm: AvrViewModel, s: AvrState) {
    val c = Av.colors
    var open by remember { mutableStateOf(false) }
    val sources = vm.visibleSources(Zone.ZONE2)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = s.zone2Ready, role = Role.DropdownList) { open = true }
            .heightIn(min = 44.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.source), style = MaterialTheme.typography.bodySmall, color = c.muted, modifier = Modifier.weight(1f))
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.zone2Input?.let(vm::sourceName) ?: "—", style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), color = c.deep)
                Icon(Icons.Rounded.ExpandMore, null, tint = c.deep, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface, shape = RoundedCornerShape(16.dp)) {
                sources.forEach { src ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                vm.sourceName(src.id),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (src.id == s.zone2Input) c.hue else c.text,
                            )
                        },
                        onClick = {
                            vm.selectSource(Zone.ZONE2, src.id)
                            open = false
                        },
                    )
                }
            }
        }
    }
}
