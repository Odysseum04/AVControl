package com.odysseum04.avcontrol.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PillStyle
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.StepButton
import com.odysseum04.avcontrol.ui.components.VolumeSlider
import com.odysseum04.avcontrol.ui.components.momentShape
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

/** Essentials only, for guests and family: power, TV or phone, volume. */
@Composable
fun SimpleScreen(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit, onSettings: () -> Unit) {
    val c = Av.colors
    val ready = s.mainReady
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 28.dp),
    ) {
        HomeHeader(vm, s, onReceivers) {
            RoundButton(Icons.Rounded.Settings, stringResource(R.string.tab_settings), enabled = true, size = 48.dp, onClick = onSettings)
        }

        when {
            !s.connected -> OfflineView(vm, s, onReceivers)
            s.power == null -> LoadingView()
            else -> {
                Text(
                    stringResource(if (s.power == false) R.string.standby_headline else R.string.simple_choose),
                    style = AvType.track,
                    color = c.deep,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp).semantics { heading() },
                )
                if (s.power == false) {
                    PillButton(
                        stringResource(R.string.turn_on),
                        icon = Icons.Rounded.PowerSettingsNew,
                        style = PillStyle.HUE,
                        height = 72.dp,
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp),
                    ) { vm.togglePower(Zone.MAIN) }
                } else {
                    Row(
                        Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BigSource(
                            shape = 2,
                            icon = Icons.Rounded.Tv,
                            title = stringResource(R.string.simple_tv),
                            selected = s.input == "05",
                            enabled = ready,
                            modifier = Modifier.weight(1f),
                        ) { vm.selectSource(Zone.MAIN, "05") }
                        BigSource(
                            shape = 3,
                            icon = Icons.Rounded.Smartphone,
                            title = stringResource(R.string.simple_phone),
                            selected = s.input == vm.phoneSource,
                            enabled = ready,
                            modifier = Modifier.weight(1f),
                        ) { vm.selectSource(Zone.MAIN, vm.phoneSource) }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val shape = RoundedCornerShape(20.dp)
                        StepButton(Icons.Rounded.Remove, stringResource(R.string.volume_down), ready, size = 52.dp, height = 64.dp, shape = shape) {
                            vm.volumeStep(Zone.MAIN, up = false)
                        }
                        VolumeSlider(vm, s, Zone.MAIN, Modifier.weight(1f), height = 64.dp, corner = 22.dp)
                        StepButton(Icons.Rounded.Add, stringResource(R.string.volume_up), ready, size = 52.dp, height = 64.dp, shape = shape) {
                            vm.volumeStep(Zone.MAIN, up = true)
                        }
                    }
                    val muted = s.muted == true
                    PillButton(
                        stringResource(if (muted) R.string.unmute else R.string.mute),
                        icon = if (muted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        style = if (muted) PillStyle.HUE else PillStyle.RAISED,
                        enabled = ready,
                        height = 56.dp,
                        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    ) { vm.toggleMute(Zone.MAIN) }
                }
            }
        }
    }
}

@Composable
private fun BigSource(
    shape: Int,
    icon: ImageVector,
    title: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val bg by animateColorAsState(if (selected) c.hue else c.container, label = "bigBg")
    val fg = if (selected) c.onHue else c.deep
    Column(
        modifier
            .height(166.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(bg)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { press(); onClick() }
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier.size(64.dp).clip(momentShape(shape)).background(if (selected) Color.White else c.deep),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (selected) c.hue else if (c.isDark) c.container else Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = AvType.tileLarge, color = fg)
    }
}
