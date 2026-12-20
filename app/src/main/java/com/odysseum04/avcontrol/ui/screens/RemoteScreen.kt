package com.odysseum04.avcontrol.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.Link
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.Dot
import com.odysseum04.avcontrol.ui.components.LevelBar
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PillStyle
import com.odysseum04.avcontrol.ui.components.PowerButton
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.SectionTitle
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SourceGrid
import com.odysseum04.avcontrol.ui.components.StepButton
import com.odysseum04.avcontrol.ui.components.TextAction
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType
import com.odysseum04.avcontrol.ui.volumeReadout
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/** Opacity of controls that wait for the zone to be switched on. */
const val DIMMED = 0.38f

@Composable
fun RemoteScreen(
    vm: AvrViewModel,
    s: AvrState,
    onEditSources: () -> Unit,
    onReceivers: () -> Unit,
) {
    val zone = vm.zone
    val main = zone == Zone.MAIN
    val power = if (main) s.power else s.zone2Power
    val ready = if (main) s.mainReady else s.zone2Ready
    val input = if (main) s.input else s.zone2Input
    var showNavPad by remember { mutableStateOf(false) }
    val dim by animateFloatAsState(if (ready) 1f else DIMMED, tween(300), label = "dim")

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        ReceiverHeader(vm, s, zone, onReceivers) {
            PowerButton(
                on = power,
                enabled = s.connected,
                contentDescription = stringResource(if (main) R.string.power else R.string.power_zone2),
            ) { vm.togglePower(zone) }
        }

        Segmented(
            options = listOf(stringResource(R.string.zone_main), stringResource(R.string.zone_2)),
            selected = zone.ordinal,
            onSelect = { vm.zone = Zone.entries[it] },
        )

        Spacer(Modifier.height(16.dp))
        // What is playing comes first; the rest is for changing it.
        AnimatedContent(
            targetState = when {
                !s.connected -> StageKind.OFFLINE
                power == null -> StageKind.LOADING
                power == false -> StageKind.STANDBY
                else -> StageKind.PLAYING
            },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "stage",
        ) { kind ->
            when (kind) {
                StageKind.OFFLINE -> ConnectionCard(vm, s, onReceivers)
                StageKind.LOADING -> LoadingCard()
                StageKind.STANDBY -> StandbyCard(vm, s, zone)
                StageKind.PLAYING -> Stage(vm, s, zone)
            }
        }

        VolumeBlock(vm, s, zone, Modifier.padding(top = 26.dp).alpha(dim))

        SectionTitle(stringResource(R.string.section_sources)) {
            TextAction(
                stringResource(R.string.edit),
                icon = Icons.Rounded.Edit,
                onClickLabel = stringResource(R.string.edit_sources),
                onClick = onEditSources,
            )
        }
        SourceGrid(
            sources = vm.visibleSources(zone),
            selectedId = input,
            enabled = ready,
            nameOf = vm::sourceName,
            modifier = Modifier.alpha(dim),
            onPick = { vm.selectSource(zone, it) },
        )

        if (main) {
            Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    stringResource(R.string.receiver_menu),
                    icon = Icons.Rounded.Tune,
                    enabled = s.mainReady,
                    modifier = Modifier.weight(1f),
                ) { showNavPad = true }
                PillButton(
                    stringResource(R.string.refresh),
                    icon = Icons.Rounded.Refresh,
                    enabled = s.connected,
                ) { vm.client.refreshAll() }
            }
        }
    }

    if (showNavPad) NavPadSheet(vm, onDismiss = { showNavPad = false })
}

private enum class StageKind { OFFLINE, LOADING, STANDBY, PLAYING }

// ---------------------------------------------------------------- header

