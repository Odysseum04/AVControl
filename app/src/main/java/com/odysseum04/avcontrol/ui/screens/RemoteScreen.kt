package com.odysseum04.avcontrol.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.Link
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PowerButton
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.components.Section
import com.odysseum04.avcontrol.ui.components.Segmented
import com.odysseum04.avcontrol.ui.components.SourceGrid
import com.odysseum04.avcontrol.ui.components.StepButton
import com.odysseum04.avcontrol.ui.components.VfdWindow
import com.odysseum04.avcontrol.ui.components.VolumeKnob
import com.odysseum04.avcontrol.ui.theme.Hifi
import com.odysseum04.avcontrol.ui.theme.vfdStyle
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun RemoteScreen(
    vm: AvrViewModel,
    s: AvrState,
    onEditSources: () -> Unit,
    onReceivers: () -> Unit,
) {
    val zone = vm.zone
    var showNavPad by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Segmented(
            options = listOf(stringResource(R.string.zone_main), stringResource(R.string.zone_2)),
            selected = zone.ordinal,
            onSelect = { vm.zone = Zone.entries[it] },
        )

        if (!s.connected) ConnectionPanel(vm, s, onReceivers)

        Faceplate(vm, s, zone)

        val ready = if (zone == Zone.MAIN) s.mainReady else s.zone2Ready
        val currentInput = if (zone == Zone.MAIN) s.input else s.zone2Input

        // What is playing comes first; the source list is for changing it.
        if (Catalog.isTuner(currentInput)) TunerPanel(vm, s, ready)
        if (Catalog.transportFor(currentInput) != null && zone == Zone.MAIN) NowPlayingPanel(vm, s, ready)

        Section(
            title = stringResource(R.string.section_source),
            trailing = {
                RoundButton(Icons.Rounded.Edit, stringResource(R.string.edit_sources), enabled = true, size = 36.dp, onClick = onEditSources)
            },
        ) {
            SourceGrid(
                sources = vm.visibleSources(zone),
                selectedId = currentInput,
                enabled = ready,
                nameOf = vm::sourceName,
                onPick = { vm.selectSource(zone, it) },
            )
        }


        if (zone == Zone.MAIN) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    stringResource(R.string.receiver_menu),
                    icon = Icons.Rounded.Gamepad,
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
        Spacer(Modifier.height(8.dp))
    }

    if (showNavPad) NavPadSheet(vm, onDismiss = { showNavPad = false })
}

// ---------------------------------------------------------------- faceplate: display, power, knob

@Composable
private fun Faceplate(vm: AvrViewModel, s: AvrState, zone: Zone) {
    val power = if (zone == Zone.MAIN) s.power else s.zone2Power
    val input = if (zone == Zone.MAIN) s.input else s.zone2Input
    val ready = s.connected && power == true

    FaceplateSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VfdWindow(Modifier.weight(1f)) {
                val headline = when {
                    !s.connected -> "- - -"
                    power == false -> stringResource(R.string.vfd_standby)
                    power == null -> "..."
                    zone == Zone.MAIN -> s.display.ifBlank { input?.let(vm::sourceName)?.uppercase() ?: "" }
                    else -> input?.let(vm::sourceName)?.uppercase().orEmpty()
                }
                Text(
                    headline.ifBlank { " " },
                    style = vfdStyle(22, if (ready || power == false) Hifi.Phosphor else Hifi.Faint),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.height(6.dp))
                val detail = when {
                    !ready -> null
                    zone == Zone.MAIN -> listOfNotNull(
                        input?.let(vm::sourceName),
                        s.listeningMode?.let(Catalog::modeName),
                    ).joinToString("   ")
                    else -> stringResource(R.string.zone_2)
                }
                Text(
                    detail ?: if (power == false) stringResource(R.string.hint_turn_on) else " ",
                    style = MaterialTheme.typography.bodySmall,
                    color = Hifi.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(14.dp))
            PowerButton(
                on = power,
                enabled = s.connected,
                contentDescription = stringResource(if (zone == Zone.MAIN) R.string.power else R.string.power_zone2),
                size = 60.dp,
            ) { vm.togglePower(zone) }
        }

        Spacer(Modifier.height(18.dp))
        VolumeBlock(vm, s, zone)
    }
}

@Composable
fun FaceplateSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF242835), Color(0xFF1B1E27))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.Transparent)), shape)
            .padding(16.dp),
        content = content,
    )
}

/** Knob plus the step / mute row underneath. */
@Composable
fun VolumeBlock(vm: AvrViewModel, s: AvrState, zone: Zone) {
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

    val readout = when {
        reported == null -> "−−"
        main -> Catalog.formatDb(Catalog.volumeToDb(shown.roundToInt()))
        else -> String.format(Locale.US, "%d", Catalog.zone2VolumeToDb(shown.roundToInt()).roundToInt()).replace('-', '−')
    }
    val stepDesc = stringResource(R.string.volume)

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        VolumeKnob(
            value = shown.coerceIn(0f, max.toFloat()),
            range = 0f..max.toFloat(),
            enabled = ready,
            muted = muted,
            readout = readout,
            unitLabel = if (muted) stringResource(R.string.muted) else "dB",
            accessibilityLabel = stepDesc,
            hotFrom = if (main && max > Catalog.MAIN_VOLUME_ZERO_DB) Catalog.MAIN_VOLUME_ZERO_DB.toFloat() else null,
            modifier = Modifier.widthIn(max = 280.dp).fillMaxWidth(0.82f),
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
    }

    Spacer(Modifier.height(14.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(Icons.Rounded.Remove, stringResource(R.string.volume_down), ready) { vm.volumeStep(zone, up = false) }
        RoundButton(
            icon = if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = stringResource(if (muted) R.string.unmute else R.string.mute),
            enabled = ready,
            size = 60.dp,
            active = muted,
            activeColor = Hifi.Coral,
        ) { vm.toggleMute(zone) }
        StepButton(Icons.Rounded.Add, stringResource(R.string.volume_up), ready) { vm.volumeStep(zone, up = true) }
    }
}

// ---------------------------------------------------------------- not connected

@Composable
fun ConnectionPanel(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit) {
    val profile = vm.activeProfile
    Section {
        val (title, body) = when (val l = s.link) {
            is Link.Connecting -> stringResource(R.string.conn_connecting_title) to stringResource(R.string.conn_connecting_body, profile?.host.orEmpty())
            is Link.Reconnecting -> stringResource(R.string.conn_lost_title) to stringResource(R.string.conn_retrying_body, l.inSeconds)
            is Link.Failed -> stringResource(R.string.conn_failed_title) to stringResource(R.string.conn_failed_body, profile?.host.orEmpty())
            else -> stringResource(R.string.conn_idle_title) to stringResource(R.string.conn_idle_body)
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = Hifi.Text)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Hifi.Muted)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(stringResource(R.string.retry_now), emphasis = true, enabled = s.link !is Link.Connecting) { vm.reconnect() }
            AnimatedVisibility(profile?.mac?.isNotBlank() == true) {
                PillButton(stringResource(R.string.wake_up), icon = Icons.Rounded.PowerSettingsNew) { vm.wakeOnLan() }
            }
        }
        Spacer(Modifier.height(4.dp))
        PillButton(stringResource(R.string.switch_receiver), modifier = Modifier.padding(top = 4.dp), onClick = onReceivers)
    }
}
