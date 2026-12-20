package com.odysseum04.avcontrol.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import com.odysseum04.avcontrol.Transport
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.StepButton
import com.odysseum04.avcontrol.ui.components.iconOf
import com.odysseum04.avcontrol.ui.components.rememberFullSheetState
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.modeLabel
import com.odysseum04.avcontrol.ui.splitFrequency
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType
import com.odysseum04.avcontrol.ui.theme.FunnelDisplay

/** The card at the top of the remote: what the zone is playing, and the controls that go with it. */
@Composable
fun Stage(vm: AvrViewModel, s: AvrState, zone: Zone) {
    val main = zone == Zone.MAIN
    val input = if (main) s.input else s.zone2Input
    val ready = if (main) s.mainReady else s.zone2Ready
    val name = input?.let(vm::sourceName) ?: "—"
    val subtitle = if (main) s.listeningMode?.let { modeLabel(it) } else stringResource(R.string.zone2_output)

    StageCard {
        when {
            Catalog.isTuner(input) -> TunerStage(vm, s, name, subtitle, main, ready)
            main && Catalog.transportFor(input) != null -> NowPlayingStage(vm, s, name, subtitle, ready)
            else -> StageHeader(iconOf(input), name, subtitle, showModeIcon = main)
        }
    }
}

@Composable
fun StageCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Av.colors.stage)
            .padding(22.dp),
        content = content,
    )
}

/** Source icon on the hue, source name, and the listening mode in the hue. */
@Composable
fun StageHeader(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    showModeIcon: Boolean,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = Av.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(60.dp).clip(RoundedCornerShape(20.dp)).background(c.hue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = c.onHue, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            // Long custom names shrink a little before they are cut.
            Text(
                title,
                style = AvType.stage,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 21.sp, maxFontSize = AvType.stage.fontSize, stepSize = 1.sp),
            )
            if (subtitle != null) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    if (showModeIcon) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = c.hue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = c.hue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

// ---------------------------------------------------------------- tuner

@Composable
private fun TunerStage(vm: AvrViewModel, s: AvrState, name: String, subtitle: String?, main: Boolean, enabled: Boolean) {
    val c = Av.colors
    val isFm = (s.tunerBand ?: "FM") == "FM"
    var showPresets by remember { mutableStateOf(false) }

    StageHeader(iconOf("02"), name, subtitle, showModeIcon = main) {
        MiniSegmented(
            options = listOf(stringResource(R.string.band_fm), stringResource(R.string.band_am)),
            selected = if (isFm) 0 else 1,
            enabled = enabled,
        ) { vm.client.setTunerBand(fm = it == 0) }
    }

    val freq = splitFrequency(s.tunerFreqText)
    Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.Bottom) {
        Text(freq?.first ?: "−−,−−", style = AvType.frequency, color = c.text, maxLines = 1, modifier = Modifier.alignByBaseline())
        Spacer(Modifier.width(8.dp))
        Text(
            freq?.second ?: if (isFm) "MHz" else "kHz",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
            color = c.muted,
            modifier = Modifier.alignByBaseline(),
        )
    }

    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            s.tunerStationName ?: stringResource(if (isFm) R.string.band_fm else R.string.band_am),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 26.sp),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(10.dp))
        val preset = if (s.tunerPresetClass != null && s.tunerPresetNumber != null) {
            Catalog.tunerPresetKey(s.tunerPresetClass, s.tunerPresetNumber)
        } else null
        PresetChip(preset ?: stringResource(R.string.presets), enabled) { showPresets = true }
    }

    BoxWithConstraints(Modifier.padding(top = 20.dp)) {
        val narrow = maxWidth < 300.dp
        val preset: @Composable (Modifier) -> Unit = { m ->
            StepperPill(
                label = stringResource(R.string.preset),
                down = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                up = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                downDesc = stringResource(R.string.preset_previous),
                upDesc = stringResource(R.string.preset_next),
                enabled = enabled,
                onDown = vm.client::tunerPresetDown,
                onUp = vm.client::tunerPresetUp,
                modifier = m,
            )
        }
        val tuning: @Composable (Modifier) -> Unit = { m ->
            StepperPill(
                label = stringResource(R.string.tuning),
                down = Icons.Rounded.Remove,
                up = Icons.Rounded.Add,
                downDesc = stringResource(R.string.tune_down),
                upDesc = stringResource(R.string.tune_up),
                enabled = enabled,
                onDown = vm.client::tunerFrequencyDown,
                onUp = vm.client::tunerFrequencyUp,
                modifier = m,
            )
        }
        if (narrow) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                preset(Modifier.fillMaxWidth())
                tuning(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                preset(Modifier.weight(1f))
                tuning(Modifier.weight(1f))
            }
        }
    }

    if (showPresets) PresetSheet(vm, s, onDismiss = { showPresets = false })
}

