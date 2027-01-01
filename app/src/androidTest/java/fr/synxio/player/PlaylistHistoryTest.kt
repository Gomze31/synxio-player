package fr.synxio.player

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.synxio.player.data.db.PlaylistEntity
import fr.synxio.player.data.db.PlaylistSongEntity
import fr.synxio.player.data.db.SynxioDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaylistHistoryTest {
    @Test
    fun recovery_preserves_new_edit_and_deletion_cascades() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext, SynxioDatabase::class.java,
        ).build()
        try {
            val dao = db.playlistDao()
            val id = dao.insertPlaylist(PlaylistEntity(name = "Test", createdAt = 0, updatedAt = 0))
            fun rows(vararg songs: Long) = songs.mapIndexed { i, song ->
                PlaylistSongEntity(playlistId = id, songId = song, songPath = "/$song.mp3", position = i)
            }
            dao.appendEntries(id, 1) { _, _ -> rows(1, 2, 1) }
            dao.replaceEntries(id, rows(1, 3), 2)
            val revision = dao.history(id).first().single()
            val expected = dao.entries(id)
            assertTrue(dao.restore(revision.id, expected, 1))
            assertEquals(listOf(1L, 2L, 3L), dao.entries(id).map { it.songId })
            assertFalse(dao.restore(revision.id, expected, null))
            assertTrue(dao.restore(revision.id, dao.entries(id), null))
            assertEquals(listOf(1L, 2L, 1L), dao.entries(id).map { it.songId })
            val destination = dao.insertPlaylist(PlaylistEntity(name = "Second", createdAt = 0, updatedAt = 0))
            val original = dao.entries(id)
            val added = original.first().copy(playlistId = destination, rowId = 0)
            val batch = mapOf(
                id to fr.synxio.player.data.db.BatchChange(original, emptyList(), 0, original.size, 0),
                destination to fr.synxio.player.data.db.BatchChange(emptyList(), listOf(added), 1, 0, 0),
            )
            val applied = requireNotNull(dao.applyBatch(batch))
            assertTrue(dao.entries(id).isEmpty())
            assertEquals(1, dao.entries(destination).size)
            assertTrue(dao.undoBatch(applied))
            assertEquals(original, dao.entries(id))
            assertTrue(dao.entries(destination).isEmpty())
            assertNull(dao.applyBatch(batch.mapValues { (_, change) -> change.copy(before = emptyList()) }))
            assertTrue(dao.entries(destination).isEmpty())
            repeat(25) { dao.replaceEntries(id, rows(it.toLong()), 3L + it) }
            assertEquals(20, dao.history(id).first().size)
            dao.deletePlaylist(id)
            assertTrue(dao.history(id).first().isEmpty())
        } finally {
            db.close()
        }
    }
}
