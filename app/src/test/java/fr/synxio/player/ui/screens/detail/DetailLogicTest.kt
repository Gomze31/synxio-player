package fr.synxio.player.ui.screens.detail

import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Décisions des routes de détail ([DetailLogic.kt] et [DetailState]), hors Compose. */
class DetailLogicTest {

    @Test
    fun statut_trouve_est_pret_meme_avant_la_fin_du_scan() {
        assertEquals(DetailStatus.READY, statusOf(found = true, scanned = false))
        assertEquals(DetailStatus.READY, statusOf(found = true, scanned = true))
    }

    @Test
    fun statut_absent_pendant_le_premier_scan_est_en_chargement() {
        assertEquals(DetailStatus.LOADING, statusOf(found = false, scanned = false))
    }

    @Test
    fun statut_absent_apres_le_scan_est_introuvable() {
        assertEquals(DetailStatus.MISSING, statusOf(found = false, scanned = true))
    }

    @Test
    fun statut_sans_identifiant_est_introuvable_sans_attendre_le_scan() {
        assertEquals(DetailStatus.MISSING, statusOf(found = false, scanned = false, resolvable = false))
    }

    @Test
    fun artiste_recents_les_cinq_derniers_ajouts_du_plus_recent() {
        val songs = (1L..7L).map { song(id = it, dateAddedSec = listOf(30L, 10L, 70L, 50L, 20L, 60L, 40L)[(it - 1).toInt()]) }
        assertEquals(listOf(3L, 6L, 4L, 7L, 1L), artistRecent(songs).map { it.id })
    }

    @Test
    fun file_de_lecture_prend_la_file_complete_quand_l_ecran_n_en_montre_qu_une_partie() {
        val all = (1L..7L).map { song(id = it) }
        val state = DetailState(songs = all.take(2), queue = all)
        assertEquals(all, state.playQueue)
    }

    @Test
    fun file_de_lecture_par_defaut_les_titres_affiches() {
        val shown = listOf(song(id = 1), song(id = 2))
        assertEquals(shown, DetailState(songs = shown).playQueue)
    }

    @Test
    fun lecture_possible_seulement_avec_un_titre_a_jouer() {
        assertFalse(DetailState().canPlay)
        assertTrue(DetailState(songs = listOf(song(id = 1))).canPlay)
        // Artiste sans récent affiché mais avec des titres : Lecture reste possible.
        assertTrue(DetailState(queue = listOf(song(id = 1))).canPlay)
    }

    @Test
    fun dossier_livre_seulement_si_tous_les_titres_sont_des_livres() {
        val book = song(id = 1).copy(isAudiobook = true)
        assertTrue(isBookFolder(listOf(book, book.copy(id = 2))))
        assertFalse(isBookFolder(listOf(book, song(id = 2))))
        assertFalse(isBookFolder(emptyList()))
    }

    private fun progress(elapsedMs: Long, finished: Boolean = false) = BookProgress(
        chapterIndex = 0, chapterCount = 3, chapterSongId = 1, chapterPositionMs = elapsedMs,
        elapsedMs = elapsedMs, totalMs = 10_000, finished = finished,
    )

    @Test
    fun reprendre_seulement_pour_un_livre_commence_et_pas_fini() {
        assertTrue(isResumable(progress(elapsedMs = 1_000)))
        assertFalse(isResumable(progress(elapsedMs = 0)))
        assertFalse(isResumable(progress(elapsedMs = 10_000, finished = true)))
        assertFalse(isResumable(null))
    }
}