/** Two short options on the page colour, for FM/AM. */
@Composable
private fun MiniSegmented(options: List<String>, selected: Int, enabled: Boolean, onSelect: (Int) -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    Row(Modifier.clip(CircleShape).background(c.bg).padding(3.dp)) {
        options.forEachIndexed { i, label ->
            val isSel = i == selected
            val bg by animateColorAsState(if (isSel) c.hue else Color.Transparent, label = "miniBg")
            Box(
                Modifier
                    .size(width = 48.dp, height = 32.dp)
                    .clip(CircleShape)
                    .background(bg)
                    .selectable(selected = isSel, enabled = enabled, role = Role.Tab) { press(); onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = when {
                        !enabled -> c.faint
                        isSel -> c.onHue
                        else -> c.muted
                    },
                )
            }
        }
    }
}

@Composable
private fun PresetChip(text: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Av.colors
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 32.dp)
            .padding(start = 10.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), color = if (enabled) c.hue else c.faint)
        Icon(Icons.Rounded.ExpandMore, null, tint = if (enabled) c.hue else c.faint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun StepperPill(
    label: String,
    down: ImageVector,
    up: ImageVector,
    downDesc: String,
    upDesc: String,
    enabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Av.colors
    Row(
        modifier.height(48.dp).clip(CircleShape).background(c.bg).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(down, downDesc, enabled, size = 40.dp, container = Color.Transparent, onStep = onDown)
        Text(
            label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = if (enabled) c.muted else c.faint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp, stepSize = 0.5.sp),
            modifier = Modifier.weight(1f),
        )
        StepButton(up, upDesc, enabled, size = 40.dp, container = Color.Transparent, onStep = onUp)
    }
}

