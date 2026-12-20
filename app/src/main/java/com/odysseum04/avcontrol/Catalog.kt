package com.odysseum04.avcontrol

object Catalog {
    // id sent to the receiver (xxFN) -> default button label
    val inputs: List<Pair<String, String>> = listOf(
        "25" to "BD", "04" to "DVD", "06" to "SAT/CBL",
        "05" to "TV", "15" to "DVR/BDR", "19" to "HDMI 1",
        "20" to "HDMI 2", "01" to "CD", "02" to "TUNER",
        "17" to "USB", "26" to "NET RADIO", "44" to "SERVER",
        "45" to "FAVORITES", "33" to "ADAPTER"
    )

    // Zone 2 supported inputs (analog / audio / tuner sources supported by VSX-922)
    val zone2Inputs: List<Pair<String, String>> = listOf(
        "04" to "DVD", "05" to "TV", "06" to "SAT/CBL",
        "15" to "DVR/BDR", "01" to "CD", "02" to "TUNER",
        "17" to "USB", "26" to "NET RADIO", "44" to "SERVER",
        "45" to "FAVORITES", "33" to "ADAPTER"
    )

    // id sent to the receiver (xxxxSR) -> button label
    val standardModes: List<Pair<String, String>> = listOf(
        "0001" to "Stereo", "0010" to "Standard",
        "0006" to "Auto Surround", "0007" to "Direct",
        "0008" to "Pure Direct", "0112" to "Ext. Stereo"
    )

    val advancedModes: List<Pair<String, String>> = listOf(
        "0101" to "Action", "0102" to "Drama", "0103" to "Sci-Fi",
        "0105" to "Ent. Show", "0109" to "Sports", "0110" to "Classical",
        "0111" to "Rock/Pop"
    )

    fun inputName(id: String, customNames: Map<String, String> = emptyMap()): String {
        customNames[id]?.let { if (it.isNotBlank()) return it }
        return inputs.firstOrNull { it.first == id }?.second ?: "Input $id"
    }

    fun modeName(id: String): String =
        (standardModes + advancedModes).firstOrNull { it.first == id }?.second ?: "Mode $id"

    // raw 161 = 0 dB, 0.5 dB per step
    fun volumeToDb(raw: Int): Double = (raw - 161) / 2.0

    // Zone 2 volume: 81 = 0 dB, 1 dB per step
    fun zone2VolumeToDb(raw: Int): Double = (raw - 81).toDouble()

    // Tone controls: 00 = +6 dB, 06 = 0 dB, 12 = -6 dB
    fun toneParamToDb(param: Int): Int = (6 - param).coerceIn(-6, 6)
    fun toneDbToParam(db: Int): Int = (6 - db).coerceIn(0, 12)
    fun formatToneDb(db: Int): String = if (db > 0) "+$db dB" else "$db dB"

    // Pioneer Signature DSP Options
    val phaseControlModes: List<Pair<String, String>> = listOf(
        "0" to "Off",
        "1" to "Phase On",
        "2" to "Full Band"
    )

    val dialogEnhancementLevels: List<Pair<String, String>> = listOf(
        "0" to "Off",
        "1" to "Flat",
        "2" to "+1",
        "3" to "+2",
        "4" to "+3",
        "5" to "+4"
    )

    val mcaccPresets: List<Pair<String, String>> = (1..6).map { "$it" to "M$it" }

    val tunerClasses: List<String> = listOf("A", "B", "C", "D", "E", "F", "G")
    val tunerPresetNumbers: List<String> = (1..9).map { "%02d".format(it) }

    fun parseTunerFrequency(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("FRF") -> {
                val num = trimmed.drop(3).toDoubleOrNull() ?: return null
                "FM" to String.format(java.util.Locale.US, "%.2f MHz", num / 100.0)
            }
            trimmed.startsWith("FRA") -> {
                val num = trimmed.drop(3).toIntOrNull() ?: return null
                "AM" to "$num kHz"
            }
            else -> null
        }
    }

    fun parseTunerPreset(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("PR") || trimmed.length < 4) return null
        val payload = trimmed.drop(2)
        return if (payload[0].isLetter()) {
            val classLetter = payload[0].uppercase()
            val num = payload.drop(1).take(2)
            classLetter to num
        } else {
            "A" to payload.take(2)
        }
    }

    fun parseTunerStationName(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("TQ")) return ""
        val payload = trimmed.drop(2)
        var idx = 0
        while (idx < payload.length && payload[idx].isLetterOrDigit() && idx < 3) {
            idx++
        }
        var name = payload.substring(idx).trim()
        if (name.startsWith("\"") && name.endsWith("\"") && name.length >= 2) {
            name = name.substring(1, name.length - 1).trim()
        }
        return name
    }

    data class GepPayload(val lineNumber: Int, val lineDataType: Int, val text: String)

    fun parseGepLine(raw: String): GepPayload? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("GEP") && !trimmed.startsWith("GEH")) return null
        if (trimmed.length < 8) return null
        val lineNo = trimmed.substring(3, 5).toIntOrNull() ?: return null
        val dataType = trimmed.substring(6, 8).toIntOrNull() ?: 0
        var text = trimmed.substring(8).trim()
        if (text.startsWith("\"") && text.endsWith("\"") && text.length >= 2) {
            text = text.substring(1, text.length - 1).trim()
        }
        return GepPayload(lineNo, dataType, text)
    }
}
