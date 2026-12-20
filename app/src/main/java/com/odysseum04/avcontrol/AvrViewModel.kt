package com.odysseum04.avcontrol

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class AvrDeviceProfile(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Pioneer VSX-922",
    val host: String = "",
    val port: Int = 8102,
    val mac: String = "",
    val maxVolume: Int = 161,
    val port23First: Boolean = false
)

class AvrViewModel(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("avcontrol", 0)

    var host: String by mutableStateOf(prefs.getString("host", "") ?: "")
        private set
    var maxVolume: Int by mutableIntStateOf(prefs.getInt("max", 161)) // default limit: 0 dB
        private set
    var useVolumeKeys: Boolean by mutableStateOf(prefs.getBoolean("keys", false))
        private set
    var port23First: Boolean by mutableStateOf(prefs.getBoolean("p23", false))
        private set
    var autoReconnect: Boolean by mutableStateOf(prefs.getBoolean("auto_reconnect", true))
        private set
    var macAddress: String by mutableStateOf(prefs.getString("mac", "") ?: "")
        private set
    var selectedZone: Int by mutableIntStateOf(0) // 0: Main Zone, 1: Zone 2

    var showSettings: Boolean by mutableStateOf(host.isBlank())
    var showInputCustomizer: Boolean by mutableStateOf(false)
    var showDeviceSwitcher: Boolean by mutableStateOf(false)

    // Simplified Beginner Mode
    var simplifiedMode: Boolean by mutableStateOf(prefs.getBoolean("simplified_mode", false))
        private set
    var simplifiedPhoneSource: String by mutableStateOf(prefs.getString("simplified_phone_src", "33") ?: "33")
        private set

    fun toggleSimplifiedMode(enabled: Boolean) {
        simplifiedMode = enabled
        prefs.edit { putBoolean("simplified_mode", enabled) }
    }

    fun updateSimplifiedPhoneSource(sourceId: String) {
        simplifiedPhoneSource = sourceId
        prefs.edit { putString("simplified_phone_src", sourceId) }
    }

    // Saved Profiles / Multi-Device
    var profiles: List<AvrDeviceProfile> by mutableStateOf(loadProfiles())
        private set
    var activeProfileId: String by mutableStateOf(prefs.getString("active_profile_id", "") ?: (profiles.firstOrNull()?.id ?: ""))
        private set

    // Auto-Discovery State
    var isDiscovering: Boolean by mutableStateOf(false)
        private set
    var discoveredReceivers: List<DiscoveredReceiver> by mutableStateOf(emptyList())
        private set
    private var discoveryJob: Job? = null

    // Custom Input Names & Hidden Inputs
    var customInputNames: Map<String, String> by mutableStateOf(loadCustomInputNames())
        private set
    var hiddenInputIds: Set<String> by mutableStateOf(prefs.getStringSet("hidden_inputs", emptySet()) ?: emptySet())
        private set

    val client: AvrClient = AvrClient(viewModelScope).also {
        it.maxVolume = maxVolume
        it.autoReconnect = autoReconnect
    }

    fun connectIfNeeded() {
        if (host.isNotBlank() && !client.state.value.connected && !client.state.value.connecting) {
            client.connect(host, port23First)
        }
    }

    fun retryConnect() {
        client.retryNow()
    }

    fun activeProfile(): AvrDeviceProfile? = profiles.firstOrNull { it.id == activeProfileId }

    fun selectProfile(id: String) {
        val p = profiles.firstOrNull { it.id == id } ?: return
        activeProfileId = p.id
        prefs.edit { putString("active_profile_id", p.id) }
        saveSettings(
            newHost = p.host,
            limit = p.maxVolume,
            keys = useVolumeKeys,
            p23 = p.port23First || p.port == 23,
            autoRec = autoReconnect,
            mac = p.mac
        )
    }

    fun saveDeviceProfile(profile: AvrDeviceProfile, makeActive: Boolean = true) {
        val existing = profiles.toMutableList()
        val index = existing.indexOfFirst { it.id == profile.id }
        if (index >= 0) {
            existing[index] = profile
        } else {
            existing.add(profile)
        }
        profiles = existing
        persistProfiles(existing)
        if (makeActive) {
            selectProfile(profile.id)
        }
    }

    fun deleteProfile(id: String) {
        val existing = profiles.filter { it.id != id }
        profiles = existing
        persistProfiles(existing)
        if (activeProfileId == id) {
            existing.firstOrNull()?.let { selectProfile(it.id) } ?: run {
                activeProfileId = ""
                prefs.edit { remove("active_profile_id") }
            }
        }
    }

    private fun loadProfiles(): List<AvrDeviceProfile> {
        val jsonStr = prefs.getString("saved_profiles", null)
        if (!jsonStr.isNullOrBlank()) {
            try {
                val array = org.json.JSONArray(jsonStr)
                val list = mutableListOf<AvrDeviceProfile>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        AvrDeviceProfile(
                            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                            name = obj.optString("name", "Pioneer Receiver"),
                            host = obj.optString("host", ""),
                            port = obj.optInt("port", 8102),
                            mac = obj.optString("mac", ""),
                            maxVolume = obj.optInt("maxVolume", 161),
                            port23First = obj.optBoolean("port23First", false)
                        )
                    )
                }
                if (list.isNotEmpty()) return list
            } catch (_: Exception) { }
        }
        val currentHost = prefs.getString("host", "") ?: ""
        return if (currentHost.isNotBlank()) {
            val defaultProfile = AvrDeviceProfile(
                id = "default",
                name = "Pioneer VSX-922",
                host = currentHost,
                port = if (prefs.getBoolean("p23", false)) 23 else 8102,
                mac = prefs.getString("mac", "") ?: "",
                maxVolume = prefs.getInt("max", 161),
                port23First = prefs.getBoolean("p23", false)
            )
            listOf(defaultProfile).also { persistProfiles(it) }
        } else emptyList()
    }

    private fun persistProfiles(list: List<AvrDeviceProfile>) {
        val array = org.json.JSONArray()
        for (p in list) {
            val obj = org.json.JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("host", p.host)
                put("port", p.port)
                put("mac", p.mac)
                put("maxVolume", p.maxVolume)
                put("port23First", p.port23First)
            }
            array.put(obj)
        }
        prefs.edit { putString("saved_profiles", array.toString()) }
    }

    fun saveSettings(
        newHost: String,
        limit: Int,
        keys: Boolean,
        p23: Boolean,
        autoRec: Boolean,
        mac: String
    ) {
        host = newHost.trim()
        maxVolume = limit
        useVolumeKeys = keys
        port23First = p23
        autoReconnect = autoRec
        macAddress = mac.trim()

        client.maxVolume = limit
        client.autoReconnect = autoRec

        prefs.edit {
            putString("host", host)
            putInt("max", limit)
            putBoolean("keys", keys)
            putBoolean("p23", p23)
            putBoolean("auto_reconnect", autoRec)
            putString("mac", macAddress)
        }

        // Sync or create active profile
        val currentProf = activeProfile()
        if (currentProf != null) {
            val updated = currentProf.copy(
                host = host,
                port = if (p23) 23 else 8102,
                mac = macAddress,
                maxVolume = limit,
                port23First = p23
            )
            saveDeviceProfile(updated, makeActive = false)
        } else if (host.isNotBlank()) {
            val newProf = AvrDeviceProfile(
                name = "Pioneer VSX-922",
                host = host,
                port = if (p23) 23 else 8102,
                mac = macAddress,
                maxVolume = limit,
                port23First = p23
            )
            saveDeviceProfile(newProf, makeActive = true)
        }

        showSettings = false
        client.connect(host, port23First)
    }

    fun startDiscovery() {
        if (isDiscovering) return
        isDiscovering = true
        discoveredReceivers = emptyList()
        val preferredPort = if (port23First) 23 else 8102
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            try {
                DeviceDiscovery.discoverReceivers(
                    context = app,
                    preferredPort = preferredPort,
                    onDeviceFound = { device ->
                        if (!discoveredReceivers.any { it.ip == device.ip }) {
                            discoveredReceivers = discoveredReceivers + device
                        }
                    }
                )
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

    fun selectDiscoveredReceiver(receiver: DiscoveredReceiver) {
        val p23 = receiver.port == 23
        val mac = receiver.mac.ifBlank { macAddress }
        saveSettings(
            newHost = receiver.ip,
            limit = maxVolume,
            keys = useVolumeKeys,
            p23 = p23,
            autoRec = autoReconnect,
            mac = mac
        )
    }

    fun sendWakeOnLan(onCompleted: (Boolean) -> Unit = {}) {
        if (macAddress.isBlank()) {
            onCompleted(false)
            return
        }
        viewModelScope.launch {
            val ok = DeviceDiscovery.sendWakeOnLan(macAddress)
            onCompleted(ok)
        }
    }

    fun testConnection(targetHost: String, targetPort: Int, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val (ok, message) = DeviceDiscovery.testConnection(targetHost, targetPort)
            onResult(ok, message)
        }
    }

    // Input customization
    private fun loadCustomInputNames(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        for ((id, _) in Catalog.inputs) {
            val custom = prefs.getString("input_name_$id", null)
            if (!custom.isNullOrBlank()) {
                result[id] = custom
            }
        }
        return result
    }

    fun setCustomInputName(id: String, name: String) {
        val trimmed = name.trim()
        val updated = customInputNames.toMutableMap()
        if (trimmed.isBlank()) {
            updated.remove(id)
            prefs.edit { remove("input_name_$id") }
        } else {
            updated[id] = trimmed
            prefs.edit { putString("input_name_$id", trimmed) }
        }
        customInputNames = updated
    }

    fun toggleInputVisibility(id: String) {
        val updated = hiddenInputIds.toMutableSet()
        if (updated.contains(id)) {
            updated.remove(id)
        } else {
            updated.add(id)
        }
        hiddenInputIds = updated
        prefs.edit { putStringSet("hidden_inputs", updated) }
    }

    fun resetInputCustomization() {
        prefs.edit {
            Catalog.inputs.forEach { remove("input_name_${it.first}") }
            remove("hidden_inputs")
        }
        customInputNames = emptyMap()
        hiddenInputIds = emptySet()
    }

    fun inputDisplayName(id: String): String {
        val customName = customInputNames[id]
        if (!customName.isNullOrBlank()) return customName
        if (id == simplifiedPhoneSource) {
            return if (simplifiedMode) "Phone" else "AUX (Phone)"
        }
        return Catalog.inputName(id)
    }

    fun getEffectiveInputs(): List<Pair<String, String>> {
        return Catalog.inputs
            .filter { !hiddenInputIds.contains(it.first) }
            .map { (id, defaultLabel) ->
                id to (customInputNames[id] ?: if (id == simplifiedPhoneSource) "AUX (Phone)" else defaultLabel)
            }
    }

    fun getEffectiveZone2Inputs(): List<Pair<String, String>> {
        return Catalog.zone2Inputs
            .filter { !hiddenInputIds.contains(it.first) }
            .map { (id, defaultLabel) ->
                id to (customInputNames[id] ?: defaultLabel)
            }
    }

    fun onVolumeKey(up: Boolean): Boolean {
        val s = client.state.value
        if (!useVolumeKeys || !s.connected) return false
        if (selectedZone == 0) {
            if (s.power != true) return false
            if (up) client.volumeUp() else client.volumeDown()
            return true
        } else {
            if (s.zone2Power != true) return false
            if (up) client.zone2VolumeUp() else client.zone2VolumeDown()
            return true
        }
    }

    override fun onCleared() {
        client.disconnect()
        stopDiscovery()
    }
}
