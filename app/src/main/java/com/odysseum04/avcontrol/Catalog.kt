package com.odysseum04.avcontrol

import java.util.Locale

/** Broad family of a source, used for icons and to pick the right transport commands. */
enum class SourceKind { DISC, TV, BOX, HDMI, CD, TUNER, USB, NETWORK, BLUETOOTH }

data class Source(val id: String, val defaultName: String, val kind: SourceKind)

/** How playback is driven for the current source (each family has its own command suffix). */
enum class Transport(
    val suffix: String,
    val play: String,
    val pause: String,
    val stop: String,
    val previous: String,
    val next: String,
    val displayQuery: String,
) {
    // Network sources (internet radio, media server, favorites…): xxNW
    NETWORK("NW", play = "10", pause = "11", stop = "20", previous = "12", next = "13", displayQuery = "?GAH"),

    // iPod / USB front port: xxIP
    USB("IP", play = "00", pause = "01", stop = "02", previous = "03", next = "04", displayQuery = "?GAI"),

    // Adapter port (Bluetooth adapter AS-BT100/200): xxBT
    BLUETOOTH("BT", play = "10", pause = "11", stop = "12", previous = "13", next = "14", displayQuery = "");

    fun command(code: String) = code + suffix
}

/**
 * Static knowledge of the Pioneer ISCP-like text protocol used by the VSX-922 family.
 * Everything here is pure and unit-tested.
 */
object Catalog {

    val sources: List<Source> = listOf(
        Source("25", "BD", SourceKind.DISC),
        Source("04", "DVD", SourceKind.DISC),
        Source("06", "SAT/CBL", SourceKind.BOX),
        Source("05", "TV", SourceKind.TV),
        Source("15", "DVR/BDR", SourceKind.BOX),
        Source("19", "HDMI 1", SourceKind.HDMI),
        Source("20", "HDMI 2", SourceKind.HDMI),
        Source("01", "CD", SourceKind.CD),
        Source("02", "Tuner", SourceKind.TUNER),
        Source("17", "iPod/USB", SourceKind.USB),
        Source("26", "Net radio", SourceKind.NETWORK),
        Source("44", "Media server", SourceKind.NETWORK),
        Source("45", "Favorites", SourceKind.NETWORK),
        Source("33", "Adapter port", SourceKind.BLUETOOTH),
    )

    /** Sources that can feed Zone 2 on the VSX-922 (no HDMI / BD in the second zone). */
    val zone2SourceIds: List<String> = listOf("04", "05", "06", "15", "01", "02", "17", "26", "44", "45", "33")

    private val networkIds = setOf("26", "38", "41", "44", "45", "53")

    fun source(id: String): Source? = sources.firstOrNull { it.id == id }

    fun inputName(id: String, customNames: Map<String, String> = emptyMap()): String {
        customNames[id]?.let { if (it.isNotBlank()) return it }
        return source(id)?.defaultName ?: "Input $id"
    }

    fun sourceKind(id: String?): SourceKind? = id?.let { source(it)?.kind ?: if (it in networkIds) SourceKind.NETWORK else null }

    fun transportFor(inputId: String?): Transport? = when {
        inputId == null -> null
        inputId in networkIds -> Transport.NETWORK
        inputId == "17" -> Transport.USB
        inputId == "33" -> Transport.BLUETOOTH
        else -> null
    }

    fun isTuner(inputId: String?) = inputId == "02"

    // ------------------------------------------------------------------ listening modes

    val standardModes: List<Pair<String, String>> = listOf(
        "0006" to "Auto surround", "0001" to "Stereo", "0010" to "Standard",
        "0112" to "Extended stereo", "0007" to "Direct", "0008" to "Pure Direct",
    )

    val advancedModes: List<Pair<String, String>> = listOf(
        "0101" to "Action", "0102" to "Drama", "0103" to "Sci-Fi",
        "0105" to "Ent. show", "0109" to "Sports", "0110" to "Classical",
        "0111" to "Rock/Pop",
    )

    fun modeName(id: String): String =
        (standardModes + advancedModes).firstOrNull { it.first == id }?.second ?: "Mode $id"

    // ------------------------------------------------------------------ volume & tone

    const val MAIN_VOLUME_ZERO_DB = 161
    const val MAIN_VOLUME_MAX = 185
    const val ZONE2_VOLUME_MAX = 81

    /** Main zone: raw 161 = 0 dB, 0.5 dB per step, 0 = mute floor (-80 dB). */
    fun volumeToDb(raw: Int): Double = (raw - MAIN_VOLUME_ZERO_DB) / 2.0

