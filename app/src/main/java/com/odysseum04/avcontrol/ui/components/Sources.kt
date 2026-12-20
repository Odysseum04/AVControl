package com.odysseum04.avcontrol.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.SettingsInputComponent
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odysseum04.avcontrol.Source
import com.odysseum04.avcontrol.SourceKind
import com.odysseum04.avcontrol.ui.theme.Hifi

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

/** Three-column grid of sources; the active one is lit like a front-panel indicator. */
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
    val press = rememberPress()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sources.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { src ->
                    val selected = src.id == selectedId
                    val bg by animateColorAsState(if (selected) Hifi.PhosphorDim else Hifi.Raised, label = "srcBg")
                    val fg = when {
                        !enabled -> Hifi.Faint
                        selected -> Hifi.Phosphor
                        else -> Hifi.Text
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .height(84.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .then(if (selected) Modifier.border(1.dp, Hifi.Phosphor.copy(alpha = 0.55f), RoundedCornerShape(16.dp)) else Modifier)
                            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { press(); onPick(src.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Icon(src.kind.icon(), null, tint = if (selected && enabled) Hifi.Phosphor else Hifi.Muted, modifier = Modifier.size(22.dp))
                        Text(
                            nameOf(src.id),
                            style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp),
                            color = fg,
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
