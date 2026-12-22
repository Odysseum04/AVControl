package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import com.odysseum04.avcontrol.MomentIcon
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.MomentGlyph
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvType

/** First launch: find the receiver on the network, or type its address. */
@Composable
fun WelcomeScreen(vm: AvrViewModel) {
    val c = Av.colors
    var manual by remember { mutableStateOf(false) }

    // Start looking straight away: on most home networks the receiver answers within a few seconds.
    LaunchedEffect(vm.networkAllowed) { vm.startDiscovery() }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
    ) {
        Spacer(Modifier.height(36.dp))
        MomentGlyph(shape = 0, icon = MomentIcon.SPEAKER, fill = c.hue, iconTint = c.onHue, size = 88.dp, iconSize = 40.dp)
        Text(
            stringResource(R.string.welcome_title),
            style = AvType.page,
            color = c.deep,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            stringResource(R.string.welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = c.muted,
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
        )

        if (!vm.networkAllowed) {
            NetworkAccessNotice(vm)
            return@Column
        }
        ReceiversGroup(vm, onPicked = {}, onEdit = {}, onAdd = { manual = true })

        Text(
            stringResource(R.string.welcome_tip),
            style = MaterialTheme.typography.bodySmall,
            color = c.faint,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 20.dp),
        )
    }

    if (manual) ProfileEditorDialog(vm, initial = null, onDismiss = { manual = false }, onSaved = { manual = false })
}
