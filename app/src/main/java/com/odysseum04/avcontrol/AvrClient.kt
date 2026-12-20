package com.odysseum04.avcontrol

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class AvrState(
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val reconnecting: Boolean = false,
    val reconnectCountdown: Int = 0,
    val reconnectAttempt: Int = 0,
    val status: String = "Not connected",
    val host: String = "",
    val port: Int = 0,
    // Main Zone
    val power: Boolean? = null,
    val volume: Int? = null,
    val muted: Boolean? = null,
    val input: String? = null,
    val listeningMode: String? = null,
    val display: String = "",
    // Zone 2
    val zone2Power: Boolean? = null,
    val zone2Volume: Int? = null,
    val zone2Muted: Boolean? = null,
    val zone2Input: String? = null,
    // Tone Controls
    val toneOn: Boolean? = null,
    val bass: Int? = null,     // 00 (+6dB) to 12 (-6dB), 06 = 0dB
    val treble: Int? = null,   // 00 (+6dB) to 12 (-6dB), 06 = 0dB
    // Tuner
    val tunerBand: String? = null,         // "FM" or "AM"
    val tunerFreqText: String? = null,     // e.g. "104.30 MHz"
    val tunerPresetClass: String? = null,  // e.g. "A" .. "G"
    val tunerPresetNumber: String? = null, // e.g. "01" .. "09"
    val tunerStationName: String? = null,
    // Media / Net Radio Metadata
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    val mediaAlbum: String? = null,
    val mediaFormat: String? = null,
    val mediaBitrate: String? = null,
    // Pioneer DSP Features
    val phaseControl: String? = null,      // "0": Off, "1": On, "2": Full Band
    val soundRetriever: Boolean? = null,   // true / false
    val mcaccMemory: String? = null,       // "1" .. "6"
    val dialogEnhancement: String? = null, // "0": Off, "1": Flat, "2" .. "5"
    val mcaccEq: Boolean? = null,
    val loudness: Boolean? = null,
)

data class LogLine(val id: Long, val outgoing: Boolean, val text: String)

