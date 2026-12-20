package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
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
import com.odysseum04.avcontrol.ui.components.ChoiceGrid
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.Section
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SwitchRow
import com.odysseum04.avcontrol.ui.components.ValueSlider
import com.odysseum04.avcontrol.ui.components.VfdWindow
import com.odysseum04.avcontrol.ui.components.rememberTick
import com.odysseum04.avcontrol.ui.theme.BarlowCondensed
import com.odysseum04.avcontrol.ui.theme.Hifi
import com.odysseum04.avcontrol.ui.theme.vfdStyle
import kotlin.math.roundToInt

@Composable
fun SoundScreen(vm: AvrViewModel, s: AvrState) {
    val enabled = s.mainReady
    val c = vm.client

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        VfdWindow {
            Text(
                (s.listeningMode?.let(Catalog::modeName) ?: "- - -").uppercase(),
                style = vfdStyle(22, if (enabled) Hifi.Phosphor else Hifi.Faint),
                maxLines = 1,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(if (enabled) R.string.sound_applies_main else R.string.sound_turn_on),
                style = MaterialTheme.typography.bodySmall,
                color = Hifi.Muted,
            )
        }

        Section(title = stringResource(R.string.section_listening_mode)) {
            ChoiceGrid(Catalog.standardModes, s.listeningMode, enabled, columns = 3) { c.setListeningMode(it) }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.advanced_surround), style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
            Spacer(Modifier.height(8.dp))
            ChoiceGrid(Catalog.advancedModes, s.listeningMode, enabled, columns = 3) { c.setListeningMode(it) }
        }

        ToneSection(vm, s, enabled)

        Section(title = stringResource(R.string.section_calibration)) {
            Text(stringResource(R.string.mcacc_memory), style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
            Spacer(Modifier.height(8.dp))
            ChoiceGrid(Catalog.mcaccMemories.map { it to "M$it" }, s.mcaccMemory, enabled, columns = 6) { c.setMcaccMemory(it) }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.phase_control), style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
            Spacer(Modifier.height(8.dp))
            Segmented(
                options = listOf(stringResource(R.string.off), stringResource(R.string.on), stringResource(R.string.full_band)),
                selected = Catalog.phaseControlCodes.indexOf(s.phaseControl ?: "0").coerceAtLeast(0),
                enabled = enabled,
            ) { c.setPhaseControl(Catalog.phaseControlCodes[it]) }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.dialog_enhancement), style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
            Spacer(Modifier.height(8.dp))
            val dialogLabels = listOf(stringResource(R.string.off), stringResource(R.string.flat), "+1", "+2", "+3", "+4")
            ChoiceGrid(Catalog.dialogEnhancementCodes.zip(dialogLabels), s.dialogEnhancement, enabled, columns = 3) {
                c.setDialogEnhancement(it)
            }

            Spacer(Modifier.height(8.dp))
            SwitchRow(
                stringResource(R.string.sound_retriever),
                checked = s.soundRetriever == true,
                subtitle = stringResource(R.string.sound_retriever_hint),
                enabled = enabled,
            ) { c.setSoundRetriever(it) }
            SwitchRow(
                stringResource(R.string.mcacc_eq),
                checked = s.mcaccEq == true,
                subtitle = stringResource(R.string.mcacc_eq_hint),
                enabled = enabled,
            ) { c.setMcaccEq(it) }
            SwitchRow(
                stringResource(R.string.loudness_management),
                checked = s.loudnessManagement == true,
                subtitle = stringResource(R.string.loudness_management_hint),
                enabled = enabled,
            ) { c.setLoudnessManagement(it) }
        }

        Text(
            stringResource(R.string.sound_footnote),
            style = MaterialTheme.typography.bodySmall,
            color = Hifi.Faint,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ToneSection(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val toneOn = s.toneOn == true
    Section(title = stringResource(R.string.section_tone)) {
        SwitchRow(
            stringResource(R.string.tone_control),
            checked = toneOn,
            subtitle = stringResource(if (toneOn) R.string.tone_on_hint else R.string.tone_bypass_hint),
            enabled = enabled,
        ) { vm.client.setTone(it) }
        Spacer(Modifier.height(8.dp))
        ToneSlider(stringResource(R.string.bass), s.bass, enabled && toneOn) { vm.client.setBass(it) }
        ToneSlider(stringResource(R.string.treble), s.treble, enabled && toneOn) { vm.client.setTreble(it) }
        Spacer(Modifier.height(4.dp))
        val flat = (s.bass ?: 6) == 6 && (s.treble ?: 6) == 6
        PillButton(stringResource(R.string.tone_reset), enabled = enabled && toneOn && !flat) {
            vm.client.setBass(Catalog.toneDbToParam(0))
            vm.client.setTreble(Catalog.toneDbToParam(0))
        }
    }
}

@Composable
private fun ToneSlider(label: String, param: Int?, enabled: Boolean, onSet: (Int) -> Unit) {
    val tick = rememberTick()
    var drag by remember { mutableStateOf<Float?>(null) }
    val db = drag ?: Catalog.toneParamToDb(param ?: 6).toFloat()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (enabled) Hifi.Text else Hifi.Faint, modifier = Modifier.width(72.dp))
        ValueSlider(
            value = db,
            onValueChange = {
                if (it.roundToInt() != db.roundToInt()) tick()
                drag = it
            },
            onValueChangeFinished = {
                drag?.let { onSet(Catalog.toneDbToParam(it.roundToInt())) }
                drag = null
            },
            valueRange = -6f..6f,
            steps = 11,
            enabled = enabled,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Hifi.Phosphor,
                activeTrackColor = Hifi.Phosphor,
                inactiveTrackColor = Hifi.Line,
                activeTickColor = Hifi.Ink.copy(alpha = 0.4f),
                inactiveTickColor = Hifi.Muted.copy(alpha = 0.4f),
            ),
        )
        Text(
            Catalog.formatToneDb(db.roundToInt()),
            fontFamily = BarlowCondensed,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) Hifi.Text else Hifi.Faint,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 64.dp),
        )
    }
}
