package fr.synxio.player.ui.design

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CardsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun mediaCard_affiche_textes_et_clique() {
        var clicks = 0
        rule.setCalm { MediaCard("Album", "Artiste", onClick = { clicks++ }) }
        rule.onNodeWithText("Artiste").assertIsDisplayed()
        rule.onNodeWithText("Album").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun mediaCard_tailles_croissantes() {
        assertTrue(MediaCardSize.S.dp < MediaCardSize.M.dp && MediaCardSize.M.dp < MediaCardSize.L.dp)
        rule.setCalm { MediaCard("Large", "x", onClick = {}, size = MediaCardSize.L) }
        rule.onNodeWithText("Large").assertIsDisplayed()
    }
}
