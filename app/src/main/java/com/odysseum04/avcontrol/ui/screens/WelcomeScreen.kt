package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.VfdWindow
import com.odysseum04.avcontrol.ui.theme.Hifi
import com.odysseum04.avcontrol.ui.theme.vfdStyle

/** First launch: find the receiver on the network, or type its address. */
@Composable
fun WelcomeScreen(vm: AvrViewModel) {
    var manual by remember { mutableStateOf(false) }

    // Start looking straight away: on most home networks the receiver answers within a few seconds.
    LaunchedEffect(Unit) { vm.startDiscovery() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hifi.Ink)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        VfdWindow {
            Text(
                if (vm.isDiscovering) "SEARCHING..." else if (vm.discovered.isNotEmpty()) "FOUND ${vm.discovered.size}" else "HELLO",
                style = vfdStyle(28),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, color = Hifi.Text)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.welcome_body), style = MaterialTheme.typography.bodyLarge, color = Hifi.Muted)
        Spacer(Modifier.height(28.dp))

        DiscoveryBlock(vm)

        Spacer(Modifier.height(12.dp))
        PillButton(
            stringResource(R.string.add_manually),
            icon = Icons.Rounded.Edit,
            modifier = Modifier.fillMaxWidth(),
        ) { manual = true }

        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.welcome_tip), style = MaterialTheme.typography.bodySmall, color = Hifi.Faint)
    }

    if (manual) ProfileEditorDialog(vm, initial = null, onDismiss = { manual = false }, onSaved = { manual = false })
}
