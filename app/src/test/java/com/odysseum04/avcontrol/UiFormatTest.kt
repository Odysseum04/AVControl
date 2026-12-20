package com.odysseum04.avcontrol

import com.odysseum04.avcontrol.ui.components.familyOf
import com.odysseum04.avcontrol.ui.localDecimal
import com.odysseum04.avcontrol.ui.splitFrequency
import com.odysseum04.avcontrol.ui.theme.Family
import com.odysseum04.avcontrol.ui.theme.avColors
import com.odysseum04.avcontrol.ui.volumeReadout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Locale

class UiFormatTest {
    private lateinit var saved: Locale

    @Before fun french() {
        saved = Locale.getDefault()
        Locale.setDefault(Locale.FRANCE)
    }

    @After fun restore() = Locale.setDefault(saved)

    @Test fun decimalsFollowTheLocale() {
        assertEquals("−20,0", localDecimal("−20.0"))
        Locale.setDefault(Locale.US)
        assertEquals("−20.0", localDecimal("−20.0"))
    }

    @Test fun volumeReadouts() {
        assertEquals("−20,0", volumeReadout(main = true, raw = 121))
        assertEquals("0,0", volumeReadout(main = true, raw = 161))
        assertEquals("+5,0", volumeReadout(main = true, raw = 171))
        assertEquals("−20", volumeReadout(main = false, raw = 61))
        assertEquals("0", volumeReadout(main = false, raw = 81))
    }

    @Test fun frequencySplitsIntoNumberAndUnit() {
        assertEquals("104,30" to "MHz", splitFrequency("104.30 MHz"))
        assertEquals("531" to "kHz", splitFrequency("531 kHz"))
        assertNull(splitFrequency(null))
        assertNull(splitFrequency("  "))
    }

    @Test fun sourcesPaintWithTheirFamily() {
        assertEquals(Family.SCREEN, familyOf("05"))
        assertEquals(Family.SCREEN, familyOf("25"))
        assertEquals(Family.SCREEN, familyOf("21"))
        assertEquals(Family.RADIO, familyOf("02"))
        assertEquals(Family.MUSIC, familyOf("38"))
        assertEquals(Family.MUSIC, familyOf("17"))
        assertEquals(Family.WIRELESS, familyOf("33"))
        assertEquals(Family.DISC, familyOf("01"))
        assertEquals(Family.NONE, familyOf(null))
        assertEquals(Family.NONE, familyOf("99"))
    }

    @Test fun eachThemeUsesItsOwnHue() {
        assertEquals(Family.RADIO.dark, avColors(dark = true, family = Family.RADIO).hue)
        assertEquals(Family.RADIO.light, avColors(dark = false, family = Family.RADIO).hue)
    }
}