    /** Zone 2: raw 81 = 0 dB, 1 dB per step. */
    fun zone2VolumeToDb(raw: Int): Double = (raw - ZONE2_VOLUME_MAX).toDouble()

    fun formatDb(db: Double): String = when {
        db > 0.0 -> String.format(Locale.US, "+%.1f", db)
        db == 0.0 -> "0.0"
        else -> String.format(Locale.US, "%.1f", db).replace('-', '−')
    }

    // Tone controls: 00 = +6 dB, 06 = 0 dB, 12 = -6 dB
    fun toneParamToDb(param: Int): Int = (6 - param).coerceIn(-6, 6)
    fun toneDbToParam(db: Int): Int = (6 - db).coerceIn(0, 12)
    fun formatToneDb(db: Int): String = if (db > 0) "+$db dB" else "$db dB"

    // ------------------------------------------------------------------ DSP options (codes only; labels live in the UI)

    val phaseControlCodes = listOf("0", "1", "2")
    val dialogEnhancementCodes = listOf("0", "1", "2", "3", "4", "5")
    val mcaccMemories = (1..6).map { "$it" }

    // ------------------------------------------------------------------ tuner

    val tunerClasses: List<String> = listOf("A", "B", "C", "D", "E", "F", "G")
    val tunerPresetNumbers: List<String> = (1..9).map { "%02d".format(it) }

    /** "FRF10430" -> FM 104.30 MHz, "FRA00531" -> AM 531 kHz. */
    fun parseTunerFrequency(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("FRF") -> {
                val num = trimmed.drop(3).toIntOrNull() ?: return null
                "FM" to String.format(Locale.US, "%.2f MHz", num / 100.0)
            }
            trimmed.startsWith("FRA") -> {
                val num = trimmed.drop(3).toIntOrNull() ?: return null
                "AM" to "$num kHz"
            }
            else -> null
        }
    }

    /** "PRA01" -> (A, 01). */
    fun parseTunerPreset(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("PR") || trimmed.length < 4) return null
        val payload = trimmed.drop(2)
        return if (payload[0].isLetter()) {
            val num = payload.drop(1).filter { it.isDigit() }.take(2).padStart(2, '0')
            payload[0].uppercase() to num
        } else {
            "A" to payload.take(2)
        }
    }

    /** "TQA1\"FIP\"" or "TQA01\"FIP\"" -> FIP. Class letter and preset digits are skipped. */
    fun parseTunerStationName(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("TQ")) return ""
        var payload = trimmed.drop(2)
        if (payload.isNotEmpty() && payload[0].isLetter()) payload = payload.drop(1)
        payload = payload.dropWhile { it.isDigit() }
        return payload.trim().trim('"').trim()
    }

    // ------------------------------------------------------------------ on-screen display (network / USB)

    data class GepPayload(val lineNumber: Int, val lineDataType: Int, val text: String)

    /**
     * Display lines for network (GEH), USB (GEI) and legacy (GEP) screens:
     * `GEH` + line(2) + focus(1) + data type(2) + "text".
     */
    fun parseGepLine(raw: String): GepPayload? {
        val trimmed = raw.trim()
        if (trimmed.length < 8) return null
        val prefix = trimmed.take(3)
        if (prefix != "GEH" && prefix != "GEI" && prefix != "GEP") return null
        val lineNo = trimmed.substring(3, 5).toIntOrNull() ?: return null
        val dataType = trimmed.substring(6, 8).toIntOrNull() ?: 0
        val text = trimmed.substring(8).trim().trim('"').trim()
        return GepPayload(lineNo, dataType, text)
    }

    /** `GCH` + screen type(2) + …: types 02..05 are "now playing" screens, others are lists/menus. */
    fun parseScreenType(raw: String): Int? {
        val trimmed = raw.trim()
        val prefix = trimmed.take(3)
        if (prefix != "GCH" && prefix != "GCI" && prefix != "GCP") return null
        return trimmed.drop(3).take(2).toIntOrNull()
    }

    fun isPlaybackScreen(screenType: Int) = screenType in 2..5

    /** Front panel text: "FL" + 2 hex flag chars + up to 14 characters encoded as 2 hex digits each. */
    fun decodeFrontDisplay(line: String): String =
        line.drop(4).chunked(2).asSequence()
            .mapNotNull { it.toIntOrNull(16) }
            .filter { it in 32..126 }
            .map { it.toChar() }
            .joinToString("")
            .trim()
}
