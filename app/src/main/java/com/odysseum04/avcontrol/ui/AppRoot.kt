package com.odysseum04.avcontrol.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.odysseum04.avcontrol.AvrEvent
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.MomentColor
import com.odysseum04.avcontrol.MomentOutcome
import com.odysseum04.avcontrol.MomentPart
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.screens.AboutScreen
import com.odysseum04.avcontrol.ui.screens.ConsoleScreen
import com.odysseum04.avcontrol.ui.screens.HomeScreen
import com.odysseum04.avcontrol.ui.screens.License
import com.odysseum04.avcontrol.ui.screens.LicenseScreen
import com.odysseum04.avcontrol.ui.screens.MomentEditorScreen
import com.odysseum04.avcontrol.ui.screens.MomentsScreen
import com.odysseum04.avcontrol.ui.screens.ReceiversSheet
import com.odysseum04.avcontrol.ui.screens.SettingsScreen
import com.odysseum04.avcontrol.ui.screens.SimpleScreen
import com.odysseum04.avcontrol.ui.screens.SourcesEditorScreen
import com.odysseum04.avcontrol.ui.screens.WelcomeScreen
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvTheme
import kotlinx.coroutines.flow.collectLatest

/** Pages opened over the home screen, kept as a stack so that Back retraces the way in. */
private object Route {
    const val SETTINGS = "settings"
    const val SOURCES = "sources"
    const val CONSOLE = "console"
    const val MOMENTS = "moments"
    const val ABOUT = "about"
    const val LICENSE = "license:"
    const val EDIT = "edit:"

    fun edit(momentId: String?) = EDIT + momentId.orEmpty()
    fun license(license: License) = LICENSE + license.name
}

private val StackSaver = listSaver<SnapshotStateList<String>, String>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

@Composable
fun AppRoot(vm: AvrViewModel) {
    val state by vm.client.state.collectAsStateWithLifecycle()
    val dark = when (vm.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    AvTheme(dark = dark, color = appColor(vm, state)) {
        if (vm.profiles.isEmpty()) WelcomeScreen(vm) else Pages(vm, state)
    }
}

/** The app wears the colour of the moment in progress; graphite while the receiver sleeps or is away. */
private fun appColor(vm: AvrViewModel, s: AvrState): MomentColor = when {
    vm.profiles.isEmpty() -> MomentColor.INDIGO
    !s.mainReady -> MomentColor.GRAPHITE
    else -> vm.currentMoment(s)?.color ?: MomentColor.INDIGO
}

@Composable
private fun Pages(vm: AvrViewModel, state: AvrState) {
    val c = Av.colors
    val stack = rememberSaveable(saver = StackSaver) { mutableStateListOf() }
    val route = stack.lastOrNull()
    var showReceivers by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current

    // Only the latest news matters: a new message replaces the one on screen.
    LaunchedEffect(Unit) {
        vm.client.events.collectLatest { e ->
            when (e) {
                is AvrEvent.Rejected -> snackbar.showSnackbar(
                    if (e.command.endsWith("FN")) resources.getString(R.string.input_rejected, vm.sourceName(e.command.removeSuffix("FN")))
                    else resources.getString(R.string.command_rejected, e.code)
                )
            }
        }
    }
    LaunchedEffect(Unit) {
        vm.momentProblems.collectLatest { (moment, outcome) ->
            val (text, action) = when (outcome) {
                is MomentOutcome.InputRefused ->
                    resources.getString(R.string.moment_input_refused, vm.sourceName(outcome.input), moment.name) to resources.getString(R.string.moment_change_source)
                MomentOutcome.NoAnswer -> resources.getString(R.string.moment_no_answer, moment.name) to resources.getString(R.string.retry_now)
                is MomentOutcome.Started -> resources.getString(
                    if (MomentPart.LISTENING_MODE in outcome.refused) R.string.moment_mode_refused else R.string.moment_zone2_refused,
                    moment.name,
                ) to null
            }
            if (snackbar.showSnackbar(text, action, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                if (outcome is MomentOutcome.InputRefused) stack.add(Route.edit(moment.id)) else vm.startMoment(moment)
            }
        }
    }

    val open: (String) -> Unit = { stack.add(it) }
    val back: () -> Unit = { stack.removeLastOrNull() }
    BackHandler(enabled = stack.isNotEmpty(), onBack = back)

    Box(Modifier.fillMaxSize().background(c.bg)) {
        AnimatedContent(
            targetState = route,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "page",
        ) { r ->
            Box(Modifier.fillMaxSize().background(c.bg)) {
                when {
                    r == null && vm.simpleMode -> SimpleScreen(
                        vm,
                        state,
                        onReceivers = { showReceivers = true },
                        onSettings = { open(Route.SETTINGS) },
                    )
                    r == null -> HomeScreen(
                        vm,
                        state,
                        onSettings = { open(Route.SETTINGS) },
                        onEditMoment = { open(Route.edit(it)) },
                        onReceivers = { showReceivers = true },
                    )
                    r == Route.SETTINGS -> SettingsScreen(
                        vm,
                        onBack = back,
                        onOpenSources = { open(Route.SOURCES) },
                        onOpenMoments = { open(Route.MOMENTS) },
                        onOpenConsole = { open(Route.CONSOLE) },
                        onOpenAbout = { open(Route.ABOUT) },
                    )
                    r == Route.SOURCES -> SourcesEditorScreen(vm, onBack = back)
                    r == Route.CONSOLE -> ConsoleScreen(vm, onBack = back)
                    r == Route.ABOUT -> AboutScreen(onBack = back, onOpenLicense = { open(Route.license(it)) })
                    r.startsWith(Route.LICENSE) -> LicenseScreen(License.valueOf(r.removePrefix(Route.LICENSE)), onBack = back)
                    r == Route.MOMENTS -> MomentsScreen(vm, onBack = back, onEdit = { open(Route.edit(it)) })
                    r.startsWith(Route.EDIT) -> MomentEditorScreen(vm, r.removePrefix(Route.EDIT).ifEmpty { null }, onClose = back)
                }
            }
        }
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (route == null) 150.dp else 16.dp),
        ) { Snackbar(it, containerColor = c.text, contentColor = c.bg, actionColor = c.container, shape = RoundedCornerShape(24.dp)) }
    }

    if (showReceivers) ReceiversSheet(vm, onDismiss = { showReceivers = false })
}
