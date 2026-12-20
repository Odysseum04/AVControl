package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.MaterialTheme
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
import com.odysseum04.avcontrol.ui.components.Group
import com.odysseum04.avcontrol.ui.components.GroupBlock
import com.odysseum04.avcontrol.ui.components.LevelBar
import com.odysseum04.avcontrol.ui.components.NavRow
import com.odysseum04.avcontrol.ui.components.PageTitle
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.SectionTitle
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SwitchRow
import com.odysseum04.avcontrol.ui.localDecimal
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    vm: AvrViewModel,
    onOpenSources: () -> Unit,
    onOpenConsole: () -> Unit,
    onClose: (() -> Unit)?,
) {
    val c = Av.colors
    var editing by remember { mutableStateOf<ReceiverProfile?>(null) }
    var adding by remember { mutableStateOf(false) }
    var wolSent by remember { mutableStateOf<Boolean?>(null) }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        if (onClose != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), enabled = true, size = 48.dp, onClick = onClose)
            }
        }
        PageTitle(
            stringResource(R.string.tab_settings),
            subtitle = vm.activeProfile?.let { stringResource(R.string.active_receiver_line, it.name.ifBlank { it.host }) },
        )

        SectionTitle(stringResource(R.string.settings_receivers))
        ReceiversGroup(
            vm = vm,
            onPicked = {},
            onEdit = { editing = it },
            onAdd = { adding = true },
        )

        vm.activeProfile?.let { p ->
            SectionTitle(stringResource(R.string.settings_volume))
            Group {
                VolumeLimit(p.maxVolume) { vm.setMaxVolume(it) }
                SwitchRow(
                    stringResource(R.string.volume_keys),
                    checked = vm.useVolumeKeys,
                    subtitle = stringResource(R.string.volume_keys_hint),
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                ) { vm.updateUseVolumeKeys(it) }
            }
        }

        SectionTitle(stringResource(R.string.settings_connection))
        Group {
            SwitchRow(
                stringResource(R.string.auto_reconnect),
                checked = vm.autoReconnect,
                subtitle = stringResource(R.string.auto_reconnect_hint),
                icon = Icons.Rounded.Sync,
            ) { vm.updateAutoReconnect(it) }
            val p = vm.activeProfile
            if (p != null && p.mac.isNotBlank()) {
                NavRow(
                    stringResource(R.string.wake_up),
                    subtitle = when (wolSent) {
                        true -> stringResource(R.string.wake_sent)
                        false -> stringResource(R.string.wake_failed)
                        null -> stringResource(R.string.wake_up_hint, p.mac)
                    },
                    icon = Icons.Rounded.Lan,
                ) { vm.wakeOnLan { ok -> wolSent = ok } }
            }
        }

        SectionTitle(stringResource(R.string.settings_interface))
        Group {
            GroupBlock(stringResource(R.string.theme), subtitle = stringResource(R.string.theme_hint)) {
                Segmented(
                    options = listOf(
                        stringResource(R.string.theme_auto),
                        stringResource(R.string.theme_light),
                        stringResource(R.string.theme_dark),
                    ),
                    selected = vm.themeMode,
                    height = 44.dp,
                    container = c.raised,
                    selectedContainer = c.hue,
                    selectedContent = c.onHue,
                    textStyle = MaterialTheme.typography.labelLarge,
                ) { vm.updateThemeMode(it) }
            }
            NavRow(
                stringResource(R.string.section_sources),
                subtitle = stringResource(R.string.edit_sources_row_hint),
                icon = Icons.Rounded.Edit,
                onClick = onOpenSources,
            )
            SwitchRow(
                stringResource(R.string.simple_mode),
                checked = vm.simpleMode,
                subtitle = stringResource(R.string.simple_mode_hint),
                icon = Icons.Rounded.Home,
            ) { vm.updateSimpleMode(it) }
            if (vm.simpleMode) {
                GroupBlock(stringResource(R.string.phone_source)) {
                    val options = listOf("33", "17")
                    Segmented(
                        options = options.map(vm::sourceName),
                        selected = options.indexOf(vm.phoneSource).coerceAtLeast(0),
                        height = 44.dp,
                        container = c.raised,
                        selectedContainer = c.hue,
                        selectedContent = c.onHue,
                        textStyle = MaterialTheme.typography.labelLarge,
                    ) { vm.updatePhoneSource(options[it]) }
                }
            }
        }

        SectionTitle(stringResource(R.string.settings_advanced))
        Group {
            NavRow(
                stringResource(R.string.console),
                subtitle = stringResource(R.string.console_hint),
                icon = Icons.Rounded.Terminal,
                onClick = onOpenConsole,
            )
            NavRow(
                stringResource(R.string.version),
                subtitle = appVersion(context),
                icon = Icons.Rounded.Info,
                trailing = null,
                onClick = null,
            )
        }
    }

    if (adding || editing != null) {
        ProfileEditorDialog(vm, editing, onDismiss = { adding = false; editing = null }, onSaved = { adding = false; editing = null })
    }
}

/** Highest volume the app will ever send, from −30 dB to +12 dB. */
@Composable
private fun VolumeLimit(current: Int, onSet: (Int) -> Unit) {
    val c = Av.colors
    var drag by remember { mutableStateOf<Float?>(null) }
    val raw = (drag ?: current.toFloat()).roundToInt()
    val readout = localDecimal(Catalog.formatDb(Catalog.volumeToDb(raw))) + " dB"
    GroupBlock(
        stringResource(R.string.volume_limit),
        trailing = {
            Text(readout, style = AvType.number, color = if (raw > Catalog.MAIN_VOLUME_ZERO_DB) c.danger else c.hue)
        },
    ) {
        LevelBar(
            value = raw.toFloat(),
            range = 101f..Catalog.MAIN_VOLUME_MAX.toFloat(),
            enabled = true,
            relative = false,
            height = 40.dp,
            container = c.raised,
            accessibilityLabel = stringResource(R.string.volume_limit),
            readout = readout,
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onSet(it.roundToInt()) }
                drag = null
            },
        )
        Text(
            stringResource(R.string.volume_limit_hint),
            style = MaterialTheme.typography.bodySmall,
            color = c.muted,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

private fun appVersion(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
