package com.odysseum04.avcontrol.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.AvrState
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.Zone
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.volumeLabel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * The volume of one zone as a thick bar with the level written in it.
 *
 * While the finger drags, the bar shows the finger's value and sends it at most every 160 ms;
 * after release it holds that value until the receiver confirms, so the bar never jumps back.
 */
@Composable
fun VolumeSlider(
    vm: AvrViewModel,
    s: AvrState,
    zone: Zone,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    corner: Dp = 20.dp,
    container: Color = Av.colors.tint,
) {
    val main = zone == Zone.MAIN
    val ready = if (main) s.mainReady else s.zone2Ready
    val reported = if (main) s.volume else s.zone2Volume
    val muted = (if (main) s.muted else s.zone2Muted) == true
    val max = if (main) (vm.activeProfile?.maxVolume ?: Catalog.MAIN_VOLUME_ZERO_DB) else Catalog.ZONE2_VOLUME_MAX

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
    val level = if (reported == null) "−− dB" else volumeLabel(main, shown.roundToInt())
    val label = when {
        reported == null -> null
        muted -> stringResource(R.string.muted)
        else -> level
    }

    LevelBar(
        value = shown.coerceIn(0f, max.toFloat()),
        range = 0f..max.toFloat(),
        enabled = ready,
        muted = muted,
        accessibilityLabel = stringResource(if (main) R.string.volume else R.string.volume_zone2),
        readout = if (muted) stringResource(R.string.muted) else level,
        label = label,
        height = height,
        corner = corner,
        container = container,
        modifier = modifier,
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
