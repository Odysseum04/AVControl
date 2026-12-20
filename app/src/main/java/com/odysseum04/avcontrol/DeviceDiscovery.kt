package com.odysseum04.avcontrol

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

data class DiscoveredReceiver(
    val name: String,
    val model: String,
    val ip: String,
    val port: Int,
    val verified: Boolean = false,
    val mac: String = ""
)

data class ParsedUpnpInfo(
    val name: String = "",
    val model: String = "",
    val manufacturer: String = "",
    val port: Int? = null,
    val ipRemoteReady: Boolean = false
)

object DeviceDiscovery {

    private const val SSDP_IP = "239.255.255.250"
    private const val SSDP_PORT = 1900
    private const val PING_COMMAND = "?P\r"

    /**
     * Point 3 & 4:
     * Discovers receivers via SSDP, fetches UPnP description XML, extracts manufacturer,
     * model, friendlyName, and TCP port, then verifies TCP communication via ping and fallback.
     */
    suspend fun discoverReceivers(
        context: Context,
        preferredPort: Int = 8102,
        timeoutMs: Int = 3500,
        onDeviceFound: ((DiscoveredReceiver) -> Unit)? = null
    ): List<DiscoveredReceiver> = withContext(Dispatchers.IO) {
        val verifiedResults = mutableMapOf<String, DiscoveredReceiver>()
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifi?.createMulticastLock("avcontrol_ssdp_discovery")?.apply {
            setReferenceCounted(true)
            try {
                acquire()
            } catch (_: Exception) {
            }
        }

        try {
            val group = InetAddress.getByName(SSDP_IP)
            val socket = MulticastSocket(null).apply {
                reuseAddress = true
                soTimeout = 1200
                bind(InetSocketAddress(0))
            }

            // Send M-SEARCH probes
            val searchTargets = listOf(
                "upnp:rootdevice",
                "urn:schemas-upnp-org:device:MediaRenderer:1",
                "ssdp:all"
            )

            for (st in searchTargets) {
                val msg = buildString {
                    append("M-SEARCH * HTTP/1.1\r\n")
                    append("HOST: $SSDP_IP:$SSDP_PORT\r\n")
                    append("MAN: \"ssdp:discover\"\r\n")
                    append("MX: 2\r\n")
                    append("ST: $st\r\n")
                    append("USER-AGENT: AVRPioRemote/1.0 UPnP/1.1 AVControl/1.0\r\n\r\n")
                }
                val data = msg.toByteArray(Charsets.US_ASCII)
                val packet = DatagramPacket(data, data.size, group, SSDP_PORT)
                try {
                    socket.send(packet)
                } catch (_: Exception) {
                }
            }

            val buffer = ByteArray(4096)
            val startTime = System.currentTimeMillis()
            val processedLocations = mutableSetOf<String>()

            while (System.currentTimeMillis() - startTime < timeoutMs) {
                try {
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    socket.receive(receivePacket)
                    val text = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)

                    // Point 3: ProcessPendingDatagrams()
                    if (!isMatchingSsdpResponse(text)) continue

                    val location = extractLocation(text) ?: continue
                    if (!processedLocations.add(location)) continue

                    // Point 3: NewDevice(...) - HTTP GET to LOCATION URL and XML parsing
                    val candidate = fetchDeviceInfo(location, receivePacket.address.hostAddress ?: "")
                    if (candidate != null && !verifiedResults.containsKey(candidate.ip)) {
                        // Point 4: TCP Connection & Verification / Fallback Ports
                        val verifiedPort = verifyPioneerReceiverTcp(
                            ip = candidate.ip,
                            extractedPort = candidate.port,
                            preferredPort = preferredPort
                        )

                        if (verifiedPort != null) {
                            val finalDevice = candidate.copy(port = verifiedPort, verified = true)
                            verifiedResults[candidate.ip] = finalDevice
                            onDeviceFound?.invoke(finalDevice)
                        }
                    }
                } catch (_: java.net.SocketTimeoutException) {
                    // Socket timeout within loop is expected
                } catch (_: Exception) {
                    break
                }
            }

            try {
                socket.close()
            } catch (_: Exception) {
            }
        } finally {
            try {
                if (lock?.isHeld == true) {
                    lock.release()
                }
            } catch (_: Exception) {
            }
        }

