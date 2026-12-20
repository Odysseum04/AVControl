package com.odysseum04.avcontrol.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.components.PillButton
import com.odysseum04.avcontrol.ui.components.RoundButton
import com.odysseum04.avcontrol.ui.theme.Hifi

/** Raw protocol log and a field to send any command. For troubleshooting. */
@Composable
fun ConsoleScreen(vm: AvrViewModel, onBack: () -> Unit) {
    val log by vm.client.log.collectAsStateWithLifecycle()
    val state by vm.client.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var text by remember { mutableStateOf("") }

    LaunchedEffect(log.size) { if (log.isNotEmpty()) listState.animateScrollToItem(log.lastIndex) }

    fun submit() {
        if (text.isNotBlank()) {
            vm.client.send(text.trim())
            text = ""
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Hifi.Ink)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), enabled = true, size = 44.dp, onClick = onBack)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(R.string.console), style = MaterialTheme.typography.titleLarge, color = Hifi.Text)
                Text(stringResource(R.string.console_legend), style = MaterialTheme.typography.bodySmall, color = Hifi.Muted)
            }
            RoundButton(Icons.Rounded.DeleteSweep, stringResource(R.string.console_clear), enabled = log.isNotEmpty(), size = 44.dp) { vm.client.clearLog() }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Hifi.Glass)
                .padding(12.dp),
        ) {
            items(log, key = { it.id }) { l ->
                Text(
                    (if (l.outgoing) "→ " else "← ") + l.text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = if (l.outgoing) Hifi.Coral else Hifi.Phosphor,
                )
            }
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("?P", "?V", "?M", "?F", "?S", "?FL", "?AP", "?ZV", "?TO", "?BA", "?TR", "?GAH").forEach { cmd ->
                PillButton(cmd, enabled = state.connected) { vm.client.send(cmd) }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.uppercase() },
                placeholder = { Text(stringResource(R.string.console_placeholder), color = Hifi.Faint) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Hifi.Phosphor,
                    unfocusedBorderColor = Hifi.Line,
                    cursorColor = Hifi.Phosphor,
                    focusedTextColor = Hifi.Text,
                    unfocusedTextColor = Hifi.Text,
                ),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            RoundButton(
                Icons.AutoMirrored.Rounded.Send,
                stringResource(R.string.console_send),
                enabled = state.connected && text.isNotBlank(),
                size = 52.dp,
                active = true,
            ) { submit() }
        }
    }
}
