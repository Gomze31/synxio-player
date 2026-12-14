package fr.synxio.player.ui.screens.player

import fr.synxio.player.song
import fr.synxio.player.data.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Test

class SignatureQueueTest {
    private val state = PlayerState(queue = listOf(song(1L).copy(durationMs = 800L), song(2L).copy(durationMs = 5000L)), queueIndex = 0)

    @Test fun durationExcludesCurrentAndUnknownItemsDoNotProduceAnEstimate() {
        assertEquals(5000L, remainingQueueDuration(state))
        assertEquals(0L, remainingQueueDuration(state.copy(queueIndex = -1)))
        assertEquals(0L, remainingQueueDuration(state.copy(queueIndex = 1)))
        assertEquals(0L, remainingQueueDuration(state.copy(shuffle = true)))
        assertEquals(0L, remainingQueueDuration(state.copy(repeatMode = RepeatMode.ONE)))
        assertEquals(0L, remainingQueueDuration(state.copy(queue = state.queue + song(3L).copy(durationMs = 0L))))
    }
}
