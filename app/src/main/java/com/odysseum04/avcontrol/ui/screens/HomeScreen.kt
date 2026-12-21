package com.odysseum04.avcontrol.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
import com.odysseum04.avcontrol.Moment
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Transport
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.CookieShape
import com.odysseum04.avcontrol.ui.components.MomentGrid
import com.odysseum04.avcontrol.ui.components.MomentStrip
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.PillStyle
import com.odysseum04.avcontrol.ui.components.PowerButton
import com.odysseum04.avcontrol.ui.components.SourceChips
import com.odysseum04.avcontrol.ui.components.StepButton
import com.odysseum04.avcontrol.ui.components.TileState
import com.odysseum04.avcontrol.ui.components.VolumeSlider
import com.odysseum04.avcontrol.ui.components.iconOf
import com.odysseum04.avcontrol.ui.components.tileSummary
import com.odysseum04.avcontrol.ui.components.rememberPress
import com.odysseum04.avcontrol.ui.components.repeatOnHold
import com.odysseum04.avcontrol.ui.modeLabel
import com.odysseum04.avcontrol.ui.splitFrequency
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType
import com.odysseum04.avcontrol.ui.theme.mix

private enum class HomeKind { OFFLINE, LOADING, STANDBY, PLAYING }

/** Sheets that open over the home screen. */
enum class HomeSheet { SOUND, MENU, ROOMS }

/**
 * The remote. When the receiver plays, the name of the moment fills the top, the moments sit under
 * it and the volume stays in a dock at the bottom. Radio and music swap the big title for their
 * own player. In standby the moments become the way to switch on.
 */
@Composable
fun HomeScreen(
    vm: AvrViewModel,
    s: AvrState,
    onSettings: () -> Unit,
    onEditMoment: (String?) -> Unit,
    onReceivers: () -> Unit,
) {
    var sheet by rememberSaveable { mutableStateOf<HomeSheet?>(null) }
    val kind = when {
        !s.connected -> HomeKind.OFFLINE
        s.power == null -> HomeKind.LOADING
        s.power == false -> HomeKind.STANDBY
        else -> HomeKind.PLAYING
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding(),
        ) {
            HomeHeader(vm, s, onReceivers)
            AnimatedContent(
                targetState = kind,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(140)) },
                label = "home",
            ) { k ->
                when (k) {
                    HomeKind.OFFLINE -> OfflineView(vm, s, onReceivers)
                    HomeKind.LOADING -> LoadingView()
                    HomeKind.STANDBY -> StandbyView(vm, s, onEditMoment)
                    HomeKind.PLAYING -> PlayingView(vm, s, onEditMoment, onSound = { sheet = HomeSheet.SOUND })
                }
            }
            // Room for the dock or the footer, which float over the end of the page.
            Spacer(Modifier.navigationBarsPadding().height(if (kind == HomeKind.PLAYING) 168.dp else 88.dp))
        }

        if (kind == HomeKind.PLAYING) {
            Dock(vm, s, Modifier.align(Alignment.BottomCenter), onSheet = { sheet = it }, onSettings = onSettings)
        } else {
            Footer(
                Modifier.align(Alignment.BottomCenter),
                onRooms = if (kind == HomeKind.STANDBY) ({ sheet = HomeSheet.ROOMS }) else null,
                onSettings = onSettings,
            )
        }
    }

    when (sheet) {
        HomeSheet.SOUND -> SoundSheet(vm, s, onDismiss = { sheet = null })
        HomeSheet.MENU -> MenuSheet(vm, s, onDismiss = { sheet = null })
        HomeSheet.ROOMS -> RoomsSheet(vm, s, onDismiss = { sheet = null })
        null -> {}
    }
}

// ---------------------------------------------------------------- header

/** Room (the receiver's name, tap to switch), how it is doing, and the power button. */
@Composable
internal fun HomeHeader(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit, extra: @Composable RowScope.() -> Unit = {}) {
    val c = Av.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp),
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
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Rounded.ExpandMore, null, tint = c.text, modifier = Modifier.size(22.dp))
            }
            Text(
                statusLine(s),
                style = MaterialTheme.typography.bodySmall,
                color = if (s.link is Link.Failed) c.danger else c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            extra()
            PowerButton(on = s.power, enabled = s.connected, contentDescription = stringResource(R.string.power)) {
                vm.togglePower(Zone.MAIN)
            }
        }
    }
}

