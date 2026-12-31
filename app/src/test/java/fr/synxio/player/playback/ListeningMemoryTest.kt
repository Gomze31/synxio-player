package fr.synxio.player.playback

import fr.synxio.player.song
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningMemoryTest {
    private val files = listOf(song(id = 1, durationMs = 100_000), song(id = 2, durationMs = 60_000))
    private val range = SleepRange(BookPoint("book", 1, 50_000), BookPoint("book", 2, 10_000))

    @Test
    fun le_recul_traverse_les_fichiers_et_sarrete_au_debut_du_livre() {
        assertEquals(BookPoint("book", 1, 80_000), range.rewind(files, 30_000))
        assertEquals(BookPoint("book", 1, 0), range.rewind(files, 120_000))
        assertNull(range.rewind(files.take(1), 30_000))
    }

    @Test
    fun la_file_conserve_la_permutation_la_minuterie_et_la_position() {
        val queue = ListeningQueue(listOf(1, 2, 3), 1, 15_002, true, 0, listOf(1, 2, 0),
            SleepTimerState(active = true, remainingMs = 30_000), range.start)
        val state = ListeningState(parked = queue, sleep = range)
        val encoded = Json.encodeToString(ListeningState.serializer(), state)
        assertEquals(state, Json.decodeFromString<ListeningState>(encoded))
        assertTrue(queue.valid())
        assertFalse(queue.copy(order = listOf(1, 1, 2)).valid())
        assertFalse(queue.copy(index = 3).valid())
    }
}
