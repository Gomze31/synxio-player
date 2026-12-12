package fr.synxio.player.ui.screens.library

import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.libraryChipKey
import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryStateTest {
    @Test
    fun puce_memorisee_restauree() {
        assertEquals(LibraryChip.RADIOS, LibraryChip.restore("RADIOS", LibraryTab.SONGS))
    }

    @Test
    fun sans_memoire_l_onglet_par_defaut_des_reglages() {
        assertEquals(LibraryChip.ALBUMS, LibraryChip.restore(null, LibraryTab.ALBUMS))
        assertEquals(LibraryChip.ALBUMS, LibraryChip.restore("inconnu", LibraryTab.ALBUMS))
        // Podcasts et Ambiances ont rejoint Livres audio et Radios.
        assertEquals(LibraryChip.AUDIOBOOKS, LibraryChip.restore(null, LibraryTab.PODCASTS))
        assertEquals(LibraryChip.RADIOS, LibraryChip.restore(null, LibraryTab.RADIOS))
    }

    @Test
    fun chaque_onglet_designe_une_puce_existante() {
        // Un renommage de puce ferait échouer valueOf ici plutôt qu'à l'ouverture de l'appli.
        LibraryTab.entries.forEach { tab ->
            assertEquals(tab.libraryChipKey, LibraryChip.valueOf(tab.libraryChipKey).name)
            assertEquals(LibraryChip.valueOf(tab.libraryChipKey), LibraryChip.fromTab(tab))
        }
    }

    @Test
    fun tri_et_affichage_selon_la_puce() {
        assertTrue(LibraryChip.SONGS.sortable)
        assertFalse(LibraryChip.SONGS.hasLayout)
        assertTrue(LibraryChip.ALBUMS.hasLayout)
        assertFalse(LibraryChip.PLAYLISTS.sortable)
    }

    @Test
    fun livres_regroupes_par_dossier_et_chapitres_dans_l_ordre() {
        val books = booksOf(
            listOf(
                song(id = 1, track = 2, durationMs = 1_000, path = "/b/Dune/02.mp3"),
                song(id = 2, track = 1, durationMs = 2_000, path = "/b/Dune/01.mp3"),
                song(id = 3, track = 1, durationMs = 5_000, path = "/b/Abc/01.mp3"),
            ),
            emptyMap(),
        )
        assertEquals(listOf("Abc", "Dune"), books.map { it.name })
        assertEquals(listOf(2L, 1L), books[1].chapters.map { it.id })
        assertEquals(3_000L, books[1].durationMs)
    }
}
