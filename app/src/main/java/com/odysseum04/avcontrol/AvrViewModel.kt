package com.odysseum04.avcontrol

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

enum class Zone { MAIN, ZONE2 }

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

    // ------------------------------------------------------------------ session state

    var zone by mutableStateOf(Zone.MAIN)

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
        if (!client.isLinkActive) client.connect(p.host, p.port)
    }

    fun reconnect() {
        val p = activeProfile ?: return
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
        if (isDiscovering) return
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

    // ------------------------------------------------------------------ zone-aware controls

    fun togglePower(zone: Zone) {
        val s = client.state.value
        when (zone) {
            Zone.MAIN -> if (s.power == true) client.powerOff() else client.powerOn()
            Zone.ZONE2 -> if (s.zone2Power == true) client.zone2PowerOff() else client.zone2PowerOn()
        }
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
        Zone.MAIN -> client.selectInput(id)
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
