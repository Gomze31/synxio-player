package fr.synxio.player.ui.design

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SheetsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun calmSheet_affiche_titre_et_contenu() {
        rule.setCalm {
            CalmSheet(onDismiss = {}, title = "Options") { Text("Contenu feuille") }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Options").assertIsDisplayed()
        rule.onNodeWithText("Contenu feuille").assertIsDisplayed()
    }

    @Test
    fun calmSheet_sans_titre_affiche_le_contenu() {
        rule.setCalm { CalmSheet(onDismiss = {}) { Text("Seul") } }
        rule.waitForIdle()
        rule.onNodeWithText("Seul").assertIsDisplayed()
    }
}
