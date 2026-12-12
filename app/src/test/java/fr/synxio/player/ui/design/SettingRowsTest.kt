package fr.synxio.player.ui.design

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingRowsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun settingRow_affiche_textes_et_clique() {
        var clicks = 0
        rule.setCalm { SettingRow("Thème", subtitle = "Sombre", onClick = { clicks++ }) }
        rule.onNodeWithText("Sombre").assertIsDisplayed()
        rule.onNodeWithText("Thème").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun switchRow_bascule_au_clic_sur_la_ligne() {
        var checked = false
        rule.setCalm { SwitchRow("Crossfade", checked = checked, onCheckedChange = { checked = it }) }
        rule.onNodeWithText("Crossfade").assertIsOff().assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(true, checked)
    }

    @Test
    fun switchRow_coche_est_on() {
        rule.setCalm { SwitchRow("Gapless", checked = true, onCheckedChange = {}) }
        rule.onNodeWithText("Gapless").assertIsOn()
    }

    @Test
    fun sliderRow_affiche_valeur_et_relaie_les_changements() {
        var value = 0.2f
        rule.setCalm {
            SliderRow("Volume", value = value, onValueChange = { value = it }, valueLabel = "20 %")
        }
        rule.onNodeWithText("Volume").assertIsDisplayed()
        rule.onNodeWithText("20 %").assertIsDisplayed()
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.6f) }
        assertEquals(0.6f, value, 0.001f)
    }

    @Test
    fun sliderRow_expose_label_et_valeur_aux_lecteurs_d_ecran() {
        rule.setCalm { SliderRow("Volume", value = 0.2f, onValueChange = {}, valueLabel = "20 %") }
        val cfg = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).fetchSemanticsNode().config
        assertEquals(listOf("Volume"), cfg[androidx.compose.ui.semantics.SemanticsProperties.ContentDescription])
        assertEquals("20 %", cfg[androidx.compose.ui.semantics.SemanticsProperties.StateDescription])
    }

    @Test
    fun choiceRow_affiche_la_valeur_choisie_et_clique() {
        var clicks = 0
        rule.setCalm { ChoiceRow("Langue", selectedLabel = "Français", onClick = { clicks++ }) }
        rule.onNodeWithText("Français").assertIsDisplayed()
        rule.onNodeWithText("Langue").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }
}
