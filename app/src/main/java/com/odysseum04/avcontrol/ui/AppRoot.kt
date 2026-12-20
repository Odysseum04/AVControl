package com.odysseum04.avcontrol.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrEvent
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Link
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.Dot
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.screens.ConsoleScreen
import com.odysseum04.avcontrol.ui.screens.ReceiversSheet
import com.odysseum04.avcontrol.ui.screens.RemoteScreen
import com.odysseum04.avcontrol.ui.screens.SettingsScreen
import com.odysseum04.avcontrol.ui.screens.SimpleScreen
import com.odysseum04.avcontrol.ui.screens.SoundScreen
import com.odysseum04.avcontrol.ui.screens.SourcesEditorScreen
import com.odysseum04.avcontrol.ui.screens.WelcomeScreen
import com.odysseum04.avcontrol.ui.theme.Hifi

/** Full-screen pages opened on top of the tabs. */
private enum class Page { CONSOLE, SOURCES }

@Composable
fun AppRoot(vm: AvrViewModel) {
    val state by vm.client.state.collectAsStateWithLifecycle()

    if (vm.profiles.isEmpty()) {
        WelcomeScreen(vm)
        return
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var showReceivers by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        vm.client.events.collect { e ->
            when (e) {
                is AvrEvent.Rejected -> snackbar.showSnackbar(resources.getString(R.string.command_rejected, e.code))
            }
        }
    }

    BackHandler(enabled = page != null) { page = null }
    BackHandler(enabled = page == null && tab != 0) { tab = 0 }

    AnimatedContent(
        targetState = page,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
        label = "page",
    ) { current ->
        when (current) {
            Page.CONSOLE -> ConsoleScreen(vm, onBack = { page = null })
            Page.SOURCES -> SourcesEditorScreen(vm, onBack = { page = null })
            null -> Scaffold(
                containerColor = Hifi.Ink,
                snackbarHost = {
                    SnackbarHost(snackbar) { Snackbar(it, containerColor = Hifi.Raised, contentColor = Hifi.Text) }
                },
                topBar = {
                    TopBar(
                        vm = vm,
                        state = state,
                        showSettingsButton = vm.simpleMode,
                        onReceivers = { showReceivers = true },
                        onSettings = { tab = 2 },
                    )
                },
                bottomBar = { if (!vm.simpleMode) BottomTabs(tab) { tab = it } },
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    val effectiveTab = if (vm.simpleMode && tab != 2) -1 else tab
                    when (effectiveTab) {
                        -1 -> SimpleScreen(vm, state, onReceivers = { showReceivers = true })
                        0 -> RemoteScreen(vm, state, onEditSources = { page = Page.SOURCES }, onReceivers = { showReceivers = true })
                        1 -> SoundScreen(vm, state)
                        else -> SettingsScreen(
                            vm = vm,
                            onOpenSources = { page = Page.SOURCES },
                            onOpenConsole = { page = Page.CONSOLE },
                            onClose = if (vm.simpleMode) ({ tab = 0 }) else null,
                        )
                    }
                }
            }
        }
    }

    if (showReceivers) ReceiversSheet(vm, onDismiss = { showReceivers = false })
}

@Composable
private fun TopBar(
    vm: AvrViewModel,
    state: AvrState,
    showSettingsButton: Boolean,
    onReceivers: () -> Unit,
    onSettings: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClickLabel = stringResource(R.string.switch_receiver), onClick = onReceivers)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    vm.activeProfile?.name?.ifBlank { null } ?: stringResource(R.string.default_receiver_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = Hifi.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(Icons.Rounded.ExpandMore, null, tint = Hifi.Muted, modifier = Modifier.size(22.dp))
            }
            LinkStatus(state)
        }
        if (showSettingsButton) {
            Spacer(Modifier.width(8.dp))
            RoundButton(Icons.Rounded.Settings, stringResource(R.string.tab_settings), enabled = true, size = 44.dp, onClick = onSettings)
        }
    }
}

@Composable
fun LinkStatus(state: AvrState) {
    val (color, text) = when (val l = state.link) {
        is Link.Connected -> when (state.power) {
            true -> Hifi.Phosphor to stringResource(R.string.status_on)
            false -> Hifi.Muted to stringResource(R.string.status_standby)
            null -> Hifi.Phosphor to stringResource(R.string.status_connected)
        }
        is Link.Connecting -> Hifi.Coral to stringResource(R.string.status_connecting)
        is Link.Reconnecting -> Hifi.Coral to stringResource(R.string.status_reconnecting, l.inSeconds)
        is Link.Failed -> Hifi.Danger to stringResource(R.string.status_unreachable)
        Link.Idle -> Hifi.Faint to stringResource(R.string.status_disconnected)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color, size = 7.dp)
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Hifi.Muted, maxLines = 1)
    }
}

@Composable
private fun BottomTabs(selected: Int, onSelect: (Int) -> Unit) {
    NavigationBar(containerColor = Hifi.Panel, tonalElevation = 0.dp) {
        val items = listOf(
            Icons.Rounded.SettingsRemote to R.string.tab_remote,
            Icons.Rounded.GraphicEq to R.string.tab_sound,
            Icons.Rounded.Settings to R.string.tab_settings,
        )
        items.forEachIndexed { i, (icon, label) ->
            NavigationBarItem(
                selected = selected == i,
                onClick = { onSelect(i) },
                icon = { Icon(icon, null) },
                label = { Text(stringResource(label), style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Hifi.Phosphor,
                    selectedTextColor = Hifi.Text,
                    indicatorColor = Hifi.PhosphorDim,
                    unselectedIconColor = Hifi.Muted,
                    unselectedTextColor = Hifi.Muted,
                ),
            )
        }
    }
}
