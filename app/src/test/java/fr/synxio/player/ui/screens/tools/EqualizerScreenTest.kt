package fr.synxio.player.ui.screens.tools

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.data.model.EqCurves
import fr.synxio.player.playback.BandInfo
import fr.synxio.player.playback.EqualizerCapabilities
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class EqualizerScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val caps = EqualizerCapabilities(
        available = true,
        bands = listOf(BandInfo(0, 60, 0), BandInfo(1, 3600, 0), BandInfo(2, 14000, 0)),
        presets = listOf("Rock", "Jazz"),
        bassBoostSupported = true,
    )
    private val loaded = EqualizerState(
        capabilities = caps,
        bandLevels = listOf(350, 0, -600),
        enabled = true,
        presetIndex = 1,
    )

    private fun render(state: EqualizerState, actions: EqualizerActions = EqualizerActions()) {
        rule.setCalm { EqualizerScreen(state, actions, locale = Locale.FRENCH) }
    }

    @Test
    fun decibels_signes_et_une_decimale_si_utile() {
        assertEquals("+3,5 dB", formatDb(350, Locale.FRENCH))
        assertEquals("+3.5 dB", formatDb(350, Locale.ENGLISH))
        assertEquals("-6 dB", formatDb(-600, Locale.FRENCH))
        assertEquals("0 dB", formatDb(0, Locale.FRENCH))
    }

    @Test
    fun frequences_en_hertz_ou_kilohertz() {
        assertEquals("60 Hz", formatFrequency(60, Locale.FRENCH))
        assertEquals("14 kHz", formatFrequency(14000, Locale.FRENCH))
        assertEquals("3,6 kHz", formatFrequency(3600, Locale.FRENCH))
    }

    @Test
    fun indisponible_propose_de_reessayer() {
        var retried = 0
        render(EqualizerState(), EqualizerActions(onRefresh = { retried++ }))
        rule.onNodeWithText(str(R.string.player_eq_unavailable_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.common_action_retry)).performClick()
        assertEquals(1, retried)
    }

    @Test
    fun bandes_annoncent_leur_valeur_en_decibels() {
        render(loaded)
        rule.onNodeWithText(str(R.string.player_eq_enable)).assertIsDisplayed()
        rule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(str(R.string.player_eq_band_description, "60 Hz")))
                .and(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "+3,5 dB")),
        ).assertExists()
        rule.onNodeWithText("-6 dB").assertIsDisplayed()
    }

    @Test
    fun egaliseur_coupe_grise_les_bandes() {
        render(loaded.copy(enabled = false))
        rule.onNodeWithContentDescription(str(R.string.player_eq_band_description, "60 Hz")).assertIsNotEnabled()
    }

    @Test
    fun interrupteur_profils_prereglages_et_remise_a_plat() {
        val calls = mutableListOf<String>()
        val curve = EqCurves.byCategory(fr.synxio.player.data.model.EqCategory.entries.first()).first()
        render(
            loaded,
            EqualizerActions(
                onEnabled = { calls += "enabled=$it" },
                onReset = { calls += "reset" },
                onCurve = { calls += "curve=${it.id}" },
                onPreset = { calls += "preset=$it" },
            ),
        )
        rule.onNodeWithText(str(R.string.player_eq_enable)).performClick()
        rule.onNodeWithText(str(R.string.player_eq_reset_flat)).performClick()
        rule.onNodeWithText(str(curve.nameRes)).performScrollTo().performClick()
        rule.onNodeWithText("Rock").performScrollTo().performClick()
        assertEquals(listOf("enabled=false", "reset", "curve=${curve.id}", "preset=0"), calls)
    }

    @Test
    fun casque_connecte_memorise_ou_oublie_le_profil() {
        val curve = EqCurves.byCategory(fr.synxio.player.data.model.EqCategory.entries.first()).first()
        val calls = mutableListOf<String>()
        render(
            loaded.copy(connectedDevice = "Casque", activeCurveId = curve.id, rememberedCurveId = curve.id),
            EqualizerActions(onRememberProfile = { calls += "remember" }, onForgetProfile = { calls += "forget" }),
        )
        rule.onNodeWithText("Casque").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_eq_profile_remember)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.player_eq_profile_forget)).performScrollTo().performClick()
        assertEquals(listOf("remember", "forget"), calls)
    }
}
