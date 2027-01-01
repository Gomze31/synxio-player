package fr.synxio.player.playback

import fr.synxio.player.data.db.*
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.BookSeries
import fr.synxio.player.data.model.ListeningProfiles
import fr.synxio.player.data.model.ListeningShortcut
import fr.synxio.player.data.repo.*
import fr.synxio.player.song
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ListeningProfilesTest {
    private val a = song(id = 1, title = "A")
    private val b = song(id = 2, title = "B")
    private val c = song(id = 3, title = "C")

    @Test
    fun transfer_preserves_occurrences_and_shuffle_after_missing_item() {
        val session = SharedSession("tablet", 1, listOf(a, b, a, c).map(::SyncTrack), 2, 15_000,
            listOf(2, 3, 0, 1), listOf(3), 0)
        val ready = previewSession(session) { ref -> listOf(a, c).firstOrNull { it.fileName == ref.file } }
        assertEquals(listOf(a, a, c), ready.songs)
        assertEquals(1, ready.index)
        assertEquals(listOf(1, 2, 0), ready.order)
        assertEquals(setOf(2), ready.priority)
        assertEquals(listOf(SyncTrack(b)), ready.missing)
        assertFalse(previewSession(session) { null }.playable)
        assertThrows(IllegalArgumentException::class.java) { session.copy(order = listOf(0, 0, 2, 3)).validate() }
    }

    @Test
    fun batch_move_does_not_add_unselected_sources_or_duplicate_destinations() {
        val old = PlaylistSongEntity(1, 1, a.id, a.path, 0)
        val result = batchChanges(mapOf(1L to listOf(old), 2L to listOf(old.copy(playlistId = 2))),
            listOf(a, b), setOf(1L), setOf(2L, 3L))
        assertEquals(1, result.getValue(1).removed)
        assertEquals(1, result.getValue(2).duplicates)
        assertEquals(listOf(a.id), result.getValue(3).after.map { it.songId })
    }

    @Test
    fun moved_files_require_unique_match() {
        val previous = DisplacedSong(1, "/old/1.mp3", a.sizeBytes, a.durationMs, a.title, a.artist)
        val candidate = a.copy(id = 5, path = "/new/1.mp3")
        assertEquals(listOf(previous to candidate), findMoves(listOf(previous), listOf(candidate, b)))
        assertTrue(findMoves(listOf(previous), listOf(candidate, candidate.copy(id = 7, path = "/copy/1.mp3"))).isEmpty())
    }

    @Test
    fun profiles_preserve_series_order_and_per_book_settings() {
        val series = BookSeries("Saga", listOf("two", "one"))
        val config = ListeningProfiles(listOf(ListeningShortcut("Soirée", book = "two", speed = 1.25f, minutes = 30)),
            listOf(series))
        assertEquals(config, Json.decodeFromString<ListeningProfiles>(Json.encodeToString(ListeningProfiles.serializer(), config)))
        assertEquals("one", series.next("two"))
        assertNull(series.next("one"))
        assertNull(series.next("missing"))
        val first = BookProgress.live(listOf(a), a.id, 90_000)!!
        val second = BookProgress.live(listOf(b), b.id, 0)!!
        assertEquals(25, series.progress(mapOf("two" to first, "one" to second)))
    }
}
