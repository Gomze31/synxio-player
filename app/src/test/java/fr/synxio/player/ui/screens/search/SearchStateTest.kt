package fr.synxio.player.ui.screens.search

import fr.synxio.player.data.model.Genre
import fr.synxio.player.data.repo.SearchResults
import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchStateTest {
    private val hit = SearchResults(songs = listOf(song(id = 1)))

    @Test
    fun le_panneau_suit_l_etat() {
        assertEquals(SearchPane.LOADING, SearchState(isLoading = true, query = "a").pane)
        assertEquals(SearchPane.IDLE, SearchState(query = "  ").pane)
        assertEquals(SearchPane.RESULTS, SearchState(query = "a", results = hit, isSearching = true).pane)
        assertEquals(SearchPane.SEARCHING, SearchState(query = "a", isSearching = true).pane)
        assertEquals(SearchPane.NONE, SearchState(query = "a").pane)
    }

    @Test
    fun filtres_disponibles_ignorent_les_categories_vides() {
        val s = SearchState(query = "a", results = SearchResults(genres = listOf(Genre("Jazz", emptyList())), songs = hit.songs))
        assertEquals(listOf(SearchFilter.ALL, SearchFilter.SONGS, SearchFilter.GENRES), s.availableFilters)
    }

    @Test
    fun filtre_choisi_mais_vide_retombe_sur_tout() {
        val s = SearchState(query = "a", results = hit)
        assertEquals(SearchFilter.ALL, s.effectiveFilter(SearchFilter.ALBUMS))
        assertEquals(SearchFilter.SONGS, s.effectiveFilter(SearchFilter.SONGS))
    }

    @Test
    fun recentes_sans_doublon_bornees_et_la_plus_recente_en_tete() {
        val list = listOf("rock", "jazz").withRecent("  JAZZ ")
        assertEquals(listOf("JAZZ", "rock"), list)
        assertEquals(list, list.withRecent("   "))
        val full = (1..20).fold(emptyList<String>()) { acc, i -> acc.withRecent("q$i") }
        assertEquals(MAX_RECENT_QUERIES, full.size)
        assertEquals("q20", full.first())
    }
}
