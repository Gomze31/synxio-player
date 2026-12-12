package fr.synxio.player.ui.screens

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
class UpdateSheetsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun proposition_de_mise_a_jour() {
        var confirmed = 0
        var later = 0
        rule.setCalm { UpdateOfferSheet("7.0.1", "Corrections", onConfirm = { confirmed++ }, onLater = { later++ }) }
        rule.onNodeWithText(str(R.string.home_update_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_update_message, "7.0.1", "Corrections")).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_update_confirm)).performClick()
        rule.onNodeWithText(str(R.string.home_update_later)).performClick()
        assertEquals(1, confirmed)
        assertEquals(1, later)
    }

    @Test
    fun telechargement_avancement_et_annulation() {
        var cancelled = 0
        rule.setCalm { UpdateProgressSheet(progress = 0.25f, onCancel = { cancelled++ }, onDismiss = {}) }
        rule.onNodeWithText(str(R.string.home_update_downloading_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_percent, 25)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.common_action_cancel)).performClick()
        assertEquals(1, cancelled)
    }
}
