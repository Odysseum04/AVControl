package com.odysseum04.avcontrol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MomentsTest {
    @Test fun jsonRoundTripKeepsEverything() {
        val list = Moments.defaults + Moment(
            id = "apero",
            name = "Apéro",
            input = "38",
            listeningMode = null,
            volume = 91,
            zone2 = true,
            zone2Input = "38",
            color = MomentColor.TEAL,
            icon = MomentIcon.DRINK,
            shape = 5,
        )
        assertEquals(list, Moments.fromJson(Moments.toJson(list)))
    }

    @Test fun unknownValuesFallBackInsteadOfDroppingTheMoment() {
        val json = """[{"id":"x","name":"Soirée","input":"25","color":"PURPLE","icon":"ROCKET","shape":2},{"name":"no input"}]"""
        val list = Moments.fromJson(json)
        assertEquals(1, list.size)
        assertEquals(MomentColor.INDIGO, list[0].color)
        assertEquals(MomentIcon.STAR, list[0].icon)
        assertNull(list[0].volume)
        assertNull(list[0].listeningMode)
    }

    @Test fun currentMomentFollowsTheInput() {
        val film = Moment(id = "film", name = "Film", input = "25", listeningMode = "0006")
        val concert = Moment(id = "concert", name = "Concert", input = "25", listeningMode = "0009")
        val tv = Moment(id = "tv", name = "TV", input = "05")
        val all = listOf(film, concert, tv)

        // The one started from the phone wins while its input plays.
        assertEquals(concert, Moments.current(all, "concert", "25", "0006"))
        // Otherwise the listening mode decides between moments on the same input…
        assertEquals(concert, Moments.current(all, null, "25", "0009"))
        // …then the first one on that input.
        assertEquals(film, Moments.current(all, null, "25", "0101"))
        // Started moment no longer playing: back to matching by input.
        assertEquals(tv, Moments.current(all, "film", "05", null))
        assertNull(Moments.current(all, null, "17", null))
        assertNull(Moments.current(all, null, null, null))
    }
}
