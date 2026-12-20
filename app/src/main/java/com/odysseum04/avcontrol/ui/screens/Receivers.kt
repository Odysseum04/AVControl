package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.DiscoveredReceiver
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ReceiverProfile
import com.odysseum04.avcontrol.ui.components.Badge
import com.odysseum04.avcontrol.ui.components.Field
import com.odysseum04.avcontrol.ui.components.Group
import com.odysseum04.avcontrol.ui.components.NavRow
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.RowIcon
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.rememberFullSheetState
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

/** Bottom sheet opened from the receiver name: switch, edit, add or discover receivers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiversSheet(vm: AvrViewModel, onDismiss: () -> Unit) {
    val c = Av.colors
    var editing by remember { mutableStateOf<ReceiverProfile?>(null) }
    var adding by remember { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { vm.stopDiscovery() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
        containerColor = c.bg,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(R.string.receivers_title), style = AvType.sheet, color = c.deep)
            Spacer(Modifier.height(14.dp))
            ReceiversGroup(vm, onPicked = onDismiss, onEdit = { editing = it }, onAdd = { adding = true })
        }
    }

    if (adding || editing != null) {
        ProfileEditorDialog(
            vm = vm,
            initial = editing,
            onDismiss = { adding = false; editing = null },
            onSaved = { adding = false; editing = null },
        )
    }
}

/**
 * Known receivers, a network search with its results, and manual entry, in one group. Used in
 * Settings, in the receivers sheet and on the welcome screen.
 */
@Composable
fun ReceiversGroup(
    vm: AvrViewModel,
    onPicked: () -> Unit,
    onEdit: (ReceiverProfile) -> Unit,
    onAdd: () -> Unit,
) {
    val c = Av.colors
    val state by vm.client.state.collectAsStateWithLifecycle()
    var searched by rememberSaveable { mutableStateOf(false) }

    Group {
        vm.profiles.forEach { p ->
            val active = p.id == vm.activeProfile?.id
            ProfileRow(
                profile = p,
                active = active,
                connected = active && state.connected,
                onSelect = {
                    if (!active) vm.selectProfile(p.id)
                    onPicked()
                },
                onEdit = { onEdit(p) },
            )
        }
        NavRow(
            stringResource(if (vm.isDiscovering) R.string.searching else R.string.search_network),
            subtitle = when {
                vm.isDiscovering -> stringResource(R.string.searching_hint)
                searched && vm.discovered.isEmpty() -> stringResource(R.string.search_nothing)
                else -> null
            },
            icon = Icons.Rounded.Search,
            enabled = !vm.isDiscovering,
            trailing = if (vm.isDiscovering) {
                { CircularProgressIndicator(color = c.hue, strokeWidth = 2.dp, modifier = Modifier.size(20.dp)) }
            } else null,
        ) {
            searched = true
            vm.startDiscovery()
        }
        vm.discovered.forEach { r ->
            DiscoveredRow(r, known = vm.profiles.any { it.host == r.ip }) {
                vm.useDiscovered(r)
                onPicked()
            }
        }
        NavRow(stringResource(R.string.add_receiver), icon = Icons.Rounded.Add, trailing = null, onClick = onAdd)
    }
}

@Composable
private fun ProfileRow(
    profile: ReceiverProfile,
    active: Boolean,
    connected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
) {
    val c = Av.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (active) RowIcon(Icons.Rounded.Speaker, well = c.hue, tint = c.onHue) else RowIcon(Icons.Rounded.Speaker)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                profile.name.ifBlank { profile.host },
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.host_port, profile.host, profile.port),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (active) {
            Spacer(Modifier.width(8.dp))
            Badge(stringResource(if (connected) R.string.status_connected else R.string.badge_active))
        }
        RoundButton(
            Icons.Rounded.Edit,
            stringResource(R.string.edit_receiver),
            enabled = true,
            size = 44.dp,
            container = Color.Transparent,
            content = c.muted,
            onClick = onEdit,
        )
    }
}

