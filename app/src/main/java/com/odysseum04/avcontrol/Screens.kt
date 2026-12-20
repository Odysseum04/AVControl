package com.odysseum04.avcontrol

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

// ---------------------------------------------------------------- theme

object Pal {
    val Bg = Color(0xFF0D1117)
    val Card = Color(0xFF161B22)
    val CardHi = Color(0xFF242B35)
    val Accent = Color(0xFF58A6FF)
    val On = Color(0xFF3FB950)
    val Warn = Color(0xFFF0883E)
    val Red = Color(0xFFF85149)
    val Muted = Color(0xFF8B949E)
    val Text = Color(0xFFE6EDF3)
    val Lcd = Color(0xFF5EEAD4)
}

@Composable
fun PioneerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Pal.Accent,
            onPrimary = Pal.Bg,
            background = Pal.Bg,
            onBackground = Pal.Text,
            surface = Pal.Card,
            onSurface = Pal.Text,
            surfaceVariant = Pal.CardHi,
            onSurfaceVariant = Pal.Muted
        ),
        content = content
    )
}

// ---------------------------------------------------------------- root

@Composable
fun RemoteApp(vm: AvrViewModel) {
    val s by vm.client.state.collectAsState()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    if (vm.simplifiedMode) {
        Scaffold(
            containerColor = Pal.Bg,
            topBar = { TopBar(s, vm) { vm.showSettings = true } }
        ) { pad ->
            Box(Modifier.padding(pad)) {
                SimplifiedRemoteScreen(vm, s)
            }
        }
    } else {
        Scaffold(
            containerColor = Pal.Bg,
            topBar = { TopBar(s, vm) { vm.showSettings = true } },
            bottomBar = {
                NavigationBar(containerColor = Pal.Card) {
                    listOf("🎛️" to "Remote", "🔊" to "Sound", "⌨️" to "Console").forEachIndexed { i, (icon, label) ->
                        NavigationBarItem(
                            selected = tab == i,
                            onClick = { tab = i },
                            icon = { Text(icon, fontSize = 20.sp) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = Color(0xFF1F3A5F),
                                selectedTextColor = Pal.Text,
                                unselectedTextColor = Pal.Muted
                            )
                        )
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad)) {
                when (tab) {
                    0 -> RemoteTab(vm, s)
                    1 -> SoundTab(vm, s)
                    else -> ConsoleTab(vm)
                }
            }
        }
    }
    if (vm.showSettings) SettingsDialog(vm)
    if (vm.showInputCustomizer) InputCustomizerDialog(vm)
    if (vm.showDeviceSwitcher) DeviceSwitcherDialog(vm)
}

@Composable
fun TopBar(s: AvrState, vm: AvrViewModel, onSettings: () -> Unit) {
    val activeProf = vm.activeProfile()
    val receiverName = activeProf?.name?.ifBlank { null } ?: "Pioneer VSX-922"

    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier
                .weight(1f)
                .clickable { vm.showDeviceSwitcher = true }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(receiverName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Pal.Text)
                Spacer(Modifier.width(4.dp))
                Text("▾", fontSize = 14.sp, color = Pal.Accent)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val dotColor = when {
                    s.connected -> Pal.On
                    s.connecting || s.reconnecting -> Pal.Warn
                    else -> Pal.Muted
                }
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = s.status,
                    fontSize = 12.sp,
                    color = if (s.reconnecting) Pal.Warn else Pal.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (s.reconnecting) {
            TextButton(onClick = { vm.retryConnect() }) {
                Text("Retry Now", color = Pal.Warn, fontSize = 13.sp)
            }
        }
        TextButton(onClick = { vm.toggleSimplifiedMode(!vm.simplifiedMode) }) {
            Text(
                if (vm.simplifiedMode) "Beginner: On" else "Beginner mode",
                color = if (vm.simplifiedMode) Pal.On else Pal.Accent,
                fontSize = 12.sp
            )
        }
        TextButton(onClick = onSettings) {
            Text("⚙️ Settings", color = Pal.Accent)
        }
    }
}

// ---------------------------------------------------------------- building blocks

@Composable
fun Card2(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Pal.Card)
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        color = Pal.Muted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
fun PillButton(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) Pal.Accent else Pal.CardHi
    val fg = if (selected) Pal.Bg else Pal.Text
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (enabled) fg else fg.copy(alpha = 0.5f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun <T> ChipGrid(
    items: List<Pair<T, String>>,
    selected: T?,
    enabled: Boolean,
    columns: Int = 3,
    onPick: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, label) ->
                    PillButton(label, id == selected, enabled, Modifier.weight(1f)) { onPick(id) }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Round button that repeats while held down (for volume/bass/treble). */
@Composable
fun RepeatButton(label: String, enabled: Boolean, size: Int = 68, onStep: () -> Unit) {
    val scope = rememberCoroutineScope()
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(if (enabled) Pal.CardHi else Pal.CardHi.copy(alpha = 0.4f))
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(onPress = {
                        val job = scope.launch {
                            step()
                            delay(400.milliseconds)
                            while (true) {
                                step()
                                delay(150.milliseconds)
                            }
                        }
                        try {
                            awaitRelease()
                        } finally {
                            job.cancel()
                        }
                    })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = (size / 2.3).sp, color = if (enabled) Pal.Text else Pal.Muted)
    }
}

