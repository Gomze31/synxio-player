package fr.synxio.player.ui.screens.player

import fr.synxio.player.song
import fr.synxio.player.data.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Test

class SignatureQueueTest {
    private val state = PlayerState(queue = listOf(song(1L).copy(durationMs = 800L), song(2L).copy(durationMs = 5000L)), queueIndex = 0)

    @Test fun nextItemRespectsModeAndDuplicatePositions() {
        val list = state.copy(queue = listOf(song(1), song(2), song(3), song(1)), queueIndex = 1)
        assertEquals(1, nextQueueIndex(list, 0))
        assertEquals(2, nextQueueIndex(list, 3))
        for (index in listOf(-1, 1, 2, 4)) assertEquals(null, nextQueueIndex(list, index))
        assertEquals(null, nextQueueIndex(list.copy(shuffle = true), 3))
        assertEquals(null, nextQueueIndex(list.copy(repeatMode = RepeatMode.ONE), 3))
        assertEquals(listOf(0, 3), queueMatches(listOf("nuit", "lune", "cri", "nuit"), "NUIT"))
    }

    @Test fun durationExcludesCurrentAndUnknownItemsDoNotProduceAnEstimate() {
        assertEquals(5000L, remainingQueueDuration(state))
        assertEquals(0L, remainingQueueDuration(state.copy(queueIndex = -1)))
        assertEquals(0L, remainingQueueDuration(state.copy(queueIndex = 1)))
        assertEquals(0L, remainingQueueDuration(state.copy(shuffle = true)))
        assertEquals(0L, remainingQueueDuration(state.copy(repeatMode = RepeatMode.ONE)))
        assertEquals(0L, remainingQueueDuration(state.copy(queue = state.queue + song(3L).copy(durationMs = 0L))))
    }
}