        verifiedResults.values.toList()
    }

    /**
     * Point 3: ProcessPendingDatagrams()
     * Checks if datagram contains 200 OK and rootdevice/MediaRenderer target.
     */
    internal fun isMatchingSsdpResponse(response: String): Boolean {
        val has200 = response.contains("200 OK", ignoreCase = true) ||
                response.contains("HTTP/1.1 200", ignoreCase = true)
        val hasDeviceTarget = response.contains("rootdevice", ignoreCase = true) ||
                response.contains("MediaRenderer", ignoreCase = true) ||
                response.contains("LOCATION:", ignoreCase = true)
        return has200 && hasDeviceTarget
    }

    /**
     * Extracts LOCATION header URL from SSDP response.
     */
    internal fun extractLocation(response: String): String? {
        for (line in response.lines()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("LOCATION:", ignoreCase = true)) {
                return trimmed.substring(9).trim()
            }
        }
        return null
    }

    /**
     * Point 3: NewDevice(...)
     * Fetches XML from location URL and parses device metadata.
     */
    private fun fetchDeviceInfo(locationUrl: String, fallbackIp: String): DiscoveredReceiver? {
        return try {
            val url = URL(locationUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return null
            val xml = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val info = parseUpnpXml(xml) ?: return null

            // Checks whether it is Pioneer or Onkyo
            val mfg = info.manufacturer.lowercase(Locale.ROOT)
            val isPioneerOrOnkyo = mfg.contains("pioneer") || mfg.contains("onkyo") ||
                    info.model.contains("VSX", ignoreCase = true) ||
                    info.model.contains("SC-", ignoreCase = true) ||
                    info.name.contains("Pioneer", ignoreCase = true) ||
                    info.name.contains("VSX", ignoreCase = true)

            if (!isPioneerOrOnkyo && info.port == null && !info.ipRemoteReady) return null

            val ip = url.host.ifBlank { fallbackIp }
            // If not present in XML tag, default to port from URL if custom, else 8102
            val portFromUrl = url.port.takeIf { it > 0 && it != 80 && it != 8080 }
            val port = info.port ?: portFromUrl ?: 8102
            val model = info.model.ifBlank { "Pioneer Receiver" }
            val name = info.name.ifBlank { model }

            DiscoveredReceiver(name = name, model = model, ip = ip, port = port, verified = false)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Parses the UPnP XML device description.
     * Extracts:
     * - <manufacturer> or <manufacture>
     * - <friendlyName>
     * - <modelName>
     * - tags ending with X_ipRemoteReady and X_ipRemoteTcpPort
     */
    internal fun parseUpnpXml(xml: String): ParsedUpnpInfo? {
        return try {
            val dbf = DocumentBuilderFactory.newInstance()
            dbf.isNamespaceAware = false
            val builder = dbf.newDocumentBuilder()
            val doc = builder.parse(InputSource(StringReader(xml)))

            var name = ""
            var model = ""
            var manufacturer = ""
            var port: Int? = null
            var ipRemoteReady = false

            fun scanElements(node: Node) {
                if (node.nodeType == Node.ELEMENT_NODE) {
                    val elem = node as Element
                    val tag = elem.tagName.lowercase(Locale.ROOT)
                    val text = elem.textContent?.trim() ?: ""

                    if (tag == "friendlyname" && name.isBlank()) {
                        name = text
                    } else if ((tag == "modelname" || tag == "model") && model.isBlank()) {
                        model = text
                    } else if ((tag == "manufacturer" || tag == "manufacture") && manufacturer.isBlank()) {
                        manufacturer = text
                    } else if (tag.endsWith("x_ipremotetcpport")) {
                        port = text.toIntOrNull()
                    } else if (tag.endsWith("x_ipremoteready")) {
                        ipRemoteReady = text.equals("1", ignoreCase = true) ||
                                text.equals("true", ignoreCase = true)
                    }
                }
                var child = node.firstChild
                while (child != null) {
                    scanElements(child)
                    child = child.nextSibling
                }
            }

            scanElements(doc.documentElement)
            ParsedUpnpInfo(
                name = name,
                model = model,
                manufacturer = manufacturer,
                port = port,
                ipRemoteReady = ipRemoteReady
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Point 4: TCP Connection & Verification / Fallback Ports
     * - Initiates TCP connection to extractedPort.
     * - Sends ping command (?P\r).
     * - If connection fails or errors, alternates between port 23 and preferredPort (e.g. 8102).
     * - Verifies valid Pioneer response.
     * - Returns the confirmed port, or null if all attempts fail.
     */
    internal fun verifyPioneerReceiverTcp(
        ip: String,
        extractedPort: Int,
        preferredPort: Int
    ): Int? {
        val portsToTry = mutableListOf<Int>()
        portsToTry.add(extractedPort)

        val fallback = if (extractedPort == 23) preferredPort else 23
        if (!portsToTry.contains(fallback)) {
            portsToTry.add(fallback)
        }
        val alt = if (fallback == 8102) 23 else 8102
        if (!portsToTry.contains(alt)) {
            portsToTry.add(alt)
        }

        for (p in portsToTry) {
            if (pingPioneerTcp(ip, p)) {
                return p
            }
        }
        return null
    }

    internal fun pingPioneerTcp(ip: String, port: Int, timeoutMs: Int = 1800): Boolean {
        return try {
            Socket().use { socket ->
                socket.soTimeout = timeoutMs
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                socket.tcpNoDelay = true

                val out = socket.getOutputStream()
                out.write(PING_COMMAND.toByteArray(Charsets.US_ASCII))
                out.flush()

                val input = socket.getInputStream()
                val buf = ByteArray(256)
                val n = input.read(buf)
                if (n > 0) {
                    val reply = String(buf, 0, n, Charsets.US_ASCII)
                    isExpectedPioneerAnswer(reply)
                } else {
                    false
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Checks whether the TCP response matches expected Pioneer AVR replies.
     */
    internal fun isExpectedPioneerAnswer(reply: String): Boolean {
        val trimmed = reply.trim()
        return trimmed.startsWith("PWR") ||
                trimmed.startsWith("VOL") ||
                trimmed.startsWith("MUT") ||
                trimmed.startsWith("FN") ||
                trimmed.startsWith("FL") ||
                trimmed.startsWith("SR") ||
                trimmed.startsWith("LM") ||
                trimmed.startsWith("RGD") ||
                trimmed.startsWith("E0") ||
                trimmed.contains("Pioneer", ignoreCase = true)
    }

    suspend fun testConnection(host: String, port: Int, timeoutMs: Int = 2000): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            try {
                Socket().use { s ->
                    s.soTimeout = timeoutMs
                    s.connect(InetSocketAddress(host, port), timeoutMs)
                    s.tcpNoDelay = true

                    s.getOutputStream().write(PING_COMMAND.toByteArray(Charsets.US_ASCII))
                    s.getOutputStream().flush()

                    val buf = ByteArray(256)
                    val n = s.getInputStream().read(buf)
                    if (n > 0) {
                        val reply = String(buf, 0, n, Charsets.US_ASCII).trim()
                        if (isExpectedPioneerAnswer(reply)) {
                            Pair(true, "Verified Pioneer receiver response: $reply")
                        } else {
                            Pair(true, "Connected, answered: $reply")
                        }
                    } else {
                        Pair(true, "Connected to port $port (no answer to ping)")
                    }
                }
            } catch (e: Exception) {
                Pair(false, e.message ?: "Connection failed")
            }
        }

    suspend fun sendWakeOnLan(macAddress: String, broadcastIp: String = "255.255.255.255", port: Int = 9): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val cleanMac = macAddress.replace(":", "").replace("-", "").trim()
                if (cleanMac.length != 12) return@withContext false

                val macBytes = ByteArray(6) { i ->
                    cleanMac.substring(i * 2, i * 2 + 2).toInt(16).toByte()
                }

                val bytes = ByteArray(6 + 16 * 6)
                for (i in 0 until 6) {
                    bytes[i] = 0xFF.toByte()
                }
                for (i in 0 until 16) {
                    System.arraycopy(macBytes, 0, bytes, 6 + i * 6, 6)
                }

                val address = InetAddress.getByName(broadcastIp)
                val packet = DatagramPacket(bytes, bytes.size, address, port)
                DatagramSocket().use { socket ->
                    socket.broadcast = true
                    socket.send(packet)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
}
