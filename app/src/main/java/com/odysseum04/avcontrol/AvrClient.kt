package com.odysseum04.avcontrol

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Where the TCP link to the receiver stands. The UI turns this into words. */
sealed interface Link {
    data object Idle : Link
    data class Connecting(val host: String) : Link
    data class Connected(val host: String, val port: Int) : Link
    data class Reconnecting(val inSeconds: Int, val attempt: Int, val reason: String?) : Link
    data class Failed(val reason: String?) : Link
}

/** Everything we know about the receiver. `null` means "not reported yet". */
data class AvrState(
    val link: Link = Link.Idle,
    // Main zone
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
    // Tone
    val toneOn: Boolean? = null,
    val bass: Int? = null,     // 00 (+6 dB) .. 12 (-6 dB), 06 = 0 dB
    val treble: Int? = null,
    // Tuner
    val tunerBand: String? = null,
    val tunerFreqText: String? = null,
    val tunerPresetClass: String? = null,
    val tunerPresetNumber: String? = null,
    val tunerStationName: String? = null,
    /** Preset names reported by ?TQ, keyed like "B4". */
    val tunerPresetNames: Map<String, String> = emptyMap(),
    // Network / USB metadata
    val mediaTitle: String? = null,
    val mediaArtist: String? = null,
    val mediaAlbum: String? = null,
    val mediaFormat: String? = null,
    val mediaBitrate: String? = null,
    // DSP
    val phaseControl: String? = null,
    val soundRetriever: Boolean? = null,
    val mcaccMemory: String? = null,
    val dialogEnhancement: String? = null,
    val mcaccEq: Boolean? = null,
    val loudnessManagement: Boolean? = null,
) {
    val connected get() = link is Link.Connected
    val mainReady get() = connected && power == true
    val zone2Ready get() = connected && zone2Power == true
}

data class LogLine(val id: Long, val outgoing: Boolean, val text: String)

sealed interface AvrEvent {
    /** The receiver answered E02/E03/E04/E06…: the command is unavailable right now. */
    data class Rejected(val code: String, val command: String?) : AvrEvent
}

/**
 * One TCP session with a Pioneer receiver (port 8102 or 23), with automatic reconnection.
 * Commands are queued and written one by one with a short gap, as the receiver requires.
 */
