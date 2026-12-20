package com.odysseum04.avcontrol

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A saved receiver. */
data class ReceiverProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val host: String = "",
    val port: Int = 8102,
    val mac: String = "",
    /** Highest raw volume the app will ever send (161 = 0 dB). */
    val maxVolume: Int = Catalog.MAIN_VOLUME_ZERO_DB,
)

/**
 * Thin wrapper over SharedPreferences. Keys are the ones the first version of the app used,
 * so existing installs keep their receivers and settings.
 */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("avcontrol", Context.MODE_PRIVATE)

    var useVolumeKeys: Boolean
        get() = prefs.getBoolean("keys", false)
        set(v) = prefs.edit { putBoolean("keys", v) }

    var autoReconnect: Boolean
        get() = prefs.getBoolean("auto_reconnect", true)
        set(v) = prefs.edit { putBoolean("auto_reconnect", v) }

    var simpleMode: Boolean
        get() = prefs.getBoolean("simplified_mode", false)
        set(v) = prefs.edit { putBoolean("simplified_mode", v) }

    /** 0 follows the phone, 1 light, 2 dark. */
    var themeMode: Int
        get() = prefs.getInt("theme_mode", 0)
        set(v) = prefs.edit { putInt("theme_mode", v) }

    var phoneSource: String
        get() = prefs.getString("simplified_phone_src", "33") ?: "33"
        set(v) = prefs.edit { putString("simplified_phone_src", v) }

    var activeProfileId: String
        get() = prefs.getString("active_profile_id", "") ?: ""
        set(v) = prefs.edit { putString("active_profile_id", v) }

    var hiddenInputs: Set<String>
        get() = prefs.getStringSet("hidden_inputs", emptySet())?.toSet() ?: emptySet()
        set(v) = prefs.edit { putStringSet("hidden_inputs", v) }

    /** Saved moments; the defaults until the user changes the list. */
    fun loadMoments(): List<Moment> {
        val json = prefs.getString("moments", null) ?: return Moments.defaults
        return try {
            Moments.fromJson(json)
        } catch (_: Exception) {
            Moments.defaults
        }
    }

    fun saveMoments(list: List<Moment>) = prefs.edit { putString("moments", Moments.toJson(list)) }

    fun customInputNames(): Map<String, String> =
        Catalog.sources.mapNotNull { src ->
            prefs.getString("input_name_${src.id}", null)?.takeIf { it.isNotBlank() }?.let { src.id to it }
        }.toMap()

    fun setCustomInputName(id: String, name: String?) = prefs.edit {
        if (name.isNullOrBlank()) remove("input_name_$id") else putString("input_name_$id", name.trim())
    }

    fun resetInputs() = prefs.edit {
        Catalog.sources.forEach { remove("input_name_${it.id}") }
        remove("hidden_inputs")
    }

    fun loadProfiles(): List<ReceiverProfile> {
        val json = prefs.getString("saved_profiles", null)
        if (!json.isNullOrBlank()) {
            try {
                val array = JSONArray(json)
                val list = (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    // v1 stored "port23First" next to the port; fold it into the port itself.
                    val port = if (o.optBoolean("port23First", false)) 23 else o.optInt("port", 8102)
                    ReceiverProfile(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = o.optString("name", ""),
                        host = o.optString("host", ""),
                        port = port,
                        mac = o.optString("mac", ""),
                        maxVolume = o.optInt("maxVolume", Catalog.MAIN_VOLUME_ZERO_DB),
                    )
                }.filter { it.host.isNotBlank() }
                if (list.isNotEmpty()) return list
            } catch (_: Exception) {
                // Corrupted JSON: fall back to the legacy single-host keys below.
            }
        }
        // Oldest format: a single host stored at the top level.
        val host = prefs.getString("host", "").orEmpty()
        if (host.isBlank()) return emptyList()
        return listOf(
            ReceiverProfile(
                id = "default",
                name = "Pioneer VSX-922",
                host = host,
                port = if (prefs.getBoolean("p23", false)) 23 else 8102,
                mac = prefs.getString("mac", "").orEmpty(),
                maxVolume = prefs.getInt("max", Catalog.MAIN_VOLUME_ZERO_DB),
            )
        ).also(::saveProfiles)
    }

    fun saveProfiles(list: List<ReceiverProfile>) {
        val array = JSONArray()
        list.forEach { p ->
            array.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("host", p.host)
                    .put("port", p.port)
                    .put("mac", p.mac)
                    .put("maxVolume", p.maxVolume)
            )
        }
        prefs.edit { putString("saved_profiles", array.toString()) }
    }
}
