package fr.synxio.player.ui.screens.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import fr.synxio.player.R
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.Genre
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.repo.SearchResults
import fr.synxio.player.song
import fr.synxio.player.ui.design.assertDoesNotExistCompat
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SearchScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val songs = listOf(
        song(id = 1, title = "Lent matin", artist = "Alice"),
        song(id = 2, title = "Midi pile", artist = "Bob"),
    )
    private val album = Album(id = 7, title = "Disque bleu", artist = "Alice", artistId = 1, year = 2001, songs = songs)
    private val artist = Artist(id = 1, name = "Alice", albums = listOf(album))
    private val genre = Genre("Jazz", songs)
    private val results = SearchResults(songs = songs, albums = listOf(album), artists = listOf(artist), genres = listOf(genre))

    private fun render(state: SearchState, actions: SearchActions = SearchActions()) {
        rule.setCalm { SearchScreen(state, actions) }
    }

    /** Les éléments d'une liste paresseuse n'existent qu'une fois approchés : on y défile d'abord. */
    private fun scrollTo(matcher: SemanticsMatcher) {
        rule.onNodeWithTag(SEARCH_RESULTS_TAG).performScrollToNode(matcher)
        rule.onNode(matcher).assertIsDisplayed()
    }

    private fun chip(@androidx.annotation.StringRes id: Int) = rule.onNode(hasText(str(id)) and hasClickAction())

    @Test
    fun saisie_remonte_la_requete() {
        val typed = mutableListOf<String>()
        render(SearchState(), SearchActions(onQueryChange = { typed += it }))
        rule.onNode(hasSetTextAction()).performTextInput("lent")
        assertEquals(listOf("lent"), typed)
    }

    @Test
    fun champ_vide_montre_recentes_genres_decris_et_filtres_avances() {
        val picked = mutableListOf<String>()
        val genres = mutableListOf<String>()
        var described = 0
        var advanced = 0
        render(
            SearchState(recent = listOf("miles davis"), genres = listOf("Jazz", "Rock")),
            SearchActions(
                onPickRecent = { picked += it },
                onOpenGenre = { genres += it },
                onDescribePlaylist = { described++ },
                onOpenAdvanced = { advanced++ },
            ),
        )
        rule.onNodeWithText(str(R.string.home_search_recent_title)).assertIsDisplayed()
        rule.onNodeWithText("miles davis").performScrollTo().performClick()
        rule.onNodeWithText("Rock").performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.home_search_describe_title)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.home_advanced_title)).performScrollTo().performClick()
        assertEquals(listOf("miles davis"), picked)
        assertEquals(listOf("Rock"), genres)
        assertEquals(1, described)
        assertEquals(1, advanced)
    }

    @Test
    fun effacer_les_recentes() {
        var cleared = 0
        render(SearchState(recent = listOf("a")), SearchActions(onClearRecent = { cleared++ }))
        rule.onNodeWithText(str(R.string.home_search_recent_clear)).performClick()
        assertEquals(1, cleared)
    }

    @Test
    fun sans_recentes_ni_genres_un_etat_vide_invite_a_chercher() {
        render(SearchState())
        rule.onNodeWithText(str(R.string.home_search_idle_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_search_recent_title)).assertDoesNotExistCompat()
    }

    @Test
    fun resultats_groupes_par_type() {
        render(SearchState(query = "a", results = results))
        rule.onNodeWithText("Lent matin").assertIsDisplayed()
        listOf(R.string.enum_librarytab_songs, R.string.enum_librarytab_artists, R.string.enum_librarytab_albums, R.string.enum_librarytab_genres)
            .forEach { scrollTo(hasText(str(it)) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)) }
        scrollTo(hasText("Disque bleu"))
        scrollTo(hasText("Jazz"))
    }

    @Test
    fun appui_sur_un_titre_le_lit_dans_la_liste_des_resultats() {
        var played: Pair<Song, List<Song>>? = null
        render(SearchState(query = "a", results = results), SearchActions(onPlaySong = { s, q -> played = s to q }))
        rule.onNodeWithText("Midi pile").performClick()
        assertEquals(songs[1], played?.first)
        assertEquals(songs, played?.second)
    }

    @Test
    fun appui_long_et_bouton_options_ouvrent_le_menu_du_titre() {
        val menus = mutableListOf<Song>()
        render(SearchState(query = "a", results = results), SearchActions(onSongMenu = { menus += it }))
        rule.onNodeWithText("Lent matin").performTouchInput { longClick() }
        rule.onNodeWithContentDescription(str(R.string.lists_options_for, "Midi pile")).performClick()
        assertEquals(songs, menus)
    }

    @Test
    fun ouvrir_album_artiste_et_genre() {
        val albums = mutableListOf<Long>()
        val artists = mutableListOf<String>()
        val genres = mutableListOf<String>()
        render(
            SearchState(query = "a", results = results),
            SearchActions(onOpenAlbum = { albums += it }, onOpenArtist = { artists += it }, onOpenGenre = { genres += it }),
        )
        scrollTo(hasText("Disque bleu"))
        rule.onNodeWithText("Disque bleu").performClick()
        scrollTo(hasText("Jazz"))
        rule.onNodeWithText("Jazz").performClick()
        scrollTo(hasTestTag(searchArtistTag("Alice")))
        rule.onNodeWithTag(searchArtistTag("Alice")).performClick()
        assertEquals(listOf(7L), albums)
        assertEquals(listOf("Jazz"), genres)
        assertEquals(listOf("Alice"), artists)
    }

    @Test
    fun filtre_artistes_masque_les_titres() {
        render(SearchState(query = "a", results = results))
        chip(R.string.enum_librarytab_artists).performClick()
        rule.onNodeWithText("Lent matin").assertDoesNotExistCompat()
        chip(R.string.home_search_filter_all).performClick()
        rule.onNodeWithText("Lent matin").assertIsDisplayed()
    }

    @Test
    fun plus_de_six_titres_se_replient_derriere_tout_voir() {
        val many = (1L..9L).map { song(id = it, title = "Titre $it") }
        render(SearchState(query = "t", results = SearchResults(songs = many)))
        rule.onNodeWithText(str(R.string.design_see_all)).assertIsDisplayed()
        scrollTo(hasText("Titre 6"))
        rule.onNodeWithText("Titre 7").assertDoesNotExistCompat()
        rule.onNodeWithTag(SEARCH_RESULTS_TAG).performScrollToIndex(0)
        rule.onNodeWithText(str(R.string.design_see_all)).performClick()
        rule.onNodeWithText(str(R.string.design_see_all)).assertDoesNotExistCompat()
        scrollTo(hasText("Titre 9"))
    }

    @Test
    fun aucun_resultat_montre_l_etat_vide_sans_telechargement_en_play() {
        render(SearchState(query = "zzz", downloadAvailable = false))
        rule.onNodeWithText(str(R.string.home_search_none_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_search_download)).assertDoesNotExistCompat()
    }

    @Test
    fun aucun_resultat_propose_le_telechargement_quand_il_existe() {
        var downloads = 0
        render(SearchState(query = "zzz", downloadAvailable = true), SearchActions(onDownload = { downloads++ }))
        rule.onNodeWithText(str(R.string.home_search_download)).performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun recherche_en_cours_et_premier_scan_montrent_le_squelette() {
        render(SearchState(query = "a", isSearching = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_search_none_title)).assertDoesNotExistCompat()
    }

    @Test
    fun premier_scan_montre_le_squelette() {
        render(SearchState(isLoading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun telechargement_dans_l_en_tete_seulement_si_disponible() {
        var downloads = 0
        render(SearchState(downloadAvailable = true), SearchActions(onDownload = { downloads++ }))
        rule.onNodeWithContentDescription(str(R.string.home_search_download)).performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun la_position_survit_a_un_autre_changement_et_repart_du_haut_a_une_nouvelle_requete() {
        val genres = (1..14).map { Genre("Genre $it", songs) }
        var state by androidx.compose.runtime.mutableStateOf(SearchState(query = "g", results = SearchResults(genres = genres)))
        rule.setCalm { SearchScreen(state, SearchActions()) }
        scrollTo(hasText("Genre 14"))
        state = state.copy(currentSongId = 3)
        rule.waitForIdle()
        rule.onNodeWithText("Genre 14").assertIsDisplayed()
        state = state.copy(query = "ge")
        rule.waitForIdle()
        rule.onNodeWithText("Genre 1").assertIsDisplayed()
    }

    @Test
    fun la_position_restauree_n_est_pas_remise_en_haut_a_la_recomposition() {
        val genres = (1..14).map { Genre("Genre $it", songs) }
        val state = SearchState(query = "g", results = SearchResults(genres = genres))
        val tester = androidx.compose.ui.test.junit4.StateRestorationTester(rule)
        tester.setContent {
            fr.synxio.player.ui.theme.calm.CalmTheme(fr.synxio.player.ui.theme.calm.CalmThemeMode.LIGHT, null, true) {
                SearchScreen(state, SearchActions())
            }
        }
        scrollTo(hasText("Genre 14"))
        // Même requête, même filtre : l'écran est recréé (retour d'un album) avec sa position.
        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        rule.onNodeWithText("Genre 14").assertIsDisplayed()
    }
}
