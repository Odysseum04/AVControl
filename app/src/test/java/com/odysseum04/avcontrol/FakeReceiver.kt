package com.odysseum04.avcontrol

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/**
 * A VSX-922 that listens on the loopback interface and answers the text protocol, so that the tests
 * go through real sockets. It refuses the inputs it does not have, sleeps, is busy or goes mute on demand.
 */
class FakeReceiver(
    @Volatile var on: Boolean = true,
    @Volatile var input: String = "05",
    /** Inputs this receiver has. By default those of a VSX-922 as delivered: HDMI 1 to 3 carry other names. */
    private val inputs: Set<String> = setOf("25", "04", "06", "15", "22", "23", "01", "02", "05", "17", "33", "38", "44", "45"),
    /** Time between the power command and the moment inputs can be selected. */
    private val bootMillis: Long = 0,
) : AutoCloseable {
    private val server = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
    private val clients = CopyOnWriteArrayList<Socket>()

    /** Everything received, in order, bare carriage returns left out. */
    val received = CopyOnWriteArrayList<String>()

    @Volatile var volume = 101
    @Volatile var mode = "0006"

    /** Answers B00 to that many actions before doing them. */
    @Volatile var busyFor = 0

    /** Keeps the connection open but no longer answers. */
    @Volatile var mute = false

    /** Listening modes this receiver refuses for the signal it plays. */
    @Volatile var refusedModes: Set<String> = emptySet()

    /** Delay before each answer. */
    @Volatile var latencyMillis = 5L

    @Volatile private var bootedAt = 0L

    val port: Int get() = server.localPort
    val connections: Int get() = clients.size

    init {
        thread(isDaemon = true) {
            while (true) {
                val s = try { server.accept() } catch (_: Exception) { break }
                clients += s
                thread(isDaemon = true) { serve(s) }
            }
        }
    }

    fun actions(): List<String> = received.filterNot { it.startsWith("?") }

    private fun serve(s: Socket) {
        try {
            val out = s.getOutputStream()
            val line = StringBuilder()
            while (true) {
                val b = s.getInputStream().read()
                if (b < 0) return
                if (b != '\r'.code) { line.append(Char(b)); continue }
                val cmd = line.toString()
                line.setLength(0)
                if (cmd.isEmpty()) continue
                received += cmd
                if (mute) continue
                val answers = answer(cmd)
                if (answers.isEmpty()) continue
                Thread.sleep(latencyMillis)
                answers.forEach { out.write((it + "\r\n").toByteArray()) }
                out.flush()
            }
        } catch (_: Exception) {
            // The app closed the connection.
        }
    }

    private fun answer(cmd: String): List<String> {
        if (!cmd.startsWith("?") && busyFor > 0) { busyFor--; return listOf("B00") }
        when (cmd) {
            "?P" -> return listOf(if (on) "PWR0" else "PWR1")
            "PO" -> { if (!on) bootedAt = System.currentTimeMillis() + bootMillis; on = true; return listOf("PWR0") }
            "PF" -> { on = false; return listOf("PWR1") }
            "?AP" -> return listOf("APR1")
        }
        if (!on) return emptyList()
        if (!cmd.startsWith("?") && System.currentTimeMillis() < bootedAt) return emptyList()
        return when {
            cmd == "?F" -> listOf("FN$input")
            cmd == "?V" -> listOf("VOL%03d".format(volume))
            cmd == "?S" -> listOf("SR$mode")
            cmd == "?M" -> listOf("MUT1")
            cmd == "?PR" -> listOf("PRA01")
            cmd == "?FR" -> listOf("FRF10430")
            cmd.startsWith("?") -> listOf("E04")
            cmd.endsWith("FN") -> {
                val id = cmd.dropLast(2)
                if (id in inputs) { input = id; listOf("FN$id") } else listOf("E06")
            }
            cmd.endsWith("SR") -> {
                val id = cmd.dropLast(2)
                when {
                    id in refusedModes -> listOf("E06")
                    // STANDARD steps through the Pro Logic modes.
                    id == "0010" -> { mode = if (mode == "0013") "0014" else "0013"; listOf("SR$mode") }
                    else -> { mode = id; listOf("SR$mode") }
                }
            }
            cmd.endsWith("VL") -> { volume = cmd.dropLast(2).toInt(); listOf("VOL%03d".format(volume)) }
            cmd == "VU" -> { volume += 2; listOf("VOL%03d".format(volume)) }
            cmd == "VD" -> { volume -= 2; listOf("VOL%03d".format(volume)) }
            else -> listOf("E04")
        }
    }

    override fun close() {
        server.close()
        clients.forEach { it.close() }
    }
}
