package fr.synxio.player.ui.design

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ButtonsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun primaryButton_affiche_le_texte_et_declenche_le_clic() {
        var clicks = 0
        rule.setCalm { PrimaryButton("Valider", onClick = { clicks++ }) }
        rule.onNodeWithText("Valider").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun secondaryButton_et_textButton_declenchent_le_clic() {
        var clicks = 0
        rule.setCalm {
            Column {
                SecondaryButton("Deux", onClick = { clicks++ })
                CalmTextButton("Trois", onClick = { clicks += 10 })
            }
        }
        rule.onNodeWithText("Deux").assertHeightIsAtLeast(48.dp).performClick()
        rule.onNodeWithText("Trois").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(11, clicks)
    }

    @Test
    fun bouton_desactive_ne_declenche_pas_de_clic() {
        var clicks = 0
        rule.setCalm { PrimaryButton("Off", onClick = { clicks++ }, enabled = false) }
        rule.onNodeWithText("Off").assertIsNotEnabled()
        assertEquals(0, clicks)
    }

    @Test
    fun iconAction_expose_sa_description_et_une_cible_de_48dp() {
        var clicks = 0
        rule.setCalm { IconAction(Icons.Rounded.MoreVert, "Plus", onClick = { clicks++ }) }
        rule.onNodeWithContentDescription("Plus").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun playButton_decrit_lecture_puis_pause() {
        var playing = false
        rule.setCalm { PlayButton(isPlaying = playing, onClick = { playing = !playing }) }
        rule.onNodeWithContentDescription(str(R.string.design_play)).performClick()
        assertEquals(true, playing)
    }

    @Test
    fun playButton_en_lecture_decrit_pause_et_respecte_les_tailles() {
        rule.setCalm {
            PlayButton(isPlaying = true, onClick = {}, size = PlayButtonSize.Small)
        }
        rule.onNodeWithContentDescription(str(R.string.design_pause))
            .assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        assertEquals(48.dp, PlayButtonSize.Small.dp)
        assertEquals(64.dp, PlayButtonSize.Medium.dp)
        assertEquals(72.dp, PlayButtonSize.Large.dp)
    }
}
