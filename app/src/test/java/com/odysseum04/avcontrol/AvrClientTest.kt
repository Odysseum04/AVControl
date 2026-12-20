package com.odysseum04.avcontrol

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Feeds raw receiver lines to the parser and checks the resulting state. */
class AvrClientTest {
    private val scope = CoroutineScope(Job())
    private val client = AvrClient(scope)

    @After
    fun tearDown() = scope.cancel()

    private fun feed(vararg lines: String) = lines.forEach(client::handle)

    @Test
    fun mainZoneBasics() {
        feed("PWR0", "VOL121", "MUT1", "FN05", "SR0006")
        val s = client.state.value
        assertEquals(true, s.power)
        assertEquals(121, s.volume)
        assertEquals(false, s.muted)
        assertEquals("05", s.input)
        assertEquals("0006", s.listeningMode)
    }

    @Test
    fun standbyIsReportedAsOff() {
        feed("PWR1", "MUT0")
        assertEquals(false, client.state.value.power)
        assertEquals(true, client.state.value.muted)
    }

    @Test
    fun zone2() {
        feed("APR0", "ZV61", "Z2MUT0", "Z2F01")
        val s = client.state.value
        assertEquals(true, s.zone2Power)
        assertEquals(61, s.zone2Volume)
        assertEquals(true, s.zone2Muted)
        assertEquals("01", s.zone2Input)
    }

    @Test
    fun toneAndDsp() {
        feed("TO1", "BA04", "TR08", "IS2", "ATA1", "ATC0", "ATH3", "ATW1", "MC2")
        val s = client.state.value
        assertEquals(true, s.toneOn)
        assertEquals(4, s.bass)
        assertEquals(8, s.treble)
        assertEquals("2", s.phaseControl)
        assertEquals(true, s.soundRetriever)
        assertEquals(false, s.mcaccEq)
        assertEquals("3", s.dialogEnhancement)
        assertEquals(true, s.loudnessManagement)
        assertEquals("2", s.mcaccMemory)
    }

    @Test
    fun hdmiAudioResponseDoesNotTouchSoundRetriever() {
        feed("ATA0", "HA1")
        assertEquals(false, client.state.value.soundRetriever)
    }

    @Test
    fun tuner() {
        feed("FRF10430", "PRB03", "TQB3\"FIP\"")
        val s = client.state.value
        assertEquals("FM", s.tunerBand)
        assertEquals("104.30 MHz", s.tunerFreqText)
        assertEquals("B", s.tunerPresetClass)
        assertEquals("03", s.tunerPresetNumber)
        assertEquals("FIP", s.tunerStationName)
    }

    @Test
    fun tunerNameFollowsCurrentPresetAmongAllNames() {
        // ?TQ returns every preset name; only the one of the current preset must be shown.
        feed("PRB03", "TQA1\"NRJ     \"", "TQB3\"FIP     \"", "TQG9\"JAZZ FM \"")
        assertEquals("FIP", client.state.value.tunerStationName)
        feed("PRA01")
        assertEquals("NRJ", client.state.value.tunerStationName)
        feed("PRC02") // no name stored for C2
        assertNull(client.state.value.tunerStationName)
    }

    @Test
    fun networkMetadataAndSourceChangeClearsIt() {
        feed("FN26", "GEH01020\"So What\"", "GEH02021\"Miles Davis\"", "GEH03022\"Kind of Blue\"", "GEH04026\"MP3\"")
        var s = client.state.value
        assertEquals("So What", s.mediaTitle)
        assertEquals("Miles Davis", s.mediaArtist)
        assertEquals("Kind of Blue", s.mediaAlbum)
        assertEquals("MP3", s.mediaFormat)

        feed("FN05")
        s = client.state.value
        assertNull(s.mediaTitle)
        assertNull(s.mediaArtist)
    }

    @Test
    fun listScreenClearsTrackInfo() {
        feed("FN26", "GEH01020\"So What\"", "GCH01000000\"Favorites\"")
        assertNull(client.state.value.mediaTitle)
    }

    @Test
    fun frontDisplay() {
        feed("FL0248454C4C4F")
        assertEquals("HELLO", client.state.value.display)
    }

    @Test
    fun readinessNeedsAConnection() {
        feed("PWR0")
        assertTrue(client.state.value.power == true)
        assertFalse(client.state.value.mainReady) // no socket in tests
    }
}