/** Receiver name (tap to switch), link status, and room for buttons on the right. */
@Composable
fun ReceiverHeader(
    vm: AvrViewModel,
    s: AvrState,
    zone: Zone,
    onReceivers: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val c = Av.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClickLabel = stringResource(R.string.switch_receiver), onClick = onReceivers)
                .padding(vertical = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    vm.activeProfile?.name?.ifBlank { null } ?: stringResource(R.string.default_receiver_name),
                    style = AvType.receiver,
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Rounded.ExpandMore, null, tint = c.muted, modifier = Modifier.padding(top = 4.dp).size(26.dp))
            }
            LinkStatus(s, zone)
        }
        Spacer(Modifier.width(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun LinkStatus(state: AvrState, zone: Zone = Zone.MAIN) {
    val c = Av.colors
    val main = zone == Zone.MAIN
    val power = if (main) state.power else state.zone2Power
    val (color, text) = when (val l = state.link) {
        is Link.Connected -> when (power) {
            true -> c.hue to stringResource(if (main) R.string.status_on else R.string.status_zone2_on)
            false -> c.faint to stringResource(if (main) R.string.status_standby else R.string.status_zone2_off)
            null -> c.muted to stringResource(R.string.status_connected)
        }
        is Link.Connecting -> c.muted to stringResource(R.string.status_connecting)
        is Link.Reconnecting -> c.muted to stringResource(R.string.status_reconnecting, l.inSeconds)
        is Link.Failed -> c.danger to stringResource(R.string.status_unreachable)
        Link.Idle -> c.faint to stringResource(R.string.status_disconnected)
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
        Dot(color)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = c.muted, maxLines = 1)
    }
}

// ---------------------------------------------------------------- volume

/** Readout, mute, and the − bar + row. */
@Composable
fun VolumeBlock(vm: AvrViewModel, s: AvrState, zone: Zone, modifier: Modifier = Modifier) {
    val c = Av.colors
    val main = zone == Zone.MAIN
    val ready = if (main) s.mainReady else s.zone2Ready
    val reported = if (main) s.volume else s.zone2Volume
    val muted = (if (main) s.muted else s.zone2Muted) == true
    val max = if (main) (vm.activeProfile?.maxVolume ?: Catalog.MAIN_VOLUME_ZERO_DB) else Catalog.ZONE2_VOLUME_MAX

    // While dragging we show the finger's value; after release we hold it until the receiver confirms.
    var dragging by remember(zone) { mutableStateOf<Float?>(null) }
    var settling by remember(zone) { mutableStateOf<Int?>(null) }
    var lastSent by remember { mutableLongStateOf(0L) }
    LaunchedEffect(reported, settling) {
        if (settling == null) return@LaunchedEffect
        if (reported == settling) settling = null else {
            delay(1500.milliseconds)
            settling = null
        }
    }
    val shown = dragging ?: settling?.toFloat() ?: reported?.toFloat() ?: 0f
    val readout = if (reported == null) "−−" else volumeReadout(main, shown.roundToInt())
    val volumeLabel = stringResource(R.string.volume)

    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                Text(
                    readout,
                    style = AvType.volume,
                    color = if (muted) c.muted else c.text,
                    modifier = Modifier.alignByBaseline(),
                    maxLines = 1,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (muted) stringResource(R.string.muted) else "dB",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
                    color = if (muted) c.hue else c.muted,
                    modifier = Modifier.alignByBaseline(),
                    maxLines = 1,
                )
            }
            RoundButton(
                icon = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = stringResource(if (muted) R.string.unmute else R.string.mute),
                enabled = ready,
                active = muted,
            ) { vm.toggleMute(zone) }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StepButton(Icons.Rounded.Remove, stringResource(R.string.volume_down), ready) { vm.volumeStep(zone, up = false) }
            LevelBar(
                value = shown.coerceIn(0f, max.toFloat()),
                range = 0f..max.toFloat(),
                enabled = ready,
                muted = muted,
                accessibilityLabel = volumeLabel,
                readout = "$readout dB",
                modifier = Modifier.weight(1f),
                onValueChange = { v ->
                    dragging = v
                    val now = SystemClock.uptimeMillis()
                    if (now - lastSent > 160) {
                        vm.setVolume(zone, v.roundToInt())
                        lastSent = now
                    }
                },
                onValueChangeFinished = {
                    dragging?.let {
                        vm.setVolume(zone, it.roundToInt())
                        settling = it.roundToInt()
                    }
                    dragging = null
                },
            )
            StepButton(Icons.Rounded.Add, stringResource(R.string.volume_up), ready) { vm.volumeStep(zone, up = true) }
        }
    }
}