@Composable
private fun statusLine(s: AvrState): String = when (val l = s.link) {
    is Link.Connected -> when (s.power) {
        true -> stringResource(if (s.zone2Power == true) R.string.home_status_on_zone2 else R.string.home_status_on)
        false -> stringResource(if (s.zone2Power == true) R.string.home_status_standby_zone2 else R.string.status_standby)
        null -> stringResource(R.string.status_connected)
    }
    is Link.Connecting -> stringResource(R.string.status_connecting)
    is Link.Reconnecting -> stringResource(R.string.status_reconnecting, l.inSeconds)
    is Link.Failed -> stringResource(R.string.status_unreachable)
    Link.Idle -> stringResource(R.string.status_disconnected)
}

// ---------------------------------------------------------------- playing

@Composable
private fun PlayingView(vm: AvrViewModel, s: AvrState, onEditMoment: (String?) -> Unit, onSound: () -> Unit) {
    val current = vm.currentMoment(s)
    val input = s.input
    Column(Modifier.fillMaxWidth()) {
        val player = Catalog.isTuner(input) || Catalog.transportFor(input) != null
        if (player) {
            if (vm.moments.isNotEmpty()) {
                MomentStrip(vm.moments, current?.id, vm.startingMomentId, Modifier.padding(top = 16.dp)) { vm.startMoment(it) }
            }
            if (Catalog.isTuner(input)) RadioPanel(vm, s) else MusicPanel(vm, s)
            Spacer(Modifier.height(28.dp))
        } else {
            Hero(vm, s, current, onSound)
            MomentGrid(
                moments = vm.moments,
                stateOf = {
                    when (it.id) {
                        vm.startingMomentId -> TileState.STARTING
                        current?.id -> TileState.ACTIVE
                        else -> TileState.IDLE
                    }
                },
                summaryOf = { m, large -> tileSummary(vm, m, large) },
                modifier = Modifier.padding(top = 20.dp),
                onStart = { vm.startMoment(it) },
                onEdit = { onEditMoment(it.id) },
            )
            CreateMomentLink { onEditMoment(null) }
        }
        AllSources(vm, s)
    }
}

/** The name of the moment (or of the source) as large as it fits, then what plays and how. */
@Composable
private fun Hero(vm: AvrViewModel, s: AvrState, current: Moment?, onSound: () -> Unit) {
    val c = Av.colors
    val input = s.input
    val title = current?.name ?: input?.let(vm::sourceName) ?: "—"
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
        Text(
            title,
            style = AvType.hero,
            color = c.deep,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 44.sp, maxFontSize = AvType.hero.fontSize, stepSize = 4.sp),
            modifier = Modifier.semantics { heading() },
        )
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (current != null && input != null) {
                MetaPill(iconOf(input), vm.sourceName(input))
            }
            s.listeningMode?.let { mode ->
                MetaPill(
                    Icons.Rounded.SurroundSound,
                    modeLabel(mode),
                    modifier = Modifier.weight(1f, fill = false),
                    onClickLabel = stringResource(R.string.dock_sound),
                    onClick = onSound,
                )
            }
        }
    }
}

@Composable
private fun MetaPill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Av.colors
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(c.tint)
            .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 10.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.deep, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = c.deep,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (onClick != null) Icon(Icons.Rounded.ExpandMore, null, tint = c.deep, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CreateMomentLink(onClick: () -> Unit) {
    val c = Av.colors
    Row(
        Modifier
            .padding(start = 14.dp, top = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Add, null, tint = c.hue, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.create_moment), style = MaterialTheme.typography.labelLarge, color = c.hue)
    }
}

/** Every visible input, for when no moment fits. */
@Composable
private fun AllSources(vm: AvrViewModel, s: AvrState) {
    Text(
        stringResource(R.string.all_sources),
        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
        color = Av.colors.muted,
        modifier = Modifier.padding(start = 20.dp, top = 8.dp).semantics { heading() },
    )
    SourceChips(
        sources = vm.visibleSources(Zone.MAIN),
        selectedId = s.input,
        enabled = s.mainReady,
        nameOf = vm::sourceName,
        modifier = Modifier.padding(top = 10.dp),
    ) { vm.selectSource(Zone.MAIN, it) }
}

