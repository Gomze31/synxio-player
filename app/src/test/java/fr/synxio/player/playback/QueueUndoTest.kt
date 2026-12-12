package fr.synxio.player.playback

import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueUndoTest {
    private val a = song(id = 1)
    private val b = song(id = 2)
    private val c = song(id = 3)
    private val d = song(id = 4)
    private val queue = listOf(a, b, c, d)

    @Test
    fun retrait_avant_le_titre_en_cours_revient_a_sa_place() {
        // Titre en cours : c (index 2) ; on retire a.
        val removal = QueueRemoval.of(queue, 0)!!
        assertEquals(0, removal.reinsertIndex(listOf(b, c, d)))
    }

    @Test
    fun retrait_apres_le_titre_en_cours_revient_a_sa_place() {
        val removal = QueueRemoval.of(queue, 3)!!
        assertEquals(3, removal.reinsertIndex(listOf(a, b, c)))
    }

    @Test
    fun titre_en_cours_retire_revient_a_sa_place() {
        val removal = QueueRemoval.of(queue, 1)!!
        assertEquals(1, removal.reinsertIndex(listOf(a, c, d)))
    }

    @Test
    fun file_modifiee_entre_temps_le_titre_va_a_la_fin() {
        val removal = QueueRemoval.of(queue, 1)!!
        // Un titre ajouté.
        assertEquals(4, removal.reinsertIndex(listOf(a, c, d, song(id = 9))))
        // Même taille mais réordonnée.
        assertEquals(3, removal.reinsertIndex(listOf(c, a, d)))
        // File vidée.
        assertEquals(0, removal.reinsertIndex(emptyList()))
    }

    @Test
    fun retrait_hors_file_ignore() {
        assertNull(QueueRemoval.of(queue, 7))
        assertNull(QueueRemoval.of(emptyList(), 0))
    }

    @Test
    fun instantane_de_file_borne_et_nul_si_vide() {
        assertNull(QueueSnapshot.of(emptyList(), 0, 0, false))
        val snap = QueueSnapshot.of(queue, 9, -5, true)!!
        assertEquals(3, snap.index)
        assertEquals(0L, snap.positionMs)
        assertEquals(queue, snap.songs)
        assertEquals(true, snap.playing)
    }
}
