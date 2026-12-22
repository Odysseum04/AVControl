package com.odysseum04.avcontrol

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/** The session itself, over a real socket: order of the commands, errors, limits, lost links. */
class AvrClientLinkTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val client = AvrClient(scope, probeWait = 1.seconds)

    @After
    fun tearDown() {
        client.disconnect()
        scope.cancel()
    }

    private fun play(amp: FakeReceiver, block: suspend CoroutineScope.(FakeReceiver) -> Unit): Unit = amp.use {
        runBlocking {
            withTimeout(30_000) {
                client.connect("127.0.0.1", amp.port)
                client.state.first { it.power != null }
                block(amp)
            }
        }
    }

    @Test fun aTapDoesNotWaitBehindTheRefresh() = play(FakeReceiver()) { amp ->
        client.selectInput("25")
        client.state.first { it.input == "25" }
        assertTrue("${amp.received}", amp.received.indexOf("25FN") <= 4)
    }

    @Test fun aSleepingReceiverIsOnlyAskedAboutItsPower() = play(FakeReceiver(on = false)) { amp ->
        delay(1500)
        assertEquals(setOf("?P", "?AP"), amp.received.toSet())
    }

    @Test fun holdingTheVolumeButtonStopsAtTheLimit() = play(FakeReceiver()) { amp ->
        client.maxVolume = 121
        amp.volume = 111
        client.send("?V")
        client.state.first { it.volume == 111 }
        amp.latencyMillis = 200 // slower than the button repeats
        repeat(20) { client.volumeUp(); delay(30) }
        client.state.first { it.volume == 121 }
        delay(1200)
        client.volumeUp()
        delay(600)
        assertEquals(121, amp.volume)
        assertTrue("${amp.actions()}", amp.actions().all { it.endsWith("VL") && it.dropLast(2).toInt() <= 121 })
    }

    @Test fun theVolumeNeverMovesFromAnUnknownLevel() {
        client.volumeUp()
        assertNull(client.state.value.volume)
    }

    @Test fun aRefusedActionIsReportedEvenWhenQuestionsFollow() = play(FakeReceiver()) { amp ->
        amp.latencyMillis = 150 // the error comes back after the next command used to leave
        val event = async { client.events.first() }
        delay(100)
        client.selectInput("19")
        client.send("?V")
        client.send("?S")
        assertEquals(AvrEvent.Rejected("E06", "19FN"), event.await())
    }

    @Test fun aLinkThatGoesQuietIsDropped() = play(FakeReceiver()) { amp ->
        client.state.first { it.connected }
        amp.mute = true
        delay(1000)
        client.checkLink()
        client.state.first { it.link is Link.Reconnecting }
        amp.mute = false
        client.state.first { it.connected && it.power == true }
    }

    @Test fun nothingCarriesOverToAnotherReceiver() = play(FakeReceiver()) {
        client.state.first { it.volume == 101 }
        FakeReceiver(on = false).use { other ->
            client.connect("127.0.0.1", other.port)
            assertNull(client.state.value.volume)
            val s = client.state.first { it.power != null }
            assertEquals(false, s.power)
            assertNull(s.volume)
        }
    }
}