class AvrClient(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(AvrState())
    val state: StateFlow<AvrState> = _state.asStateFlow()

    private val _log = MutableStateFlow<List<LogLine>>(emptyList())
    val log: StateFlow<List<LogLine>> = _log.asStateFlow()

    private val _events = MutableSharedFlow<AvrEvent>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<AvrEvent> = _events.asSharedFlow()

    @Volatile var maxVolume: Int = Catalog.MAIN_VOLUME_ZERO_DB
    @Volatile var autoReconnect: Boolean = true

    @Volatile private var socket: Socket? = null
    @Volatile private var outbox = Channel<String>(CHANNEL_CAPACITY)
    @Volatile private var lastSent: String? = null

    /** Tuner preset names by key ("A1" … "G9"), filled by the 63 `TQ` lines that answer `?TQ`. */
    private val tunerNames = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val sessionJobs = CopyOnWriteArrayList<Job>()
    private val logIds = AtomicLong()

    @Volatile private var host: String = ""
    @Volatile private var preferredPort: Int = DEFAULT_PORT
    @Volatile private var generation = 0L
    private var connectionJob: Job? = null
    private var reconnectJob: Job? = null
    private var backoffSec = 2
    private var attempt = 0

    // ------------------------------------------------------------------ connection

    fun connect(host: String, preferredPort: Int = DEFAULT_PORT) {
        this.host = host.trim()
        this.preferredPort = preferredPort
        cancelReconnect()
        if (this.host.isBlank()) {
            disconnect()
            return
        }
        backoffSec = 2
        attempt = 0
        startAttempt()
    }

    /** Retry immediately, skipping the back-off countdown. */
    fun retryNow() {
        cancelReconnect()
        if (host.isNotBlank()) startAttempt()
    }

    /** Close the link and forget the receiver state. No reconnection is scheduled. */
    fun disconnect() {
        cancelReconnect()
        generation++
        connectionJob?.cancel()
        connectionJob = null
        closeSession()
        tunerNames.clear()
        _state.value = AvrState()
    }

    val isLinkActive: Boolean
        get() = _state.value.link.let { it is Link.Connected || it is Link.Connecting || it is Link.Reconnecting }

    private fun startAttempt() {
        connectionJob?.cancel()
        closeSession()
        val target = host
        val gen = ++generation
        _state.update { it.copy(link = Link.Connecting(target)) }

        connectionJob = scope.launch(Dispatchers.IO) {
            val ports = listOf(preferredPort) + listOf(DEFAULT_PORT, TELNET_PORT).filter { it != preferredPort }
            var opened: Socket? = null
            var lastError: String? = null
            for (port in ports) {
                try {
                    opened = Socket().apply {
                        connect(InetSocketAddress(target, port), CONNECT_TIMEOUT_MS)
                        tcpNoDelay = true
                        keepAlive = true
                    }
                    break
                } catch (e: Exception) {
                    lastError = e.message
                }
            }

            if (gen != generation) {
                opened.closeQuietly()
                return@launch
            }
            val s = opened ?: run {
                onAttemptFailed(lastError)
                return@launch
            }

            socket = s
            val box = Channel<String>(CHANNEL_CAPACITY)
            outbox = box
            backoffSec = 2
            attempt = 0
            tunerNames.clear()
            _state.update { it.copy(link = Link.Connected(target, s.port), tunerPresetNames = emptyMap()) }

            sessionJobs += launch { writeLoop(s, box) }
            sessionJobs += launch { readLoop(s) }
            sessionJobs += launch { pollLoop() }
            refreshAll()
        }
    }

    private fun onAttemptFailed(reason: String?) {
        if (autoReconnect && host.isNotBlank()) {
            scheduleReconnect(reason)
        } else {
            _state.value = AvrState(link = Link.Failed(reason))
        }
    }

    private fun closeSession() {
        val s = socket
        socket = null
        sessionJobs.forEach { it.cancel() }
        sessionJobs.clear()
        outbox.close()
        s.closeQuietly()
    }

    private fun cancelReconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
    }

    private fun scheduleReconnect(reason: String?) {
        cancelReconnect()
        attempt++
        val wait = backoffSec
        backoffSec = min(backoffSec * 2, MAX_BACKOFF_SEC)
        val currentAttempt = attempt
        reconnectJob = scope.launch {
            for (remaining in wait downTo 1) {
                // Keep nothing from the previous session: values would be stale.
                _state.value = AvrState(link = Link.Reconnecting(remaining, currentAttempt, reason))
                delay(1.seconds)
            }
            startAttempt()
        }
    }

    private fun onLost(s: Socket, reason: String?) {
        if (socket !== s) return
        closeSession()
        onAttemptFailed(reason)
    }

    // ------------------------------------------------------------------ I/O loops

    private suspend fun writeLoop(s: Socket, box: Channel<String>) = withContext(Dispatchers.IO) {
        val out = s.getOutputStream()
        try {
            // The receiver's network CPU may be dozing: a bare CR wakes it up before the first real command.
            out.write('\r'.code)
            out.flush()
            delay(WAKE_DELAY)
            for (cmd in box) {
                if (needsWake(cmd)) {
                    // Pioneer "Notice 1": in standby the main CPU sleeps and only uses the first CR to wake up,
                    // so the command itself would be lost. Send CR, wait at least 100 ms, then the command.
                    out.write('\r'.code)
                    out.flush()
                    delay(WAKE_DELAY)
                }
                out.write((cmd + "\r").toByteArray(Charsets.US_ASCII))
                out.flush()
                lastSent = cmd
                addLog(outgoing = true, text = cmd)
                delay(COMMAND_GAP)
            }
        } catch (e: Exception) {
            onLost(s, e.message) // no-op if this session was already closed on purpose
        }
    }

    private fun needsWake(cmd: String): Boolean {
        val st = _state.value
        return cmd == "PO" || cmd == "APO" || (st.power != true && st.zone2Power != true)
    }

    private fun readLoop(s: Socket) {
        val sb = StringBuilder()
        val buf = ByteArray(1024)
        var reason: String? = null
        try {
            val input = s.getInputStream()
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                for (i in 0 until n) {
                    val c = (buf[i].toInt() and 0xFF).toChar()
                    if (c == '\r' || c == '\n') {
                        if (sb.isNotEmpty()) {
                            handle(sb.toString())
                            sb.setLength(0)
                        }
                    } else {
                        sb.append(c)
                    }
                }
            }
        } catch (e: Exception) {
            reason = e.message
        }
        onLost(s, reason)
    }

    private suspend fun pollLoop() {
        while (true) {
            delay(POLL_INTERVAL)
            send("?P")
            send("?V")
            send("?AP")
            if (_state.value.zone2Power == true) send("?ZV")
            Catalog.transportFor(_state.value.input)?.displayQuery?.takeIf { it.isNotEmpty() }?.let(::send)
        }
    }

    private fun addLog(outgoing: Boolean, text: String) {
        val line = LogLine(logIds.incrementAndGet(), outgoing, text)
        _log.update { (it + line).takeLast(LOG_SIZE) }
    }

    fun clearLog() {
        _log.value = emptyList()
    }

    // ------------------------------------------------------------------ responses

    internal fun handle(line: String) {
        addLog(outgoing = false, text = line)
        when {
            line.startsWith("PWR") -> {
                val on = line.drop(3) == "0"
                val wasOn = _state.value.power
                _state.update { it.copy(power = on) }
                if (on && wasOn != true) scope.launch { delay(2.seconds); refreshAll() }
            }
            line.startsWith("VOL") -> line.drop(3).toIntOrNull()?.let { v -> _state.update { it.copy(volume = v) } }
            line.startsWith("MUT") -> _state.update { it.copy(muted = line.drop(3) == "0") }
            line.startsWith("FN") -> {
                val inputId = line.drop(2)
                val changed = inputId != _state.value.input
                _state.update {
                    if (changed) it.copy(input = inputId, mediaTitle = null, mediaArtist = null, mediaAlbum = null, mediaFormat = null, mediaBitrate = null)
                    else it.copy(input = inputId)
                }
                refreshSourceDetails(inputId)
            }
            line.startsWith("SR") -> _state.update { it.copy(listeningMode = line.drop(2)) }
            line.startsWith("FL") -> _state.update { it.copy(display = Catalog.decodeFrontDisplay(line)) }

            // Tuner
            line.startsWith("FRF") || line.startsWith("FRA") -> Catalog.parseTunerFrequency(line)?.let { (band, freq) ->
                _state.update { it.copy(tunerBand = band, tunerFreqText = freq) }
            }
            line.startsWith("PR") -> Catalog.parseTunerPreset(line)?.let { (cls, num) ->
                val name = tunerNames[Catalog.tunerPresetKey(cls, num)]
                _state.update {
                    it.copy(tunerPresetClass = cls, tunerPresetNumber = num, tunerStationName = name?.ifBlank { null })
                }
                send("?FR")
            }
            line.startsWith("TQ") -> Catalog.parseTunerPresetName(line)?.let { (key, name) ->
                tunerNames[key] = name
                _state.update {
                    val cls = it.tunerPresetClass
                    val num = it.tunerPresetNumber
                    val names = it.tunerPresetNames + (key to name)
                    if (cls != null && num != null && Catalog.tunerPresetKey(cls, num) == key) {
                        it.copy(tunerStationName = name.ifBlank { null }, tunerPresetNames = names)
                    } else {
                        it.copy(tunerPresetNames = names)
                    }
                }
            }

            // Network / USB on-screen display
            line.startsWith("GCH") || line.startsWith("GCI") || line.startsWith("GCP") -> {
                val type = Catalog.parseScreenType(line)
                if (type != null && !Catalog.isPlaybackScreen(type)) {
                    // Browsing a list: the previous track info no longer applies.
                    _state.update { it.copy(mediaTitle = null, mediaArtist = null, mediaAlbum = null) }
                }
            }
            line.startsWith("GEH") || line.startsWith("GEI") || line.startsWith("GEP") -> Catalog.parseGepLine(line)?.let { p ->
                _state.update { cur ->
                    when (p.lineDataType) {
                        20, 32 -> cur.copy(mediaTitle = p.text)   // track / channel
                        21 -> cur.copy(mediaArtist = p.text)
                        22, 33 -> cur.copy(mediaAlbum = p.text)   // album / station
                        26 -> cur.copy(mediaFormat = p.text)
                        27, 29 -> cur.copy(mediaBitrate = p.text)
                        else -> cur
                    }
                }
            }

            // DSP
            line.startsWith("IS") -> _state.update { it.copy(phaseControl = line.drop(2).trim()) }
            line.startsWith("ATA") -> _state.update { it.copy(soundRetriever = line.drop(3).trim() == "1") }
            line.startsWith("ATC") -> _state.update { it.copy(mcaccEq = line.drop(3).trim() == "1") }
            line.startsWith("ATH") -> _state.update { it.copy(dialogEnhancement = line.drop(3).trim()) }
            line.startsWith("ATW") -> _state.update { it.copy(loudnessManagement = line.drop(3).trim() == "1") }
            line.startsWith("MC") -> _state.update { it.copy(mcaccMemory = line.drop(2).trim()) }

            // Zone 2
            line.startsWith("APR") -> {
                val on = line.drop(3) == "0"
                val wasOn = _state.value.zone2Power
                _state.update { it.copy(zone2Power = on) }
                if (on && wasOn != true) scope.launch { delay(1.seconds); refreshZone2() }
            }
            line.startsWith("ZV") -> line.drop(2).toIntOrNull()?.let { v -> _state.update { it.copy(zone2Volume = v) } }
            line.startsWith("Z2MUT") -> _state.update { it.copy(zone2Muted = line.drop(5) == "0") }
            line.startsWith("Z2F") -> _state.update { it.copy(zone2Input = line.drop(3)) }

            // Tone
            line.startsWith("TO") -> _state.update { it.copy(toneOn = line.drop(2) == "1") }
            line.startsWith("BA") -> line.drop(2).toIntOrNull()?.let { b -> _state.update { it.copy(bass = b) } }
            line.startsWith("TR") -> line.drop(2).toIntOrNull()?.let { t -> _state.update { it.copy(treble = t) } }

            line.startsWith("E0") -> {
                // Queries are often refused for features the current source does not support; only report actions.
                val cmd = lastSent
                if (cmd != null && !cmd.startsWith("?")) _events.tryEmit(AvrEvent.Rejected(line, cmd))
            }
        }
    }

    // ------------------------------------------------------------------ commands

    fun send(cmd: String) {
        if (socket == null) return
        val clean = cmd.trim()
        if (clean.isNotEmpty()) outbox.trySend(clean)
    }

    fun refreshAll() {
        listOf("?P", "?V", "?M", "?F", "?S", "?FL", "?AP", "?ZV", "?Z2M", "?ZS").forEach(::send)
        refreshTone()
        refreshDsp()
        refreshSourceDetails(_state.value.input)
    }

    private fun refreshSourceDetails(inputId: String?) {
        if (Catalog.isTuner(inputId)) refreshTuner()
        Catalog.transportFor(inputId)?.displayQuery?.takeIf { it.isNotEmpty() }?.let(::send)
    }

    fun refreshZone2() = listOf("?AP", "?ZV", "?Z2M", "?ZS").forEach(::send)
    fun refreshTone() = listOf("?TO", "?BA", "?TR").forEach(::send)
    fun refreshTuner() {
        send("?PR")
        send("?FR")
        // ?TQ answers with all 63 preset names; later renames arrive on their own as TQ lines.
        if (tunerNames.isEmpty()) send("?TQ")
    }
    fun refreshMediaInfo() = Catalog.transportFor(_state.value.input)?.displayQuery?.takeIf { it.isNotEmpty() }?.let(::send)
    fun refreshDsp() = listOf("?IS", "?ATA", "?MC", "?ATH", "?ATC", "?ATW").forEach(::send)

    // Main zone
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
        if (v != null && v + 2 > maxVolume) return // VU moves by one dB (2 raw steps)
        send("VU")
    }

    fun volumeDown() = send("VD")
    fun setVolume(raw: Int) = send("%03dVL".format(raw.coerceIn(0, maxVolume)))
    fun setMute(mute: Boolean) = send(if (mute) "MO" else "MF")
    fun selectInput(id: String) = send("${id}FN")
    fun setListeningMode(id: String) = send("${id}SR")

    // Zone 2
    fun zone2PowerOn() {
        send("APO")
        scope.launch { delay(3.seconds); refreshZone2() }
    }

    fun zone2PowerOff() {
        send("APF")
        scope.launch { delay(1500.milliseconds); send("?AP") }
    }

    fun zone2VolumeUp() = send("ZU")
    fun zone2VolumeDown() = send("ZD")
    fun setZone2Volume(raw: Int) = send("%02dZV".format(raw.coerceIn(0, Catalog.ZONE2_VOLUME_MAX)))
    fun setZone2Mute(mute: Boolean) = send(if (mute) "Z2MO" else "Z2MF")
    fun selectZone2Input(id: String) = send("${id}ZS")

    // Tone
    fun setTone(on: Boolean) = send(if (on) "1TO" else "0TO")
    fun setBass(param0To12: Int) = send("%02dBA".format(param0To12.coerceIn(0, 12)))
    fun setTreble(param0To12: Int) = send("%02dTR".format(param0To12.coerceIn(0, 12)))

    // Tuner
    fun tunerFrequencyUp() = send("TFI")
    fun tunerFrequencyDown() = send("TFD")
    fun tunerPresetUp() = send("TPI")
    fun tunerPresetDown() = send("TPD")
    fun setTunerBand(fm: Boolean) = send(if (fm) "00TN" else "01TN")
    fun selectTunerPreset(bandClass: String, presetNum: String) = send(bandClass + presetNum + "PR")

    // DSP
    fun setPhaseControl(mode: String) = send("${mode}IS")
    fun setSoundRetriever(on: Boolean) = send(if (on) "1ATA" else "0ATA")
    fun setMcaccMemory(memory: String) = send("${memory}MC")
    fun setDialogEnhancement(level: String) = send("${level}ATH")
    fun setMcaccEq(on: Boolean) = send(if (on) "1ATC" else "0ATC")
    fun setLoudnessManagement(on: Boolean) = send(if (on) "1ATW" else "0ATW")

    // On-screen menu navigation
    fun cursorUp() = send("CUP")
    fun cursorDown() = send("CDN")
    fun cursorLeft() = send("CLE")
    fun cursorRight() = send("CRI")
    fun cursorEnter() = send("CEN")
    fun cursorReturn() = send("CRT")
    fun homeMenu() = send("HM")

    // Playback, for sources that support it
    fun transport(action: (Transport) -> String) {
        val t = Catalog.transportFor(_state.value.input) ?: return
        send(t.command(action(t)))
    }

    private fun Socket?.closeQuietly() {
        try {
            this?.close()
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val DEFAULT_PORT = 8102
        const val TELNET_PORT = 23
        const val CHANNEL_CAPACITY = 64
        const val CONNECT_TIMEOUT_MS = 3000
        const val MAX_BACKOFF_SEC = 30
        const val LOG_SIZE = 300
        val COMMAND_GAP = 80.milliseconds
        val WAKE_DELAY = 120.milliseconds
        val POLL_INTERVAL = 20.seconds
    }
}
