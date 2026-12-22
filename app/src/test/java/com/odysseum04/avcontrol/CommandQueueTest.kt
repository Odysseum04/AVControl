package com.odysseum04.avcontrol

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CommandQueueTest {
    private val queue = CommandQueue()

    private fun offer(vararg commands: String) = commands.forEach { queue.offer(Outgoing(it)) }
    private fun take(n: Int): List<String> = runBlocking { List(n) { queue.take().text } }

    @Test fun actionsGoBeforeQuestions() {
        offer("?P", "?V", "25FN", "?S", "0006SR")
        assertEquals(listOf("25FN", "0006SR", "?P", "?V", "?S"), take(5))
    }

    @Test fun aQuestionIsAskedOnce() {
        offer("?V", "?P", "?V")
        assertEquals(listOf("?V", "?P"), take(2))
    }

    @Test fun onlyTheNewestLevelIsSent() {
        offer("101VL", "MF", "103VL", "105VL", "04BA", "05BA")
        assertEquals(listOf("105VL", "MF", "05BA"), take(3))
    }

    @Test fun repeatedStepsAreAllKept() {
        offer("CDN", "CDN", "TFI", "TFI")
        assertEquals(listOf("CDN", "CDN", "TFI", "TFI"), take(4))
    }

    @Test fun closingTellsWhoWaits() = runBlocking {
        val waiting = CompletableDeferred<Outcome>()
        queue.offer(Outgoing("25FN", waiting))
        queue.close()
        assertEquals(Outcome.NotSent, waiting.await())
        val late = CompletableDeferred<Outcome>()
        queue.offer(Outgoing("25FN", late))
        assertEquals(Outcome.NotSent, late.await())
    }
}
