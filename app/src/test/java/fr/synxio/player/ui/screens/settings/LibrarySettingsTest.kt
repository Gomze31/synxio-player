package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LibrarySettingsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(state: LibrarySettingsState = LibrarySettingsState(Settings()), actions: LibrarySettingsActions = object : LibrarySettingsActions {}) {
        rule.setCalm { LibrarySettingsScreen(state, actions) }
    }

    @Test
    fun reglages_et_outils() {
        render()
        rule.onNodeWithText(str(R.string.settings_page_library_title)).assertIsDisplayed()
        listOf(
            R.string.settings_min_duration_title, R.string.settings_default_tab_title, R.string.settings_rescan_title,
            R.string.settings_tag_workshop_title, R.string.settings_duplicates_title, R.string.settings_advanced_search_title,
            R.string.settings_online_metadata_title, R.string.settings_reanalyse_title, R.string.settings_analyse_charging_title,
            R.string.settings_stats_title,
        ).forEach { rule.onNodeWithText(str(it)).performScrollTo().assertIsDisplayed() }
        rule.onNodeWithText(str(R.string.settings_folder_images_title)).assertDoesNotExist()
    }

    @Test
    fun actions_transmises() {
        var rescans = 0
        var chosen: LibraryTab? = null
        var stats = 0
        render(actions = object : LibrarySettingsActions {
            override fun rescan() { rescans++ }
            override fun setDefaultTab(tab: LibraryTab) { chosen = tab }
            override fun openStats() { stats++ }
        })
        rule.onNodeWithText(str(R.string.settings_rescan_title)).performScrollTo().performClick()
        assertEquals(1, rescans)
        rule.onNodeWithText(str(R.string.enum_librarytab_albums)).performScrollTo().performClick()
        assertEquals(LibraryTab.ALBUMS, chosen)
        rule.onNodeWithText(str(R.string.settings_stats_title)).performScrollTo().performClick()
        assertEquals(1, stats)
    }

    @Test
    fun acces_partiel_aux_images_permet_de_modifier_la_selection() {
        var requests = 0
        render(
            LibrarySettingsState(Settings(), needsImagePermission = true, selectedImagesOnly = true),
            object : LibrarySettingsActions { override fun requestImages() { requests++ } },
        )
        rule.onNodeWithText(str(R.string.settings_folder_images_partial)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_folder_images_title)).performScrollTo().performClick()
        assertEquals(1, requests)
    }

    @Test
    fun images_des_dossiers_proposees_sans_l_autorisation() {
        var asked = 0
        render(
            LibrarySettingsState(Settings(), needsImagePermission = true),
            object : LibrarySettingsActions { override fun requestImages() { asked++ } },
        )
        rule.onNodeWithText(str(R.string.settings_folder_images_title)).performScrollTo().performClick()
        assertEquals(1, asked)
    }
}
