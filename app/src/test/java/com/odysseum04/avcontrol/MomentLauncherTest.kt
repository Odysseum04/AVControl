package com.odysseum04.avcontrol

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

/** Starts moments on a receiver that speaks the protocol over a real socket. */
class MomentLauncherTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val client = AvrClient(scope)
    private val launcher = MomentLauncher(client)
    private val film = Moment(id = "film", name = "Film", input = "25", listeningMode = "0101", volume = 111)

    @After
    fun tearDown() {
        client.disconnect()
        scope.cancel()
    }

    private fun play(amp: FakeReceiver, block: suspend (FakeReceiver) -> Unit): Unit = amp.use {
        runBlocking {
            withTimeout(30_000) {
                client.connect("127.0.0.1", amp.port)
                client.state.first { it.power != null }
                block(amp)
            }
        }
    }

    @Test fun setsInputThenModeThenVolume() = play(FakeReceiver()) { amp ->
        assertEquals(MomentOutcome.Started(), launcher.start(film))
        client.state.first { it.volume == 111 }
        assertEquals(listOf("25FN", "0101SR", "111VL"), amp.actions())
    }

    @Test fun saysWhichInputTheReceiverRefuses() = play(FakeReceiver()) { amp ->
        val outcome = launcher.start(Moment(id = "game", name = "Jeu", input = "19", volume = 121))
        assertEquals(MomentOutcome.InputRefused("19", "E06"), outcome)
        // The rest of the moment must not apply to what was playing before.
        assertEquals("05", amp.input)
        assertEquals(101, amp.volume)
    }

    @Test fun theDefaultMomentsAllStartOnAVsx922() = play(FakeReceiver()) {
        Moments.defaults.forEach { assertEquals(it.name, MomentOutcome.Started(), launcher.start(it)) }
    }

    @Test fun triesAgainWhileTheReceiverIsBusy() = play(FakeReceiver()) { amp ->
        amp.busyFor = 1
        assertEquals(MomentOutcome.Started(), launcher.start(film))
        assertEquals("25", amp.input)
    }

    @Test fun switchesOnAndWaitsForTheStartUp() = play(FakeReceiver(on = false, bootMillis = 2500)) { amp ->
        assertEquals(MomentOutcome.Started(), launcher.start(film))
        assertEquals("PO", amp.actions().first())
        assertEquals("25", amp.input)
        assertEquals("0101", amp.mode)
        client.state.first { it.volume == 111 }
    }

    @Test fun aRefusedListeningModeDoesNotStopTheMoment() = play(FakeReceiver()) { amp ->
        amp.refusedModes = setOf("0101")
        assertEquals(MomentOutcome.Started(setOf(MomentPart.LISTENING_MODE)), launcher.start(film))
        client.state.first { it.volume == 111 }
    }

    @Test fun startingAMomentTwiceKeepsStandardOnTheSameMode() = play(FakeReceiver()) { amp ->
        val concert = Moment(id = "concert", name = "Concert", input = "25", listeningMode = "0010")
        launcher.start(concert)
        val first = amp.mode
        launcher.start(concert)
        assertEquals(first, amp.mode)
    }

    @Test fun reportsAReceiverThatNoLongerAnswers() = play(FakeReceiver()) { amp ->
        amp.mute = true
        assertEquals(MomentOutcome.NoAnswer, launcher.start(film))
    }

    @Test fun aRefusedInputIsNotAlsoAnnouncedAsAnError() = play(FakeReceiver()) {
        val events = CopyOnWriteArrayList<AvrEvent>()
        scope.launch(start = CoroutineStart.UNDISPATCHED) { client.events.collect { events += it } }
        launcher.start(Moment(id = "game", name = "Jeu", input = "19"))
        assertEquals(emptyList<AvrEvent>(), events)
    }
}
