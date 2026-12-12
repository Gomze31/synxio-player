package fr.synxio.player.ui.screens.listening

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1000dp")
@RunWith(RobolectricTestRunner::class)
class RecentsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val songs = listOf(
        song(id = 1, title = "Aube", artist = "Alice"),
        song(id = 2, title = "Zénith", artist = "Bob"),
    )
    private val loaded = RecentsState(sections = listOf(RecentsSection(R.string.library_recents_range_today, songs)))

    private fun render(state: RecentsState, actions: RecentsActions = RecentsActions()) {
        rule.setCalm { RecentsScreen(state, actions) }
    }

    @Test
    fun etat_charge_montre_titre_section_et_titres() {
        render(loaded)
        rule.onNodeWithText(str(R.string.library_recents_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.library_recents_range_today)).assertIsDisplayed()
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText("Zénith").assertIsDisplayed()
    }

    @Test
    fun etat_vide_propose_un_message() {
        render(RecentsState())
        rule.onNodeWithText(str(R.string.library_recents_empty_title)).assertIsDisplayed()
    }

    @Test
    fun etat_chargement_est_annonce() {
        render(RecentsState(loading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun boutons_et_titres_relaient_les_gestes() {
        val calls = mutableListOf<String>()
        var played: Pair<Song, List<Song>>? = null
        val menus = mutableListOf<Long>()
        render(
            loaded,
            RecentsActions(
                onShuffle = { calls += "shuffle" },
                onPlayAll = { calls += "all" },
                onPlaySong = { s, q -> played = s to q },
                onSongMenu = { menus += it.id },
            ),
        )
        rule.onNodeWithText(str(R.string.library_recents_shuffle)).performClick()
        rule.onNodeWithText(str(R.string.library_action_play_all)).performClick()
        rule.onNodeWithText("Zénith").performClick()
        rule.onNodeWithText("Aube").performTouchInput { longClick() }
        rule.onNodeWithContentDescription(str(R.string.lists_options_for, "Zénith")).performClick()
        assertEquals(listOf("shuffle", "all"), calls)
        assertEquals(songs[1] to songs, played)
        assertEquals(listOf(1L, 2L), menus)
    }

    @Test
    fun retour_et_melange_de_la_barre() {
        var back = 0
        var shuffled = 0
        render(loaded, RecentsActions(onBack = { back++ }, onShuffle = { shuffled++ }))
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        rule.onNodeWithContentDescription(str(R.string.library_recents_shuffle_description)).performClick()
        assertEquals(1, back)
        assertEquals(1, shuffled)
    }

    @Test
    fun ajouts_regroupes_par_anciennete_et_limites_a_six_mois() {
        val day = 24L * 3600
        val now = 1_000L * day
        val all = listOf(
            song(id = 1, dateAddedSec = now - 3600),
            song(id = 2, dateAddedSec = now - 3 * day),
            song(id = 3, dateAddedSec = now - 20 * day),
            song(id = 4, dateAddedSec = now - 60 * day),
            song(id = 5, dateAddedSec = now - 150 * day),
            song(id = 6, dateAddedSec = now - 400 * day),
            song(id = 7, dateAddedSec = 0),
        )
        val sections = recentSections(all, now)
        assertEquals(
            listOf(
                R.string.library_recents_range_today to listOf(1L),
                R.string.library_recents_range_week to listOf(2L),
                R.string.library_recents_range_month to listOf(3L),
                R.string.library_recents_range_three_months to listOf(4L),
                R.string.library_recents_range_six_months to listOf(5L),
            ),
            sections.map { it.labelRes to it.songs.map(Song::id) },
        )
    }
}
