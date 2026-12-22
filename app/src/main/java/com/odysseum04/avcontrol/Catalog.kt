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
        Source("21", "HDMI 3", SourceKind.HDMI),
        Source("22", "HDMI 4", SourceKind.HDMI),
        Source("23", "HDMI 5", SourceKind.HDMI),
        Source("01", "CD", SourceKind.CD),
        Source("02", "Tuner", SourceKind.TUNER),
        Source("17", "iPod/USB", SourceKind.USB),
        Source("38", "Internet radio", SourceKind.NETWORK),
        Source("44", "Media server", SourceKind.NETWORK),
        Source("45", "Favorites", SourceKind.NETWORK),
        Source("33", "Adapter port", SourceKind.BLUETOOTH),
    )

    /**
     * Sources that can feed Zone 2 on the VSX-922 (Pioneer FY13 command list, "**ZS"). Zone 2 is an analogue
     * output on this model: HDMI, BD, network and iPod/USB sources are refused with E06.
     */
    val zone2SourceIds: List<String> = listOf("04", "05", "06", "15", "01", "02", "33")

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

    // Codes from the "Listening Modes" sheet of Pioneer's FY13 command list, VSX-922 columns.
    val standardModes: List<Pair<String, String>> = listOf(
        "0006" to "Auto surround", "0009" to "Stereo", "0010" to "Standard",
        "0112" to "Extended stereo", "0007" to "Direct", "0008" to "Pure Direct",
    )

    val advancedModes: List<Pair<String, String>> = listOf(
        "0101" to "Action", "0103" to "Drama", "0102" to "Sci-Fi",
        "0105" to "Mono film", "0104" to "Ent. show", "0106" to "Expanded",
        "0116" to "TV surround", "0118" to "Adv. game", "0117" to "Sports",
        "0107" to "Classical", "0110" to "Rock/Pop", "0109" to "Unplugged",
    )

    /** Other modes the receiver can report (set from its own remote or picked automatically). */
    private val otherModeNames: Map<String, String> = mapOf(
        "0001" to "Stereo", "0005" to "Auto / Direct", "0100" to "Advanced surround",
        "0012" to "Pro Logic", "0013" to "PLII Movie", "0014" to "PLII Music", "0015" to "PLII Game",
        "0018" to "PLIIx Movie", "0019" to "PLIIx Music", "0020" to "PLIIx Game", "0031" to "PLIIz Height",
        "0032" to "Wide surr. movie", "0033" to "Wide surr. music", "0016" to "Neo:6 Cinema", "0017" to "Neo:6 Music",
        "0021" to "Multi-ch", "0022" to "Multi-ch + EX", "0023" to "Multi-ch + PLIIx Movie",
        "0024" to "Multi-ch + PLIIx Music", "0034" to "Multi-ch + PLIIz Height",
        "0035" to "Multi-ch + Wide movie", "0036" to "Multi-ch + Wide music", "0025" to "DTS-ES Neo:6",
        "0026" to "DTS-ES Matrix", "0027" to "DTS-ES Discrete", "0030" to "DTS-ES 8ch",
        "0003" to "Front stage focus", "0004" to "Front stage wide", "0153" to "Retriever Air",
        "0113" to "Phones surround", "0151" to "Auto level control",
    )

    /** Pro Logic II, set directly. Offered for moments, next to "Standard" which picks one by itself. */
    val proLogicModes: List<Pair<String, String>> = listOf("0013" to "PLII Movie", "0014" to "PLII Music")

    /** What a moment can set. */
    val momentModes: List<Pair<String, String>> = standardModes + proLogicModes + advancedModes

    /** What the receiver reports while it is in "Standard": Pro Logic and its variants, or plain multichannel decoding. */
    private val standardReports = setOf(
        "0010", "0012", "0013", "0014", "0015", "0016", "0017", "0018", "0019", "0020", "0031", "0032", "0033",
        "0021", "0022", "0023", "0024", "0025", "0026", "0027", "0030", "0034", "0035", "0036",
    )

    /**
     * True when the receiver, reporting [reported], already plays in the mode [wanted]. "Standard" steps to the next
     * Pro Logic mode each time it is sent, so sending it again would change the sound.
     */
    fun isModeActive(wanted: String, reported: String?): Boolean =
        reported != null && (reported == wanted || (wanted == STANDARD_MODE && reported in standardReports))

    private const val STANDARD_MODE = "0010"

    fun modeName(id: String): String =
        (standardModes + advancedModes).firstOrNull { it.first == id }?.second ?: otherModeNames[id] ?: "Mode $id"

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

    // "2IS" (Full Band Phase Control) only exists on models that have it; the VSX-922 has plain Phase Control.
    val phaseControlCodes = listOf("0", "1")
    val dialogEnhancementCodes = listOf("0", "1", "2", "3", "4", "5")
    val mcaccMemories = (1..6).map { "$it" }

    // ------------------------------------------------------------------ answers

    private val queryAnswers = mapOf(
        "?P" to "PWR", "?V" to "VOL", "?M" to "MUT", "?F" to "FN", "?S" to "SR", "?FL" to "FL",
        "?AP" to "APR", "?ZV" to "ZV", "?Z2M" to "Z2MUT", "?ZS" to "Z2F",
        "?TO" to "TO", "?BA" to "BA", "?TR" to "TR", "?PR" to "PR", "?FR" to "FR", "?TQ" to "TQ",
        "?IS" to "IS", "?MC" to "MC", "?ATA" to "ATA", "?ATC" to "ATC", "?ATH" to "ATH", "?ATW" to "ATW",
        "?GAH" to "GBH", "?GAI" to "GBI",
    )

    private val actionAnswers = mapOf(
        "PO" to "PWR", "PF" to "PWR", "MO" to "MUT", "MF" to "MUT", "VU" to "VOL", "VD" to "VOL",
        "APO" to "APR", "APF" to "APR", "Z2MO" to "Z2MUT", "Z2MF" to "Z2MUT", "ZU" to "ZV", "ZD" to "ZV",
        "TFI" to "FR", "TFD" to "FR", "TPI" to "PR", "TPD" to "PR",
        "CUP" to "R", "CDN" to "R", "CLE" to "R", "CRI" to "R", "CEN" to "R", "CRT" to "R", "HM" to "HM",
    )

    /** Commands made of a parameter and a suffix, longest suffix first: "05FN", "0006SR", "B04PR". */
    private val suffixAnswers = listOf(
        "ATA" to "ATA", "ATC" to "ATC", "ATH" to "ATH", "ATW" to "ATW",
        "FN" to "FN", "SR" to "SR", "VL" to "VOL", "ZV" to "ZV", "ZS" to "Z2F", "TO" to "TO", "BA" to "BA", "TR" to "TR",
        "PR" to "PR", "TN" to "FR", "IS" to "IS", "MC" to "MC", "NW" to "NXA", "IP" to "IQA", "BT" to "BUA",
    )

    /** How the line that answers [command] starts, or `null` when the app does not know the command. */
    fun answerPrefix(command: String): String? =
        queryAnswers[command] ?: actionAnswers[command]
            ?: if (command.startsWith("?")) null else suffixAnswers.firstOrNull { (suffix, _) -> command.length > suffix.length && command.endsWith(suffix) }?.second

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

    /** Key used for preset names: class letter + preset number without padding ("B", "04" -> "B4"). */
    fun tunerPresetKey(bandClass: String, number: String): String =
        bandClass.uppercase() + (number.trimStart('0').ifEmpty { "0" })

    /**
     * "TQB4\"FIP     \"" -> ("B4", "FIP"). `?TQ` answers with all 63 preset names (TQA1 … TQG9), each padded to
     * 8 characters, so the caller must keep the one that matches the current preset.
     */
    fun parseTunerPresetName(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("TQ") || trimmed.length < 4 || !trimmed[2].isLetter()) return null
        val digits = trimmed.drop(3).takeWhile { it.isDigit() }
        if (digits.isEmpty()) return null
        val name = trimmed.drop(3 + digits.length).trim().trim('"').trim()
        return tunerPresetKey(trimmed[2].toString(), digits) to name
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

    /** `GCH` + screen type(2) + …: types 02..06 are "now playing" screens (play, pause, fwd, rev, stop). */
    fun parseScreenType(raw: String): Int? {
        val trimmed = raw.trim()
        val prefix = trimmed.take(3)
        if (prefix != "GCH" && prefix != "GCI" && prefix != "GCP") return null
        return trimmed.drop(3).take(2).toIntOrNull()
    }

    fun isPlaybackScreen(screenType: Int) = screenType in 2..6

    /** Front panel text: "FL" + 2 hex flag chars + up to 14 characters encoded as 2 hex digits each. */
    fun decodeFrontDisplay(line: String): String =
        line.drop(4).chunked(2).asSequence()
            .mapNotNull { it.toIntOrNull(16) }
            .filter { it in 32..126 }
            .map { it.toChar() }
            .joinToString("")
            .trim()
}
