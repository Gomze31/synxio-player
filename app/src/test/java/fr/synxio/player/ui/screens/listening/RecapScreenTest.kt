package fr.synxio.player.ui.screens.listening

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.synxio.player.R
import fr.synxio.player.data.model.DayPart
import fr.synxio.player.data.model.Recap
import fr.synxio.player.data.model.RecapPeriod
import fr.synxio.player.data.model.RecapRank
import fr.synxio.player.data.model.Song
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h900dp")
@RunWith(RobolectricTestRunner::class)
class RecapScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val top = song(id = 1, title = "Aube", artist = "Alice")
    private val recap = Recap(
        period = RecapPeriod.MONTH,
        plays = 42,
        totalListenedMs = 3_600_000L * 5,
        distinctSongs = 20,
        topSongs = listOf(RecapRank(top, 9, 1_000)),
        topArtists = listOf(RecapRank("Alice", 12, 2_000), RecapRank("Bob", 5, 1_000)),
        favoriteDay = DayOfWeek.FRIDAY,
        favoriteDayPart = DayPart.EVENING,
        discoveries = 3,
        activeDays = 11,
    )

    private fun render(state: RecapState, actions: RecapActions = RecapActions(), page: Int = 0) {
        rule.setCalm { RecapScreen(state, actions, initialPage = page) }
    }

    @Test
    fun chargement_est_annonce() {
        render(RecapState(recap = null))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun trop_tot_explique_combien_d_ecoutes_manquent() {
        render(RecapState(recap = recap.copy(plays = 2)))
        rule.onNodeWithText(str(R.string.stats_recap_too_early_title)).assertIsDisplayed()
    }

    @Test
    fun premiere_carte_montre_le_temps_et_la_position() {
        render(RecapState(recap = recap))
        rule.onNodeWithText(str(R.string.stats_recap_time_lead)).assertIsDisplayed()
        // Six cartes : temps, titre, artistes, moment, découvertes, résumé.
        rule.onNodeWithContentDescription(str(R.string.stats_recap_page_position, 1, 6)).assertIsDisplayed()
    }

    @Test
    fun cartes_sans_contenu_sont_retirees() {
        render(RecapState(recap = recap.copy(topSongs = emptyList(), topArtists = emptyList(), favoriteDay = null)))
        rule.onNodeWithContentDescription(str(R.string.stats_recap_page_position, 1, 3)).assertIsDisplayed()
    }

    @Test
    fun carte_du_titre_n1_montre_titre_et_artiste() {
        render(RecapState(recap = recap), page = 1)
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText("Alice").assertIsDisplayed()
    }

    @Test
    fun resume_partage_et_ecoute_le_top() {
        val calls = mutableListOf<String>()
        var played: List<Song>? = null
        render(
            RecapState(recap = recap),
            RecapActions(onShare = { calls += "share" }, onPlayTop = { played = it }),
            page = 5,
        )
        rule.onNodeWithText(str(R.string.stats_recap_share)).performClick()
        rule.onNodeWithText(str(R.string.stats_recap_play_top)).performClick()
        assertEquals(listOf("share"), calls)
        assertEquals(listOf(top), played)
    }

    @Test
    fun retour_et_periode_relaient_les_gestes() {
        var back = 0
        var period: RecapPeriod? = null
        render(RecapState(recap = recap), RecapActions(onBack = { back++ }, onPeriod = { period = it }))
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        rule.onNodeWithText(str(R.string.enum_recapperiod_year)).performClick()
        assertEquals(1, back)
        assertEquals(RecapPeriod.YEAR, period)
    }
}