// ---------------------------------------------------------------- music

/** Network, USB and Bluetooth: the track as the title, its details, and the transport. */
@Composable
private fun MusicPanel(vm: AvrViewModel, s: AvrState) {
    val c = Av.colors
    val input = s.input
    val transport = Catalog.transportFor(input) ?: return
    val bluetooth = transport == Transport.BLUETOOTH
    val ready = s.mainReady
    val art = if (c.isDark) mix(c.hue, c.bg, 0.55f) else mix(c.hue, Color.White, 0.6f)

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.padding(top = 30.dp).size(236.dp).clip(CookieShape).background(art),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (bluetooth) Icons.Rounded.Bluetooth else Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(84.dp))
        }
        val title = if (bluetooth) input?.let(vm::sourceName) else (s.mediaTitle ?: s.display).ifBlank { null }
        Text(
            title ?: stringResource(R.string.nothing_playing),
            style = AvType.track,
            color = if (title != null) c.deep else c.muted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = AvType.track.fontSize, stepSize = 2.sp),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 26.dp),
        )
        val sub = if (bluetooth) stringResource(R.string.bluetooth_hint)
        else listOfNotNull(s.mediaArtist, s.mediaAlbum).filter { it.isNotBlank() }.joinToString(", ")
        if (sub.isNotEmpty()) {
            Text(
                sub,
                style = MaterialTheme.typography.bodyLarge,
                color = c.muted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp),
            )
        }
        val details = listOfNotNull(
            input?.let(vm::sourceName)?.takeIf { !bluetooth },
            listOfNotNull(s.mediaFormat, s.mediaBitrate).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null },
            s.listeningMode?.let { modeLabel(it) },
        )
        if (details.isNotEmpty()) {
            FlowRow(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                details.forEach { d ->
                    Box(Modifier.height(28.dp).clip(RoundedCornerShape(8.dp)).background(c.tint).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                        Text(d, style = MaterialTheme.typography.labelMedium, color = c.deep, maxLines = 1)
                    }
                }
            }
        }

        // The receiver does not report whether it plays, so the middle button remembers what it sent.
        var playing by remember(input) { mutableStateOf(true) }
        val press = rememberPress()
        Row(
            Modifier.padding(top = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransportButton(Icons.Rounded.SkipPrevious, stringResource(R.string.previous), ready, big = false) { vm.client.transport { it.previous } }
            TransportButton(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (playing) R.string.pause else R.string.play),
                ready,
                big = true,
            ) {
                press()
                if (playing) vm.client.transport { it.pause } else vm.client.transport { it.play }
                playing = !playing
            }
            TransportButton(Icons.Rounded.SkipNext, stringResource(R.string.next), ready, big = false) { vm.client.transport { it.next } }
        }
    }
}

@Composable
private fun TransportButton(icon: ImageVector, description: String, enabled: Boolean, big: Boolean, onClick: () -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    val shape = RoundedCornerShape(if (big) 36.dp else 24.dp)
    Box(
        Modifier
            .size(if (big) 120.dp else 72.dp, if (big) 72.dp else 64.dp)
            .clip(shape)
            .background(if (big) (if (enabled) c.hue else c.raised) else c.tint)
            .clickable(enabled = enabled, role = Role.Button) { if (!big) press(); onClick() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            null,
            tint = when {
                !enabled -> c.faint
                big -> c.onHue
                else -> c.deep
            },
            modifier = Modifier.size(if (big) 36.dp else 30.dp),
        )
    }
}

// ---------------------------------------------------------------- radio