// ---------------------------------------------------------------- cards that replace the stage

@Composable
private fun CardColumn(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Av.colors.surface)
            .padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

/** The zone is off: one obvious way to turn it on. */
@Composable
fun StandbyCard(vm: AvrViewModel, s: AvrState, zone: Zone) {
    val c = Av.colors
    val press = rememberPress()
    val main = zone == Zone.MAIN
    val lastInput = if (main) s.input else s.zone2Input
    val name = vm.activeProfile?.name?.ifBlank { null } ?: stringResource(R.string.default_receiver_name)
    val turnOn = stringResource(R.string.turn_on)
    CardColumn {
        Box(
            Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(c.raised)
                .clickable(role = Role.Button) { press(); vm.togglePower(zone) }
                .semantics { contentDescription = turnOn },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PowerSettingsNew, null, tint = c.muted, modifier = Modifier.size(38.dp))
        }
        Text(
            if (main) stringResource(R.string.standby_title, name) else stringResource(R.string.zone2_off_title),
            style = AvType.standby,
            color = c.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 18.dp),
        )
        if (lastInput != null) {
            Text(
                stringResource(R.string.last_source, vm.sourceName(lastInput)),
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        PillButton(
            turnOn,
            icon = Icons.Rounded.PowerSettingsNew,
            style = PillStyle.INVERSE,
            height = 56.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
        ) { vm.togglePower(zone) }
    }
}

/** Connected, waiting for the first answers. */
@Composable
private fun LoadingCard() {
    val c = Av.colors
    CardColumn {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
            CircularProgressIndicator(color = c.hue, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.reading_state), style = MaterialTheme.typography.bodyLarge, color = c.muted)
        }
    }
}

/** Not connected: say why, and offer what can fix it. */
@Composable
fun ConnectionCard(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit) {
    val c = Av.colors
    val profile = vm.activeProfile
    val (title, body) = when (val l = s.link) {
        is Link.Connecting -> stringResource(R.string.conn_connecting_title) to stringResource(R.string.conn_connecting_body, profile?.host.orEmpty())
        is Link.Reconnecting -> stringResource(R.string.conn_lost_title) to stringResource(R.string.conn_retrying_body, l.inSeconds)
        is Link.Failed -> stringResource(R.string.conn_failed_title) to stringResource(R.string.conn_failed_body, profile?.host.orEmpty())
        else -> stringResource(R.string.conn_idle_title) to stringResource(R.string.conn_idle_body)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(c.surface)
            .padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (s.link is Link.Connecting) {
                CircularProgressIndicator(color = c.hue, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
            }
            Text(title, style = AvType.standby, color = c.text)
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = c.muted, modifier = Modifier.padding(top = 6.dp))
        FlowRow(
            Modifier.padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PillButton(
                stringResource(R.string.retry_now),
                style = PillStyle.INVERSE,
                enabled = s.link !is Link.Connecting,
            ) { vm.reconnect() }
            if (profile?.mac?.isNotBlank() == true) {
                PillButton(stringResource(R.string.wake_up), icon = Icons.Rounded.PowerSettingsNew, style = PillStyle.RAISED) { vm.wakeOnLan() }
            }
        }
        TextAction(stringResource(R.string.switch_receiver), modifier = Modifier.padding(top = 10.dp), onClick = onReceivers)
    }
}
