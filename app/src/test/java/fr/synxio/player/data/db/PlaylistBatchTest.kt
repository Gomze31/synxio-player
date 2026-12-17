package fr.synxio.player.data.db

import androidx.room.Room
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class PlaylistBatchTest {
    @Test
    fun batchUndoPreservesEarlierAndLaterTracks() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), SynxioDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.playlistDao()
            val a = dao.insertPlaylist(PlaylistEntity(name = "A", createdAt = 1, updatedAt = 1))
            val b = dao.insertPlaylist(PlaylistEntity(name = "B", createdAt = 1, updatedAt = 1))
            fun row(id: Long, song: Long, index: Int) =
                PlaylistSongEntity(playlistId = id, songId = song, songPath = "/$song", position = index)
            dao.insertEntries(listOf(row(a, 10, 0)))
            val batch = dao.appendToMany(listOf(a, b, b, -1), 2) { id, start, existing ->
                listOf(10L, 11L).filterNot { it in existing }.mapIndexed { i, song -> row(id, song, start + i) }
            }
            assertEquals(mapOf(a to 1, b to 2), batch.mapValues { it.value.size })
            dao.insertEntries(listOf(row(b, 12, 2)))
            dao.undoAppends(batch, 3)
            assertEquals(listOf(10L), dao.songIds(a))
            assertEquals(listOf(12L), dao.songIds(b))
        } finally {
            db.close()
        }
    }
}
