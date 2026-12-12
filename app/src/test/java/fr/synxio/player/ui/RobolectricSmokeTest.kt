package fr.synxio.player.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Test témoin de l'infra UI JVM : Robolectric + Compose UI test. */
@RunWith(RobolectricTestRunner::class)
class RobolectricSmokeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun affiche_un_texte() {
        composeRule.setContent { Text("ok") }
        composeRule.onNodeWithText("ok").assertIsDisplayed()
    }
}
