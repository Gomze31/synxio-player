package fr.synxio.player.ui.screens.library

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.data.repo.Mood
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RadiosPageTest {
    @get:Rule
    val rule = createComposeRule()

    private fun station(id: String, name: String) = RadioStation(
        stationUuid = id, name = name, url = "", urlResolved = "", homepage = "", favicon = "",
        tags = "", country = "France", language = "", votes = 0, codec = "MP3", bitrate = 128, hls = 0,
    )

    private val fip = station("fip", "FIP")

    private fun render(state: RadiosState, actions: RadiosActions = RadiosActions()) {
        rule.setCalm { RadiosPage(state, actions) }
    }

    @Test
    fun stations_lancees_et_mises_en_favori() {
        val played = mutableListOf<RadioStation>()
        val starred = mutableListOf<RadioStation>()
        render(RadiosState(stations = listOf(fip)), RadiosActions(onPlay = { played += it }, onToggleFavorite = { starred += it }))
        rule.onNodeWithText("FIP").performClick()
        rule.onNodeWithContentDescription(str(R.string.favorite_action_add)).performClick()
        assertEquals(listOf(fip), played)
        assertEquals(listOf(fip), starred)
    }

    @Test
    fun categorie_choisie() {
        val picked = mutableListOf<RadioCategory>()
        render(RadiosState(stations = listOf(fip)), RadiosActions(onCategory = { picked += it }))
        rule.onNodeWithText(str(R.string.stats_radios_category_world)).performScrollTo().performClick()
        assertEquals(listOf(RadioCategory.WORLD), picked)
    }

    @Test
    fun recherche_transmise() {
        val queries = mutableListOf<String>()
        render(RadiosState(), RadiosActions(onQueryChange = { queries += it }))
        rule.onNode(hasSetTextAction()).performTextInput("nova")
        assertEquals("nova", queries.last())
    }

    @Test
    fun erreur_reseau_propose_de_reessayer() {
        var reloads = 0
        render(RadiosState(hasError = true), RadiosActions(onReload = { reloads++ }))
        rule.onNodeWithText(str(R.string.stats_radios_error_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.design_retry)).performClick()
        assertEquals(1, reloads)
    }

    @Test
    fun chargement_affiche_le_squelette() {
        render(RadiosState(isLoading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun ambiances_pretes_lancent_une_radio_d_ambiance() {
        val moods = mutableListOf<Mood>()
        render(
            RadiosState(category = RadioCategory.MOODS, moods = MoodsState(totalSongs = 10, analysedCount = 10)),
            RadiosActions(onMood = { moods += it }),
        )
        rule.onNodeWithText(str(R.string.enum_mood_focus)).performClick()
        assertEquals(listOf(Mood.FOCUS), moods)
    }

    @Test
    fun ambiances_demandent_l_analyse() {
        var analyses = 0
        render(
            RadiosState(category = RadioCategory.MOODS, moods = MoodsState(totalSongs = 10, analysedCount = 2)),
            RadiosActions(onAnalyse = { analyses++ }),
        )
        rule.onNodeWithText(str(R.string.library_moods_analysis_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.library_moods_analysis_start)).performClick()
        assertEquals(1, analyses)
    }
}
