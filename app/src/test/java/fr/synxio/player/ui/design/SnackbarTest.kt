package fr.synxio.player.ui.design

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SnackbarTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun message_seul() {
        rule.setCalm { CalmSnackbar(message = "Retiré de la file", actionLabel = null, onAction = {}) }
        rule.onNodeWithText("Retiré de la file").assertIsDisplayed()
    }

    @Test
    fun action_cible_48dp_et_relayee() {
        var undone = 0
        rule.setCalm { CalmSnackbar(message = "Retiré de la file", actionLabel = "Annuler", onAction = { undone++ }) }
        rule.onNodeWithText("Annuler", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Annuler").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, undone)
    }
}
