package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.PowerButton
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.theme.Hifi

/** Essentials only, for guests and family: power, TV or phone, volume. */
@Composable
fun SimpleScreen(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit) {
    val ready = s.mainReady
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!s.connected) ConnectionPanel(vm, s, onReceivers)

        FaceplateSurface {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PowerButton(
                    on = s.power,
                    enabled = s.connected,
                    contentDescription = stringResource(R.string.power),
                    size = 72.dp,
                ) { vm.togglePower(Zone.MAIN) }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            when (s.power) {
                                true -> R.string.simple_on
                                false -> R.string.simple_off
                                null -> if (s.connected) R.string.status_connected else R.string.status_disconnected
                            },
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Hifi.Text,
                    )
                    Text(
                        stringResource(if (s.power == true) R.string.simple_on_hint else R.string.simple_off_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Hifi.Muted,
                    )
                }
            }
        }

        Text(stringResource(R.string.simple_choose), style = MaterialTheme.typography.titleMedium, color = Hifi.Muted, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigSource(
                icon = Icons.Rounded.Tv,
                title = stringResource(R.string.simple_tv),
                selected = s.input == "05",
                enabled = ready,
                modifier = Modifier.weight(1f),
            ) { vm.selectSource(Zone.MAIN, "05") }
            BigSource(
                icon = Icons.Rounded.Smartphone,
                title = stringResource(R.string.simple_phone),
                selected = s.input == vm.phoneSource,
                enabled = ready,
                modifier = Modifier.weight(1f),
            ) { vm.selectSource(Zone.MAIN, vm.phoneSource) }
        }

        FaceplateSurface { VolumeBlock(vm, s, Zone.MAIN) }
    }
}

@Composable
private fun BigSource(
    icon: ImageVector,
    title: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val press = rememberPress()
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .height(132.dp)
            .clip(shape)
            .background(if (selected) Hifi.PhosphorDim else Hifi.Panel)
            .border(1.dp, if (selected) Hifi.Phosphor.copy(alpha = 0.6f) else Hifi.Line, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { press(); onClick() }
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = if (selected && enabled) Hifi.Phosphor else if (enabled) Hifi.Text else Hifi.Faint, modifier = Modifier.size(34.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = if (!enabled) Hifi.Faint else if (selected) Hifi.Phosphor else Hifi.Text,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
