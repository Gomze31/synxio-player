package fr.synxio.player.ui.screens.player

import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerStateTest {

    @Test
    fun fond_teinte_12_pourcent_en_clair_18_en_sombre_uni_sans_teinte() {
        val bg = androidx.compose.ui.graphics.Color.White
        val tint = androidx.compose.ui.graphics.Color(0xFF0000FF)
        assertEquals(bg, playerBackground(bg, null, dark = false))
        assertEquals(androidx.compose.ui.graphics.lerp(bg, tint, 0.12f), playerBackground(bg, tint, dark = false))
        assertEquals(androidx.compose.ui.graphics.lerp(bg, tint, 0.18f), playerBackground(bg, tint, dark = true))
    }

    @Test
    fun une_colonne_le_meme_bouton_rend_la_pochette() {
        assertEquals(PlayerPanel.LYRICS, togglePanel(PlayerPanel.NONE, PlayerPanel.LYRICS, wide = false))
        assertEquals(PlayerPanel.NONE, togglePanel(PlayerPanel.LYRICS, PlayerPanel.LYRICS, wide = false))
        assertEquals(PlayerPanel.QUEUE, togglePanel(PlayerPanel.LYRICS, PlayerPanel.QUEUE, wide = false))
    }

    @Test
    fun deux_colonnes_le_volet_reste_ouvert() {
        assertEquals(PlayerPanel.LYRICS, togglePanel(PlayerPanel.LYRICS, PlayerPanel.LYRICS, wide = true))
        assertEquals(PlayerPanel.QUEUE, togglePanel(PlayerPanel.LYRICS, PlayerPanel.QUEUE, wide = true))
    }

    @Test
    fun panneau_affiche_selon_la_largeur_et_le_livre() {
        assertEquals(PlayerPanel.NONE, shownPanel(PlayerPanel.NONE, wide = false, isBook = false))
        assertEquals(PlayerPanel.LYRICS, shownPanel(PlayerPanel.NONE, wide = true, isBook = false))
        assertEquals(PlayerPanel.CHAPTERS, shownPanel(PlayerPanel.NONE, wide = true, isBook = true))
        // Chapitres demandés mais le titre n'est plus un livre.
        assertEquals(PlayerPanel.NONE, shownPanel(PlayerPanel.CHAPTERS, wide = false, isBook = false))
        assertEquals(PlayerPanel.LYRICS, shownPanel(PlayerPanel.CHAPTERS, wide = true, isBook = false))
        assertEquals(PlayerPanel.QUEUE, shownPanel(PlayerPanel.QUEUE, wide = true, isBook = true))
    }

    @Test
    fun temps_formates_et_bornes() {
        assertEquals("1:23", elapsedLabel(83_000, 225_000))
        assertEquals("−2:22", remainingLabel(83_000, 225_000))
        assertEquals("3:45", elapsedLabel(400_000, 225_000))
        assertEquals("−0:00", remainingLabel(400_000, 225_000))
        assertEquals("0:00", elapsedLabel(-5, 225_000))
        assertEquals("1:02:03", elapsedLabel(3_723_000, 4_000_000))
    }

    @Test
    fun duree_du_lecteur_sinon_celle_de_la_bibliotheque() {
        assertEquals(200_000, effectiveDuration(200_000, 180_000))
        assertEquals(180_000, effectiveDuration(0, 180_000))
    }

    @Test
    fun cles_de_file_stables_malgre_les_doublons() {
        assertEquals(listOf("1#0", "2#0", "1#1"), queueKeys(listOf(song(id = 1), song(id = 2), song(id = 1))))
    }

    @Test
    fun position_dans_la_file_et_titres_a_venir() {
        val queue = listOf(song(id = 1), song(id = 2), song(id = 3))
        val state = PlayerState(song = queue[0], queue = queue, queueIndex = 0)
        assertEquals("1 / 3", state.queuePosition)
        assertEquals(2, state.upNextCount)
        assertNull(PlayerState(song = queue[0], queue = queue.take(1), queueIndex = 0).queuePosition)
    }
}
