package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.icon
import com.odysseum04.avcontrol.ui.theme.Hifi

/** Rename sources to match what is plugged in, and hide the unused ones. */
@Composable
fun SourcesEditorScreen(vm: AvrViewModel, onBack: () -> Unit) {
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hifi.Ink)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), enabled = true, size = 44.dp, onClick = onBack)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(R.string.edit_sources), style = MaterialTheme.typography.titleLarge, color = Hifi.Text)
                Text(stringResource(R.string.edit_sources_hint), style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
            }
            RoundButton(Icons.Rounded.RestartAlt, stringResource(R.string.reset), enabled = true, size = 44.dp) { confirmReset = true }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            items(Catalog.sources, key = { it.id }) { src ->
                val hidden = src.id in vm.hiddenInputs
                var name by remember(src.id) { mutableStateOf(vm.customInputNames[src.id].orEmpty()) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Hifi.Panel)
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(src.kind.icon(), null, tint = if (hidden) Hifi.Faint else Hifi.Muted, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Field(
                        value = name,
                        onChange = {
                            name = it
                            vm.renameSource(src.id, it)
                        },
                        label = vm.defaultSourceName(src.id),
                        placeholder = vm.defaultSourceName(src.id),
                        modifier = Modifier.weight(1f).alpha(if (hidden) 0.5f else 1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    RoundButton(
                        if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        stringResource(if (hidden) R.string.show_source else R.string.hide_source),
                        enabled = true,
                        size = 44.dp,
                        active = !hidden,
                    ) { vm.toggleSourceHidden(src.id) }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Hifi.Panel,
            title = { Text(stringResource(R.string.reset_sources_title), color = Hifi.Text) },
            text = { Text(stringResource(R.string.reset_sources_body), color = Hifi.Muted) },
            confirmButton = {
                TextButton(onClick = { vm.resetSources(); confirmReset = false; onBack() }) {
                    Text(stringResource(R.string.reset), color = Hifi.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel), color = Hifi.Muted) } },
        )
    }
}
