package fr.synxio.player.ui.design

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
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
class ChipsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun chip_affiche_clique_et_cible_48dp() {
        var clicks = 0
        rule.setCalm { CalmChip("Rock", selected = false, onClick = { clicks++ }) }
        rule.onNodeWithText("Rock").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun chip_selectionnee_expose_selected() {
        rule.setCalm { CalmChip("Jazz", selected = true, onClick = {}) }
        rule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)).assertIsDisplayed()
    }

    @Test
    fun chip_expose_son_role() {
        rule.setCalm {
            CalmChip("Un", selected = false, onClick = {})
            CalmChip("Multi", selected = false, onClick = {}, role = androidx.compose.ui.semantics.Role.Checkbox)
        }
        assertEquals(androidx.compose.ui.semantics.Role.RadioButton,
            rule.onNodeWithText("Un").fetchSemanticsNode().config[SemanticsProperties.Role])
        assertEquals(androidx.compose.ui.semantics.Role.Checkbox,
            rule.onNodeWithText("Multi").fetchSemanticsNode().config[SemanticsProperties.Role])
    }

    @Test
    fun chipRow_affiche_ses_puces() {
        rule.setCalm {
            ChipRow {
                CalmChip("A", selected = true, onClick = {})
                CalmChip("B", selected = false, onClick = {})
            }
        }
        rule.onNodeWithText("A").assertIsDisplayed()
        rule.onNodeWithText("B").assertIsDisplayed()
    }
}
