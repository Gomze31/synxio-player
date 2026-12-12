package fr.synxio.player.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

/** Annulation d'un retrait de playlist ([restoreRemoved]) : ordre d'avant, ajouts récents gardés. */
class PlaylistUndoTest {

    private fun restore(snapshot: List<String>, current: List<String>) = restoreRemoved(snapshot, current) { it }

    @Test
    fun le_titre_retire_reprend_sa_place() {
        assertEquals(listOf("a", "b", "c"), restore(listOf("a", "b", "c"), listOf("a", "c")))
    }

    @Test
    fun toutes_les_occurrences_retirees_reviennent() {
        assertEquals(listOf("b", "a", "b"), restore(listOf("b", "a", "b"), listOf("a")))
    }

    @Test
    fun un_ajout_fait_entre_temps_est_garde_en_fin() {
        assertEquals(listOf("a", "b", "c", "d"), restore(listOf("a", "b", "c"), listOf("a", "c", "d")))
    }

    @Test
    fun un_titre_rajoute_entre_temps_n_est_pas_double() {
        assertEquals(listOf("a", "b"), restore(listOf("a", "b"), listOf("a", "b")))
    }
}
