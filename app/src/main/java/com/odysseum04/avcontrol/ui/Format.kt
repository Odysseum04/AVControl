package com.odysseum04.avcontrol.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.odysseum04.avcontrol.Catalog
import com.odysseum04.avcontrol.R
import java.text.DecimalFormatSymbols
import kotlin.math.roundToInt

/** The catalog formats with a dot; French and most of Europe expect a comma. */
fun localDecimal(text: String): String {
    val sep = DecimalFormatSymbols.getInstance().decimalSeparator
    return if (sep == '.') text else text.replace('.', sep)
}

/** "−20,0" for the main zone (0.5 dB steps), "−38" for zone 2 (1 dB steps). */
fun volumeReadout(main: Boolean, raw: Int): String =
    if (main) localDecimal(Catalog.formatDb(Catalog.volumeToDb(raw)))
    else Catalog.zone2VolumeToDb(raw).roundToInt().toString().replace('-', '−')

/** "104.30 MHz" -> ("104,30", "MHz"). */
fun splitFrequency(text: String?): Pair<String, String>? {
    val parts = text?.trim()?.split(' ')?.filter { it.isNotEmpty() } ?: return null
    if (parts.isEmpty()) return null
    return localDecimal(parts[0]) to parts.drop(1).joinToString(" ")
}

/** Listening mode name, translated where the receiver's English name is a plain word. */
@Composable
@ReadOnlyComposable
fun modeLabel(code: String): String = when (code) {
    "0001", "0009" -> stringResource(R.string.mode_stereo)
    "0112" -> stringResource(R.string.mode_extended_stereo)
    else -> Catalog.modeName(code)
}
