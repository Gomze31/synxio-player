package fr.synxio.player.ui.screens.welcome

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.synxio.player.R
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WelcomeScreenTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun jamais_demande_une_phrase_et_un_bouton_autoriser() {
        var allowed = 0
        var settings = 0
        rule.setCalm { WelcomeScreen(WelcomeState.NotAsked, onAllow = { allowed++ }, onOpenSettings = { settings++ }) }
        rule.onNodeWithText(str(R.string.welcome_sentence)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.welcome_open_settings)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.welcome_allow)).performClick()
        assertEquals(1, allowed)
        assertEquals(0, settings)
    }

    @Test
    fun refuse_explique_et_permet_de_redemander() {
        var allowed = 0
        rule.setCalm { WelcomeScreen(WelcomeState.Denied, onAllow = { allowed++ }, onOpenSettings = {}) }
        rule.onNodeWithText(str(R.string.welcome_denied_body)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.welcome_open_settings)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.welcome_allow)).performClick()
        assertEquals(1, allowed)
    }

    @Test
    fun refus_definitif_renvoie_vers_les_parametres_systeme() {
        var allowed = 0
        var settings = 0
        rule.setCalm { WelcomeScreen(WelcomeState.PermanentlyDenied, onAllow = { allowed++ }, onOpenSettings = { settings++ }) }
        rule.onNodeWithText(str(R.string.welcome_permanently_denied_body)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.welcome_allow)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.welcome_open_settings)).performClick()
        assertEquals(0, allowed)
        assertEquals(1, settings)
    }

    @Test
    fun etat_deduit_de_la_demande_et_de_l_explication() {
        assertEquals(WelcomeState.NotAsked, welcomeState(asked = false, shouldShowRationale = false))
        assertEquals(WelcomeState.NotAsked, welcomeState(asked = false, shouldShowRationale = true))
        assertEquals(WelcomeState.Denied, welcomeState(asked = true, shouldShowRationale = true))
        assertEquals(WelcomeState.PermanentlyDenied, welcomeState(asked = true, shouldShowRationale = false))
    }
}
