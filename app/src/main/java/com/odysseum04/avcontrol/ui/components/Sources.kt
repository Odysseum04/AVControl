package com.odysseum04.avcontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Dvr
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.Source
import com.odysseum04.avcontrol.SourceKind
import com.odysseum04.avcontrol.ui.theme.Av
import kotlinx.coroutines.flow.first

fun SourceKind?.icon(): ImageVector = when (this) {
    SourceKind.DISC -> Icons.Rounded.Movie
    SourceKind.TV -> Icons.Rounded.Tv
    SourceKind.BOX -> Icons.Rounded.SatelliteAlt
    SourceKind.HDMI -> Icons.Rounded.SettingsInputHdmi
    SourceKind.CD -> Icons.Rounded.Album
    SourceKind.TUNER -> Icons.Rounded.Radio
    SourceKind.USB -> Icons.Rounded.Usb
    SourceKind.NETWORK -> Icons.Rounded.Wifi
    SourceKind.BLUETOOTH -> Icons.Rounded.Bluetooth
    null -> Icons.Rounded.SettingsInputComponent
}

/** A more specific picture than the kind alone, where the input says what it is. */
fun Source.icon(): ImageVector = when (id) {
    "15" -> Icons.AutoMirrored.Rounded.Dvr
    "38" -> Icons.Rounded.Podcasts
    "44" -> Icons.Rounded.Dns
    "45" -> Icons.Rounded.Star
    else -> kind.icon()
}

fun sourceOf(id: String?): Source? = Catalog.sources.firstOrNull { it.id == id }

fun iconOf(id: String?): ImageVector = sourceOf(id)?.icon() ?: Icons.Rounded.SettingsInputComponent

/** The source's own icon in a soft well. */
@Composable
fun SourceIcon(source: Source, modifier: Modifier = Modifier, size: Dp = 40.dp, enabled: Boolean = true) {
    val c = Av.colors
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.35f)).background(c.raised),
        contentAlignment = Alignment.Center,
    ) {
        Icon(source.icon(), null, tint = if (enabled) c.deep else c.faint, modifier = Modifier.size(size * 0.55f))
    }
}

/**
 * Every source on one scrolling row of chips. The one playing is filled; the row starts scrolled
 * so that it is in view.
 */
@Composable
fun SourceChips(
    sources: List<Source>,
    selectedId: String?,
    enabled: Boolean,
    nameOf: (String) -> String,
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val listState = rememberLazyListState()
    val margin = with(LocalDensity.current) { 48.dp.roundToPx() }
    LaunchedEffect(selectedId) {
        listState.reveal(sources.indexOfFirst { it.id == selectedId }, margin)
    }
    LazyRow(
        modifier,
        state = listState,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(sources, key = { it.id }) { src ->
            val isSel = src.id == selectedId
            val bg by animateColorAsState(if (isSel) c.deep else Color.Transparent, label = "srcBg")
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .clip(shape)
                    .background(bg)
                    .then(if (!isSel) Modifier.border(1.5.dp, c.line, shape) else Modifier)
                    .selectable(selected = isSel, enabled = enabled, role = Role.RadioButton) { press(); onPick(src.id) }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    nameOf(src.id),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = when {
                        !enabled -> c.faint
                        isSel -> c.bg
                        else -> c.deep
                    },
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Scrolls a row just enough to show item [index] whole, with [margin] pixels of its neighbour in
 * view, so that the row still reads as scrollable. Does nothing when the item is already visible.
 */
suspend fun LazyListState.reveal(index: Int, margin: Int) {
    if (index < 0) return
    snapshotFlow { layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
    // The row may have just been measured: wait for the next frame before scrolling it.
    withFrameNanos { }
    val info = layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index }
    val end = info.viewportEndOffset - info.afterContentPadding
    when {
        item == null -> {
            scrollToItem(index)
            animateScrollBy(-(info.viewportSize.width / 2f - margin).coerceAtLeast(0f))
        }
        item.offset + item.size > end -> animateScrollBy((item.offset + item.size - end + margin).toFloat())
        item.offset < 0 -> animateScrollBy((item.offset - margin).toFloat())
    }
}

/** Whether [id] belongs to a family that plays music with track information. */
fun isMediaSource(id: String?): Boolean = Catalog.transportFor(id) != null
