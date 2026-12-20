package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.BipolarSlider
import com.odysseum04.avcontrol.ui.components.ChipFlow
import com.odysseum04.avcontrol.ui.components.Group
import com.odysseum04.avcontrol.ui.components.GroupBlock
import com.odysseum04.avcontrol.ui.components.NumberRow
import com.odysseum04.avcontrol.ui.components.PageTitle
import com.odysseum04.avcontrol.ui.components.SectionTitle
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SwitchRow
import com.odysseum04.avcontrol.ui.components.TextAction
import com.odysseum04.avcontrol.ui.localDecimal
import com.odysseum04.avcontrol.ui.modeLabel
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

@Composable
fun SoundScreen(vm: AvrViewModel, s: AvrState) {
    val c = Av.colors
    val enabled = s.mainReady
    val client = vm.client
    val standard = Catalog.standardModes.map { (id, _) -> id to modeLabel(id) }
    val advanced = Catalog.advancedModes.map { (id, _) -> id to modeLabel(id) }
    val listed = (standard + advanced).any { it.first == s.listeningMode }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        PageTitle(
            stringResource(R.string.tab_sound),
            subtitle = when {
                !enabled -> stringResource(R.string.sound_turn_on)
                s.listeningMode != null && !listed -> stringResource(R.string.current_mode, modeLabel(s.listeningMode))
                else -> stringResource(R.string.zone_main)
            },
        )

        SectionTitle(stringResource(R.string.section_listening_mode))
        ChipFlow(standard, s.listeningMode, enabled) { client.setListeningMode(it) }

        SectionTitle(stringResource(R.string.advanced_surround))
        ChipFlow(advanced, s.listeningMode, enabled) { client.setListeningMode(it) }

        SectionTitle(stringResource(R.string.section_tone))
        ToneGroup(vm, s, enabled)

        SectionTitle(stringResource(R.string.section_calibration))
        Group {
            GroupBlock(stringResource(R.string.mcacc_memory), enabled = enabled) {
                NumberRow(Catalog.mcaccMemories.map { it to it }, s.mcaccMemory, enabled) { client.setMcaccMemory(it) }
            }
            SwitchRow(
                stringResource(R.string.phase_control),
                checked = s.phaseControl == Catalog.phaseControlCodes[1],
                subtitle = stringResource(R.string.phase_control_hint),
                enabled = enabled,
            ) { client.setPhaseControl(Catalog.phaseControlCodes[if (it) 1 else 0]) }
            GroupBlock(stringResource(R.string.dialog_enhancement), enabled = enabled) {
                val labels = listOf(stringResource(R.string.off), stringResource(R.string.flat), "+1", "+2", "+3", "+4")
                Segmented(
                    options = labels,
                    selected = Catalog.dialogEnhancementCodes.indexOf(s.dialogEnhancement),
                    enabled = enabled,
                    height = 44.dp,
                    container = c.raised,
                    selectedContainer = if (c.isDark) c.hue else c.surface,
                    selectedContent = if (c.isDark) c.onHue else c.text,
                    textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.labelMedium.fontSize),
                ) { client.setDialogEnhancement(Catalog.dialogEnhancementCodes[it]) }
            }
            SwitchRow(
                stringResource(R.string.sound_retriever),
                checked = s.soundRetriever == true,
                subtitle = stringResource(R.string.sound_retriever_hint),
                enabled = enabled,
            ) { client.setSoundRetriever(it) }
            SwitchRow(
                stringResource(R.string.mcacc_eq),
                checked = s.mcaccEq == true,
                subtitle = stringResource(R.string.mcacc_eq_hint),
                enabled = enabled,
            ) { client.setMcaccEq(it) }
            SwitchRow(
                stringResource(R.string.loudness_management),
                checked = s.loudnessManagement == true,
                subtitle = stringResource(R.string.loudness_management_hint),
                enabled = enabled,
            ) { client.setLoudnessManagement(it) }
        }

        Text(
            stringResource(R.string.sound_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = c.faint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 20.dp),
        )
    }
}

@Composable
private fun ToneGroup(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val toneOn = s.toneOn == true
    val flat = (s.bass ?: 6) == 6 && (s.treble ?: 6) == 6
    Group {
        SwitchRow(
            stringResource(R.string.tone_control),
            checked = toneOn,
            subtitle = stringResource(if (toneOn) R.string.tone_on_hint else R.string.tone_bypass_hint),
            enabled = enabled,
        ) { vm.client.setTone(it) }
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            ToneSlider(stringResource(R.string.bass), s.bass, enabled && toneOn) { vm.client.setBass(it) }
            Spacer(Modifier.height(16.dp))
            ToneSlider(stringResource(R.string.treble), s.treble, enabled && toneOn) { vm.client.setTreble(it) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            TextAction(stringResource(R.string.tone_reset), enabled = enabled && toneOn && !flat) {
                vm.client.setBass(Catalog.toneDbToParam(0))
                vm.client.setTreble(Catalog.toneDbToParam(0))
            }
        }
    }
}

@Composable
private fun ToneSlider(label: String, param: Int?, enabled: Boolean, onSet: (Int) -> Unit) {
    val c = Av.colors
    var drag by remember { mutableStateOf<Int?>(null) }
    val db = drag ?: Catalog.toneParamToDb(param ?: 6)
    val readout = Catalog.formatToneDb(db).replace('-', '−')
    Column {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = if (enabled) c.text else c.faint, modifier = Modifier.weight(1f))
            Text(localDecimal(readout), style = AvType.number, color = if (enabled) c.hue else c.faint)
        }
        Spacer(Modifier.height(10.dp))
        BipolarSlider(
            value = db,
            range = -6..6,
            enabled = enabled,
            accessibilityLabel = label,
            readout = readout,
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onSet(Catalog.toneDbToParam(it)) }
                drag = null
            },
        )
    }
}
