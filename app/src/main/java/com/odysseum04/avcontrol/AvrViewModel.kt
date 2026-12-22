package com.odysseum04.avcontrol

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

enum class Zone { MAIN, ZONE2 }

/** A moment that did not start, or only in part. */
data class MomentProblem(val moment: Moment, val outcome: MomentOutcome)

class AvrViewModel(private val app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)

    val client = AvrClient(viewModelScope)

    // ------------------------------------------------------------------ persisted settings

    var profiles: List<ReceiverProfile> by mutableStateOf(store.loadProfiles())
        private set
    var activeProfileId: String by mutableStateOf(store.activeProfileId.ifBlank { profiles.firstOrNull()?.id.orEmpty() })
        private set
    val activeProfile: ReceiverProfile? get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull()

    var useVolumeKeys by mutableStateOf(store.useVolumeKeys)
        private set
    var autoReconnect by mutableStateOf(store.autoReconnect)
        private set
    var simpleMode by mutableStateOf(store.simpleMode)
        private set
    var phoneSource by mutableStateOf(store.phoneSource)
        private set
    var themeMode by mutableIntStateOf(store.themeMode)
        private set
    var customInputNames: Map<String, String> by mutableStateOf(store.customInputNames())
        private set
    var hiddenInputs: Set<String> by mutableStateOf(store.hiddenInputs)
        private set
    var moments: List<Moment> by mutableStateOf(store.loadMoments())
        private set

    /** The moment started last from this phone, so that it stays "in progress" while its input plays. */
    var lastStartedMomentId: String? by mutableStateOf(null)
        private set

    /** The moment being set up right now, so that its tile can say so. */
    var startingMomentId: String? by mutableStateOf(null)
        private set
    private var momentJob: Job? = null
    private var momentRun = 0
    private val launcher = MomentLauncher(client)

    private val _momentProblems = MutableSharedFlow<MomentProblem>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val momentProblems: SharedFlow<MomentProblem> = _momentProblems.asSharedFlow()

    // ------------------------------------------------------------------ session state

    var zone by mutableStateOf(Zone.MAIN)

    /** False while Android keeps the app away from the home network (see [LocalNetwork]). */
    var networkAllowed by mutableStateOf(LocalNetwork.isAllowed(app))
        private set

    var isDiscovering by mutableStateOf(false)
        private set
    var discovered: List<DiscoveredReceiver> by mutableStateOf(emptyList())
        private set
    private var discoveryJob: Job? = null
    private var backgroundJob: Job? = null

    init {
        client.autoReconnect = autoReconnect
        client.maxVolume = activeProfile?.maxVolume ?: Catalog.MAIN_VOLUME_ZERO_DB
    }

    // ------------------------------------------------------------------ lifecycle

    fun onForeground() {
        backgroundJob?.cancel()
        backgroundJob = null
        // The user may have changed the permission in the system settings meanwhile.
        networkAllowed = LocalNetwork.isAllowed(app)
        connectIfNeeded()
        client.checkLink()
    }

    /** The user answered the permission question. */
    fun onNetworkAnswer() {
        networkAllowed = LocalNetwork.isAllowed(app)
        connectIfNeeded()
    }

    /** Free the receiver's (limited) IP-control slots when the app stays in the background. */
    fun onBackground() {
        backgroundJob?.cancel()
        backgroundJob = viewModelScope.launch {
            delay(BACKGROUND_GRACE)
            client.disconnect()
        }
    }

    fun connectIfNeeded() {
        val p = activeProfile ?: return
        if (networkAllowed && !client.isLinkActive) client.connect(p.host, p.port)
    }

    fun reconnect() {
        val p = activeProfile ?: return
        if (!networkAllowed) return
        client.connect(p.host, p.port)
    }

    // ------------------------------------------------------------------ profiles

    fun selectProfile(id: String) {
        val p = profiles.firstOrNull { it.id == id } ?: return
        activeProfileId = p.id
        store.activeProfileId = p.id
        client.maxVolume = p.maxVolume
        client.connect(p.host, p.port)
    }

    /** Adds or updates a receiver. Reconnects when the active one changed address. */
    fun saveProfile(profile: ReceiverProfile, makeActive: Boolean = false) {
        val before = profiles.firstOrNull { it.id == profile.id }
        profiles = if (before == null) profiles + profile else profiles.map { if (it.id == profile.id) profile else it }
        store.saveProfiles(profiles)
        val isActive = profile.id == activeProfile?.id
        when {
            makeActive || profiles.size == 1 -> selectProfile(profile.id)
            isActive -> {
                client.maxVolume = profile.maxVolume
                if (before == null || before.host != profile.host || before.port != profile.port) client.connect(profile.host, profile.port)
            }
        }
    }

    fun deleteProfile(id: String) {
        val wasActive = id == activeProfile?.id
        profiles = profiles.filterNot { it.id == id }
        store.saveProfiles(profiles)
        if (wasActive) {
            val next = profiles.firstOrNull()
            if (next != null) selectProfile(next.id) else {
                activeProfileId = ""
                store.activeProfileId = ""
                client.disconnect()
            }
        }
    }

    fun setMaxVolume(raw: Int) {
        val p = activeProfile ?: return
        saveProfile(p.copy(maxVolume = raw.coerceIn(101, Catalog.MAIN_VOLUME_MAX)))
    }

    // ------------------------------------------------------------------ discovery

    fun startDiscovery() {
        if (isDiscovering || !networkAllowed) return
        isDiscovering = true
        discovered = emptyList()
        discoveryJob = viewModelScope.launch {
            try {
                DeviceDiscovery.discoverReceivers(app, preferredPort = activeProfile?.port ?: 8102) { device ->
                    if (discovered.none { it.ip == device.ip }) discovered = discovered + device
                }
            } finally {
                isDiscovering = false
            }
        }
    }

    fun stopDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        isDiscovering = false
    }

    /** Saves a found receiver (or reuses the profile that already points at it) and connects. */
    fun useDiscovered(receiver: DiscoveredReceiver) {
        val existing = profiles.firstOrNull { it.host == receiver.ip }
        val profile = (existing ?: ReceiverProfile()).copy(
            name = existing?.name?.takeIf { it.isNotBlank() } ?: receiver.name.ifBlank { receiver.model },
            host = receiver.ip,
            port = receiver.port,
            mac = receiver.mac.ifBlank { existing?.mac.orEmpty() },
        )
        saveProfile(profile, makeActive = true)
        stopDiscovery()
    }

    fun testConnection(host: String, port: Int, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val (ok, message) = DeviceDiscovery.testConnection(host.trim(), port)
            onResult(ok, message)
        }
    }

    fun wakeOnLan(onDone: (Boolean) -> Unit = {}) {
        val mac = activeProfile?.mac.orEmpty()
        if (mac.isBlank()) return onDone(false)
        viewModelScope.launch {
            val ok = DeviceDiscovery.sendWakeOnLan(mac)
            onDone(ok)
            if (ok && !client.state.value.connected) {
                delay(WAKE_TO_CONNECT) // the network module needs a few seconds to come up
                reconnect()
            }
        }
    }

    // ------------------------------------------------------------------ app settings

    fun updateUseVolumeKeys(v: Boolean) { useVolumeKeys = v; store.useVolumeKeys = v }
    fun updateAutoReconnect(v: Boolean) { autoReconnect = v; store.autoReconnect = v; client.autoReconnect = v }
    fun updateSimpleMode(v: Boolean) { simpleMode = v; store.simpleMode = v }
    fun updatePhoneSource(id: String) { phoneSource = id; store.phoneSource = id }
    fun updateThemeMode(mode: Int) { themeMode = mode; store.themeMode = mode }

    // ------------------------------------------------------------------ sources

    fun sourceName(id: String): String = customInputNames[id]?.takeIf { it.isNotBlank() } ?: defaultSourceName(id)

    /** Factory name, translated where the receiver's English label would read oddly. */
    fun defaultSourceName(id: String): String = when (id) {
        "02" -> app.getString(R.string.source_tuner)
        "38" -> app.getString(R.string.source_net_radio)
        "44" -> app.getString(R.string.source_media_server)
        "45" -> app.getString(R.string.source_favorites)
        "33" -> app.getString(R.string.source_adapter)
        else -> Catalog.inputName(id)
    }

    fun visibleSources(zone: Zone): List<Source> {
        val all = if (zone == Zone.MAIN) Catalog.sources else Catalog.sources.filter { it.id in Catalog.zone2SourceIds }
        return all.filter { it.id !in hiddenInputs }
    }

    fun renameSource(id: String, name: String) {
        store.setCustomInputName(id, name)
        customInputNames = store.customInputNames()
    }

    fun toggleSourceHidden(id: String) {
        hiddenInputs = if (id in hiddenInputs) hiddenInputs - id else hiddenInputs + id
        store.hiddenInputs = hiddenInputs
    }

    fun resetSources() {
        store.resetInputs()
        customInputNames = emptyMap()
        hiddenInputs = emptySet()
    }

    // ------------------------------------------------------------------ moments

    fun currentMoment(s: AvrState): Moment? =
        if (!s.mainReady) null else Moments.current(moments, lastStartedMomentId, s.input, s.listeningMode)

    /** Sets the receiver up for [m], switching it on if needed. What goes wrong comes out of [momentProblems]. */
    fun startMoment(m: Moment) {
        momentJob?.cancel()
        val run = ++momentRun
        val before = lastStartedMomentId
        startingMomentId = m.id
        lastStartedMomentId = m.id
        momentJob = viewModelScope.launch {
            val outcome = launcher.start(m)
            // A newer moment, or the user, took over in the meantime.
            if (run != momentRun) return@launch
            startingMomentId = null
            if (outcome !is MomentOutcome.Started) lastStartedMomentId = before
            if (outcome != MomentOutcome.Started()) _momentProblems.tryEmit(MomentProblem(m, outcome))
        }
    }

    /** The user does something else: the rest of the moment must not come on top of it. */
    private fun stopStartingMoment() {
        momentRun++
        momentJob?.cancel()
        startingMomentId = null
    }

    fun saveMoment(m: Moment) {
        moments = if (moments.any { it.id == m.id }) moments.map { if (it.id == m.id) m else it } else moments + m
        store.saveMoments(moments)
    }

    fun deleteMoment(id: String) {
        moments = moments.filterNot { it.id == id }
        store.saveMoments(moments)
        if (lastStartedMomentId == id) lastStartedMomentId = null
    }

    /** Moves a moment one place up (-1) or down (+1) in the list. */
    fun moveMoment(id: String, by: Int) {
        val i = moments.indexOfFirst { it.id == id }
        val j = i + by
        if (i < 0 || j !in moments.indices) return
        moments = moments.toMutableList().apply { add(j, removeAt(i)) }
        store.saveMoments(moments)
    }

    // ------------------------------------------------------------------ zone-aware controls

    fun togglePower(zone: Zone) {
        val s = client.state.value
        when (zone) {
            Zone.MAIN -> {
                stopStartingMoment()
                if (s.power == true) client.powerOff() else client.powerOn()
            }
            Zone.ZONE2 -> if (s.zone2Power == true) client.zone2PowerOff() else client.zone2PowerOn()
        }
    }

    fun turnEverythingOff() {
        stopStartingMoment()
        val s = client.state.value
        if (s.zone2Power == true) client.zone2PowerOff()
        if (s.power == true) client.powerOff()
    }

    fun volumeStep(zone: Zone, up: Boolean) = when (zone) {
        Zone.MAIN -> if (up) client.volumeUp() else client.volumeDown()
        Zone.ZONE2 -> if (up) client.zone2VolumeUp() else client.zone2VolumeDown()
    }

    fun setVolume(zone: Zone, raw: Int) = when (zone) {
        Zone.MAIN -> client.setVolume(raw)
        Zone.ZONE2 -> client.setZone2Volume(raw)
    }

    fun toggleMute(zone: Zone) {
        val s = client.state.value
        when (zone) {
            Zone.MAIN -> client.setMute(s.muted != true)
            Zone.ZONE2 -> client.setZone2Mute(s.zone2Muted != true)
        }
    }

    fun selectSource(zone: Zone, id: String) = when (zone) {
        // Picking a source by hand ends the moment started from here.
        Zone.MAIN -> {
            stopStartingMoment()
            lastStartedMomentId = null
            client.selectInput(id)
        }
        Zone.ZONE2 -> client.selectZone2Input(id)
    }

    /** Hardware volume keys. Returns true when the key was consumed. */
    fun onVolumeKey(up: Boolean): Boolean {
        val s = client.state.value
        if (!useVolumeKeys) return false
        val ready = if (zone == Zone.MAIN || simpleMode) s.mainReady else s.zone2Ready
        if (!ready) return false
        volumeStep(if (simpleMode) Zone.MAIN else zone, up)
        return true
    }

    override fun onCleared() {
        client.disconnect()
        stopDiscovery()
    }

    private companion object {
        val BACKGROUND_GRACE = 20.seconds
        val WAKE_TO_CONNECT = 8.seconds
    }
}
