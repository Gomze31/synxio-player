package fr.synxio.player.alarm

import fr.synxio.player.data.db.AlarmDao
import fr.synxio.player.data.db.AlarmEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** DAO des réveils en mémoire. */
internal class FakeAlarmDao : AlarmDao {
    val rows = MutableStateFlow<List<AlarmEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<AlarmEntity>> = rows
    override suspend fun all(): List<AlarmEntity> = rows.value
    override suspend fun get(id: Long): AlarmEntity? = rows.value.firstOrNull { it.id == id }
    override suspend fun upsert(alarm: AlarmEntity): Long {
        if (alarm.id != 0L && rows.value.any { it.id == alarm.id }) {
            rows.value = rows.value.map { if (it.id == alarm.id) alarm else it }
            return -1L
        }
        val id = if (alarm.id == 0L) nextId++ else alarm.id
        rows.value = rows.value + alarm.copy(id = id)
        return id
    }
    override suspend fun setEnabled(id: Long, enabled: Boolean) {
        rows.value = rows.value.map { if (it.id == id) it.copy(enabled = enabled) else it }
    }
    override suspend fun delete(id: Long) { rows.value = rows.value.filterNot { it.id == id } }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmUndoTest {
    private fun alarm(id: Long, enabled: Boolean) =
        AlarmEntity(id = id, hour = 7, minute = 30, days = 0, source = "FAVORITES", playlistId = null, rampSeconds = 30, enabled = enabled)

    @Test
    fun annuler_apres_avoir_quitte_l_ecran_remet_et_reprogramme_le_reveil() = runTest {
        val dao = FakeAlarmDao()
        val scheduled = mutableListOf<AlarmEntity>()
        val appScope = TestScope(StandardTestDispatcher(testScheduler))
        val undo = AlarmUndo(dao, { scheduled += it }, appScope)
        val deleted = alarm(id = 4, enabled = true)

        // L'écran des réveils (son ViewModel) a disparu : son scope est annulé avant « Annuler ».
        val screenScope = CoroutineScope(Job())
        screenScope.cancel()
        screenScope.launch { error("le scope de l'écran ne doit plus rien exécuter") }
        undo.restore(deleted)
        testScheduler.advanceUntilIdle()

        assertEquals(listOf(deleted), dao.rows.value)
        assertEquals(listOf(deleted), scheduled)
    }

    @Test
    fun un_reveil_coupe_revient_sans_etre_programme() = runTest {
        val dao = FakeAlarmDao()
        val scheduled = mutableListOf<AlarmEntity>()
        val undo = AlarmUndo(dao, { scheduled += it }, TestScope(StandardTestDispatcher(testScheduler)))

        undo.restore(alarm(id = 9, enabled = false))
        testScheduler.advanceUntilIdle()

        assertEquals(listOf(9L), dao.rows.value.map { it.id })
        assertTrue(scheduled.isEmpty())
    }

    /**
     * Garde-fou : « Annuler » se touche depuis la barre de l'app, souvent après avoir quitté
     * l'écran des réveils. La remise ne doit pas dépendre du `viewModelScope`, annulé à ce moment.
     */
    @Test
    fun le_viewmodel_ne_remet_pas_le_reveil_dans_son_propre_scope() {
        val source = File("src/main/java/fr/synxio/player/ui/viewmodel/AlarmsViewModel.kt").readText()
        val restore = source.substringAfter("fun restore(", missingDelimiterValue = "")
            .substringBefore("\n    fun ")
            .substringBefore("\n    /**")
        assertTrue("fun restore introuvable dans AlarmsViewModel", restore.isNotEmpty())
        assertTrue("restore lancé dans viewModelScope : perdu si l'écran est quitté\n$restore", "viewModelScope" !in restore)
    }
}