@Composable
fun PowerButton(on: Boolean?, enabled: Boolean, onClick: () -> Unit) {
    val color = if (on == true) Pal.On else Pal.Muted
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.15f))
            .border(2.dp, color, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(30.dp)) {
            val sw = 4.dp.toPx()
            drawArc(
                color = color,
                startAngle = -50f,
                sweepAngle = 280f,
                useCenter = false,
                topLeft = Offset(sw / 2, sw / 2),
                size = Size(size.width - sw, size.height - sw),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            drawLine(
                color = color,
                start = Offset(size.width / 2, sw / 2),
                end = Offset(size.width / 2, size.height * 0.5f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun calculateKnobAngle(touch: Offset, center: Offset): Float {
    val rad = kotlin.math.atan2(touch.y - center.y, touch.x - center.x)
    var deg = Math.toDegrees(rad.toDouble()).toFloat()
    if (deg < 0) deg += 360f
    return deg
}

private fun angleToFraction(angleDeg: Float): Float {
    return when {
        angleDeg in 45f..135f -> {
            if (angleDeg <= 90f) 1f else 0f
        }
        angleDeg >= 135f -> {
            ((angleDeg - 135f) / 270f).coerceIn(0f, 1f)
        }
        else -> {
            ((angleDeg + 225f) / 270f).coerceIn(0f, 1f)
        }
    }
}

@Composable
fun RotaryVolumeKnob(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    isMuted: Boolean,
    displayDbText: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var lastHapticValue by remember { mutableIntStateOf(value.toInt()) }
    var isDragging by remember { mutableStateOf(false) }

    val animatedFraction by animateFloatAsState(
        targetValue = if (range.endInclusive > range.start) {
            ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        } else 0f,
        label = "knobProgress"
    )
    val fraction = if (isDragging) {
        if (range.endInclusive > range.start) {
            ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        } else 0f
    } else animatedFraction

    val activeColor = when {
        !enabled -> Pal.Muted
        isMuted -> Pal.Warn
        fraction > 0.85f -> Pal.Red
        fraction > 0.70f -> Pal.Warn
        else -> Pal.Accent
    }

    Box(
        modifier = modifier
            .size(220.dp)
            .pointerInput(enabled, range) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val angle = calculateKnobAngle(offset, center)
                        val newFraction = angleToFraction(angle)
                        val newValue = range.start + newFraction * (range.endInclusive - range.start)
                        onValueChange(newValue)
                        val intVal = newValue.toInt()
                        if (intVal != lastHapticValue) {
                            lastHapticValue = intVal
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val angle = calculateKnobAngle(change.position, center)
                        val newFraction = angleToFraction(angle)
                        val newValue = range.start + newFraction * (range.endInclusive - range.start)
                        onValueChange(newValue)
                        val intVal = newValue.toInt()
                        if (intVal != lastHapticValue) {
                            lastHapticValue = intVal
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeW = 16.dp.toPx()
            val arcRadius = (size.minDimension - strokeW - 24.dp.toPx()) / 2f
            val arcSize = Size(arcRadius * 2, arcRadius * 2)
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)

            // Radial tick marks outside the arc
            val tickCount = 28
            val tickInnerR = arcRadius + strokeW / 2f + 4.dp.toPx()
            val tickOuterR = tickInnerR + 6.dp.toPx()
            for (i in 0..tickCount) {
                val tickFraction = i / tickCount.toFloat()
                val tickAngle = 135f + tickFraction * 270f
                val rad = Math.toRadians(tickAngle.toDouble())
                val cosA = kotlin.math.cos(rad).toFloat()
                val sinA = kotlin.math.sin(rad).toFloat()

                val p1 = Offset(center.x + tickInnerR * cosA, center.y + tickInnerR * sinA)
                val p2 = Offset(center.x + tickOuterR * cosA, center.y + tickOuterR * sinA)
                val tickColor = if (enabled && tickFraction <= fraction) {
                    activeColor.copy(alpha = 0.5f)
                } else {
                    Pal.CardHi
                }
                drawLine(
                    color = tickColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inactive track arc
            drawArc(
                color = Pal.CardHi,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active progress arc
            if (fraction > 0.002f) {
                drawArc(
                    color = activeColor,
                    startAngle = 135f,
                    sweepAngle = 270f * fraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Center Knob Body
            val knobRadius = arcRadius - strokeW / 2f - 8.dp.toPx()
            drawCircle(
                color = if (isDragging) Pal.CardHi else Color(0xFF13171F),
                radius = knobRadius,
                center = center
            )
            drawCircle(
                color = if (isDragging) activeColor.copy(alpha = 0.4f) else Pal.CardHi,
                radius = knobRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Pointer pip on knob edge
            val pointerAngle = 135f + fraction * 270f
            val pointerRad = Math.toRadians(pointerAngle.toDouble())
            val pipR = knobRadius - 8.dp.toPx()
            val pipCenter = Offset(
                center.x + pipR * kotlin.math.cos(pointerRad).toFloat(),
                center.y + pipR * kotlin.math.sin(pointerRad).toFloat()
            )
            drawCircle(
                color = if (enabled) activeColor else Pal.Muted,
                radius = 5.dp.toPx(),
                center = pipCenter
            )
        }

        // Center readout text
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayDbText,
                fontSize = 38.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Pal.Text else Pal.Muted
            )
            Text(
                text = if (isMuted) "MUTED" else "dB",
                color = if (isMuted) Pal.Warn else Pal.Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ---------------------------------------------------------------- Beginner remote

@Composable
fun SimplifiedRemoteScreen(vm: AvrViewModel, s: AvrState) {
    val receiverReady = s.connected
    val playbackReady = receiverReady && s.power == true
    val currentInputName = s.input?.let { vm.inputDisplayName(it) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card2 {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PowerButton(on = s.power, enabled = receiverReady) {
                    if (s.power == true) vm.client.powerOff() else vm.client.powerOn()
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when (s.power) {
                            true -> "Receiver on"
                            false -> "Standby"
                            null -> if (s.connected) "Checking receiver…" else "Not connected"
                        },
                        color = Pal.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        currentInputName?.let { "Current source: $it" } ?: s.status,
                        color = Pal.Muted,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Card2 {
            SectionTitle("Choose what to listen to")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BeginnerSourceButton(
                    title = "TV",
                    subtitle = "Listen to your television",
                    selected = s.input == "05",
                    enabled = playbackReady
                ) { vm.client.selectInput("05") }
                BeginnerSourceButton(
                    title = "Phone",
                    subtitle = "Play audio from your phone via bluetooth",
                    selected = s.input == vm.simplifiedPhoneSource,
                    enabled = playbackReady
                ) { vm.client.selectInput(vm.simplifiedPhoneSource) }
            }
        }

        Card2 {
            SectionTitle("Volume")
            Text(
                s.volume?.let { "%.1f dB".format(Catalog.volumeToDb(it)) } ?: "--",
                color = Pal.Text,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RepeatButton("−", playbackReady, size = 76) { vm.client.volumeDown() }
                PillButton(
                    if (s.muted == true) "Sound on" else "Mute",
                    selected = s.muted == true,
                    enabled = playbackReady,
                    modifier = Modifier.width(120.dp)
                ) { vm.client.setMute(s.muted != true) }
                RepeatButton("+", playbackReady, size = 76) { vm.client.volumeUp() }
            }
        }

        if (!receiverReady) {
            Button(
                onClick = { vm.retryConnect() },
                enabled = vm.host.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Reconnect to receiver") }
        } else if (!playbackReady) {
            Text(
                "Turn on the receiver to choose a source and adjust volume.",
                color = Pal.Muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BeginnerSourceButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0xFF1F3A5F) else Pal.CardHi)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) Pal.Text else Pal.Muted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Pal.Muted, fontSize = 12.sp)
        }
        if (selected) Text("✓", color = Pal.On, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- Zone selector header

@Composable
fun ZoneSelector(selectedZone: Int, onSelectZone: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Pal.CardHi)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val zones = listOf("Main Zone", "Zone 2")
        zones.forEachIndexed { idx, title ->
            val isSelected = selectedZone == idx
            Box(
                Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Pal.Accent else Color.Transparent)
                    .clickable { onSelectZone(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    title,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                    color = if (isSelected) Pal.Bg else Pal.Muted
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Remote tab

@Composable
fun RemoteTab(vm: AvrViewModel, s: AvrState) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ZoneSelector(
            selectedZone = vm.selectedZone,
            onSelectZone = { vm.selectedZone = it }
        )

        if (vm.selectedZone == 0) {
            MainZoneRemote(vm, s)
        } else {
            Zone2Remote(vm, s)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.connected) {
                PillButton("Refresh status", selected = false, enabled = true, modifier = Modifier.weight(1f)) {
                    vm.client.refreshAll()
                }
            } else {
                PillButton("Reconnect", selected = true, enabled = vm.host.isNotBlank(), modifier = Modifier.weight(1f)) {
                    vm.retryConnect()
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun MainZoneRemote(vm: AvrViewModel, s: AvrState) {
    StatusCard(vm, s)
    VolumeCard(vm, s)

    Card2 {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Input")
            TextButton(onClick = { vm.showInputCustomizer = true }) {
                Text("Customize ✎", color = Pal.Accent, fontSize = 12.sp)
            }
        }
        val inputs = vm.getEffectiveInputs()
        ChipGrid(inputs, s.input, s.connected && s.power == true) {
            vm.client.selectInput(it)
        }
    }

    if (s.input == "02") {
        TunerCard(vm, s)
    }

    if (s.input in listOf("26", "17", "44", "45")) {
        NowPlayingCard(vm, s)
    }

    NavigationAndMediaCard(vm, s)
}

@Composable
fun Zone2Remote(vm: AvrViewModel, s: AvrState) {
    Zone2StatusCard(vm, s)
    Zone2VolumeCard(vm, s)

    Card2 {
        SectionTitle("Zone 2 Input")
        val inputs = vm.getEffectiveZone2Inputs()
        ChipGrid(inputs, s.zone2Input, s.connected && s.zone2Power == true) {
            vm.client.selectZone2Input(it)
        }
    }

    if (s.zone2Input == "02") {
        TunerCard(vm, s)
    }

    if (s.zone2Input in listOf("26", "17", "44", "45")) {
        NowPlayingCard(vm, s)
    }
}

@Composable
fun StatusCard(vm: AvrViewModel, s: AvrState) {
    Card2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PowerButton(on = s.power, enabled = s.connected) {
                if (s.power == true) vm.client.powerOff() else vm.client.powerOn()
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when (s.power) {
                        true -> "ON"
                        false -> "STANDBY"
                        null -> "..."
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (s.power == true) Pal.On else Pal.Text
                )
                val line = listOfNotNull(
                    s.input?.let { vm.inputDisplayName(it) },
                    s.listeningMode?.let { Catalog.modeName(it) }
                ).joinToString(" · ")
                if (s.power == true && line.isNotBlank()) {
                    Text(line, color = Pal.Muted, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
                .padding(12.dp)
        ) {
            Text(
                if (s.power == true) s.display.ifBlank { " " } else " ",
                fontFamily = FontFamily.Monospace,
                fontSize = 16.sp,
                color = Pal.Lcd,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VolumeCard(vm: AvrViewModel, s: AvrState) {
    val enabled = s.connected && s.power == true
    val max = vm.maxVolume
    val vol = s.volume
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: (vol ?: 0).toFloat()
    val displayDb = if (vol == null) "--" else "%.1f".format(Catalog.volumeToDb(shown.toInt()))

    Card2 {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            RotaryVolumeKnob(
                value = shown,
                range = 0f..max.toFloat(),
                enabled = enabled,
                isMuted = s.muted == true,
                displayDbText = displayDb,
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { vm.client.setVolume(it.toInt()) }
                    dragging = null
                }
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RepeatButton("−", enabled) { vm.client.volumeDown() }
            PillButton(
                if (s.muted == true) "MUTED" else "MUTE",
                s.muted == true,
                enabled,
                Modifier.width(110.dp)
            ) { vm.client.setMute(s.muted != true) }
            RepeatButton("+", enabled) { vm.client.volumeUp() }
        }
    }
}

// ---------------------------------------------------------------- Zone 2 Cards

@Composable
fun Zone2StatusCard(vm: AvrViewModel, s: AvrState) {
    Card2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PowerButton(on = s.zone2Power, enabled = s.connected) {
                if (s.zone2Power == true) vm.client.zone2PowerOff() else vm.client.zone2PowerOn()
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when (s.zone2Power) {
                        true -> "ZONE 2 ON"
                        false -> "ZONE 2 STANDBY"
                        null -> "..."
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (s.zone2Power == true) Pal.On else Pal.Text
                )
                val inputName = s.zone2Input?.let { vm.inputDisplayName(it) }
                if (s.zone2Power == true && !inputName.isNullOrBlank()) {
                    Text("Source: $inputName", color = Pal.Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun Zone2VolumeCard(vm: AvrViewModel, s: AvrState) {
    val enabled = s.connected && s.zone2Power == true
    val vol = s.zone2Volume
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging ?: (vol ?: 0).toFloat()
    val displayDb = if (vol == null) "--" else "%.0f".format(Catalog.zone2VolumeToDb(shown.toInt()))

    Card2 {
        SectionTitle("Zone 2 Volume")
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            RotaryVolumeKnob(
                value = shown,
                range = 0f..81f,
                enabled = enabled,
                isMuted = s.zone2Muted == true,
                displayDbText = displayDb,
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { vm.client.setZone2Volume(it.toInt()) }
                    dragging = null
                }
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RepeatButton("−", enabled) { vm.client.zone2VolumeDown() }
            PillButton(
                if (s.zone2Muted == true) "MUTED" else "MUTE",
                s.zone2Muted == true,
                enabled,
                Modifier.width(110.dp)
            ) { vm.client.setZone2Mute(s.zone2Muted != true) }
            RepeatButton("+", enabled) { vm.client.zone2VolumeUp() }
        }
    }
}

// ---------------------------------------------------------------- Navigation & Media card

@Composable
fun NavigationAndMediaCard(vm: AvrViewModel, s: AvrState) {
    val enabled = s.connected && s.power == true
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card2 {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Navigation & Media Controls")
            Text(if (expanded) "▲" else "▼", color = Pal.Muted, fontSize = 14.sp)
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                Modifier.padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // D-Pad
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillButton("▲ UP", selected = false, enabled = enabled, Modifier.width(100.dp)) {
                        vm.client.cursorUp()
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillButton("◀ LEFT", selected = false, enabled = enabled, Modifier.width(90.dp)) {
                            vm.client.cursorLeft()
                        }
                        Box(
                            Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(if (enabled) Pal.Accent else Pal.CardHi)
                                .clickable(enabled = enabled) { vm.client.cursorEnter() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("OK", fontWeight = FontWeight.Bold, color = if (enabled) Pal.Bg else Pal.Muted)
                        }
                        PillButton("RIGHT ▶", selected = false, enabled = enabled, Modifier.width(90.dp)) {
                            vm.client.cursorRight()
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillButton("▼ DOWN", selected = false, enabled = enabled, Modifier.width(100.dp)) {
                            vm.client.cursorDown()
                        }
                        PillButton("RETURN", selected = false, enabled = enabled, Modifier.width(90.dp)) {
                            vm.client.cursorReturn()
                        }
                    }
                }

                // Media Controls
                SectionTitle("Playback")
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillButton("⏮ Prev", selected = false, enabled = enabled, Modifier.weight(1f)) {
                        vm.client.mediaPrev()
                    }
                    Spacer(Modifier.width(6.dp))
                    PillButton("▶ Play", selected = false, enabled = enabled, Modifier.weight(1f)) {
                        vm.client.mediaPlay()
                    }
                    Spacer(Modifier.width(6.dp))
                    PillButton("⏸ Pause", selected = false, enabled = enabled, Modifier.weight(1f)) {
                        vm.client.mediaPause()
                    }
                    Spacer(Modifier.width(6.dp))
                    PillButton("⏹ Stop", selected = false, enabled = enabled, Modifier.weight(1f)) {
                        vm.client.mediaStop()
                    }
                    Spacer(Modifier.width(6.dp))
                    PillButton("⏭ Next", selected = false, enabled = enabled, Modifier.weight(1f)) {
                        vm.client.mediaNext()
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Sound tab

@Composable
fun SoundTab(vm: AvrViewModel, s: AvrState) {
    val enabled = s.connected && s.power == true
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pioneer Signature DSP Enhancements
        PioneerDspCard(vm, s, enabled)

        // Tone Controls Card
        ToneControlCard(vm, s, enabled)

        Card2 {
            SectionTitle("Listening mode")
            ChipGrid(Catalog.standardModes, s.listeningMode, enabled, columns = 2) {
                vm.client.setListeningMode(it)
            }
        }
        Card2 {
            SectionTitle("Advanced surround")
            ChipGrid(Catalog.advancedModes, s.listeningMode, enabled, columns = 3) {
                vm.client.setListeningMode(it)
            }
        }
        Text(
            "Tone and mode options depend on the active input source and signal format. " +
                    "Check the Console tab if the receiver reports an error (e.g. E04/E06).",
            color = Pal.Muted,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun ToneControlCard(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val isToneOn = s.toneOn == true
    val bassParam = s.bass ?: 6
    val trebleParam = s.treble ?: 6
    var bassDragDb by remember { mutableStateOf<Float?>(null) }
    var trebleDragDb by remember { mutableStateOf<Float?>(null) }

    val bassDb = Catalog.toneParamToDb(bassParam)
    val trebleDb = Catalog.toneParamToDb(trebleParam)
    val shownBassDb = bassDragDb ?: bassDb.toFloat()
    val shownTrebleDb = trebleDragDb ?: trebleDb.toFloat()

    Card2 {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                SectionTitle("Tone Control (Bass / Treble)")
                Text(
                    if (isToneOn) "Tone is ACTIVE" else "Tone is BYPASS",
                    color = if (isToneOn) Pal.On else Pal.Muted,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = isToneOn,
                onCheckedChange = { vm.client.setTone(it) },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Pal.Accent,
                    checkedTrackColor = Pal.CardHi
                )
            )
        }

        Spacer(Modifier.height(14.dp))

        // Bass Control
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bass", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    Catalog.formatToneDb(shownBassDb.toInt()),
                    color = if (isToneOn && enabled) Pal.Accent else Pal.Muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RepeatButton("−", enabled && isToneOn, size = 48) { vm.client.bassDown() }
                Slider(
                    value = shownBassDb,
                    onValueChange = { bassDragDb = it },
                    onValueChangeFinished = {
                        bassDragDb?.let { db -> vm.client.setBass(Catalog.toneDbToParam(db.toInt())) }
                        bassDragDb = null
                    },
                    valueRange = -6f..6f,
                    steps = 11,
                    enabled = enabled && isToneOn,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = Pal.Accent,
                        activeTrackColor = Pal.Accent,
                        inactiveTrackColor = Pal.CardHi
                    )
                )
                RepeatButton("+", enabled && isToneOn, size = 48) { vm.client.bassUp() }
                PillButton("0 dB", selected = bassDb == 0, enabled = enabled && isToneOn) {
                    vm.client.setBass(Catalog.toneDbToParam(0))
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Treble Control
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Treble", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    Catalog.formatToneDb(shownTrebleDb.toInt()),
                    color = if (isToneOn && enabled) Pal.Accent else Pal.Muted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RepeatButton("−", enabled && isToneOn, size = 48) { vm.client.trebleDown() }
                Slider(
                    value = shownTrebleDb,
                    onValueChange = { trebleDragDb = it },
                    onValueChangeFinished = {
                        trebleDragDb?.let { db -> vm.client.setTreble(Catalog.toneDbToParam(db.toInt())) }
                        trebleDragDb = null
                    },
                    valueRange = -6f..6f,
                    steps = 11,
                    enabled = enabled && isToneOn,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = Pal.Accent,
                        activeTrackColor = Pal.Accent,
                        inactiveTrackColor = Pal.CardHi
                    )
                )
                RepeatButton("+", enabled && isToneOn, size = 48) { vm.client.trebleUp() }
                PillButton("0 dB", selected = trebleDb == 0, enabled = enabled && isToneOn) {
                    vm.client.setTreble(Catalog.toneDbToParam(0))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Console tab

@Composable
fun ConsoleTab(vm: AvrViewModel) {
    val log by vm.client.log.collectAsState()
    val listState = rememberLazyListState()
    var text by remember { mutableStateOf("") }

    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) listState.animateScrollToItem(log.lastIndex)
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Raw commands and replies. Orange = sent, teal = received.",
            color = Pal.Muted,
            fontSize = 12.sp
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .padding(10.dp)
        ) {
            items(log, key = { it.id }) { l ->
                Text(
                    (if (l.outgoing) "→ " else "← ") + l.text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = if (l.outgoing) Pal.Warn else Pal.Lcd
                )
            }
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("?P", "?V", "?M", "?F", "?S", "?FL", "?AP", "?ZV", "?TO", "?BA", "?TR").forEach { cmd ->
                PillButton(cmd, selected = false, enabled = true) { vm.client.send(cmd) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.uppercase() },
                label = { Text("Command, for example ?V") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = {
                if (text.isNotBlank()) {
                    vm.client.send(text.trim())
                    text = ""
                }
            }) { Text("Send") }
        }
    }
}

// ---------------------------------------------------------------- Settings Dialog

@Composable
fun SettingsDialog(vm: AvrViewModel) {
    var host by remember { mutableStateOf(vm.host) }
    var limit by remember { mutableFloatStateOf(vm.maxVolume.toFloat().coerceIn(81f, 185f)) }
    var keys by remember { mutableStateOf(vm.useVolumeKeys) }
    var p23 by remember { mutableStateOf(vm.port23First) }
    var autoRec by remember { mutableStateOf(vm.autoReconnect) }
    var mac by remember { mutableStateOf(vm.macAddress) }

    var testStatus by remember { mutableStateOf<String?>(null) }
    var wolStatus by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        containerColor = Pal.Card,
        onDismissRequest = { if (vm.host.isNotBlank()) vm.showSettings = false },
        title = { Text("Settings", color = Pal.Text) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section: Interface Mode
                SectionTitle("Interface Mode")
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Simplified Beginner Interface",
                            color = Pal.Text,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            "Shows only essentials (Power, Volume, TV & Phone)",
                            color = Pal.Muted,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = vm.simplifiedMode,
                        onCheckedChange = { vm.toggleSimplifiedMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Pal.Accent,
                            checkedTrackColor = Pal.CardHi
                        )
                    )
                }

                if (vm.simplifiedMode) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Phone source:", color = Pal.Text, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillButton(
                                text = "Adapter (BT)",
                                selected = vm.simplifiedPhoneSource == "33",
                                enabled = true,
                                modifier = Modifier.width(110.dp)
                            ) {
                                vm.updateSimplifiedPhoneSource("33")
                            }
                            PillButton(
                                text = "USB / iPod",
                                selected = vm.simplifiedPhoneSource == "17",
                                enabled = true,
                                modifier = Modifier.width(100.dp)
                            ) {
                                vm.updateSimplifiedPhoneSource("17")
                            }
                        }
                    }
                }

                // Section: Auto-Discovery
                SectionTitle("Auto-Discovery (SSDP)")
                Button(
                    onClick = { vm.startDiscovery() },
                    enabled = !vm.isDiscovering,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.Accent)
                ) {
                    if (vm.isDiscovering) {
                        CircularProgressIndicator(
                            color = Pal.Bg,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Searching network...", color = Pal.Bg)
                    } else {
                        Text("🔍 Scan for Pioneer Receivers", color = Pal.Bg)
                    }
                }

                if (vm.discoveredReceivers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Discovered Receivers:", fontSize = 12.sp, color = Pal.Muted)
                        vm.discoveredReceivers.forEach { rec ->
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Pal.CardHi)
                                    .clickable {
                                        host = rec.ip
                                        p23 = (rec.port == 23)
                                        vm.selectDiscoveredReceiver(rec)
                                    }
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(rec.name, fontWeight = FontWeight.Bold, color = Pal.Text)
                                        if (rec.verified) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                "✓ Verified",
                                                color = Pal.On,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        "${rec.ip}:${rec.port} · ${rec.model}",
                                        fontSize = 12.sp,
                                        color = Pal.Muted
                                    )
                                }
                            }
                        }
                    }
                } else if (!vm.isDiscovering && vm.host.isBlank()) {
                    Text(
                        "Tap Scan to automatically find your Pioneer receiver on the local Wi-Fi network.",
                        fontSize = 12.sp,
                        color = Pal.Muted
                    )
                }

                // Section: Connection Details
                SectionTitle("Connection")
                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it
                        testStatus = null
                    },
                    label = { Text("Receiver IP address") },
                    placeholder = { Text("192.168.1.50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text
                    )
                )

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            testStatus = "Testing..."
                            val targetPort = if (p23) 23 else 8102
                            vm.testConnection(host, targetPort) { ok, msg ->
                                testStatus = if (ok) "✓ $msg" else "✗ $msg"
                            }
                        },
                        enabled = host.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Test IP Reachability")
                    }
                }
                testStatus?.let {
                    Text(
                        it,
                        fontSize = 12.sp,
                        color = if (it.startsWith("✓")) Pal.On else Pal.Red
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Try port 23 before 8102",
                        Modifier.weight(1f),
                        color = Pal.Text,
                        fontSize = 14.sp
                    )
                    Switch(checked = p23, onCheckedChange = { p23 = it })
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Auto-reconnect with backoff",
                        Modifier.weight(1f),
                        color = Pal.Text,
                        fontSize = 14.sp
                    )
                    Switch(checked = autoRec, onCheckedChange = { autoRec = it })
                }

                // Section: Wake-on-LAN
                SectionTitle("Wake-on-LAN (WoL)")
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it },
                    label = { Text("MAC Address (optional)") },
                    placeholder = { Text("00:22:6C:AA:BB:CC") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text
                    )
                )
                if (mac.isNotBlank()) {
                    Button(
                        onClick = {
                            wolStatus = "Sending magic packet..."
                            vm.sendWakeOnLan { ok ->
                                wolStatus = if (ok) "✓ WoL Packet broadcasted" else "✗ Invalid MAC address"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Send Wake-on-LAN Packet")
                    }
                    wolStatus?.let {
                        Text(
                            it,
                            fontSize = 12.sp,
                            color = if (it.startsWith("✓")) Pal.On else Pal.Red
                        )
                    }
                }

                // Section: Audio & Controls
                SectionTitle("Audio & Limits")
                Text(
                    "Maximum volume limit: %.1f dB".format(Catalog.volumeToDb(limit.toInt())),
                    color = Pal.Text
                )
                Slider(
                    value = limit,
                    onValueChange = { limit = it },
                    valueRange = 81f..185f,
                    colors = SliderDefaults.colors(
                        thumbColor = Pal.Accent,
                        activeTrackColor = Pal.Accent
                    )
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Hardware volume keys control receiver",
                        Modifier.weight(1f),
                        color = Pal.Text,
                        fontSize = 14.sp
                    )
                    Switch(checked = keys, onCheckedChange = { keys = it })
                }

                // Customize inputs button
                Button(
                    onClick = {
                        vm.showInputCustomizer = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.CardHi)
                ) {
                    Text("Rename & Hide Inputs", color = Pal.Text)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { vm.saveSettings(host, limit.toInt(), keys, p23, autoRec, mac) },
                enabled = host.isNotBlank()
            ) { Text("Save & Connect") }
        },
        dismissButton = {
            if (vm.host.isNotBlank()) {
                TextButton(onClick = { vm.showSettings = false }) { Text("Cancel") }
            }
        }
    )
}

// ---------------------------------------------------------------- Input Customizer Dialog

@Composable
fun InputCustomizerDialog(vm: AvrViewModel) {
    AlertDialog(
        containerColor = Pal.Card,
        onDismissRequest = { vm.showInputCustomizer = false },
        title = { Text("Customize Inputs", color = Pal.Text) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Rename inputs to match your setup or hide unused sources.",
                    fontSize = 12.sp,
                    color = Pal.Muted
                )
                Catalog.inputs.forEach { (id, defaultLabel) ->
                    val custom = vm.customInputNames[id] ?: ""
                    val isHidden = vm.hiddenInputIds.contains(id)
                    var textValue by remember(custom) { mutableStateOf(custom) }

                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isHidden) Pal.CardHi.copy(alpha = 0.3f) else Pal.CardHi)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Default: $defaultLabel ($id)",
                                fontSize = 11.sp,
                                color = Pal.Muted
                            )
                            OutlinedTextField(
                                value = textValue,
                                onValueChange = {
                                    textValue = it
                                    vm.setCustomInputName(id, it)
                                },
                                placeholder = { Text(defaultLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Pal.Text,
                                    unfocusedTextColor = Pal.Text
                                )
                            )
                        }
                        PillButton(
                            text = if (isHidden) "Hidden" else "Visible",
                            selected = !isHidden,
                            enabled = true,
                            modifier = Modifier.width(76.dp)
                        ) {
                            vm.toggleInputVisibility(id)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.showInputCustomizer = false }) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.resetInputCustomization() }) {
                Text("Reset All", color = Pal.Red)
            }
        }
    )
}

// ---------------------------------------------------------------- Tuner Card

@Composable
fun TunerCard(vm: AvrViewModel, s: AvrState) {
    val enabled = s.connected && s.power == true
    val band = s.tunerBand ?: "FM"
    val isFm = band == "FM"
    var selectedClass by rememberSaveable { mutableStateOf(s.tunerPresetClass ?: "A") }

    Card2 {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Tuner (FM / AM)")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PillButton("FM", selected = isFm, enabled = enabled, Modifier.width(55.dp)) {
                    vm.client.setTunerBand(true)
                }
                PillButton("AM", selected = !isFm, enabled = enabled, Modifier.width(55.dp)) {
                    vm.client.setTunerBand(false)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Large Frequency LCD Box
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black)
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = s.tunerFreqText ?: if (isFm) "87.50 MHz" else "531 kHz",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Pal.Lcd
                )
                val presetLabel = if (!s.tunerPresetClass.isNullOrBlank() && !s.tunerPresetNumber.isNullOrBlank()) {
                    "Preset ${s.tunerPresetClass}${s.tunerPresetNumber}" +
                            if (!s.tunerStationName.isNullOrBlank()) " · ${s.tunerStationName}" else ""
                } else if (!s.tunerStationName.isNullOrBlank()) {
                    s.tunerStationName
                } else null

                if (presetLabel != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = presetLabel,
                        color = Pal.Accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Manual Tuning & Preset Step Buttons
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RepeatButton("◄ Tune", enabled = enabled, size = 48) { vm.client.tunerTuneDown() }
            PillButton("◄ Prev Preset", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.tunerPresetDown()
            }
            PillButton("Next Preset ►", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.tunerPresetUp()
            }
            RepeatButton("Tune ►", enabled = enabled, size = 48) { vm.client.tunerTuneUp() }
        }

        Spacer(Modifier.height(12.dp))

        // Direct Preset Class row (A..G)
        Text("PRESET CLASS", color = Pal.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Catalog.tunerClasses.forEach { cls ->
                val isClassActive = cls == (s.tunerPresetClass ?: selectedClass)
                PillButton(
                    text = cls,
                    selected = isClassActive,
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    selectedClass = cls
                    val num = s.tunerPresetNumber ?: "01"
                    vm.client.selectTunerPreset(cls, num)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Direct Preset Number row (1..9)
        Text("PRESET NUMBER", color = Pal.Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Catalog.tunerPresetNumbers.forEach { numStr ->
                val numInt = numStr.toInt()
                val isNumActive = numStr == s.tunerPresetNumber
                PillButton(
                    text = "$numInt",
                    selected = isNumActive,
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    val cls = s.tunerPresetClass ?: selectedClass
                    vm.client.selectTunerPreset(cls, numStr)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Now Playing Media Card

@Composable
fun NowPlayingCard(vm: AvrViewModel, s: AvrState) {
    val enabled = s.connected && s.power == true
    val sourceName = vm.inputDisplayName(s.input ?: "26")
    val title = s.mediaTitle?.ifBlank { null } ?: s.display.ifBlank { "Now Playing" }
    val artist = s.mediaArtist?.ifBlank { null }
    val album = s.mediaAlbum?.ifBlank { null }
    val subtitle = listOfNotNull(artist, album).joinToString(" · ")

    Card2 {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(sourceName)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!s.mediaFormat.isNullOrBlank()) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Pal.CardHi)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(s.mediaFormat, fontSize = 10.sp, color = Pal.Accent, fontWeight = FontWeight.Bold)
                    }
                }
                if (!s.mediaBitrate.isNullOrBlank()) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Pal.CardHi)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(s.mediaBitrate, fontSize = 10.sp, color = Pal.Muted, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = { vm.client.refreshMediaInfo() }) {
                    Text("↻", color = Pal.Accent, fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Track Info Card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Pal.CardHi)
                .padding(14.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Pal.Text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = Pal.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Transport buttons
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillButton("⏮", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.mediaPrev()
            }
            Spacer(Modifier.width(6.dp))
            PillButton("▶", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.mediaPlay()
            }
            Spacer(Modifier.width(6.dp))
            PillButton("⏸", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.mediaPause()
            }
            Spacer(Modifier.width(6.dp))
            PillButton("⏹", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.mediaStop()
            }
            Spacer(Modifier.width(6.dp))
            PillButton("⏭", selected = false, enabled = enabled, Modifier.weight(1f)) {
                vm.client.mediaNext()
            }
        }
    }
}

// ---------------------------------------------------------------- Pioneer DSP Card

@Composable
fun PioneerDspCard(vm: AvrViewModel, s: AvrState, enabled: Boolean) {
    val phase = s.phaseControl ?: "0"
    val soundRetriever = s.soundRetriever == true
    val mcacc = s.mcaccMemory ?: "1"
    val dialog = s.dialogEnhancement ?: "0"
    val mcaccEq = s.mcaccEq == true
    val loudness = s.loudness == true

    Card2 {
        SectionTitle("Pioneer DSP & Calibration")

        // MCACC Acoustic Calibration Memory
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MCACC Preset", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text("Memory $mcacc", color = Pal.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Catalog.mcaccPresets.forEach { (id, label) ->
                PillButton(
                    text = label,
                    selected = (id == mcacc),
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    vm.client.setMcaccMemory(id)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Phase Control
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Phase Control", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            val currentPhaseLabel = Catalog.phaseControlModes.firstOrNull { it.first == phase }?.second ?: "Off"
            Text(currentPhaseLabel, color = if (phase != "0") Pal.On else Pal.Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Catalog.phaseControlModes.forEach { (modeId, modeLabel) ->
                PillButton(
                    text = modeLabel,
                    selected = (modeId == phase),
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    vm.client.setPhaseControl(modeId)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Dialog Enhancement
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dialog Enhancement", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            val dialogLabel = Catalog.dialogEnhancementLevels.firstOrNull { it.first == dialog }?.second ?: "Off"
            Text(dialogLabel, color = if (dialog != "0") Pal.Accent else Pal.Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Catalog.dialogEnhancementLevels.forEach { (lvlId, lvlLabel) ->
                PillButton(
                    text = lvlLabel,
                    selected = (lvlId == dialog),
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                ) {
                    vm.client.setDialogEnhancement(lvlId)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Sound Retriever Switch
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Sound Retriever (ASR)", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("Restores compressed audio", color = Pal.Muted, fontSize = 11.sp)
            }
            Switch(
                checked = soundRetriever,
                onCheckedChange = { vm.client.setSoundRetriever(it) },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Pal.Accent,
                    checkedTrackColor = Pal.CardHi
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        // MCACC EQ Switch
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MCACC Acoustic EQ", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Switch(
                checked = mcaccEq,
                onCheckedChange = { vm.client.setMcaccEq(it) },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Pal.Accent,
                    checkedTrackColor = Pal.CardHi
                )
            )
        }

        Spacer(Modifier.height(8.dp))

        // Loudness Switch
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Loudness", color = Pal.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Switch(
                checked = loudness,
                onCheckedChange = { vm.client.setLoudness(it) },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Pal.Accent,
                    checkedTrackColor = Pal.CardHi
                )
            )
        }
    }
}

// ---------------------------------------------------------------- Device Switcher Dialog

@Composable
fun DeviceSwitcherDialog(vm: AvrViewModel) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editProfile by remember { mutableStateOf<AvrDeviceProfile?>(null) }

    AlertDialog(
        containerColor = Pal.Card,
        onDismissRequest = { vm.showDeviceSwitcher = false },
        title = {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Receiver Devices", color = Pal.Text, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showAddDialog = true }) {
                    Text("+ Add", color = Pal.Accent, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (vm.profiles.isEmpty()) {
                    Text(
                        "No saved receiver profiles. Add one or run auto-discovery in Settings.",
                        color = Pal.Muted,
                        fontSize = 13.sp
                    )
                } else {
                    vm.profiles.forEach { profile ->
                        val isActive = profile.id == vm.activeProfileId
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) Color(0xFF1F3A5F) else Pal.CardHi)
                                .clickable {
                                    vm.selectProfile(profile.id)
                                    vm.showDeviceSwitcher = false
                                }
                                .padding(12.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            profile.name,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) Pal.Accent else Pal.Text
                                        )
                                        if (isActive) {
                                            Spacer(Modifier.width(6.dp))
                                            Text("● Active", color = Pal.On, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(
                                        "${profile.host}:${profile.port}" + if (profile.mac.isNotBlank()) " · ${profile.mac}" else "",
                                        color = Pal.Muted,
                                        fontSize = 12.sp
                                    )
                                }
                                Row {
                                    TextButton(onClick = { editProfile = profile }) {
                                        Text("Edit", color = Pal.Accent, fontSize = 12.sp)
                                    }
                                    if (vm.profiles.size > 1) {
                                        TextButton(onClick = { vm.deleteProfile(profile.id) }) {
                                            Text("✕", color = Pal.Red, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        vm.showDeviceSwitcher = false
                        vm.showSettings = true
                        vm.startDiscovery()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Pal.CardHi)
                ) {
                    Text("🔍 Scan for Receivers", color = Pal.Accent)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.showDeviceSwitcher = false }) {
                Text("Close", color = Pal.Accent)
            }
        }
    )

    if (showAddDialog || editProfile != null) {
        val target = editProfile
        DeviceProfileEditorDialog(
            initialProfile = target,
            onDismiss = {
                showAddDialog = false
                editProfile = null
            },
            onSave = { saved ->
                vm.saveDeviceProfile(saved, makeActive = true)
                showAddDialog = false
                editProfile = null
                vm.showDeviceSwitcher = false
            }
        )
    }
}

@Composable
fun DeviceProfileEditorDialog(
    initialProfile: AvrDeviceProfile?,
    onDismiss: () -> Unit,
    onSave: (AvrDeviceProfile) -> Unit
) {
    var name by remember { mutableStateOf(initialProfile?.name ?: "Pioneer VSX-922") }
    var host by remember { mutableStateOf(initialProfile?.host ?: "") }
    var portText by remember { mutableStateOf((initialProfile?.port ?: 8102).toString()) }
    var mac by remember { mutableStateOf(initialProfile?.mac ?: "") }
    var p23 by remember { mutableStateOf(initialProfile?.port23First ?: false) }

    AlertDialog(
        containerColor = Pal.Card,
        onDismissRequest = onDismiss,
        title = { Text(if (initialProfile != null) "Edit Receiver" else "Add Receiver", color = Pal.Text) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text
                    )
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("IP Address or Hostname") },
                    placeholder = { Text("192.168.1.50") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text
                    )
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it },
                    label = { Text("TCP Port (default 8102 or 23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text
                    )
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it },
                    label = { Text("MAC Address (optional, for WOL)") },
                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Pal.Text,
                        unfocusedTextColor = Pal.Text
                    )
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Try Port 23 First", color = Pal.Text, fontSize = 14.sp)
                    Switch(
                        checked = p23,
                        onCheckedChange = { p23 = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Pal.Accent,
                            checkedTrackColor = Pal.CardHi
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetPort = portText.toIntOrNull() ?: 8102
                    val profile = (initialProfile ?: AvrDeviceProfile()).copy(
                        name = name.trim().ifBlank { "Pioneer Receiver" },
                        host = host.trim(),
                        port = targetPort,
                        mac = mac.trim(),
                        port23First = p23
                    )
                    onSave(profile)
                },
                enabled = host.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Pal.Accent)
            ) {
                Text("Save", color = Pal.Bg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Pal.Muted)
            }
        }
    )
}
