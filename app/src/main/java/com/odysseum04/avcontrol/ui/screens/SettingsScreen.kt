package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.SwapVert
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ReceiverProfile
import com.odysseum04.avcontrol.ui.components.BackButton
import com.odysseum04.avcontrol.ui.components.Group
import com.odysseum04.avcontrol.ui.components.GroupBlock
import com.odysseum04.avcontrol.ui.components.GroupLabel
import com.odysseum04.avcontrol.ui.components.LevelBar
import com.odysseum04.avcontrol.ui.components.NavRow
import com.odysseum04.avcontrol.ui.components.PageTitle
import com.odysseum04.avcontrol.ui.components.RowIcon
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SwitchRow
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.volumeLabel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    vm: AvrViewModel,
    onBack: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenMoments: () -> Unit,
    onOpenConsole: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    var editing by remember { mutableStateOf<ReceiverProfile?>(null) }
    var adding by remember { mutableStateOf(false) }
    var wolSent by remember { mutableStateOf<Boolean?>(null) }
    val context = LocalContext.current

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
        PageTitle(stringResource(R.string.tab_settings), Modifier.padding(horizontal = 4.dp))

        GroupLabel(stringResource(R.string.settings_receivers))
        ReceiversGroup(
            vm = vm,
            onPicked = {},
            onEdit = { editing = it },
            onAdd = { adding = true },
        )

        GroupLabel(stringResource(R.string.settings_interface))
        Group {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RowIcon(Icons.Rounded.DarkMode)
                    Spacer(Modifier.width(14.dp))
                    Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleMedium, color = Av.colors.text)
                }
                Segmented(
                    options = listOf(
                        stringResource(R.string.theme_auto),
                        stringResource(R.string.theme_light),
                        stringResource(R.string.theme_dark),
                    ),
                    selected = vm.themeMode,
                    modifier = Modifier.padding(top = 12.dp),
                ) { vm.updateThemeMode(it) }
            }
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
                    ) { vm.updatePhoneSource(options[it]) }
                }
            }
        }

        vm.activeProfile?.let { p ->
            GroupLabel(stringResource(R.string.settings_volume))
            Group {
                VolumeLimit(p.maxVolume) { vm.setMaxVolume(it) }
                SwitchRow(
                    stringResource(R.string.volume_keys),
                    checked = vm.useVolumeKeys,
                    subtitle = stringResource(R.string.volume_keys_hint),
                    icon = Icons.Rounded.SwapVert,
                ) { vm.updateUseVolumeKeys(it) }
            }
        }

        GroupLabel(stringResource(R.string.section_customise))
        Group {
            NavRow(
                stringResource(R.string.section_sources),
                subtitle = stringResource(R.string.edit_sources_row_hint),
                icon = Icons.Rounded.SettingsInputHdmi,
                onClick = onOpenSources,
            )
            NavRow(
                stringResource(R.string.moments_title),
                subtitle = pluralStringResource(R.plurals.moments_count, vm.moments.size, vm.moments.size),
                icon = Icons.Rounded.AutoAwesome,
                onClick = onOpenMoments,
            )
        }

        GroupLabel(stringResource(R.string.settings_connection))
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

        GroupLabel(stringResource(R.string.settings_advanced))
        Group {
            NavRow(
                stringResource(R.string.console),
                subtitle = stringResource(R.string.console_hint),
                icon = Icons.Rounded.Terminal,
                onClick = onOpenConsole,
            )
            NavRow(
                stringResource(R.string.about),
                subtitle = stringResource(R.string.about_row_hint, appVersion(context)),
                icon = Icons.Rounded.Info,
                onClick = onOpenAbout,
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
    val readout = volumeLabel(true, raw)
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowIcon(Icons.AutoMirrored.Rounded.VolumeUp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.volume_limit), style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(
                    stringResource(R.string.volume_limit_line, readout),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (raw > Catalog.MAIN_VOLUME_ZERO_DB) c.danger else c.muted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        LevelBar(
            value = raw.toFloat(),
            range = 101f..Catalog.MAIN_VOLUME_MAX.toFloat(),
            enabled = true,
            relative = false,
            height = 36.dp,
            corner = 14.dp,
            accessibilityLabel = stringResource(R.string.volume_limit),
            readout = readout,
            modifier = Modifier.padding(top = 14.dp),
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { onSet(it.roundToInt()) }
                drag = null
            },
        )
    }
}

internal fun appVersion(context: android.content.Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
