package fr.synxio.player.playback

import fr.synxio.player.data.db.PlaylistSongEntity
import fr.synxio.player.data.db.missingOccurrences
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.bookChapters
import fr.synxio.player.playback.engine.orderedWithPriority
import fr.synxio.player.song
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ReturnAndTripTest {
    private val a = song(id = 1, durationMs = 120_000)
    private val b = song(id = 2, durationMs = 120_000)

    @Test
    fun recap_after_two_days_respects_book_boundaries() {
        val files = listOf(a, b)
        val progress = BookProgress.live(files, b.id, 15_000)!!.copy(lastPlayedSec = 1_000)
        assertFalse(progress.needsRecap(1_000 + 172_799))
        assertTrue(progress.needsRecap(1_000 + 172_800))
        assertFalse(progress.copy(finished = true).needsRecap(1_000 + 172_800))
        val recap = BookReturn(files, progress, bookChapters(files).first(), 1)
        assertEquals(60_000L, recap.previousEnd()?.positionMs)
        assertEquals(75_000L, recap.rewind(1)?.positionMs)
        assertEquals(1L, recap.rewind(1)?.songId)
    }

    @Test
    fun recovery_counts_duplicates_and_ignores_new_rows() {
        val first = PlaylistSongEntity(1, 1, 1, a.path, 0)
        val second = first.copy(rowId = 2, position = 1)
        val extra = first.copy(rowId = 3, songId = 2, songPath = b.path)
        assertEquals(setOf(1), missingOccurrences(listOf(first, second), listOf(extra, first)))
    }

    @Test
    fun automatic_sync_does_not_restore_removed_occurrences() {
        val first = fr.synxio.player.data.repo.SyncTrack(a)
        val previous = listOf(first, first)
        val current = listOf(first)
        val remote = listOf(a, a, b)
        assertEquals(listOf(b), fr.synxio.player.data.repo.remoteAdditions(remote, current, previous))
        assertEquals(listOf(a, b), fr.synxio.player.data.repo.remoteAdditions(remote, current, emptyList()))
        assertEquals(listOf(a), fr.synxio.player.data.repo.remoteAdditions(listOf(a, a, a), current, previous))
    }

    @Test
    fun priority_preserves_shuffle_order_of_other_tracks() {
        val order = listOf(4, 2, 0, 3, 5, 1)
        assertEquals(listOf(4, 0, 1, 2, 3, 5), orderedWithPriority(order, 0, 3))
        assertEquals(order, orderedWithPriority(order, 0, 1))
    }

    @Test
    fun trip_keeps_locks_and_verifies_each_substitute() = runBlocking {
        val missing = song(id = 3, durationMs = 119_990)
        val available = song(id = 4, durationMs = 118_000)
        val checked = checkTrip(listOf(a, b), setOf(0, 1), listOf(missing, available), {
            it.id in setOf(2L, 4L)
        }) { songs, locks -> planTrip(songs, locks, 4, 0, false, 1f) { null } }
        assertTrue(checked.playable)
        assertEquals(listOf(available, b), checked.plan.songs)
        assertEquals(available, checked.changes.single().alternative)
        val failed = checkTrip(listOf(a, b), setOf(0), emptyList(), { it == b }) { songs, locks ->
            planTrip(songs, locks, 4, 0, false, 1f) { null }
        }
        assertFalse(failed.playable)
    }
}
