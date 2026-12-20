package com.odysseum04.avcontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Dvr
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.Source
import com.odysseum04.avcontrol.SourceKind
import com.odysseum04.avcontrol.ui.theme.Av
import com.odysseum04.avcontrol.ui.theme.Family
import com.odysseum04.avcontrol.ui.theme.family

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
    "15" -> Icons.Rounded.Dvr
    "38" -> Icons.Rounded.Podcasts
    "44" -> Icons.Rounded.Dns
    "45" -> Icons.Rounded.Star
    else -> kind.icon()
}

fun sourceOf(id: String?): Source? = Catalog.sources.firstOrNull { it.id == id }

fun familyOf(id: String?): Family = sourceOf(id)?.kind.family()

fun iconOf(id: String?): ImageVector = sourceOf(id)?.icon() ?: Icons.Rounded.SettingsInputComponent

/** The source's own icon on a well of its own family's colour. */
@Composable
fun SourceIcon(source: Source, modifier: Modifier = Modifier, size: Dp = 38.dp, enabled: Boolean = true) {
    val c = Av.colors
    val f = source.kind.family()
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(if (enabled) c.wellOf(f) else c.raised),
        contentAlignment = Alignment.Center,
    ) {
        Icon(source.icon(), null, tint = if (enabled) c.hueOf(f) else c.faint, modifier = Modifier.size(size * 0.58f))
    }
}

/** Three-column grid of sources. The one playing is tinted and outlined in the current hue. */
@Composable
fun SourceGrid(
    sources: List<Source>,
    selectedId: String?,
    enabled: Boolean,
    nameOf: (String) -> String,
    modifier: Modifier = Modifier,
    columns: Int = 3,
    onPick: (String) -> Unit,
) {
    val c = Av.colors
    val press = rememberPress()
    val shape = RoundedCornerShape(22.dp)
    BoxWithConstraints(modifier) {
        // On narrow phones a long single word ("PlayStation") would otherwise break mid-word.
        val tileWidth = (maxWidth - 10.dp * (columns - 1)) / columns
        val compact = tileWidth < 112.dp
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sources.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { src ->
                        val selected = src.id == selectedId
                        val bg by animateColorAsState(if (selected) c.tint else c.surface, label = "tileBg")
                        val border by animateColorAsState(if (selected) c.hue else Color.Transparent, label = "tileBorder")
                        Column(
                            Modifier
                                .weight(1f)
                                .height(100.dp)
                                .clip(shape)
                                .background(bg)
                                .border(1.5.dp, border, shape)
                                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { press(); onPick(src.id) }
                                .padding(if (compact) 10.dp else 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SourceIcon(src)
                            Text(
                                nameOf(src.id),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = if (compact) 14.sp else 15.sp,
                                    lineHeight = if (compact) 17.sp else 18.sp,
                                ),
                                color = c.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
