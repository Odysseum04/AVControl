package com.odysseum04.avcontrol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

        val station = Catalog.parseTunerStationName("TQA01\"BBC Radio 1\"")
        assertEquals("BBC Radio 1", station)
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
    fun testDspOptions() {
        assertEquals(3, Catalog.phaseControlModes.size)
        assertEquals("Off", Catalog.phaseControlModes.first { it.first == "0" }.second)
        assertEquals("Phase On", Catalog.phaseControlModes.first { it.first == "1" }.second)
        assertEquals("Full Band", Catalog.phaseControlModes.first { it.first == "2" }.second)

        assertEquals(6, Catalog.mcaccPresets.size)
        assertEquals("M1", Catalog.mcaccPresets.first { it.first == "1" }.second)
        assertEquals("M6", Catalog.mcaccPresets.first { it.first == "6" }.second)
    }
}
