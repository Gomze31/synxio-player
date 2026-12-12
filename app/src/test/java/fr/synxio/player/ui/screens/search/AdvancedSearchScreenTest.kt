package fr.synxio.player.ui.screens.search

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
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
class AdvancedSearchScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val songs = listOf(song(id = 1, title = "Lent matin"), song(id = 2, title = "Midi pile"))

    private fun render(state: AdvancedSearchState, actions: AdvancedSearchActions = AdvancedSearchActions()) {
        rule.setCalm { AdvancedSearchScreen(state, actions) }
    }

    @Test
    fun saisie_remonte_la_requete() {
        val typed = mutableListOf<String>()
        render(AdvancedSearchState(songs = songs), AdvancedSearchActions(onQueryChange = { typed += it }))
        rule.onNode(hasSetTextAction()).performTextInput("mid")
        assertEquals(listOf("mid"), typed)
    }

    @Test
    fun liste_plate_lecture_de_l_index_tout_lire_et_aleatoire() {
        val played = mutableListOf<Int>()
        var all = 0
        var shuffled = 0
        render(
            AdvancedSearchState(songs = songs),
            AdvancedSearchActions(onPlaySong = { played += it }, onPlayAll = { all++ }, onShuffle = { shuffled++ }),
        )
        rule.onNodeWithText("Midi pile").performClick()
        rule.onNodeWithText(str(R.string.home_action_play_all)).performClick()
        rule.onNodeWithText(str(R.string.design_shuffle)).performClick()
        assertEquals(listOf(1), played)
        assertEquals(1, all)
        assertEquals(1, shuffled)
    }

    @Test
    fun menu_du_titre() {
        val menus = mutableListOf<Song>()
        render(AdvancedSearchState(songs = songs), AdvancedSearchActions(onSongMenu = { menus += it }))
        rule.onNodeWithContentDescription(str(R.string.lists_options_for, "Lent matin")).performClick()
        assertEquals(listOf(songs[0]), menus)
    }

    @Test
    fun aucune_correspondance_montre_un_etat_vide() {
        render(AdvancedSearchState(query = "zzz"))
        rule.onNodeWithText(str(R.string.home_search_none_title)).assertIsDisplayed()
    }

    @Test
    fun bibliotheque_vide_propose_un_scan() {
        var scans = 0
        render(AdvancedSearchState(libraryEmpty = true), AdvancedSearchActions(onRescan = { scans++ }))
        rule.onNodeWithText(str(R.string.home_advanced_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_action_rescan)).performClick()
        assertEquals(1, scans)
    }

    @Test
    fun chargement_montre_le_squelette() {
        render(AdvancedSearchState(isLoading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_advanced_empty_title)).assertDoesNotExistCompat()
    }
}
