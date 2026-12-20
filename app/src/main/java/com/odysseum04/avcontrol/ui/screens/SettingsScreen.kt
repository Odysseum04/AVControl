package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ReceiverProfile
import com.odysseum04.avcontrol.ui.components.GroupLabel
import com.odysseum04.avcontrol.ui.components.NavRow
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.Section
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SwitchRow
import com.odysseum04.avcontrol.ui.components.ValueSlider
import com.odysseum04.avcontrol.ui.theme.BarlowCondensed
import com.odysseum04.avcontrol.ui.theme.Hifi
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    vm: AvrViewModel,
    onOpenSources: () -> Unit,
    onOpenConsole: () -> Unit,
    onClose: (() -> Unit)?,
) {
    var editing by remember { mutableStateOf<ReceiverProfile?>(null) }
    var adding by remember { mutableStateOf(false) }
    var wolSent by remember { mutableStateOf<Boolean?>(null) }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
    ) {
        if (onClose != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), enabled = true, size = 44.dp, onClick = onClose)
                Text(
                    stringResource(R.string.tab_settings),
                    style = MaterialTheme.typography.titleLarge,
                    color = Hifi.Text,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }

        GroupLabel(stringResource(R.string.settings_receivers))
        Section {
            vm.profiles.forEach { p ->
                ProfileRow(
                    profile = p,
                    active = p.id == vm.activeProfile?.id,
                    onSelect = { if (p.id != vm.activeProfile?.id) vm.selectProfile(p.id) },
                    onEdit = { editing = p },
                )
            }
            Spacer(Modifier.height(8.dp))
            DiscoveryBlock(vm)
            NavRow(stringResource(R.string.add_manually), icon = Icons.Rounded.Add) { adding = true }
        }

        vm.activeProfile?.let { p ->
            GroupLabel(stringResource(R.string.settings_volume))
            Section {
                VolumeLimit(p.maxVolume) { vm.setMaxVolume(it) }
                SwitchRow(
                    stringResource(R.string.volume_keys),
                    checked = vm.useVolumeKeys,
                    subtitle = stringResource(R.string.volume_keys_hint),
                ) { vm.updateUseVolumeKeys(it) }
            }

            if (p.mac.isNotBlank()) {
                GroupLabel(stringResource(R.string.settings_power))
                Section {
                    NavRow(
                        stringResource(R.string.wake_up),
                        subtitle = when (wolSent) {
                            true -> stringResource(R.string.wake_sent)
                            false -> stringResource(R.string.wake_failed)
                            null -> stringResource(R.string.wake_up_hint, p.mac)
                        },
                        icon = Icons.Rounded.PowerSettingsNew,
                    ) {
                        vm.wakeOnLan { ok -> wolSent = ok }
                    }
                }
            }
        }

        GroupLabel(stringResource(R.string.settings_connection))
        Section {
            SwitchRow(
                stringResource(R.string.auto_reconnect),
                checked = vm.autoReconnect,
                subtitle = stringResource(R.string.auto_reconnect_hint),
            ) { vm.updateAutoReconnect(it) }
        }

        GroupLabel(stringResource(R.string.settings_interface))
        Section {
            NavRow(
                stringResource(R.string.edit_sources),
                subtitle = stringResource(R.string.edit_sources_hint),
                icon = Icons.Rounded.SettingsInputComponent,
                trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Hifi.Muted) },
                onClick = onOpenSources,
            )
            SwitchRow(
                stringResource(R.string.simple_mode),
                checked = vm.simpleMode,
                subtitle = stringResource(R.string.simple_mode_hint),
            ) { vm.updateSimpleMode(it) }
            if (vm.simpleMode) {
                Text(
                    stringResource(R.string.phone_source),
                    style = MaterialTheme.typography.labelMedium,
                    color = Hifi.Muted,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
                )
                val options = listOf("33", "17")
                Segmented(
                    options = options.map(vm::sourceName),
                    selected = options.indexOf(vm.phoneSource).coerceAtLeast(0),
                ) { vm.updatePhoneSource(options[it]) }
            }
        }

        GroupLabel(stringResource(R.string.settings_advanced))
        Section {
            NavRow(
                stringResource(R.string.console),
                subtitle = stringResource(R.string.console_hint),
                icon = Icons.Rounded.Terminal,
                trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Hifi.Muted) },
                onClick = onOpenConsole,
            )
        }

        Text(
            stringResource(R.string.about_version, appVersion(context)),
            style = MaterialTheme.typography.bodySmall,
            color = Hifi.Faint,
            modifier = Modifier.padding(start = 4.dp, top = 20.dp),
        )
    }

    if (adding || editing != null) {
        ProfileEditorDialog(vm, editing, onDismiss = { adding = false; editing = null }, onSaved = { adding = false; editing = null })
    }
}

@Composable
private fun VolumeLimit(current: Int, onSet: (Int) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val raw = (drag ?: current.toFloat()).roundToInt()
    Column(Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.volume_limit), style = MaterialTheme.typography.bodyLarge, color = Hifi.Text)
                Text(stringResource(R.string.volume_limit_hint), style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
            }
            Text(
                Catalog.formatDb(Catalog.volumeToDb(raw)) + " dB",
                fontFamily = BarlowCondensed,
                style = MaterialTheme.typography.titleLarge,
                color = if (raw > Catalog.MAIN_VOLUME_ZERO_DB) Hifi.Coral else Hifi.Text,
            )
        }
        ValueSlider(
            value = raw.toFloat(),
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onSet(it.roundToInt()) }
                drag = null
            },
            valueRange = 101f..Catalog.MAIN_VOLUME_MAX.toFloat(), // -30 dB .. +12 dB
            colors = SliderDefaults.colors(
                thumbColor = Hifi.Phosphor,
                activeTrackColor = Hifi.Phosphor,
                inactiveTrackColor = Hifi.Line,
            ),
        )
    }
}

private fun appVersion(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
