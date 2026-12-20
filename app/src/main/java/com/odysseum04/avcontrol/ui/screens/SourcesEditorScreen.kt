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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.Field
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.SourceIcon
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

/** Rename sources to match what is plugged in, and hide the unused ones. */
@Composable
fun SourcesEditorScreen(vm: AvrViewModel, onBack: () -> Unit) {
    val c = Av.colors
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), enabled = true, size = 48.dp, container = Color.Transparent, content = c.text, onClick = onBack)
            Spacer(Modifier.weight(1f))
            RoundButton(Icons.Rounded.RestartAlt, stringResource(R.string.reset), enabled = true, size = 48.dp) { confirmReset = true }
        }
        Text(stringResource(R.string.section_sources), style = AvType.page, color = c.deep, modifier = Modifier.padding(top = 12.dp))
        Text(
            stringResource(R.string.edit_sources_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            modifier = Modifier.padding(top = 2.dp, bottom = 16.dp),
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            items(Catalog.sources, key = { it.id }) { src ->
                val hidden = src.id in vm.hiddenInputs
                var name by remember(src.id) { mutableStateOf(vm.customInputNames[src.id].orEmpty()) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(c.surface)
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceIcon(src, enabled = !hidden, modifier = Modifier.padding(top = 4.dp))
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
                        container = c.surface,
                        content = if (hidden) c.faint else c.deep,
                    ) { vm.toggleSourceHidden(src.id) }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = c.surface,
            title = { Text(stringResource(R.string.reset_sources_title), color = c.text) },
            text = { Text(stringResource(R.string.reset_sources_body), color = c.muted) },
            confirmButton = {
                TextButton(onClick = { vm.resetSources(); confirmReset = false; onBack() }) {
                    Text(stringResource(R.string.reset), color = c.danger)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel), color = c.muted) } },
        )
    }
}
