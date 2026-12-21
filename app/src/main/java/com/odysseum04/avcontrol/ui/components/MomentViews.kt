package com.odysseum04.avcontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.AvrViewModel
import com.odysseum04.avcontrol.Moment
import com.odysseum04.avcontrol.R
import com.odysseum04.avcontrol.ui.modeLabel
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.AvColors
import com.odysseum04.avcontrol.ui.theme.AvType
import com.odysseum04.avcontrol.ui.theme.avColors
import com.odysseum04.avcontrol.ui.volumeLabel

/** A moment's own palette, light or dark like the rest of the app. */
@Composable
@ReadOnlyComposable
fun Moment.palette(): AvColors = avColors(Av.dark, color)

/** "BD, Auto surround, −25 dB, zone 2": what the moment sets, in the words of the app. */
@Composable
@ReadOnlyComposable
fun momentSummary(vm: AvrViewModel, m: Moment): String = listOfNotNull(
    vm.sourceName(m.input),
    m.listeningMode?.let { modeLabel(it) },
    m.volume?.let { volumeLabel(true, it) },
    if (m.zone2) stringResource(R.string.moment_zone2_short) else null,
).joinToString(", ")

/** Small tiles only have room for the source; the large one says everything the moment sets. */
@Composable
@ReadOnlyComposable
fun tileSummary(vm: AvrViewModel, m: Moment, large: Boolean): String =
    if (large) momentSummary(vm, m) else vm.sourceName(m.input)

/** How a tile shows on the home screen. STARTING lasts until the receiver has confirmed the moment. */
enum class TileState { IDLE, ACTIVE, START, STARTING }

/**
 * A moment on the home screen: its shape and icon, its name and what it sets. The moment in
 * progress is filled with its colour; in standby each tile carries a power badge, because a tap
 * switches the receiver on.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MomentTile(
    moment: Moment,
    summary: String,
    state: TileState,
    large: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onStart: () -> Unit,
    onEdit: () -> Unit,
) {
    val p = moment.palette()
    val press = rememberPress()
    val active = state == TileState.ACTIVE
    val bg by animateColorAsState(if (active) p.hue else p.container, label = "tileBg")
    val fg by animateColorAsState(if (active) p.onHue else p.deep, label = "tileFg")
    val shapeFill = if (active) Color.White else p.deep
    val glyph = when {
        active -> p.hue
        p.isDark -> p.container
        else -> Color.White
    }
    val corner = if (large) 36.dp else 28.dp
    val inProgress = stringResource(R.string.moment_in_progress)
    val starting = stringResource(R.string.moment_starting)
    Box(
        modifier
            .height(if (large) 166.dp else 138.dp)
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .alpha(if (enabled) 1f else 0.5f)
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(R.string.moment_start),
                onLongClickLabel = stringResource(R.string.edit_moment),
                onLongClick = onEdit,
            ) { press(); onStart() }
            .semantics {
                if (active) stateDescription = inProgress
                if (state == TileState.STARTING) stateDescription = starting
            }
            .padding(if (large) 18.dp else 14.dp),
    ) {
        MomentGlyph(
            shape = moment.shape,
            icon = moment.icon,
            fill = shapeFill,
            iconTint = glyph,
            size = if (large) 64.dp else 52.dp,
            iconSize = if (large) 28.dp else 24.dp,
        )
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            Text(
                moment.name,
                style = if (large) AvType.tileLarge else AvType.tile,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 15.sp, maxFontSize = (if (large) AvType.tileLarge else AvType.tile).fontSize, stepSize = 1.sp),
            )
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = if (large) 14.sp else 13.sp, lineHeight = 16.sp),
                color = fg.copy(alpha = if (large) 0.85f else 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        when (state) {
            // Small tiles only have room for the check mark.
            TileState.ACTIVE -> Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .then(if (large) Modifier else Modifier.offset(x = 2.dp, y = (-2).dp))
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (p.isDark) 0.16f else 0.2f))
                    .padding(start = if (large) 9.dp else 6.dp, end = if (large) 12.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Check, null, tint = fg, modifier = Modifier.size(18.dp))
                if (large) {
                    Spacer(Modifier.width(4.dp))
                    Text(inProgress, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = fg, maxLines = 1)
                }
            }
            TileState.START -> Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (p.isDark) p.deep.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, null, tint = p.deep, modifier = Modifier.size(18.dp))
            }
            TileState.STARTING -> CircularProgressIndicator(
                color = fg,
                strokeWidth = 3.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp).size(24.dp),
            )
            TileState.IDLE -> {}
        }
    }
}

/**
 * Moments laid out as on the home screen: the first one large beside a narrow one, then rows of
 * three. Tiles share the width so that the grid always lines up.
 */
@Composable
fun MomentGrid(
    moments: List<Moment>,
    stateOf: (Moment) -> TileState,
    /** Text under the name; the flag says whether the tile is the large one. */
    summaryOf: @Composable (Moment, Boolean) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onStart: (Moment) -> Unit,
    onEdit: (Moment) -> Unit,
) {
    if (moments.isEmpty()) return
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val first = moments.first()
        val second = moments.getOrNull(1)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MomentTile(first, summaryOf(first, true), stateOf(first), large = true, Modifier.weight(1f), enabled, { onStart(first) }, { onEdit(first) })
            if (second != null) {
                MomentTile(
                    second, summaryOf(second, false), stateOf(second), large = false,
                    Modifier.width(118.dp).height(166.dp), enabled, { onStart(second) }, { onEdit(second) },
                )
            }
        }
        moments.drop(2).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { m ->
                    MomentTile(m, summaryOf(m, false), stateOf(m), large = false, Modifier.weight(1f), enabled, { onStart(m) }, { onEdit(m) })
                }
            }
        }
    }
}

/**
 * One scrolling row of moments, for the screens where the player takes the room: each moment as
 * a chip with its shape, the one in progress on its pastel.
 */
@Composable
fun MomentStrip(
    moments: List<Moment>,
    currentId: String?,
    startingId: String?,
    modifier: Modifier = Modifier,
    onStart: (Moment) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val listState = rememberLazyListState()
    val margin = with(LocalDensity.current) { 48.dp.roundToPx() }
    LaunchedEffect(currentId) {
        listState.reveal(moments.indexOfFirst { it.id == currentId }, margin)
    }
    val inProgress = stringResource(R.string.moment_in_progress)
    val starting = stringResource(R.string.moment_starting)
    val startLabel = stringResource(R.string.moment_start)
    LazyRow(
        modifier,
        state = listState,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(moments, key = { it.id }) { m ->
            val p = m.palette()
            val on = m.id == currentId
            val shape = CircleShape
            Row(
                Modifier
                    .height(44.dp)
                    .clip(shape)
                    .background(if (on) p.container else c.surface)
                    .then(if (!on) Modifier.border(1.5.dp, c.line, shape) else Modifier)
                    .clickable(role = Role.Button, onClickLabel = startLabel) { press(); onStart(m) }
                    .semantics {
                        contentDescription = m.name
                        if (on) stateDescription = inProgress
                        if (m.id == startingId) stateDescription = starting
                    }
                    .padding(start = 9.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (m.id == startingId) {
                    CircularProgressIndicator(color = p.deep, strokeWidth = 3.dp, modifier = Modifier.padding(2.dp).size(22.dp))
                } else {
                    Box(Modifier.size(26.dp).clip(momentShape(m.shape)).background(if (on) p.hue else p.deep))
                }
                Spacer(Modifier.width(8.dp))
                Text(m.name, style = MaterialTheme.typography.labelLarge, color = p.deep, maxLines = 1)
            }
        }
    }
}
