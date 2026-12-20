package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.core.util.AppLanguageChoice
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppearanceSettingsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(
        settings: Settings = Settings(),
        materialYou: Boolean = true,
        actions: AppearanceSettingsActions = object : AppearanceSettingsActions {},
    ) {
        rule.setCalm { AppearanceSettingsScreen(AppearanceSettingsState(settings, materialYou, AppLanguageChoice.SYSTEM), actions) }
    }

    @Test
    fun edition_accueil_masque_et_deplace_avant_validation() {
        var layout = ""
        render(actions = object : AppearanceSettingsActions {
            override fun setHomeLayout(value: String) { layout = value }
        })
        rule.onNodeWithText(str(R.string.layout_home)).performScrollTo().performClick()
        rule.onNode(hasContentDescription(str(R.string.layout_hide, str(R.string.home_resume_title)))).performClick()
        rule.onNode(hasContentDescription("${str(R.string.reorder_move_up)} · ${str(R.string.home_book_title)}")).performClick()
        assertEquals("", layout)
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        assertEquals("FLOW,BOOK,-RESUME", layout.split(",").take(3).joinToString(","))
    }

    @Test
    fun reglages_de_la_spec() {
        render()
        rule.onNodeWithText(str(R.string.settings_page_appearance_title)).assertIsDisplayed()
        listOf(
            R.string.settings_theme_mode_title, R.string.settings_accent_title, R.string.settings_player_tint_title,
            R.string.settings_language_title, R.string.settings_reduce_animations_title, R.string.settings_text_size_title,
            R.string.settings_haptics_title, R.string.settings_widget_compact_title,
        ).forEach { rule.onNodeWithText(str(it)).performScrollTo().assertIsDisplayed() }
        listOf(R.string.enum_thememode_system, R.string.enum_thememode_light, R.string.enum_thememode_dark, R.string.enum_thememode_black)
            // « Système » est aussi un choix de langue : la puce du thème vient en premier.
            .forEach { rule.onAllNodesWithText(str(it))[0].performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun theme_noir_et_fond_teinte() {
        var mode: CalmThemeMode? = null
        var tint: Boolean? = null
        render(actions = object : AppearanceSettingsActions {
            override fun setThemeMode(value: CalmThemeMode) { mode = value }
            override fun setPlayerTint(value: Boolean) { tint = value }
        })
        rule.onNodeWithText(str(R.string.enum_thememode_black)).performScrollTo().performClick()
        assertEquals(CalmThemeMode.BLACK, mode)
        rule.onNodeWithText(str(R.string.settings_player_tint_title)).performScrollTo().performClick()
        assertEquals(false, tint)
    }

    @Test
    fun teintes_fixes_seulement_en_accent_fixe() {
        var source: AccentSource? = null
        render(actions = object : AppearanceSettingsActions { override fun setAccentSource(value: AccentSource) { source = value } })
        rule.onNode(hasContentDescription(str(R.string.settings_accent_color_blue))).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.enum_accent_fixed)).performScrollTo().performClick()
        assertEquals(AccentSource.FIXED, source)
    }

    @Test
    fun choisir_une_teinte_fixe() {
        var fixed: Int? = null
        render(
            Settings(accentSource = AccentSource.FIXED),
            actions = object : AppearanceSettingsActions { override fun setAccentFixed(index: Int) { fixed = index } },
        )
        rule.onNode(hasContentDescription(str(R.string.settings_accent_color_vermillon))).performScrollTo().assertIsDisplayed()
        rule.onNode(hasContentDescription(str(R.string.settings_accent_color_blue))).performScrollTo().performClick()
        assertEquals(4, fixed)
    }

    @Test
    fun material_you_absent_avant_android_12() {
        render(materialYou = false)
        rule.onNodeWithText(str(R.string.enum_accent_material_you)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.enum_accent_artwork)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun choix_de_la_langue() {
        var language: AppLanguageChoice? = null
        render(Settings(), actions = object : AppearanceSettingsActions {
            override fun setLanguage(choice: AppLanguageChoice) { language = choice }
        })
        rule.onNodeWithText(str(R.string.settings_language_english)).performScrollTo().performClick()
        assertEquals(AppLanguageChoice.ENGLISH, language)
    }
}
