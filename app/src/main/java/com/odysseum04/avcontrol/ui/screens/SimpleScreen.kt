package com.odysseum04.avcontrol.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.PowerButton
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.SectionTitle
import com.odysseum04.avcontrol.ui.components.familyOf
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType
import com.odysseum04.avcontrol.ui.theme.Family

/** Essentials only, for guests and family: power, TV or phone, volume. */
@Composable
fun SimpleScreen(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit, onSettings: () -> Unit) {
    val ready = s.mainReady
    val dim by animateFloatAsState(if (ready) 1f else DIMMED, tween(300), label = "dim")
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        ReceiverHeader(vm, s, Zone.MAIN, onReceivers) {
            RoundButton(Icons.Rounded.Settings, stringResource(R.string.tab_settings), enabled = true, size = 56.dp, onClick = onSettings)
            PowerButton(on = s.power, enabled = s.connected, contentDescription = stringResource(R.string.power)) {
                vm.togglePower(Zone.MAIN)
            }
        }

        when {
            !s.connected -> ConnectionCard(vm, s, onReceivers)
            s.power == false -> StandbyCard(vm, s, Zone.MAIN)
            else -> {}
        }

        SectionTitle(stringResource(R.string.simple_choose), Modifier.padding(top = if (s.connected && s.power != false) 0.dp else 4.dp))
        Row(Modifier.alpha(dim), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BigSource(
                icon = Icons.Rounded.Tv,
                title = stringResource(R.string.simple_tv),
                family = familyOf("05"),
                selected = s.input == "05",
                enabled = ready,
                modifier = Modifier.weight(1f),
            ) { vm.selectSource(Zone.MAIN, "05") }
            BigSource(
                icon = Icons.Rounded.Smartphone,
                title = stringResource(R.string.simple_phone),
                family = familyOf(vm.phoneSource),
                selected = s.input == vm.phoneSource,
                enabled = ready,
                modifier = Modifier.weight(1f),
            ) { vm.selectSource(Zone.MAIN, vm.phoneSource) }
        }

        VolumeBlock(vm, s, Zone.MAIN, Modifier.padding(top = 28.dp).alpha(dim))
    }
}

@Composable
private fun BigSource(
    icon: ImageVector,
    title: String,
    family: Family,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val shape = RoundedCornerShape(28.dp)
    val bg by animateColorAsState(if (selected) c.tint else c.surface, label = "bigBg")
    val border by animateColorAsState(if (selected) c.hue else Color.Transparent, label = "bigBorder")
    Column(
        modifier
            .height(148.dp)
            .clip(shape)
            .background(bg)
            .border(1.5.dp, border, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { press(); onClick() }
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(c.wellOf(family)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = c.hueOf(family), modifier = Modifier.size(28.dp))
        }
        Text(title, style = AvType.stage.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.text, modifier = Modifier.fillMaxWidth())
    }
}