class AvrClient(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(AvrState())
    val state: StateFlow<AvrState> = _state.asStateFlow()

    private val _log = MutableStateFlow<List<LogLine>>(emptyList())
    val log: StateFlow<List<LogLine>> = _log.asStateFlow()

    @Volatile
    var maxVolume: Int = 161

    var autoReconnect: Boolean = true

    @Volatile
    private var socket: Socket? = null
    @Volatile
    private var outbox = Channel<String>(CHANNEL_CAPACITY)
    private val jobs = CopyOnWriteArrayList<Job>()
    private var nextId = 0L

    @Volatile
    private var connecting = false

    private var activeHost: String = ""
    private var activePort23First: Boolean = false
    private var connectionJob: Job? = null
    @Volatile
    private var connectionGeneration = 0L
    private var reconnectJob: Job? = null
    private var backoffSec = 2
    private var reconnectAttemptCount = 0

    private fun addLog(outgoing: Boolean, text: String) {
        _log.update { (it + LogLine(nextId++, outgoing, text)).takeLast(200) }
    }

    fun connect(host: String, port23First: Boolean) {
        activeHost = host.trim()
        activePort23First = port23First
        cancelReconnect()
        if (activeHost.isBlank()) {
            disconnect(manual = true)
            return
        }
        backoffSec = 2
        reconnectAttemptCount = 0
        startConnectionAttempt()
    }

    private fun startConnectionAttempt() {
        connectionJob?.cancel()
        disconnectInternal()
        connecting = true
        val host = activeHost
        val port23First = activePort23First
        val generation = ++connectionGeneration
        _state.update {
            it.copy(
                connecting = true,
                reconnecting = false,
                reconnectCountdown = 0,
                status = "Connecting to $activeHost...",
            )
        }

        connectionJob = scope.launch(Dispatchers.IO) {
            val ports = if (port23First) listOf(23, 8102) else listOf(8102, 23)
            var s: Socket? = null
            var lastError: String? = null
            for (p in ports) {
                try {
                    val candidate = Socket()
                    candidate.connect(InetSocketAddress(host, p), 3000)
                    candidate.tcpNoDelay = true
                    s = candidate
                    break
                } catch (e: Exception) {
                    lastError = e.message
                }
            }

            if (generation != connectionGeneration) {
                try {
                    s?.close()
                } catch (_: Exception) {
                }
                return@launch
            }
            connecting = false

            if (s == null) {
                val err = lastError ?: "Unable to connect"
                _state.update {
                    it.copy(
                        connected = false,
                        connecting = false,
                        status = "Cannot connect: $err"
                    )
                }
                if (autoReconnect && activeHost.isNotBlank()) {
                    scheduleReconnect()
                }
                return@launch
            }

            socket = s
            val box = Channel<String>(CHANNEL_CAPACITY)
            outbox = box
            backoffSec = 2
            reconnectAttemptCount = 0

            _state.update {
                it.copy(
                    connected = true,
                    connecting = false,
                    reconnecting = false,
                    reconnectCountdown = 0,
                    reconnectAttempt = 0,
                    status = "Connected to $activeHost:${s.port}",
                    host = activeHost,
                    port = s.port
                )
            }

            jobs.add(launch { writeLoop(s, box) })
            jobs.add(launch { readLoop(s) })
            jobs.add(launch { pollLoop() })
            refreshAll()
        }
    }

    fun disconnect(manual: Boolean = true) {
        if (manual) {
            cancelReconnect()
        }
        connectionGeneration++
        connectionJob?.cancel()
        connectionJob = null
        connecting = false
        disconnectInternal()
        _state.update { (_, _, _, _, _, previousStatus) ->
            AvrState(
                status = if (manual) "Disconnected" else previousStatus,
                host = activeHost,
            )
        }
    }

    private fun disconnectInternal() {
        val s = socket
        socket = null
        jobs.forEach { it.cancel() }
        jobs.clear()
        outbox.close()
        try {
            s?.close()
        } catch (_: Exception) {
        }
    }

    private fun cancelReconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        _state.update { it.copy(reconnecting = false, reconnectCountdown = 0) }
    }

    fun retryNow() {
        cancelReconnect()
        if (activeHost.isNotBlank()) {
            startConnectionAttempt()
        }
    }

    private fun scheduleReconnect() {
        if (!autoReconnect || activeHost.isBlank()) return
        cancelReconnect()

        reconnectAttemptCount++
        val waitTime = backoffSec
        backoffSec = min(backoffSec * 2, 30)

        reconnectJob = scope.launch {
            for (remaining in waitTime downTo 1) {
                _state.update {
                    it.copy(
                        connected = false,
                        connecting = false,
                        reconnecting = true,
                        reconnectCountdown = remaining,
                        reconnectAttempt = reconnectAttemptCount,
                        status = "Connection lost. Reconnecting in ${remaining}s (attempt #$reconnectAttemptCount)...",
                    )
                }
                delay(1.seconds)
            }
            _state.update { it.copy(reconnecting = false, reconnectCountdown = 0) }
            startConnectionAttempt()
        }
    }

    private fun onLost(s: Socket) {
        if (socket !== s) return
        disconnectInternal()
        _state.update {
            it.copy(
                connected = false,
                connecting = false,
                status = "Connection lost"
            )
        }
        if (autoReconnect && activeHost.isNotBlank()) {
            scheduleReconnect()
        }
    }

    private suspend fun writeLoop(s: Socket, box: Channel<String>) = withContext(Dispatchers.IO) {
        val out = s.getOutputStream()
        for (cmd in box) {
            try {
                out.write((cmd + "\r").toByteArray(Charsets.US_ASCII))
                out.flush()
                addLog(outgoing = true, text = cmd)
            } catch (_: Exception) {
                onLost(s)
                return@withContext
            }
            delay(100.milliseconds)
        }
    }

    private fun readLoop(s: Socket) {
        val sb = StringBuilder()
        val buf = ByteArray(512)
        try {
            val input = s.getInputStream()
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                for (i in 0 until n) {
                    val c = (buf[i].toInt() and 0xFF).toChar()
                    if ((c == '\r') || (c == '\n')) {
                        if (sb.isNotEmpty()) {
                            handle(sb.toString())
                            sb.setLength(0)
                        }
                    } else {
                        sb.append(c)
                    }
                }
            }
        } catch (_: Exception) {
        }
        onLost(s)
    }

    private suspend fun pollLoop() {
        while (true) {
            delay(20.seconds)
            send("?P")
            send("?V")
            send("?AP")
            send("?ZV")
        }
    }

    private fun handle(line: String) {
        addLog(outgoing = false, text = line)
        when {
            // Main zone power & status
            line.startsWith("PWR") -> {
                val on = line.drop(3) == "0"
                val wasOn = _state.value.power
                _state.update { it.copy(power = on) }
                if ((on && wasOn != true)) scope.launch { delay(2.seconds); refreshAll() }
            }
            line.startsWith("VOL") -> {
                val v = line.drop(3).toIntOrNull()
                if (v != null) _state.update { it.copy(volume = v) }
            }
            line.startsWith("MUT") -> _state.update { it.copy(muted = line.drop(3) == "0") }
            line.startsWith("FN") -> {
                val inputId = line.drop(2)
                _state.update { it.copy(input = inputId) }
                if (inputId == "02") {
                    refreshTuner()
                } else if (inputId in listOf("26", "17", "44", "45")) {
                    refreshMediaInfo()
                }
            }
            line.startsWith("SR") -> _state.update { it.copy(listeningMode = line.drop(2)) }
            line.startsWith("FL") -> _state.update { it.copy(display = decodeFl(line)) }

            // Tuner
            line.startsWith("FRF") || line.startsWith("FRA") -> {
                Catalog.parseTunerFrequency(line)?.let { (band, freq) ->
                    _state.update { it.copy(tunerBand = band, tunerFreqText = freq) }
                }
            }
            line.startsWith("PR") -> {
                Catalog.parseTunerPreset(line)?.let { (cls, num) ->
                    _state.update { it.copy(tunerPresetClass = cls, tunerPresetNumber = num) }
                    send("?FR")
                    send("?TQ")
                }
            }
            line.startsWith("TQ") -> {
                val name = Catalog.parseTunerStationName(line)
                if (name.isNotBlank()) {
                    _state.update { it.copy(tunerStationName = name) }
                }
            }

            // Media / Net Radio metadata
            line.startsWith("GEP") || line.startsWith("GEH") -> {
                Catalog.parseGepLine(line)?.let { (lineNumber, lineDataType, text) ->
                    _state.update { current ->
                        when (lineDataType) {
                            20 -> current.copy(mediaTitle = text)
                            21 -> current.copy(mediaArtist = text)
                            22 -> current.copy(mediaAlbum = text)
                            26 -> current.copy(mediaFormat = text)
                            27, 29 -> current.copy(mediaBitrate = text)
                            else -> {
                                when (lineNumber) {
                                    1 -> if (current.mediaTitle.isNullOrBlank()) current.copy(mediaTitle = text) else current
                                    2 -> if (current.mediaArtist.isNullOrBlank()) current.copy(mediaArtist = text) else current
                                    3 -> if (current.mediaAlbum.isNullOrBlank()) current.copy(mediaAlbum = text) else current
                                    else -> current
                                }
                            }
                        }
                    }
                }
            }

            // Pioneer DSP Features
            line.startsWith("IS") -> _state.update { it.copy(phaseControl = line.drop(2).trim()) }
            line.startsWith("ATA") -> _state.update { it.copy(soundRetriever = line.drop(3).trim() == "1") }
            line.startsWith("HA") -> _state.update { it.copy(soundRetriever = line.drop(2).trim() == "1") }
            line.startsWith("MC") -> _state.update { it.copy(mcaccMemory = line.drop(2).trim()) }
            line.startsWith("ATH") -> _state.update { it.copy(dialogEnhancement = line.drop(3).trim()) }
            line.startsWith("ATC") -> _state.update { it.copy(mcaccEq = line.drop(3).trim() == "1") }
            line.startsWith("ATW") -> _state.update { it.copy(loudness = line.drop(3).trim() == "1") }

            // Zone 2
            line.startsWith("APR") -> {
                val on = line.drop(3) == "0"
                val wasOn = _state.value.zone2Power
                _state.update { it.copy(zone2Power = on) }
                if (on && wasOn != true) scope.launch { delay(1.seconds); refreshZone2() }
            }
            line.startsWith("ZV") -> {
                val v = line.drop(2).toIntOrNull()
                if (v != null) _state.update { it.copy(zone2Volume = v) }
            }
            line.startsWith("Z2MUT") -> _state.update { it.copy(zone2Muted = line.drop(5) == "0") }
            line.startsWith("Z2F") -> _state.update { it.copy(zone2Input = line.drop(3)) }

            // Tone Controls
            line.startsWith("TO") -> {
                val on = line.drop(2) == "1"
                _state.update { it.copy(toneOn = on) }
            }
            line.startsWith("BA") -> {
                val b = line.drop(2).toIntOrNull()
                if (b != null) _state.update { it.copy(bass = b) }
            }
            line.startsWith("TR") -> {
                val t = line.drop(2).toIntOrNull()
                if (t != null) _state.update { it.copy(treble = t) }
            }

            line.startsWith("E0") -> _state.update { it.copy(status = "Receiver refused command ($line)") }
        }
    }

    private fun decodeFl(line: String): String =
        line.drop(4).chunked(2).asSequence()
            .mapNotNull { it.toIntOrNull(16) }
            .filter { (it in 32..126) }
            .map { it.toChar() }
            .joinToString("")
            .trim()

    fun send(cmd: String) {
        if (socket == null) return
        outbox.trySend(cmd.trim())
    }

    fun refreshAll() {
        listOf(
            "?P", "?V", "?M", "?F", "?S", "?FL",
            "?AP", "?ZV", "?Z2M", "?ZS"
        ).forEach { send(it) }
        refreshTone()
        refreshDspSettings()
        val curInput = _state.value.input
        if (curInput == "02") {
            refreshTuner()
        } else if (curInput in listOf("26", "17", "44", "45")) {
            refreshMediaInfo()
        }
    }

    fun refreshZone2() {
        listOf("?AP", "?ZV", "?Z2M", "?ZS").forEach { send(it) }
    }

    fun refreshTone() {
        listOf("?TO", "?BA", "?TR").forEach { send(it) }
    }

    // --- Main Zone Controls ---
    fun powerOn() {
        send("PO")
        scope.launch { delay(4.seconds); send("?P") }
    }

    fun powerOff() {
        send("PF")
        scope.launch { delay(1500.milliseconds); send("?P") }
    }

    fun volumeUp() {
        val v = _state.value.volume
        if ((v != null && v >= maxVolume)) return
        send("VU")
    }

    fun volumeDown() = send("VD")
    fun setVolume(raw: Int) = send("%03dVL".format(raw.coerceIn(0, maxVolume)))
    fun setMute(mute: Boolean) = send(if (mute) "MO" else "MF")
    fun selectInput(id: String) = send("${id}FN")
    fun setListeningMode(id: String) = send("${id}SR")

    // --- Zone 2 Controls ---
    fun zone2PowerOn() {
        send("AP")
        scope.launch { delay(3.seconds); refreshZone2() }
    }

    fun zone2PowerOff() {
        send("AF")
        scope.launch { delay(1500.milliseconds); send("?AP") }
    }

    fun zone2VolumeUp() = send("ZU")
    fun zone2VolumeDown() = send("ZD")
    fun setZone2Volume(raw: Int) = send("%02dZV".format(raw.coerceIn(0, 81)))
    fun setZone2Mute(mute: Boolean) = send(if (mute) "Z2MO" else "Z2MF")
    fun selectZone2Input(id: String) = send("${id}ZS")

    // --- Tone Controls ---
    fun setTone(on: Boolean) = send(if (on) "1TO" else "0TO")
    fun setBass(param0To12: Int) = send("%02dBA".format(param0To12.coerceIn(0, 12)))
    fun setTreble(param0To12: Int) = send("%02dTR".format(param0To12.coerceIn(0, 12)))
    fun bassUp() = send("BI")
    fun bassDown() = send("BD")
    fun trebleUp() = send("TI")
    fun trebleDown() = send("TD")

    // --- Tuner Controls ---
    fun tunerTuneUp() = send("TU")
    fun tunerTuneDown() = send("TD")
    fun tunerPresetUp() = send("TP")
    fun tunerPresetDown() = send("TM")
    fun setTunerBand(fm: Boolean) = send(if (fm) "00TB" else "01TB")
    fun selectTunerPreset(bandClass: String, presetNum: String) = send(bandClass + presetNum + "PR")
    fun refreshTuner() {
        listOf("?PR", "?FR", "?TQ").forEach { send(it) }
    }

    // --- Media & Net Radio Controls ---
    fun refreshMediaInfo() = send("?GEP")

    // --- Pioneer DSP Enhancements ---
    fun setPhaseControl(mode: String) = send("${mode}IS")
    fun setSoundRetriever(on: Boolean) = send(if (on) "1ATA" else "0ATA")
    fun setMcaccMemory(memory1To6: String) = send("${memory1To6}MC")
    fun setDialogEnhancement(level0To5: String) = send("${level0To5}ATH")
    fun setMcaccEq(on: Boolean) = send(if (on) "1ATC" else "0ATC")
    fun setLoudness(on: Boolean) = send(if (on) "1ATW" else "0ATW")
    fun refreshDspSettings() {
        listOf("?IS", "?ATA", "?MC", "?ATH", "?ATC", "?ATW").forEach { send(it) }
    }

    // --- Navigation (D-Pad) Controls ---
    fun cursorUp() = send("CUP")
    fun cursorDown() = send("CDN")
    fun cursorLeft() = send("CLE")
    fun cursorRight() = send("CRI")
    fun cursorEnter() = send("CEN")
    fun cursorReturn() = send("CRT")

    // --- Media / Transport Controls ---
    fun mediaPlay() = send("10PB")
    fun mediaPause() = send("11PB")
    fun mediaStop() = send("20PB")
    fun mediaPrev() = send("12PB")
    fun mediaNext() = send("13PB")

    private companion object {
        const val CHANNEL_CAPACITY = 32
    }
}
