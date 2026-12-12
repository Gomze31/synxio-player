package fr.synxio.player.ui.screens.modes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.data.model.RuleField
import fr.synxio.player.data.model.RuleOperator
import fr.synxio.player.data.model.SmartRule
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.RulePlaylistEditorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2400dp")
@RunWith(RobolectricTestRunner::class)
class RulePlaylistEditorScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val year = SmartRule(RuleField.YEAR, RuleOperator.GREATER_THAN, "1990")
    private val loaded = RulePlaylistEditorState(loading = false, name = "Années 90", rules = listOf(year), matchCount = 12)

    private fun render(state: RulePlaylistEditorState, actions: RuleEditorActions = RuleEditorActions()) {
        rule.setCalm { RulePlaylistEditorScreen(state, isEdit = false, actions = actions) }
    }

    @Test
    fun validation_des_criteres() {
        assertNull(year.ruleError())
        assertEquals(R.string.library_rule_error_value, year.copy(value = " ").ruleError())
        assertEquals(R.string.library_rule_error_number, year.copy(value = "abc").ruleError())
        assertNull(SmartRule(RuleField.FAVORITE, RuleOperator.IS_TRUE, "").ruleError())
        assertNull(SmartRule(RuleField.TITLE, RuleOperator.CONTAINS, "abc").ruleError())
        assertTrue(ruleFormValid(loaded))
        assertFalse(ruleFormValid(loaded.copy(name = "")))
        assertFalse(ruleFormValid(loaded.copy(rules = listOf(year.copy(value = "x")))))
    }

    @Test
    fun chargement() {
        render(RulePlaylistEditorState(loading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertExists()
    }

    @Test
    fun formulaire_invalide_signale_sans_enregistrer() {
        var saved = 0
        render(loaded.copy(name = ""), RuleEditorActions(onSave = { saved++ }))
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        rule.onNodeWithText(str(R.string.library_playlist_name_required)).performScrollTo().assertIsDisplayed()
        assertEquals(0, saved)
    }

    @Test
    fun criteres_modifies_par_les_feuilles() {
        val calls = mutableListOf<String>()
        render(
            loaded,
            RuleEditorActions(
                onField = { i, group, f -> calls += "field=$i/$group/$f" },
                onRemove = { i, group -> calls += "remove=$i/$group" },
                onAddRule = { calls += "add" },
                onMatchAll = { calls += "all=$it" },
                onSave = { calls += "save" },
            ),
        )
        rule.onNodeWithText(str(R.string.library_rule_match_any)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.enum_rulefield_year)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.enum_rulefield_bpm)).performClick()
        val title = str(R.string.library_rule_criterion_n, 1)
        rule.onNodeWithContentDescription(str(R.string.library_rule_remove, title)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.library_rule_add_criterion)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        assertEquals(listOf("all=false", "field=0/false/BPM", "remove=0/false", "add", "save"), calls)
    }
}
