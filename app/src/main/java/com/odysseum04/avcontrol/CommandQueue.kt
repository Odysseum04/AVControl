package com.odysseum04.avcontrol

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel

/** What came back after a command was written. */
sealed interface Outcome {
    /** The receiver confirmed with [line], for example `FN05` after `05FN`. */
    data class Answered(val line: String) : Outcome

    /** E02, E03, E04 or E06: the receiver will not do it. */
    data class Refused(val code: String) : Outcome

    /** Nothing came back in time. The command may still have been taken. */
    data object Silent : Outcome

    /** There was no link to write to. */
    data object NotSent : Outcome
}

/** One command on its way to the receiver. [result] is set when the caller waits for the outcome. */
internal class Outgoing(val text: String, val result: CompletableDeferred<Outcome>? = null) {
    val isQuery get() = text.startsWith("?")

    /** A question the app asks to keep its display up to date; nobody waits for it. */
    val isRefresh get() = isQuery && result == null
}

/**
 * Commands waiting to be written, one at a time.
 *
 * What the user asked for goes before the questions the app asks for itself, so a tap never waits behind
 * a refresh. A level that is still waiting is replaced by the newer one, and a question is only asked once.
 */
internal class CommandQueue {
    private val actions = ArrayDeque<Outgoing>()
    private val queries = ArrayDeque<Outgoing>()
    private val ready = Channel<Unit>(Channel.CONFLATED)
    private var closed = false

    fun offer(item: Outgoing) {
        val accepted = synchronized(this) {
            when {
                closed -> false
                item.isRefresh -> {
                    if (queries.none { it.text == item.text }) queries.addLast(item)
                    true
                }
                else -> {
                    val level = levelOf(item.text)
                    val waiting = if (level == null || item.result != null) -1 else actions.indexOfFirst { it.result == null && levelOf(it.text) == level }
                    if (waiting >= 0) actions[waiting] = item else actions.addLast(item)
                    true
                }
            }
        }
        if (accepted) ready.trySend(Unit) else item.result?.complete(Outcome.NotSent)
    }

    /** The next command to write; suspends until there is one. */
    suspend fun take(): Outgoing {
        while (true) {
            synchronized(this) { actions.removeFirstOrNull() ?: queries.removeFirstOrNull() }?.let { return it }
            ready.receive()
        }
    }

    /** Drops everything; whoever waits for an outcome learns that the command was not sent. */
    fun close() {
        val left = synchronized(this) {
            closed = true
            (actions + queries).also { actions.clear(); queries.clear() }
        }
        left.forEach { it.result?.complete(Outcome.NotSent) }
    }

    /** "121VL" and "119VL" set the same level: only the newest matters. */
    private fun levelOf(text: String): String? = LEVEL.matchEntire(text)?.groupValues?.get(1)

    private companion object {
        val LEVEL = Regex("\\d+(VL|ZV|BA|TR)")
    }
}
