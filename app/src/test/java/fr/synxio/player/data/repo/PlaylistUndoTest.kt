package fr.synxio.player.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    // Annuler reste proposé longtemps : la playlist a pu être supprimée entre-temps. Réécrire
    // ses lignes violerait la clé étrangère (SQLiteConstraintException) ; on ne fait rien.
    @Test
    fun playlist_supprimee_entre_temps_rien_a_restaurer() {
        assertNull(undoRemovalPlan(playlistExists = false, listOf("a", "b"), emptyList<String>()) { it })
    }

    @Test
    fun rien_retire_rien_a_restaurer() {
        assertNull(undoRemovalPlan(playlistExists = true, emptyList(), listOf("a")) { it })
    }

    @Test
    fun playlist_presente_l_ordre_d_avant_revient() {
        assertEquals(listOf("a", "b", "c"), undoRemovalPlan(playlistExists = true, listOf("a", "b"), listOf("a", "c")) { it })
    }
}