/** Tuner: the frequency as the title, the station, tuning buttons and the nine presets of a bank. */
@Composable
private fun RadioPanel(vm: AvrViewModel, s: AvrState) {
    val c = Av.colors
    val ready = s.mainReady
    val isFm = (s.tunerBand ?: "FM") == "FM"
    val freq = splitFrequency(s.tunerFreqText)
    val presetKey = if (s.tunerPresetClass != null && s.tunerPresetNumber != null) {
        Catalog.tunerPresetKey(s.tunerPresetClass, s.tunerPresetNumber)
    } else null

    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 22.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                freq?.first ?: "−−,−−",
                style = AvType.hero,
                color = c.deep,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 56.sp, maxFontSize = AvType.hero.fontSize, stepSize = 4.sp),
                modifier = Modifier.weight(1f, fill = false).alignByBaseline().semantics { heading() },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                freq?.second ?: if (isFm) "MHz" else "kHz",
                style = MaterialTheme.typography.titleLarge,
                color = c.deep,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // The preset goes under the station when both do not fit on one line.
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    s.tunerStationName?.trim()?.ifBlank { null } ?: stringResource(if (isFm) R.string.band_fm else R.string.band_am),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline(),
                )
                if (presetKey != null) {
                    Text(
                        stringResource(R.string.preset_named, presetKey),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = c.muted,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            BandToggle(isFm, ready) { vm.client.setTunerBand(fm = it) }
        }
    }

    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp).height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val tune = stringResource(R.string.tuning)
        val preset = stringResource(R.string.preset)
        TuneButton(Modifier.weight(1f), RoundedCornerShape(28.dp, 8.dp, 8.dp, 28.dp), stringResource(R.string.tune_down), ready, vm.client::tunerFrequencyDown) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = it, modifier = Modifier.size(26.dp))
                TuneLabel(tune, it)
            }
        }
        TuneButton(Modifier.weight(1f), RoundedCornerShape(8.dp), stringResource(R.string.preset_previous), ready, vm.client::tunerPresetDown) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.KeyboardDoubleArrowLeft, null, tint = it, modifier = Modifier.size(24.dp))
                TuneLabel(preset, it)
            }
        }
        TuneButton(Modifier.weight(1f), RoundedCornerShape(8.dp), stringResource(R.string.preset_next), ready, vm.client::tunerPresetUp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.KeyboardDoubleArrowRight, null, tint = it, modifier = Modifier.size(24.dp))
                TuneLabel(preset, it)
            }
        }
        TuneButton(Modifier.weight(1f), RoundedCornerShape(8.dp, 28.dp, 28.dp, 8.dp), stringResource(R.string.tune_up), ready, vm.client::tunerFrequencyUp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TuneLabel(tune, it)
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = it, modifier = Modifier.size(26.dp))
            }
        }
    }

    PresetGrid(vm, s, ready)
}

@Composable
private fun TuneLabel(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
    )
}

@Composable
private fun TuneButton(
    modifier: Modifier,
    shape: RoundedCornerShape,
    description: String,
    enabled: Boolean,
    onStep: () -> Unit,
    content: @Composable (Color) -> Unit,
) {
    val c = Av.colors
    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(c.tint)
            .repeatOnHold(enabled, description, onStep)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        content(if (enabled) c.deep else c.faint)
    }
}

@Composable
private fun BandToggle(isFm: Boolean, enabled: Boolean, onSelect: (Boolean) -> Unit) {
    val c = Av.colors
    val press = rememberPress()
    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(c.tint).padding(3.dp)) {
        listOf(true to stringResource(R.string.band_fm), false to stringResource(R.string.band_am)).forEach { (fm, label) ->
            val on = fm == isFm
            val bg by animateColorAsState(if (on && enabled) c.hue else Color.Transparent, label = "band")
            Box(
                Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(bg)
                    .selectable(selected = on, enabled = enabled, role = Role.RadioButton) { press(); onSelect(fm) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                    color = when {
                        !enabled -> c.faint
                        on -> c.onHue
                        else -> c.deep
                    },
                )
            }
        }
    }
}

