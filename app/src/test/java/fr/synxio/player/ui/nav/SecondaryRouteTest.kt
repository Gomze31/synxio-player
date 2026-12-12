package fr.synxio.player.ui.nav

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
class SecondaryRouteTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun barre_avec_titre_retour_et_contenu() {
        var back = 0
        rule.setCalm { SecondaryRoute(title = "Réglages", onBack = { back++ }) { Text("corps") } }
        rule.onNodeWithText("Réglages").assertIsDisplayed()
        rule.onNodeWithText("corps").assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        assertEquals(1, back)
    }
}