@Composable
private fun DiscoveredRow(r: DiscoveredReceiver, known: Boolean, onClick: () -> Unit) {
    val c = Av.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(Icons.Rounded.Wifi)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.name, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${r.model}  " + stringResource(R.string.host_port, r.ip, r.port),
                style = MaterialTheme.typography.bodySmall,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(stringResource(if (known) R.string.connect else R.string.add), style = MaterialTheme.typography.labelLarge, color = c.hue)
    }
}

@Composable
fun ProfileEditorDialog(
    vm: AvrViewModel,
    initial: ReceiverProfile?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val c = Av.colors
    val defaultName = stringResource(R.string.default_receiver_name)
    var name by rememberSaveable { mutableStateOf(initial?.name ?: defaultName) }
    var host by rememberSaveable { mutableStateOf(initial?.host.orEmpty()) }
    var port23 by rememberSaveable { mutableStateOf(initial?.port == 23) }
    var mac by rememberSaveable { mutableStateOf(initial?.mac.orEmpty()) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var testing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val macValid = mac.isBlank() || MAC_REGEX.matches(mac.trim())
    val canSave = host.isNotBlank() && macValid

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(stringResource(if (initial == null) R.string.add_receiver else R.string.edit_receiver), color = c.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(name, { name = it }, stringResource(R.string.field_name))
                Field(
                    host,
                    { host = it.trim(); testResult = null },
                    stringResource(R.string.field_address),
                    placeholder = "192.168.1.50",
                    keyboard = KeyboardType.Uri,
                )
                Text(stringResource(R.string.field_port), style = MaterialTheme.typography.labelMedium, color = c.muted)
                Segmented(
                    listOf("8102", "23"),
                    selected = if (port23) 1 else 0,
                ) { port23 = it == 1; testResult = null }
                Field(
                    mac,
                    { mac = it },
                    stringResource(R.string.field_mac),
                    placeholder = "00:E0:36:AA:BB:CC",
                    supporting = if (macValid) stringResource(R.string.field_mac_hint) else stringResource(R.string.field_mac_invalid),
                    isError = !macValid,
                )
                TextButton(
                    enabled = host.isNotBlank() && !testing,
                    onClick = {
                        testing = true
                        vm.testConnection(host, if (port23) 23 else 8102) { ok, msg ->
                            testing = false
                            testResult = ok to msg
                        }
                    },
                ) { Text(stringResource(if (testing) R.string.testing else R.string.test_connection), color = c.hue) }
                testResult?.let { (ok, msg) ->
                    Text(
                        if (ok) stringResource(R.string.test_ok, msg) else stringResource(R.string.test_failed, msg),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) c.hue else c.danger,
                    )
                }
                if (initial != null && vm.profiles.size > 1) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(stringResource(R.string.delete_receiver), color = c.danger)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val profile = (initial ?: ReceiverProfile()).copy(
                        name = name.trim().ifBlank { host.trim() },
                        host = host.trim(),
                        port = if (port23) 23 else 8102,
                        mac = mac.trim().uppercase(),
                    )
                    vm.saveProfile(profile, makeActive = initial == null)
                    onSaved()
                },
            ) { Text(stringResource(R.string.save), color = if (canSave) c.hue else c.faint) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = c.muted) } },
    )

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = c.surface,
            title = { Text(stringResource(R.string.delete_receiver_title, initial.name.ifBlank { initial.host }), color = c.text) },
            text = { Text(stringResource(R.string.delete_receiver_body), color = c.muted) },
            confirmButton = {
                TextButton(onClick = { vm.deleteProfile(initial.id); confirmDelete = false; onSaved() }) {
                    Text(stringResource(R.string.delete), color = c.danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel), color = c.muted) } },
        )
    }
}

private val MAC_REGEX = Regex("^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$")