/** Bank A–G, then the nine presets of that bank with their names when the receiver gave them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresetSheet(vm: AvrViewModel, s: AvrState, onDismiss: () -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    var bank by remember { mutableStateOf(s.tunerPresetClass ?: "A") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberFullSheetState(), containerColor = c.surface) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.presets), style = MaterialTheme.typography.titleLarge, color = c.text)
            Text(
                stringResource(R.string.preset_bank),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
            )
            Segmented(
                options = Catalog.tunerClasses,
                selected = Catalog.tunerClasses.indexOf(bank).coerceAtLeast(0),
                height = 48.dp,
                container = c.raised,
                selectedContainer = c.hue,
                selectedContent = c.onHue,
            ) { bank = Catalog.tunerClasses[it] }
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Catalog.tunerPresetNumbers.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { num ->
                            val key = Catalog.tunerPresetKey(bank, num)
                            val current = s.tunerPresetClass == bank && s.tunerPresetNumber == num
                            val stationName = s.tunerPresetNames[key]?.trim().orEmpty()
                            Column(
                                Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (current) c.hue else c.raised)
                                    .selectable(selected = current, role = Role.RadioButton) {
                                        press()
                                        vm.client.selectTunerPreset(bank, num)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(key, fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = if (current) c.onHue else c.text)
                                Text(
                                    stationName.ifEmpty { " " },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (current) c.onHue else c.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- network / USB / Bluetooth

@Composable
private fun NowPlayingStage(vm: AvrViewModel, s: AvrState, name: String, subtitle: String?, enabled: Boolean) {
    val c = Av.colors
    val transport = Catalog.transportFor(s.input) ?: return
    val hasMetadata = transport != Transport.BLUETOOTH

    StageHeader(iconOf(s.input), name, subtitle, showModeIcon = true) {
        if (hasMetadata) {
            RoundButton(
                Icons.Rounded.Refresh,
                stringResource(R.string.refresh),
                enabled = enabled,
                size = 44.dp,
                container = c.bg,
            ) { vm.client.refreshMediaInfo() }
        }
    }

    Spacer(Modifier.height(20.dp))
    if (hasMetadata) {
        val title = (s.mediaTitle ?: s.display).ifBlank { null }
        Text(
            title ?: stringResource(R.string.nothing_playing),
            style = AvType.track,
            color = if (title != null) c.text else c.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        s.mediaArtist?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        s.mediaAlbum?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        val tech = listOfNotNull(s.mediaFormat, s.mediaBitrate).filter { it.isNotBlank() }
        if (tech.isNotEmpty()) {
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tech.forEach { t ->
                    Text(
                        t,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                        color = c.hue,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(c.bg).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    } else {
        Text(stringResource(R.string.bluetooth_hint), style = MaterialTheme.typography.bodyMedium, color = c.muted)
    }

    Row(
        Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val clear = Color.Transparent
        RoundButton(Icons.Rounded.Stop, stringResource(R.string.stop), enabled, size = 44.dp, container = clear, content = c.muted) { vm.client.transport { it.stop } }
        RoundButton(Icons.Rounded.SkipPrevious, stringResource(R.string.previous), enabled, container = clear) { vm.client.transport { it.previous } }
        RoundButton(Icons.Rounded.PlayArrow, stringResource(R.string.play), enabled, size = 72.dp, active = true, iconSize = 36.dp) { vm.client.transport { it.play } }
        RoundButton(Icons.Rounded.Pause, stringResource(R.string.pause), enabled, container = clear) { vm.client.transport { it.pause } }
        RoundButton(Icons.Rounded.SkipNext, stringResource(R.string.next), enabled, container = clear) { vm.client.transport { it.next } }
    }
}

// ---------------------------------------------------------------- on-screen menu remote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavPadSheet(vm: AvrViewModel, onDismiss: () -> Unit) {
    val c = Av.colors
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberFullSheetState(), containerColor = c.surface) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.receiver_menu), style = MaterialTheme.typography.titleLarge, color = c.text)
            Text(
                stringResource(R.string.receiver_menu_hint),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(24.dp))
            DPad(
                onUp = vm.client::cursorUp,
                onDown = vm.client::cursorDown,
                onLeft = vm.client::cursorLeft,
                onRight = vm.client::cursorRight,
                onOk = vm.client::cursorEnter,
            )
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                LabeledRound(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.menu_back), vm.client::cursorReturn)
                LabeledRound(Icons.Rounded.Home, stringResource(R.string.menu_home), vm.client::homeMenu)
            }
        }
    }
}

@Composable
private fun LabeledRound(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RoundButton(icon, label, enabled = true, container = Av.colors.raised, onClick = onClick)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Av.colors.muted, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun DPad(onUp: () -> Unit, onDown: () -> Unit, onLeft: () -> Unit, onRight: () -> Unit, onOk: () -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    val okLabel = stringResource(R.string.menu_ok)
    Box(Modifier.size(240.dp).clip(CircleShape).background(c.raised), contentAlignment = Alignment.Center) {
        val arrow = 64.dp
        val clear = Color.Transparent
        Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp)) {
            RoundButton(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.menu_up), true, size = arrow, container = clear, onClick = onUp)
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)) {
            RoundButton(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.menu_down), true, size = arrow, container = clear, onClick = onDown)
        }
        Box(Modifier.align(Alignment.CenterStart).padding(start = 6.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.menu_left), true, size = arrow, container = clear, onClick = onLeft)
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.menu_right), true, size = arrow, container = clear, onClick = onRight)
        }
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(c.hue)
                .clickable(role = Role.Button) { press(); onOk() }
                .semantics { contentDescription = okLabel },
            contentAlignment = Alignment.Center,
        ) {
            Text("OK", fontFamily = FunnelDisplay, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = c.onHue)
        }
    }
}
