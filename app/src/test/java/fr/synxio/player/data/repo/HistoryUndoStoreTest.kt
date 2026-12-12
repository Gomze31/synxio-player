package fr.synxio.player.data.repo

import fr.synxio.player.data.db.PlayHistoryDao
import fr.synxio.player.data.db.PlayHistoryEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** DAO en mémoire : clés auto-incrémentées comme Room, jamais réutilisées après un effacement. */
private class FakeHistoryDao : PlayHistoryDao {
    val rows = MutableStateFlow<List<PlayHistoryEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<PlayHistoryEntity>> = rows.map { it.sortedByDescending { r -> r.playedAt } }
    override fun observeBySong(songId: Long) = rows.map { l -> l.filter { it.songId == songId } }
    override fun observeSince(startTime: Long) = rows.map { l -> l.filter { it.playedAt >= startTime } }
    override fun observeRecent(limit: Int) = rows.map { it.take(limit) }
    override fun observeRecentSince(startTime: Long, limit: Int) = rows.map { l -> l.filter { it.playedAt >= startTime }.take(limit) }
    override suspend fun add(entry: PlayHistoryEntity): Long {
        val id = if (entry.id == 0L) nextId++ else entry.id
        rows.value = rows.value + entry.copy(id = id)
        return id
    }
    override suspend fun addAll(entries: List<PlayHistoryEntity>) {
        val taken = rows.value.map { it.id }.toSet()
        require(entries.none { it.id in taken }) { "identifiant déjà pris" }
        rows.value = rows.value + entries
    }
    override suspend fun delete(id: Long) { rows.value = rows.value.filterNot { it.id == id } }
    override suspend fun deleteBySong(songId: Long) { rows.value = rows.value.filterNot { it.songId == songId } }
    override suspend fun clear() { rows.value = emptyList() }
    override suspend fun count() = rows.value.size
    override suspend fun totalListenedMs() = rows.value.sumOf { it.listenedMs }
    override suspend fun recent(limit: Int) = rows.value.take(limit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryUndoStoreTest {
    private fun row(song: Long, at: Long) = PlayHistoryEntity(songId = song, songPath = "/m/$song.mp3", playedAt = at, listenedMs = 1_000, durationMs = 2_000)

    private suspend fun seeded(dao: FakeHistoryDao) {
        dao.add(row(1, 100)); dao.add(row(2, 200)); dao.add(row(1, 300))
    }

    @Test
    fun journal_vide_rien_a_annuler() = runTest {
        val dao = FakeHistoryDao()
        assertNull(HistoryUndoStore(dao, TestScope(UnconfinedTestDispatcher(testScheduler))).clear())
    }

    @Test
    fun annuler_remet_les_memes_lignes_avec_les_memes_identifiants() = runTest {
        val dao = FakeHistoryDao()
        seeded(dao)
        val before = dao.rows.value
        val restore = HistoryUndoStore(dao, TestScope(UnconfinedTestDispatcher(testScheduler))).clear()
        assertNotNull(restore)
        assertEquals(emptyList<PlayHistoryEntity>(), dao.rows.value)
        restore!!()
        assertEquals(before.sortedBy { it.id }, dao.rows.value.sortedBy { it.id })
        assertEquals(listOf(1L, 2L, 3L), dao.rows.value.map { it.id }.sorted())
    }

    @Test
    fun annuler_fonctionne_apres_une_ecoute_plus_recente() = runTest {
        val dao = FakeHistoryDao()
        seeded(dao)
        val before = dao.rows.value
        val restore = HistoryUndoStore(dao, TestScope(UnconfinedTestDispatcher(testScheduler))).clear()!!
        // Une écoute arrive entre l'effacement et « Annuler » : elle reçoit l'identifiant suivant.
        dao.add(row(9, 400))
        restore()
        assertEquals(4, dao.rows.value.size)
        assertEquals(before.toSet(), dao.rows.value.filter { it.songId != 9L }.toSet())
        assertEquals(1, dao.rows.value.count { it.songId == 9L })
    }
}
