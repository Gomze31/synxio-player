package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
class PlaybackSettingsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(settings: Settings = Settings(), hasTraits: Boolean = true, actions: PlaybackSettingsActions = object : PlaybackSettingsActions {}) {
        rule.setCalm { PlaybackSettingsScreen(PlaybackSettingsState(settings, hasTraits), actions) }
    }

    @Test
    fun titre_sections_et_reglages() {
        render()
        rule.onNodeWithText(str(R.string.settings_page_playback_title)).assertIsDisplayed()
        listOf(
            R.string.settings_crossfade_title, R.string.settings_crossfade_curve_title, R.string.settings_skip_silence_title,
            R.string.settings_shuffle_skips_title, R.string.settings_remember_queue_title, R.string.settings_rewind_title,
            R.string.settings_resume_headset_title, R.string.settings_headset_gestures_title, R.string.settings_inactivity_title,
            R.string.settings_stillness_title, R.string.settings_alarms_title,
        ).forEach { rule.onNodeWithText(str(it)).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun interrupteurs_et_choix_transmis() {
        var silence: Boolean? = null
        var rewind: Int? = null
        var alarms = 0
        render(actions = object : PlaybackSettingsActions {
            override fun setSkipSilence(value: Boolean) { silence = value }
            override fun setAutoRewindSec(value: Int) { rewind = value }
            override fun openAlarms() { alarms++ }
        })
        rule.onNodeWithText(str(R.string.settings_skip_silence_title)).performScrollTo().performClick()
        assertEquals(!Settings().skipSilence, silence)
        rule.onNodeWithText("5 s").performScrollTo().performClick()
        assertEquals(5, rewind)
        rule.onNodeWithText(str(R.string.settings_alarms_title)).performScrollTo().performClick()
        assertEquals(1, alarms)
    }

    @Test
    fun duree_d_inactivite_seulement_si_la_veille_est_active() {
        render(Settings(stopAfterInactivityMin = 0))
        rule.onNodeWithText(str(R.string.settings_inactivity_duration_title)).assertDoesNotExist()
    }

    @Test
    fun duree_d_inactivite_affichee_quand_active() {
        render(Settings(stopAfterInactivityMin = 30))
        rule.onNodeWithText(str(R.string.settings_inactivity_duration_title)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun alignement_sur_l_energie_explique_sans_analyse() {
        render(hasTraits = false)
        rule.onNodeWithText(str(R.string.settings_crossfade_energy_unavailable)).performScrollTo().assertIsDisplayed()
    }
}
