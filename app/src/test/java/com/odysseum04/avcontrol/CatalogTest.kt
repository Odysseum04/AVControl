package com.odysseum04.avcontrol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {

    @Test
    fun testToneConversions() {
        // Parameter 00 = +6 dB, 06 = 0 dB, 12 = -6 dB
        assertEquals(6, Catalog.toneParamToDb(0))
        assertEquals(0, Catalog.toneParamToDb(6))
        assertEquals(-6, Catalog.toneParamToDb(12))

        assertEquals(0, Catalog.toneDbToParam(6))
        assertEquals(6, Catalog.toneDbToParam(0))
        assertEquals(12, Catalog.toneDbToParam(-6))

        assertEquals("+3 dB", Catalog.formatToneDb(3))
        assertEquals("0 dB", Catalog.formatToneDb(0))
        assertEquals("-2 dB", Catalog.formatToneDb(-2))
    }

    @Test
    fun testMainVolumeConversion() {
        // Raw 161 is 0 dB
        assertEquals(0.0, Catalog.volumeToDb(161), 0.001)
        assertEquals(-0.5, Catalog.volumeToDb(160), 0.001)
        assertEquals(-40.0, Catalog.volumeToDb(81), 0.001)
        assertEquals(12.0, Catalog.volumeToDb(185), 0.001)
    }

    @Test
    fun testZone2VolumeConversion() {
        // Raw 81 is 0 dB, 1 dB step
        assertEquals(0.0, Catalog.zone2VolumeToDb(81), 0.001)
        assertEquals(-20.0, Catalog.zone2VolumeToDb(61), 0.001)
        assertEquals(-81.0, Catalog.zone2VolumeToDb(0), 0.001)
    }

    @Test
    fun testInputNamesAndCustomization() {
        assertEquals("BD", Catalog.inputName("25"))
        assertEquals("TV", Catalog.inputName("05"))
        assertEquals("Input 99", Catalog.inputName("99"))

        val custom = mapOf("25" to "PlayStation 5", "05" to "Apple TV")
        assertEquals("PlayStation 5", Catalog.inputName("25", custom))
        assertEquals("Apple TV", Catalog.inputName("05", custom))
        assertEquals("CD", Catalog.inputName("01", custom))
    }

    @Test
    fun testSsdpResponseMatchingAndLocationExtraction() {
        val sampleSsdp = "HTTP/1.1 200 OK\r\n" +
                "LOCATION: http://192.168.1.50:8080/description.xml\r\n" +
                "ST: upnp:rootdevice\r\n" +
                "SERVER: Linux/2.6 UPnP/1.0 Pioneer-AVR/1.0\r\n\r\n"

        assertTrue(DeviceDiscovery.isMatchingSsdpResponse(sampleSsdp))
        assertEquals("http://192.168.1.50:8080/description.xml", DeviceDiscovery.extractLocation(sampleSsdp))

        val invalidSsdp = "NOTIFY * HTTP/1.1\r\n" +
                "HOST: 239.255.255.250:1900\r\n\r\n"
        assertFalse(DeviceDiscovery.isMatchingSsdpResponse(invalidSsdp))
    }

    @Test
    fun testParseUpnpXml() {
        val xml = """
            <?xml version="1.0"?>
            <root xmlns="urn:schemas-upnp-org:device-1-0">
                <device>
                    <deviceType>urn:schemas-upnp-org:device:MediaRenderer:1</deviceType>
                    <friendlyName>VSX-922 Living Room</friendlyName>
                    <manufacturer>Pioneer Corporation</manufacturer>
                    <modelName>VSX-922</modelName>
                    <X_ipRemoteReady>1</X_ipRemoteReady>
                    <X_ipRemoteTcpPort>8102</X_ipRemoteTcpPort>
                </device>
            </root>
        """.trimIndent()

        val parsed = DeviceDiscovery.parseUpnpXml(xml)
        assertNotNull(parsed)
        assertEquals("VSX-922 Living Room", parsed?.name)
        assertEquals("VSX-922", parsed?.model)
        assertEquals("Pioneer Corporation", parsed?.manufacturer)
        assertEquals(8102, parsed?.port)
        assertTrue(parsed?.ipRemoteReady == true)
    }

    @Test
    fun testPioneerAnswerValidation() {
        assertTrue(DeviceDiscovery.isExpectedPioneerAnswer("PWR0\r\n"))
        assertTrue(DeviceDiscovery.isExpectedPioneerAnswer("PWR1\r\n"))
        assertTrue(DeviceDiscovery.isExpectedPioneerAnswer("VOL050\r\n"))
        assertTrue(DeviceDiscovery.isExpectedPioneerAnswer("MUT0\r\n"))
        assertTrue(DeviceDiscovery.isExpectedPioneerAnswer("FL0046554E4552\r\n"))
        assertTrue(DeviceDiscovery.isExpectedPioneerAnswer("E04\r\n"))

        assertFalse(DeviceDiscovery.isExpectedPioneerAnswer("HTTP/1.1 404 Not Found"))
        assertFalse(DeviceDiscovery.isExpectedPioneerAnswer("SSH-2.0-OpenSSH"))
    }

    @Test
    fun testTunerFrequencyParsing() {
        val fmResult = Catalog.parseTunerFrequency("FRF10430")
        assertNotNull(fmResult)
        assertEquals("FM", fmResult?.first)
        assertEquals("104.30 MHz", fmResult?.second)

        val amResult = Catalog.parseTunerFrequency("FRA0531")
        assertNotNull(amResult)
        assertEquals("AM", amResult?.first)
        assertEquals("531 kHz", amResult?.second)

        val invalid = Catalog.parseTunerFrequency("XYZ123")
        assertEquals(null, invalid)
    }

    @Test
    fun testTunerPresetParsing() {
        val preset1 = Catalog.parseTunerPreset("PRA01")
        assertNotNull(preset1)
        assertEquals("A", preset1?.first)
        assertEquals("01", preset1?.second)

        val preset2 = Catalog.parseTunerPreset("PRB05")
        assertNotNull(preset2)
        assertEquals("B", preset2?.first)
        assertEquals("05", preset2?.second)

        assertEquals("B5", Catalog.tunerPresetKey("B", "05"))
        assertEquals("A1", Catalog.tunerPresetKey("a", "1"))
    }

    @Test
    fun testGepLineParsing() {
        val line = "GEP01020\"Pink Floyd - Time\""
        val parsed = Catalog.parseGepLine(line)
        assertNotNull(parsed)
        assertEquals(1, parsed?.lineNumber)
        assertEquals(20, parsed?.lineDataType)
        assertEquals("Pink Floyd - Time", parsed?.text)
    }

    @Test
    fun testDisplayLineParsingVariants() {
        val net = Catalog.parseGepLine("GEH01020\"So What\"")
        assertEquals(20, net?.lineDataType)
        assertEquals("So What", net?.text)
        val usb = Catalog.parseGepLine("GEI02021\"Miles Davis\"")
        assertEquals(21, usb?.lineDataType)
        assertEquals(null, Catalog.parseGepLine("GXX01020\"nope\""))
        assertEquals(2, Catalog.parseScreenType("GCH02100000\"\""))
        assertTrue(Catalog.isPlaybackScreen(2))
        assertFalse(Catalog.isPlaybackScreen(1))
    }

    @Test
    fun testTunerPresetNames() {
        // ?TQ answers with one 8-character padded name per preset (spec example: TQG9"JAZZ FM ").
        assertEquals("G9" to "JAZZ FM", Catalog.parseTunerPresetName("TQG9\"JAZZ FM \""))
        assertEquals("A1" to "FIP", Catalog.parseTunerPresetName("TQA1\"FIP     \""))
        assertEquals("C4" to "", Catalog.parseTunerPresetName("TQC4\"        \""))
        assertEquals(null, Catalog.parseTunerPresetName("TQ\"FIP\""))
    }

    @Test
    fun testListeningModesMatchVsx922Spec() {
        val advanced = Catalog.advancedModes.toMap()
        assertEquals("Drama", advanced["0103"])
        assertEquals("Sci-Fi", advanced["0102"])
        assertEquals("Ent. show", advanced["0104"])
        assertEquals("Mono film", advanced["0105"])
        assertEquals("Sports", advanced["0117"])
        assertEquals("Classical", advanced["0107"])
        assertEquals("Rock/Pop", advanced["0110"])
        assertEquals("Unplugged", advanced["0109"])
        assertFalse("0111" in advanced) // Neo:X, not on the VSX-922
        val standard = Catalog.standardModes.toMap()
        assertEquals("Stereo", standard["0009"]) // direct set; 0001 only cycles
        assertEquals("Stereo", Catalog.modeName("0001"))
        assertEquals("PLII Movie", Catalog.modeName("0013"))
    }

    @Test
    fun testVsx922InputsAndZone2() {
        val ids = Catalog.sources.map { it.id }
        assertTrue(ids.containsAll(listOf("21", "22", "23", "38")))
        assertFalse("26" in ids)
        assertEquals(listOf("04", "05", "06", "15", "01", "02", "33"), Catalog.zone2SourceIds)
        assertEquals(listOf("0", "1"), Catalog.phaseControlCodes)
        assertTrue(Catalog.isPlaybackScreen(6))
        assertFalse(Catalog.isPlaybackScreen(99))
    }

    @Test
    fun testTransportPerSource() {
        assertEquals(Transport.NETWORK, Catalog.transportFor("26"))
        assertEquals(Transport.NETWORK, Catalog.transportFor("44"))
        assertEquals(Transport.USB, Catalog.transportFor("17"))
        assertEquals(Transport.BLUETOOTH, Catalog.transportFor("33"))
        assertEquals(null, Catalog.transportFor("05"))
        assertEquals("10NW", Transport.NETWORK.command(Transport.NETWORK.play))
        assertEquals("00IP", Transport.USB.command(Transport.USB.play))
        assertEquals("14BT", Transport.BLUETOOTH.command(Transport.BLUETOOTH.next))
    }

    @Test
    fun testDbFormatting() {
        assertEquals("0.0", Catalog.formatDb(0.0))
        assertEquals("+3.5", Catalog.formatDb(3.5))
        assertEquals("\u221240.0", Catalog.formatDb(-40.0))
    }

    @Test
    fun testFrontDisplayDecoding() {
        // "FL" + flags "02" + "HELLO" in hex
        assertEquals("HELLO", Catalog.decodeFrontDisplay("FL0248454C4C4F"))
    }

    @Test
    fun testDspOptions() {
        assertEquals(listOf("0", "1"), Catalog.phaseControlCodes)
        assertEquals(6, Catalog.mcaccMemories.size)
        assertEquals(6, Catalog.dialogEnhancementCodes.size)
    }

    @Test
    fun standardIsActiveInAnyOfItsProLogicModes() {
        assertTrue(Catalog.isModeActive("0010", "0013"))
        assertTrue(Catalog.isModeActive("0010", "0010"))
        assertTrue(Catalog.isModeActive("0006", "0006"))
        assertFalse(Catalog.isModeActive("0010", "0006"))
        // A mode picked for itself is not the same as "Standard".
        assertFalse(Catalog.isModeActive("0013", "0014"))
        assertFalse(Catalog.isModeActive("0010", null))
    }

    @Test
    fun everyModeOfferedForMomentsHasAName() {
        assertEquals(Catalog.momentModes.size, Catalog.momentModes.map { it.first }.toSet().size)
        Catalog.momentModes.forEach { (code, _) -> assertFalse(code, Catalog.modeName(code).startsWith("Mode ")) }
    }

    @Test
    fun knowsWhichLineAnswersACommand() {
        assertEquals("FN", Catalog.answerPrefix("22FN"))
        assertEquals("SR", Catalog.answerPrefix("0006SR"))
        assertEquals("VOL", Catalog.answerPrefix("101VL"))
        assertEquals("PWR", Catalog.answerPrefix("PO"))
        assertEquals("APR", Catalog.answerPrefix("APO"))
        assertEquals("Z2F", Catalog.answerPrefix("05ZS"))
        assertEquals("PR", Catalog.answerPrefix("B04PR"))
        assertEquals("VOL", Catalog.answerPrefix("?V"))
        assertNull(Catalog.answerPrefix("?XYZ"))
        assertNull(Catalog.answerPrefix("FN"))
    }
}
