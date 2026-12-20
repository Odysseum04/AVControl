package com.odysseum04.avcontrol.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.odysseum04.avcontrol.AvrEvent
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.components.familyOf
import com.odysseum04.avcontrol.ui.screens.ConsoleScreen
import com.odysseum04.avcontrol.ui.screens.ReceiversSheet
import com.odysseum04.avcontrol.ui.screens.RemoteScreen
import com.odysseum04.avcontrol.ui.screens.SettingsScreen
import com.odysseum04.avcontrol.ui.screens.SimpleScreen
import com.odysseum04.avcontrol.ui.screens.SoundScreen
import com.odysseum04.avcontrol.ui.screens.SourcesEditorScreen
import com.odysseum04.avcontrol.ui.screens.WelcomeScreen
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvTheme
import com.odysseum04.avcontrol.ui.theme.Family

/** Full-screen pages opened on top of the tabs. */
private enum class Page { CONSOLE, SOURCES }

private const val TAB_REMOTE = 0
private const val TAB_SOUND = 1
private const val TAB_SETTINGS = 2

@Composable
fun AppRoot(vm: AvrViewModel) {
    val state by vm.client.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(TAB_REMOTE) }
    val dark = when (vm.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val family = when {
        vm.profiles.isEmpty() -> Family.SCREEN
        // The Sound tab and simple mode only ever act on the main zone.
        vm.simpleMode || tab == TAB_SOUND -> playingFamily(state, Zone.MAIN)
        else -> playingFamily(state, vm.zone)
    }

    AvTheme(dark = dark, family = family) {
        if (vm.profiles.isEmpty()) {
            WelcomeScreen(vm)
        } else {
            Tabs(vm, state, tab) { tab = it }
        }
    }
}

/** The hue follows what the zone plays; grey while it is off or unreachable. */
private fun playingFamily(s: AvrState, zone: Zone): Family {
    val main = zone == Zone.MAIN
    val ready = if (main) s.mainReady else s.zone2Ready
    return if (ready) familyOf(if (main) s.input else s.zone2Input) else Family.NONE
}

@Composable
private fun Tabs(vm: AvrViewModel, state: AvrState, tab: Int, onTab: (Int) -> Unit) {
    val c = Av.colors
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
    BackHandler(enabled = page == null && tab != TAB_REMOTE) { onTab(TAB_REMOTE) }

    AnimatedContent(
        targetState = page,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
        label = "page",
    ) { current ->
        when (current) {
            Page.CONSOLE -> ConsoleScreen(vm, onBack = { page = null })
            Page.SOURCES -> SourcesEditorScreen(vm, onBack = { page = null })
            null -> Scaffold(
                containerColor = c.bg,
                snackbarHost = {
                    SnackbarHost(snackbar) { Snackbar(it, containerColor = c.text, contentColor = c.bg, shape = CircleShape) }
                },
                bottomBar = { if (!vm.simpleMode) BottomTabs(tab, onTab) },
            ) { pad ->
                Box(Modifier.padding(pad).fillMaxSize()) {
                    val effectiveTab = if (vm.simpleMode && tab != TAB_SETTINGS) -1 else tab
                    when (effectiveTab) {
                        -1 -> SimpleScreen(vm, state, onReceivers = { showReceivers = true }, onSettings = { onTab(TAB_SETTINGS) })
                        TAB_REMOTE -> RemoteScreen(vm, state, onEditSources = { page = Page.SOURCES }, onReceivers = { showReceivers = true })
                        TAB_SOUND -> SoundScreen(vm, state)
                        else -> SettingsScreen(
                            vm = vm,
                            onOpenSources = { page = Page.SOURCES },
                            onOpenConsole = { page = Page.CONSOLE },
                            onClose = if (vm.simpleMode) ({ onTab(TAB_REMOTE) }) else null,
                        )
                    }
                }
            }
        }
    }

    if (showReceivers) ReceiversSheet(vm, onDismiss = { showReceivers = false })
}

@Composable
private fun BottomTabs(selected: Int, onSelect: (Int) -> Unit) {
    val c = Av.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .drawBehind { drawLine(c.line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .navigationBarsPadding()
            .padding(top = 10.dp, bottom = 12.dp)
            .selectableGroup(),
    ) {
        listOf(
            Triple(TAB_REMOTE, Icons.Rounded.SettingsRemote, R.string.tab_remote),
            Triple(TAB_SOUND, Icons.Rounded.GraphicEq, R.string.tab_sound),
            Triple(TAB_SETTINGS, Icons.Rounded.Settings, R.string.tab_settings),
        ).forEach { (index, icon, label) ->
            TabItem(icon, stringResource(label), selected == index, Modifier.weight(1f)) { onSelect(index) }
        }
    }
}

@Composable
private fun TabItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Av.colors
    val pill by animateColorAsState(if (selected) c.tint2 else Color.Transparent, label = "tabPill")
    Column(
        modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(width = 64.dp, height = 32.dp).clip(CircleShape).background(pill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (selected) c.hue else c.muted, modifier = Modifier.size(24.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) c.text else c.muted,
            modifier = Modifier.height(18.dp),
        )
    }
}
