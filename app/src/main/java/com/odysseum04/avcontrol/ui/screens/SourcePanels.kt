package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Transport
import com.odysseum04.avcontrol.ui.components.ChoiceGrid
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.rememberFullSheetState
import com.odysseum04.avcontrol.ui.components.Section
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.StepButton
import com.odysseum04.avcontrol.ui.components.VfdWindow
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.theme.Hifi
import com.odysseum04.avcontrol.ui.theme.vfdStyle

// ---------------------------------------------------------------- tuner

@Composable
fun TunerPanel(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val isFm = (s.tunerBand ?: "FM") == "FM"
    var pickedClass by remember { mutableStateOf<String?>(null) }
    val presetClass = s.tunerPresetClass ?: pickedClass ?: "A"

    Section(title = stringResource(R.string.section_tuner)) {
        VfdWindow {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    s.tunerFreqText ?: "- - -",
                    style = vfdStyle(32, if (enabled) Hifi.Phosphor else Hifi.Faint),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                val preset = if (s.tunerPresetClass != null && s.tunerPresetNumber != null) {
                    s.tunerPresetClass + s.tunerPresetNumber.trimStart('0')
                } else ""
                Text(preset, style = vfdStyle(18, Hifi.Coral))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                s.tunerStationName ?: stringResource(if (isFm) R.string.band_fm else R.string.band_am),
                style = MaterialTheme.typography.bodyMedium,
                color = Hifi.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(14.dp))
        Segmented(
            options = listOf(stringResource(R.string.band_fm), stringResource(R.string.band_am)),
            selected = if (isFm) 0 else 1,
            enabled = enabled,
        ) { vm.client.setTunerBand(fm = it == 0) }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StepperPair(
                label = stringResource(R.string.tuning),
                enabled = enabled,
                onDown = vm.client::tunerFrequencyDown,
                onUp = vm.client::tunerFrequencyUp,
                downDesc = stringResource(R.string.tune_down),
                upDesc = stringResource(R.string.tune_up),
            )
            StepperPair(
                label = stringResource(R.string.preset),
                enabled = enabled,
                onDown = vm.client::tunerPresetDown,
                onUp = vm.client::tunerPresetUp,
                downDesc = stringResource(R.string.preset_previous),
                upDesc = stringResource(R.string.preset_next),
            )
        }

        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.preset_bank), style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
        Spacer(Modifier.height(8.dp))
        Segmented(
            options = Catalog.tunerClasses,
            selected = Catalog.tunerClasses.indexOf(presetClass).coerceAtLeast(0),
            enabled = enabled,
        ) { i ->
            val cls = Catalog.tunerClasses[i]
            pickedClass = cls
            vm.client.selectTunerPreset(cls, s.tunerPresetNumber ?: "01")
        }
        Spacer(Modifier.height(10.dp))
        ChoiceGrid(
            items = Catalog.tunerPresetNumbers.map { it to it.trimStart('0') },
            selected = s.tunerPresetNumber,
            enabled = enabled,
            columns = 9,
        ) { vm.client.selectTunerPreset(presetClass, it) }
    }
}

@Composable
private fun StepperPair(
    label: String,
    enabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    downDesc: String,
    upDesc: String,
) {
    Row(
        Modifier.clip(CircleShape).background(Hifi.Raised.copy(alpha = 0.5f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, downDesc, enabled, size = 46.dp, onStep = onDown)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) Hifi.Text else Hifi.Faint,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        StepButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, upDesc, enabled, size = 46.dp, onStep = onUp)
    }
}

// ---------------------------------------------------------------- network / USB / Bluetooth

@Composable
fun NowPlayingPanel(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val transport = Catalog.transportFor(s.input) ?: return
    val sourceName = s.input?.let(vm::sourceName).orEmpty()
    val hasMetadata = transport != Transport.BLUETOOTH

    Section(
        title = sourceName,
        trailing = {
            if (hasMetadata) {
                RoundButton(Icons.Rounded.Refresh, stringResource(R.string.refresh), enabled = enabled, size = 36.dp) {
                    vm.client.refreshMediaInfo()
                }
            }
        },
    ) {
        if (hasMetadata) {
            VfdWindow {
                Text(
                    (s.mediaTitle ?: s.display).ifBlank { stringResource(R.string.nothing_playing) },
                    style = vfdStyle(20, if (enabled) Hifi.Phosphor else Hifi.Faint),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = listOfNotNull(s.mediaArtist, s.mediaAlbum).filter { it.isNotBlank() }
                if (sub.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(sub.joinToString("\n"), style = MaterialTheme.typography.bodyMedium, color = Hifi.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val tech = listOfNotNull(s.mediaFormat, s.mediaBitrate).filter { it.isNotBlank() }
                if (tech.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tech.forEach { t ->
                            Text(
                                t,
                                style = MaterialTheme.typography.labelSmall,
                                color = Hifi.Phosphor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Hifi.PhosphorDim)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        } else {
            Text(stringResource(R.string.bluetooth_hint), style = MaterialTheme.typography.bodyMedium, color = Hifi.Muted)
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.Rounded.SkipPrevious, stringResource(R.string.previous), enabled, size = 48.dp) { vm.client.transport { it.previous } }
            RoundButton(Icons.Rounded.Stop, stringResource(R.string.stop), enabled, size = 48.dp) { vm.client.transport { it.stop } }
            RoundButton(Icons.Rounded.PlayArrow, stringResource(R.string.play), enabled, size = 60.dp, active = true) { vm.client.transport { it.play } }
            RoundButton(Icons.Rounded.Pause, stringResource(R.string.pause), enabled, size = 48.dp) { vm.client.transport { it.pause } }
            RoundButton(Icons.Rounded.SkipNext, stringResource(R.string.next), enabled, size = 48.dp) { vm.client.transport { it.next } }
        }
    }
}

// ---------------------------------------------------------------- on-screen menu remote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavPadSheet(vm: AvrViewModel, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
        containerColor = Hifi.Panel,
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.receiver_menu), style = MaterialTheme.typography.titleLarge, color = Hifi.Text)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.receiver_menu_hint),
                style = MaterialTheme.typography.bodySmall,
                color = Hifi.Muted,
                textAlign = TextAlign.Center,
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
        RoundButton(icon, label, enabled = true, size = 52.dp, onClick = onClick)
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
    }
}

@Composable
private fun DPad(onUp: () -> Unit, onDown: () -> Unit, onLeft: () -> Unit, onRight: () -> Unit, onOk: () -> Unit) {
    val press = rememberPress()
    val okLabel = stringResource(R.string.menu_ok)
    Box(
        Modifier.size(236.dp).clip(CircleShape).background(Hifi.Raised),
        contentAlignment = Alignment.Center,
    ) {
        val arrow = 64.dp
        Box(Modifier.align(Alignment.TopCenter).padding(top = 6.dp)) {
            RoundButton(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.menu_up), true, size = arrow, onClick = onUp)
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)) {
            RoundButton(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.menu_down), true, size = arrow, onClick = onDown)
        }
        Box(Modifier.align(Alignment.CenterStart).padding(start = 6.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.menu_left), true, size = arrow, onClick = onLeft)
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.menu_right), true, size = arrow, onClick = onRight)
        }
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(Hifi.PhosphorDim)
                .clickable(role = Role.Button) { press(); onOk() }
                .semantics { contentDescription = okLabel },
            contentAlignment = Alignment.Center,
        ) {
            Text("OK", style = MaterialTheme.typography.titleLarge, color = Hifi.Phosphor)
        }
    }
}
