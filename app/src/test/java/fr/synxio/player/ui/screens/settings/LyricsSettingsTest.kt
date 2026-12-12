package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LyricsSettingsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun paroles_en_ligne_et_traduction() {
        var online: Boolean? = null
        var translate: Boolean? = null
        var back = 0
        rule.setCalm {
            LyricsSettingsScreen(LyricsSettingsState(Settings()), object : LyricsSettingsActions {
                override fun onBack() { back++ }
                override fun setLyricsOnline(value: Boolean) { online = value }
                override fun setAutoTranslate(value: Boolean) { translate = value }
            })
        }
        rule.onNodeWithText(str(R.string.settings_page_lyrics_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_lyrics_online_title)).performClick()
        rule.onNodeWithText(str(R.string.settings_lyrics_translate_title)).performClick()
        assertEquals(!Settings().lyricsOnlineEnabled, online)
        assertEquals(!Settings().autoTranslateLyrics, translate)
        rule.onNode(androidx.compose.ui.test.hasContentDescription(str(R.string.design_back))).performClick()
        assertEquals(1, back)
    }
}
