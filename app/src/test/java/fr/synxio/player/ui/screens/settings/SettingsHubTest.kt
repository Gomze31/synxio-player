package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SettingsHubTest {
    @get:Rule
    val rule = createComposeRule()

    /** Catalogue en français (langue de référence de l'app) : les requêtes du test sont françaises. */
    private val catalog by lazy {
        val app = RuntimeEnvironment.getApplication()
        val config = android.content.res.Configuration(app.resources.configuration).apply { setLocale(java.util.Locale.FRENCH) }
        val french = app.createConfigurationContext(config)
        SettingsCatalog.entries { id -> french.getString(id) }
    }

    private fun render(state: SettingsHubState, actions: SettingsHubActions = SettingsHubActions()) {
        rule.setCalm { SettingsHubScreen(state, actions) }
    }

    @Test
    fun categories_groupees_et_routes_compatibles() {
        assertEquals(7, SettingsPage.entries.size)
        val destinations = SettingsCenter.destinations
        assertEquals(destinations.size, destinations.map { it.key }.distinct().size)
        render(SettingsHubState())
        rule.onNodeWithText(str(R.string.nav_settings)).assertIsDisplayed()
        destinations.forEach { destination ->
            rule.onNodeWithText(str(destination.title)).performScrollTo().assertIsDisplayed()
        }
        SettingsCatalog.definitions.filter { it.available }.forEach { def ->
            if (def.section != "updates" || fr.synxio.player.BuildConfig.UPDATE_REPO.isNotBlank()) {
                assertTrue("${def.id} absent", destinations.any { it.page == def.page && def.section in it.sections })
            }
        }
    }

    @Test
    fun chaque_categorie_ouvre_sa_page_et_retour() {
        val opened = mutableListOf<SettingsDestination>()
        var back = 0
        render(SettingsHubState(), SettingsHubActions(onBack = { back++ }, onOpenDestination = { opened += it }))
        SettingsCenter.destinations.forEach { rule.onNodeWithText(str(it.title)).performScrollTo().performClick() }
        assertEquals(SettingsCenter.destinations, opened)
        rule.onNodeWithContentDescriptionCompat(str(R.string.design_back)).performClick()
        assertEquals(1, back)
    }
    @Test
    fun le_champ_de_recherche_transmet_la_saisie() {
        val typed = mutableListOf<String>()
        render(SettingsHubState(), SettingsHubActions(onQueryChange = { typed += it }))
        rule.onNode(hasSetTextAction()).performTextInput("fondu")
        assertEquals("fondu", typed.last())
    }

    @Test
    fun resultats_de_recherche_menent_a_la_page_du_reglage() {
        val state = settingsHubState("fondu", catalog)
        assertTrue(state.results.isNotEmpty())
        val first = state.results.first()
        assertEquals(SettingsPage.PLAYBACK, first.page)
        val opened = mutableListOf<SettingsDestination>()
        render(state, SettingsHubActions(onOpenDestination = { opened += it }))
        rule.onNodeWithText(str(R.string.settings_search_results_title)).assertIsDisplayed()
        // Les catégories laissent la place aux résultats.
        rule.onNodeWithText(str(SettingsPage.SOUND.subtitleRes)).assertDoesNotExist()
        rule.onNodeWithText(first.title).performScrollTo().performClick()
        assertEquals(listOf(SettingsCenter.forEntry(first)), opened)
        assertEquals(setOf(first.section), opened.single().sections)
    }

    @Test
    fun recherche_sans_resultat() {
        render(settingsHubState("zzzz", catalog))
        rule.onNodeWithText(str(R.string.settings_search_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_search_empty_hint)).assertIsDisplayed()
    }

    @Test
    fun etat_du_hub_pur() {
        assertTrue(settingsHubState("", catalog).results.isEmpty())
        assertTrue(settingsHubState("  ", catalog).results.isEmpty())
        assertEquals(SettingsPage.APPEARANCE, settingsHubState("accent", catalog).results.first().page)
        assertEquals(SettingsPage.CONNECTIONS, settingsHubState("listenbrainz", catalog).results.first().page)
        assertEquals(SettingsPage.SOUND, settingsHubState("egaliseur", catalog).results.first().page)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onNodeWithContentDescriptionCompat(label: String) =
        onNode(androidx.compose.ui.test.hasContentDescription(label))
}