/** Bank A–G, then its nine presets with the names the receiver gave them. */
@Composable
private fun PresetGrid(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val c = Av.colors
    val press = rememberPress()
    var bank by remember(s.tunerPresetClass) { mutableStateOf(s.tunerPresetClass ?: Catalog.tunerClasses.first()) }

    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.preset_bank),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = c.muted,
            modifier = Modifier.padding(end = 12.dp),
        )
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Catalog.tunerClasses.forEach { b ->
                val on = b == bank
                Box(
                    Modifier
                        .weight(1f, fill = false)
                        .widthIn(max = 36.dp)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(if (on) c.deep else Color.Transparent)
                        .then(if (!on) Modifier.border(1.5.dp, c.line, CircleShape) else Modifier)
                        .selectable(selected = on, role = Role.Tab) { bank = b },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(b, style = MaterialTheme.typography.labelLarge, color = if (on) c.bg else c.deep)
                }
            }
        }
    }

    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Catalog.tunerPresetNumbers.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { num ->
                    val key = Catalog.tunerPresetKey(bank, num)
                    val current = s.tunerPresetClass == bank && s.tunerPresetNumber == num
                    val name = s.tunerPresetNames[key]?.trim().orEmpty()
                    val shape = RoundedCornerShape(18.dp)
                    Row(
                        Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(shape)
                            .background(if (current) c.hue else c.surface)
                            .then(if (!current) Modifier.border(1.5.dp, c.line, shape) else Modifier)
                            .selectable(selected = current, enabled = enabled, role = Role.RadioButton) {
                                press()
                                vm.client.selectTunerPreset(bank, num)
                            }
                            .semantics { contentDescription = listOf(key, name).filter { it.isNotEmpty() }.joinToString(", ") }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            num.trimStart('0'),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (current) c.onHue.copy(alpha = 0.75f) else c.muted,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            name.ifEmpty { "—" },
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                current -> c.onHue
                                name.isEmpty() || !enabled -> c.muted
                                else -> c.deep
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 15.sp, stepSize = 0.5.sp),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- standby, offline, loading

/** Standby: every moment switches the receiver on and sets it up in one tap. */
@Composable
private fun StandbyView(vm: AvrViewModel, s: AvrState, onEditMoment: (String?) -> Unit) {
    val c = Av.colors
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp)) {
            Text(
                stringResource(R.string.standby_headline),
                style = AvType.heroSmall,
                color = c.deep,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(if (vm.moments.isEmpty()) R.string.standby_body_empty else R.string.standby_body),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp),
                color = c.muted,
                modifier = Modifier.padding(top = 12.dp).widthIn(max = 340.dp),
            )
        }
        MomentGrid(
            moments = vm.moments,
            stateOf = { if (it.id == vm.startingMomentId) TileState.STARTING else TileState.START },
            summaryOf = { m, large -> tileSummary(vm, m, large) },
            modifier = Modifier.padding(top = 20.dp),
            enabled = s.connected,
            onStart = { vm.startMoment(it) },
            onEdit = { onEditMoment(it.id) },
        )
        PillButton(
            stringResource(R.string.turn_on_no_moment),
            icon = Icons.Rounded.PowerSettingsNew,
            style = PillStyle.HUE,
            height = 72.dp,
            enabled = s.connected,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp),
        ) { vm.togglePower(Zone.MAIN) }
    }
}

/** Not connected: say why, and offer what can fix it. */
@Composable
internal fun OfflineView(vm: AvrViewModel, s: AvrState, onReceivers: () -> Unit) {
    if (!vm.networkAllowed) {
        NetworkAccessNotice(vm, Modifier.padding(start = 20.dp, end = 20.dp, top = 30.dp))
        return
    }
    val c = Av.colors
    val profile = vm.activeProfile
    val (title, body) = when (val l = s.link) {
        is Link.Connecting -> stringResource(R.string.conn_connecting_title) to stringResource(R.string.conn_connecting_body, profile?.host.orEmpty())
        is Link.Reconnecting -> stringResource(R.string.conn_lost_title) to stringResource(R.string.conn_retrying_body, l.inSeconds)
        is Link.Failed -> stringResource(R.string.conn_failed_title) to stringResource(R.string.conn_failed_body, profile?.host.orEmpty())
        else -> stringResource(R.string.conn_idle_title) to stringResource(R.string.conn_idle_body)
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 30.dp)) {
        if (s.link is Link.Connecting) {
            CircularProgressIndicator(color = c.hue, strokeWidth = 3.dp, modifier = Modifier.padding(bottom = 18.dp).size(28.dp))
        }
        Text(title, style = AvType.page, color = c.deep, modifier = Modifier.semantics { heading() })
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 24.sp),
            color = c.muted,
            modifier = Modifier.padding(top = 12.dp).widthIn(max = 340.dp),
        )
        PillButton(
            stringResource(R.string.retry_now),
            style = PillStyle.HUE,
            height = 64.dp,
            enabled = s.link !is Link.Connecting,
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
        ) { vm.reconnect() }
        if (profile?.mac?.isNotBlank() == true) {
            PillButton(
                stringResource(R.string.wake_up),
                icon = Icons.Rounded.PowerSettingsNew,
                style = PillStyle.RAISED,
                height = 56.dp,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            ) { vm.wakeOnLan() }
        }
        PillButton(
            stringResource(R.string.switch_receiver),
            height = 56.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            onClick = onReceivers,
        )
    }
}

