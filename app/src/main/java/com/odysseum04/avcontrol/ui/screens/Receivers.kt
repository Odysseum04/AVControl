package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.DiscoveredReceiver
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ReceiverProfile
import com.odysseum04.avcontrol.ui.components.Dot
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.rememberFullSheetState
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.theme.Hifi

/** Bottom sheet opened from the receiver name: switch, edit, add or discover receivers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiversSheet(vm: AvrViewModel, onDismiss: () -> Unit) {
    var editing by remember { mutableStateOf<ReceiverProfile?>(null) }
    var adding by remember { mutableStateOf(false) }

    DisposableEffect(Unit) { onDispose { vm.stopDiscovery() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
        containerColor = Hifi.Panel,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Text(stringResource(R.string.receivers_title), style = MaterialTheme.typography.titleLarge, color = Hifi.Text)
            Spacer(Modifier.height(12.dp))

            vm.profiles.forEach { p ->
                ProfileRow(
                    profile = p,
                    active = p.id == vm.activeProfile?.id,
                    onSelect = {
                        if (p.id != vm.activeProfile?.id) vm.selectProfile(p.id)
                        onDismiss()
                    },
                    onEdit = { editing = p },
                )
            }

            Spacer(Modifier.height(12.dp))
            DiscoveryBlock(vm, onPicked = onDismiss)
            Spacer(Modifier.height(8.dp))
            PillButton(stringResource(R.string.add_manually), icon = Icons.Rounded.Add, modifier = Modifier.fillMaxWidth()) { adding = true }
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

@Composable
fun ProfileRow(profile: ReceiverProfile, active: Boolean, onSelect: () -> Unit, onEdit: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) Hifi.PhosphorDim else Hifi.Raised)
            .clickable(onClick = onSelect)
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Speaker, null, tint = if (active) Hifi.Phosphor else Hifi.Muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(profile.name.ifBlank { profile.host }, style = MaterialTheme.typography.bodyLarge, color = Hifi.Text)
            Text("${profile.host}:${profile.port}", style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
        }
        if (active) Icon(Icons.Rounded.Check, stringResource(R.string.active_receiver), tint = Hifi.Phosphor, modifier = Modifier.size(20.dp))
        RoundButton(Icons.Rounded.Edit, stringResource(R.string.edit), enabled = true, size = 40.dp, onClick = onEdit)
    }
}

/** "Search the network" button and its live results. Used in the sheet and on the welcome screen. */
@Composable
fun DiscoveryBlock(vm: AvrViewModel, onPicked: () -> Unit = {}) {
    var searched by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillButton(
            text = stringResource(if (vm.isDiscovering) R.string.searching else R.string.search_network),
            icon = if (vm.isDiscovering) null else Icons.Rounded.Search,
            emphasis = true,
            enabled = !vm.isDiscovering,
            modifier = Modifier.fillMaxWidth(),
        ) {
            searched = true
            vm.startDiscovery()
        }
        if (vm.isDiscovering) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, top = 4.dp)) {
                CircularProgressIndicator(color = Hifi.Phosphor, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.searching_hint), style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
            }
        }
        vm.discovered.forEach { r -> DiscoveredRow(r, known = vm.profiles.any { it.host == r.ip }) { vm.useDiscovered(r); onPicked() } }
        if (searched && !vm.isDiscovering && vm.discovered.isEmpty()) {
            Text(stringResource(R.string.search_nothing), style = MaterialTheme.typography.bodySmall, color = Hifi.Muted, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
}

@Composable
private fun DiscoveredRow(r: DiscoveredReceiver, known: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Hifi.Phosphor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(Hifi.Phosphor)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.name, style = MaterialTheme.typography.bodyLarge, color = Hifi.Text)
            Text("${r.model}  ${r.ip}:${r.port}", style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
        }
        Text(
            stringResource(if (known) R.string.connect else R.string.add),
            style = MaterialTheme.typography.labelLarge,
            color = Hifi.Phosphor,
        )
    }
}

@Composable
fun ProfileEditorDialog(
    vm: AvrViewModel,
    initial: ReceiverProfile?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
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
        containerColor = Hifi.Panel,
        title = { Text(stringResource(if (initial == null) R.string.add_receiver else R.string.edit_receiver), color = Hifi.Text) },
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
                Text(stringResource(R.string.field_port), style = MaterialTheme.typography.labelMedium, color = Hifi.Muted)
                Segmented(listOf("8102", "23"), selected = if (port23) 1 else 0) { port23 = it == 1; testResult = null }
                Field(
                    mac,
                    { mac = it },
                    stringResource(R.string.field_mac),
                    placeholder = "00:E0:36:AA:BB:CC",
                    supporting = if (macValid) stringResource(R.string.field_mac_hint) else stringResource(R.string.field_mac_invalid),
                    isError = !macValid,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = host.isNotBlank() && !testing,
                        onClick = {
                            testing = true
                            vm.testConnection(host, if (port23) 23 else 8102) { ok, msg ->
                                testing = false
                                testResult = ok to msg
                            }
                        },
                    ) { Text(stringResource(if (testing) R.string.testing else R.string.test_connection), color = Hifi.Phosphor) }
                }
                testResult?.let { (ok, msg) ->
                    Text(
                        if (ok) stringResource(R.string.test_ok, msg) else stringResource(R.string.test_failed, msg),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) Hifi.Phosphor else Hifi.Danger,
                    )
                }
                if (initial != null && vm.profiles.size > 1) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(stringResource(R.string.delete_receiver), color = Hifi.Danger)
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
            ) { Text(stringResource(R.string.save), color = if (canSave) Hifi.Phosphor else Hifi.Faint) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Hifi.Muted) } },
    )

    if (confirmDelete && initial != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Hifi.Panel,
            title = { Text(stringResource(R.string.delete_receiver_title, initial.name.ifBlank { initial.host }), color = Hifi.Text) },
            text = { Text(stringResource(R.string.delete_receiver_body), color = Hifi.Muted) },
            confirmButton = {
                TextButton(onClick = { vm.deleteProfile(initial.id); confirmDelete = false; onSaved() }) {
                    Text(stringResource(R.string.delete), color = Hifi.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel), color = Hifi.Muted) } },
        )
    }
}

private val MAC_REGEX = Regex("^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$")

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supporting: String? = null,
    isError: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = Hifi.Faint) } },
        supportingText = supporting?.let { { Text(it) } },
        isError = isError,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Hifi.Phosphor,
            unfocusedBorderColor = Hifi.Line,
            focusedLabelColor = Hifi.Phosphor,
            unfocusedLabelColor = Hifi.Muted,
            cursorColor = Hifi.Phosphor,
            focusedTextColor = Hifi.Text,
            unfocusedTextColor = Hifi.Text,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
