package fr.synxio.player.ui.design

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
class RowsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun hasStateDescription(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    @Test
    fun trackRow_affiche_titre_sous_titre_duree_et_clique() {
        var clicks = 0
        rule.setCalm {
            TrackRow("Titre A", "Artiste A", onClick = { clicks++ }, duration = "3:42")
        }
        rule.onNodeWithText("Titre A").assertIsDisplayed()
        rule.onNodeWithText("Artiste A").assertIsDisplayed()
        rule.onNodeWithText("3:42").assertIsDisplayed()
        rule.onNodeWithText("Titre A").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun trackRow_en_cours_expose_un_stateDescription() {
        rule.setCalm { TrackRow("Actif", "Art", onClick = {}, isCurrent = true) }
        rule.onNode(hasStateDescription(str(R.string.design_now_playing))).assertIsDisplayed()
    }

    @Test
    fun trackRow_normale_n_expose_pas_de_stateDescription() {
        rule.setCalm { TrackRow("Passif", "Art", onClick = {}) }
        rule.onNode(hasStateDescription(str(R.string.design_now_playing))).assertDoesNotExist()
    }

    @Test
    fun trackRow_affiche_le_contenu_de_fin() {
        rule.setCalm { TrackRow("T", "A", onClick = {}, trailing = { androidx.compose.material3.Text("fin") }) }
        rule.onNodeWithText("fin").assertIsDisplayed()
    }

    @Test
    fun navRow_affiche_titre_sous_titre_et_clique() {
        var clicks = 0
        rule.setCalm { NavRow(Icons.Rounded.Settings, "Réglages", onClick = { clicks++ }, subtitle = "Tout") }
        rule.onNodeWithText("Tout").assertIsDisplayed()
        rule.onNodeWithText("Réglages").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun trackRow_leading_remplace_la_pochette() {
        rule.setCalm {
            TrackRow("Piste", "Art", onClick = {}, artworkModel = null, leading = { androidx.compose.material3.Text("07") })
        }
        rule.onNodeWithText("07").assertIsDisplayed()
    }
}
