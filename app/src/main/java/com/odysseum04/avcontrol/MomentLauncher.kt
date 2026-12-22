package com.odysseum04.avcontrol

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** How starting a moment ended. */
sealed interface MomentOutcome {
    /** The receiver plays the moment's input. [refused] lists what it would not set on top of that. */
    data class Started(val refused: Set<MomentPart> = emptySet()) : MomentOutcome

    /** The receiver does not take this input, most likely because it has none by that name. */
    data class InputRefused(val input: String, val code: String) : MomentOutcome

    /** The receiver did not switch on, or never confirmed the input. */
    data object NoAnswer : MomentOutcome
}

/** The parts of a moment that may be refused without stopping it. */
enum class MomentPart { LISTENING_MODE, ZONE2 }

/**
 * Sets the receiver up for a moment, one step at a time: power, input, listening mode, volume, Zone 2.
 * Each step waits for the receiver to confirm the previous one, and is tried again when it stays silent.
 */
class MomentLauncher(private val client: AvrClient) {

    suspend fun start(m: Moment): MomentOutcome {
        val justOn = client.state.value.power != true
        if (justOn && !powerOn()) return MomentOutcome.NoAnswer
        selectInput(m.input, startingUp = justOn)?.let { return it }

        val refused = mutableSetOf<MomentPart>()
        m.listeningMode?.let { if (!setListeningMode(it)) refused += MomentPart.LISTENING_MODE }
        m.volume?.let(client::setVolume)
        if (m.zone2 && !startZone2(m.zone2Input)) refused += MomentPart.ZONE2
        return MomentOutcome.Started(refused)
    }

    private suspend fun powerOn(): Boolean {
        repeat(POWER_TRIES) {
            client.powerOn()
            if (waitFor(POWER_WAIT) { it.power == true }) return true
            if (!client.state.value.connected) return false
        }
        return false
    }

    /**
     * Returns `null` once the receiver plays [id]. A receiver that is starting up ignores or refuses inputs for a
     * few seconds, so only refusals that last count.
     */
    private suspend fun selectInput(id: String, startingUp: Boolean): MomentOutcome? {
        val since = TimeSource.Monotonic.markNow()
        val patience = if (startingUp) STARTUP_PATIENCE else PATIENCE
        var refusals = 0
        while (true) {
            val outcome = client.ask("${id}FN")
            val code = when (outcome) {
                Outcome.Answered("FN$id") -> return null
                Outcome.NotSent -> return MomentOutcome.NoAnswer
                Outcome.Silent -> null
                is Outcome.Refused -> outcome.code
                is Outcome.Answered -> outcome.line // it stays on, or goes to, another input
            }
            if (code != null) refusals++ else {
                refusals = 0
                // The confirmation may just be late. During start-up the input in the state can date from before.
                if (waitFor(INPUT_WAIT) { it.input == id } && !startingUp) return null
            }
            if (since.elapsedNow() >= patience) when {
                client.state.value.input == id -> return null
                code == null -> return MomentOutcome.NoAnswer
                refusals >= 2 -> return MomentOutcome.InputRefused(id, code)
            }
            delay(RETRY_DELAY)
        }
    }

    private suspend fun setListeningMode(id: String): Boolean {
        // The receiver recalls the mode it last used with this input. Let it, then change it only if it differs.
        delay(SETTLE)
        client.ask("?S")
        repeat(MODE_TRIES) {
            if (Catalog.isModeActive(id, client.state.value.listeningMode)) return true
            when (client.ask("${id}SR")) {
                is Outcome.Answered -> return true
                Outcome.NotSent -> return false
                is Outcome.Refused, Outcome.Silent -> delay(RETRY_DELAY)
            }
        }
        return Catalog.isModeActive(id, client.state.value.listeningMode)
    }

    private suspend fun startZone2(input: String?): Boolean {
        if (client.state.value.zone2Power != true) {
            client.zone2PowerOn()
            if (!waitFor(ZONE2_WAIT) { it.zone2Power == true }) return false
            delay(SETTLE)
        }
        if (input == null) return true
        repeat(ZONE2_TRIES) {
            if (client.ask("${input}ZS") is Outcome.Answered) return true
            delay(RETRY_DELAY)
        }
        return client.state.value.zone2Input == input
    }

    private suspend fun waitFor(time: Duration, condition: (AvrState) -> Boolean): Boolean =
        condition(client.state.value) || withTimeoutOrNull(time) { client.state.first(condition) } != null

    private companion object {
        const val POWER_TRIES = 2
        val POWER_WAIT = 8.seconds

        /** How long an input may be refused or ignored before giving up; longer just after power-on. */
        val PATIENCE = 500.milliseconds
        val STARTUP_PATIENCE = 12.seconds
        val INPUT_WAIT = 1500.milliseconds
        val RETRY_DELAY = 500.milliseconds
        val SETTLE = 400.milliseconds
        const val MODE_TRIES = 3
        val ZONE2_WAIT = 6.seconds
        const val ZONE2_TRIES = 3
    }
}
