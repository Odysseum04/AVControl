package com.odysseum04.avcontrol

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Colours a moment can take. The whole app turns to that colour while the moment plays. */
enum class MomentColor { INDIGO, PINK, BLUE, GREEN, ORANGE, TEAL, GRAPHITE }

/** Pictures a moment can show on its tile. The UI maps each one to an icon. */
enum class MomentIcon { MOVIE, MUSIC, TV, GAME, RADIO, DRINK, PARTY, NIGHT, SPEAKER, STAR }

/**
 * A moment sets the receiver up in one tap: input, listening mode, starting volume, and Zone 2.
 * `null` fields are left as they are.
 */
data class Moment(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val input: String,
    val listeningMode: String? = null,
    /** Raw main-zone volume (161 = 0 dB). */
    val volume: Int? = null,
    /** Also switch Zone 2 on, playing [zone2Input]. */
    val zone2: Boolean = false,
    val zone2Input: String? = null,
    val color: MomentColor = MomentColor.INDIGO,
    val icon: MomentIcon = MomentIcon.STAR,
    /** Index into the shapes the UI draws behind the icon. */
    val shape: Int = 0,
)

object Moments {
    /**
     * What a new install starts with: one moment per common use of a living-room receiver. The game console is on
     * HDMI 4 because it is the first free HDMI socket of a VSX-922: as delivered, IN 1 to IN 3 are the DVD, SAT/CBL
     * and DVR/BDR inputs, and there is no input called HDMI 1.
     */
    val defaults: List<Moment> = listOf(
        Moment(id = "film", name = "Film", input = "25", listeningMode = "0006", volume = 111, color = MomentColor.INDIGO, icon = MomentIcon.MOVIE, shape = 0),
        Moment(id = "music", name = "Musique", input = "44", listeningMode = "0009", color = MomentColor.PINK, icon = MomentIcon.MUSIC, shape = 1),
        Moment(id = "tv", name = "TV", input = "05", volume = 101, color = MomentColor.BLUE, icon = MomentIcon.TV, shape = 2),
        Moment(id = "game", name = "Jeu", input = "22", color = MomentColor.GREEN, icon = MomentIcon.GAME, shape = 3),
        Moment(id = "radio", name = "Radio", input = "02", listeningMode = "0009", color = MomentColor.ORANGE, icon = MomentIcon.RADIO, shape = 4),
    )

    fun toJson(list: List<Moment>): String {
        val array = JSONArray()
        list.forEach { m ->
            array.put(
                JSONObject()
                    .put("id", m.id)
                    .put("name", m.name)
                    .put("input", m.input)
                    .put("mode", m.listeningMode ?: JSONObject.NULL)
                    .put("volume", m.volume ?: JSONObject.NULL)
                    .put("zone2", m.zone2)
                    .put("zone2Input", m.zone2Input ?: JSONObject.NULL)
                    .put("color", m.color.name)
                    .put("icon", m.icon.name)
                    .put("shape", m.shape)
            )
        }
        return array.toString()
    }

    /** Unknown colours or icons fall back to defaults instead of dropping the moment. */
    fun fromJson(json: String): List<Moment> {
        val array = JSONArray(json)
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val input = o.optString("input").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Moment(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = o.optString("name").ifBlank { input },
                input = input,
                listeningMode = o.optNullableString("mode"),
                volume = if (o.isNull("volume") || !o.has("volume")) null else o.optInt("volume"),
                zone2 = o.optBoolean("zone2", false),
                zone2Input = o.optNullableString("zone2Input"),
                color = MomentColor.entries.firstOrNull { it.name == o.optString("color") } ?: MomentColor.INDIGO,
                icon = MomentIcon.entries.firstOrNull { it.name == o.optString("icon") } ?: MomentIcon.STAR,
                shape = o.optInt("shape", 0),
            )
        }
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    /**
     * The moment the receiver is in. The one started last wins while the receiver still plays its
     * input; otherwise the first moment on that input, preferring one whose listening mode matches.
     */
    fun current(moments: List<Moment>, lastStartedId: String?, input: String?, listeningMode: String?): Moment? {
        if (input == null) return null
        moments.firstOrNull { it.id == lastStartedId && it.input == input }?.let { return it }
        val onInput = moments.filter { it.input == input }
        return onInput.firstOrNull { it.listeningMode != null && it.listeningMode == listeningMode } ?: onInput.firstOrNull()
    }
}
