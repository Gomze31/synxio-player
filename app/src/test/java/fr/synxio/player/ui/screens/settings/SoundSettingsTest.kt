package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.data.repo.LoudnessProgress
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SoundSettingsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(state: SoundSettingsState, actions: SoundSettingsActions = object : SoundSettingsActions {}) {
        rule.setCalm { SoundSettingsScreen(state, actions) }
    }

    @Test
    fun egaliseur_normalisation_et_limite() {
        var eq = 0
        var normalize: Boolean? = null
        render(SoundSettingsState(Settings()), object : SoundSettingsActions {
            override fun openEqualizer() { eq++ }
            override fun setNormalizeVolume(value: Boolean) { normalize = value }
        })
        rule.onNodeWithText(str(R.string.settings_page_sound_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_eq_open_title)).performScrollTo().performClick()
        assertEquals(1, eq)
        rule.onNodeWithText(str(R.string.settings_normalize_title)).performScrollTo().performClick()
        assertEquals(true, normalize)
        rule.onNodeWithText(str(R.string.settings_volume_limit_title)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_volume_max_title)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.settings_normalize_target_title)).assertDoesNotExist()
    }

    @Test
    fun analyse_a_faire_puis_en_cours() {
        var analysed = 0
        val pending = RuntimeEnvironment.getApplication().resources
            .getQuantityString(R.plurals.settings_normalize_analyse_count, 3, 3)
        render(
            SoundSettingsState(Settings(normalizeVolume = true, maxVolumeLimit = true), pendingLoudness = 3),
            object : SoundSettingsActions { override fun analyseLoudness() { analysed++ } },
        )
        rule.onNodeWithText(pending).performScrollTo().performClick()
        assertEquals(1, analysed)
        rule.onNodeWithText(str(R.string.settings_normalize_target_title)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_volume_max_title)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun analyse_en_cours_se_coupe() {
        var cancelled = 0
        render(
            SoundSettingsState(Settings(normalizeVolume = true), loudness = LoudnessProgress(done = 2, total = 10, running = true)),
            object : SoundSettingsActions { override fun cancelLoudness() { cancelled++ } },
        )
        rule.onNodeWithText(str(R.string.settings_normalize_progress, 2, 10)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.settings_normalize_stop)).performScrollTo().performClick()
        assertEquals(1, cancelled)
    }
}