@Composable
internal fun LoadingView() {
    val c = Av.colors
    Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 36.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(color = c.hue, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(R.string.reading_state), style = MaterialTheme.typography.bodyLarge, color = c.muted)
    }
}

/** Links at the foot of the screens without a dock. */
@Composable
private fun Footer(modifier: Modifier, onRooms: (() -> Unit)?, onSettings: () -> Unit) {
    val c = Av.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(c.bg)
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
    ) {
        if (onRooms != null) FooterLink(Icons.Rounded.Weekend, stringResource(R.string.rooms), onRooms)
        FooterLink(Icons.Rounded.Settings, stringResource(R.string.tab_settings), onSettings)
    }
}

@Composable
private fun FooterLink(icon: ImageVector, text: String, onClick: () -> Unit) {
    val c = Av.colors
    Row(
        Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = c.deep, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = c.deep)
    }
}

// ---------------------------------------------------------------- dock

/** Volume within thumb's reach, and the five things one opens from the remote. */
@Composable
private fun Dock(vm: AvrViewModel, s: AvrState, modifier: Modifier, onSheet: (HomeSheet) -> Unit, onSettings: () -> Unit) {
    val c = Av.colors
    val ready = s.mainReady
    val muted = s.muted == true
    val shape = RoundedCornerShape(32.dp)
    Column(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
            .shadow(18.dp, shape, ambientColor = c.deep.copy(alpha = 0.25f), spotColor = c.deep.copy(alpha = 0.3f))
            .clip(shape)
            .background(c.surface)
            .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val stepShape = RoundedCornerShape(20.dp)
            StepButton(Icons.Rounded.Remove, stringResource(R.string.volume_down), ready, size = 48.dp, height = 56.dp, shape = stepShape) {
                vm.volumeStep(Zone.MAIN, up = false)
            }
            VolumeSlider(vm, s, Zone.MAIN, Modifier.weight(1f))
            StepButton(Icons.Rounded.Add, stringResource(R.string.volume_up), ready, size = 48.dp, height = 56.dp, shape = stepShape) {
                vm.volumeStep(Zone.MAIN, up = true)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            val m = Modifier.weight(1f)
            DockAction(Icons.AutoMirrored.Rounded.VolumeOff, stringResource(R.string.dock_mute), m, enabled = ready, toggled = muted) { vm.toggleMute(Zone.MAIN) }
            DockAction(Icons.Rounded.GraphicEq, stringResource(R.string.dock_sound), m) { onSheet(HomeSheet.SOUND) }
            DockAction(Icons.Rounded.SettingsRemote, stringResource(R.string.dock_menu), m, enabled = ready) { onSheet(HomeSheet.MENU) }
            DockAction(Icons.Rounded.Weekend, stringResource(R.string.rooms), m) { onSheet(HomeSheet.ROOMS) }
            DockAction(Icons.Rounded.Settings, stringResource(R.string.tab_settings), m, onClick = onSettings)
        }
    }
}

@Composable
private fun DockAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    enabled: Boolean = true,
    toggled: Boolean? = null,
    onClick: () -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val on = toggled == true && enabled
    val pill by animateColorAsState(if (on) c.hue else Color.Transparent, label = "dockPill")
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (toggled != null) Modifier.toggleable(value = toggled, enabled = enabled, role = Role.Switch) { press(); onClick() }
                else Modifier.clickable(enabled = enabled, role = Role.Button) { press(); onClick() },
            )
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(width = 48.dp, height = 28.dp).clip(CircleShape).background(pill), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                null,
                tint = when {
                    !enabled -> c.faint
                    on -> c.onHue
                    else -> c.muted
                },
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                !enabled -> c.faint
                on -> c.deep
                else -> c.muted
            },
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize, stepSize = 0.5.sp),
            modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
        )
    }
}
