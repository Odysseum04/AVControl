package com.odysseum04.avcontrol

import com.odysseum04.avcontrol.ui.localDecimal
import com.odysseum04.avcontrol.ui.splitFrequency
import com.odysseum04.avcontrol.ui.theme.avColors
import com.odysseum04.avcontrol.ui.theme.contrast
import com.odysseum04.avcontrol.ui.volumeLabel
import com.odysseum04.avcontrol.ui.volumeReadout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test fun shortVolumeLabelsDropTrailingZero() {
        assertEquals("−25 dB", volumeLabel(main = true, raw = 111))
        assertEquals("−24,5 dB", volumeLabel(main = true, raw = 112))
        assertEquals("0 dB", volumeLabel(main = true, raw = 161))
        assertEquals("+2 dB", volumeLabel(main = true, raw = 165))
        assertEquals("−42 dB", volumeLabel(main = false, raw = 39))
    }

    @Test fun frequencySplitsIntoNumberAndUnit() {
        assertEquals("104,30" to "MHz", splitFrequency("104.30 MHz"))
        assertEquals("531" to "kHz", splitFrequency("531 kHz"))
        assertNull(splitFrequency(null))
        assertNull(splitFrequency("  "))
    }

    /** Every moment colour, light and dark, keeps its text readable (WCAG AA). */
    @Test fun momentPalettesAreReadable() {
        for (dark in listOf(false, true)) {
            for (color in MomentColor.entries) {
                val c = avColors(dark, color)
                val where = "$color ${if (dark) "dark" else "light"}"
                assertTrue("$where: text on hue", contrast(c.onHue, c.hue) >= 4.5f)
                assertTrue("$where: title on page", contrast(c.deep, c.bg) >= 4.5f)
                assertTrue("$where: tile name on its pastel", contrast(c.deep, c.container) >= 4.5f)
                assertTrue("$where: secondary text", contrast(c.muted, c.bg) >= 4.5f)
                assertTrue("$where: body text", contrast(c.text, c.surface) >= 7f)
            }
        }
    }
}
