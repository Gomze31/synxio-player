package fr.synxio.player.ui.screens.modes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.data.model.Clause
import fr.synxio.player.data.model.ClauseKind
import fr.synxio.player.data.model.RuleField
import fr.synxio.player.data.model.RuleOperator
import fr.synxio.player.data.model.RulePlaylistRules
import fr.synxio.player.data.model.SmartRule
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.NaturalPlaylistState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class NaturalPlaylistScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val rock = SmartRule(RuleField.GENRE, RuleOperator.CONTAINS, "rock")
    private val understood = NaturalPlaylistState(
        text = "du rock",
        understood = listOf(Clause(ClauseKind.GENRE, "rock", rules = listOf(rock))),
        rules = RulePlaylistRules(rules = listOf(rock)),
        songs = listOf(song(1, "Aube"), song(2, "Brume")),
    )

    private fun render(state: NaturalPlaylistState, actions: NaturalActions = NaturalActions()) {
        rule.setCalm { NaturalPlaylistScreen(state, actions) }
    }

    @Test
    fun exemples_quand_rien_n_est_compris() {
        var text: String? = null
        render(NaturalPlaylistState(), NaturalActions(onText = { text = it }))
        rule.onNodeWithText(str(R.string.library_natural_examples_label)).assertIsDisplayed()
        val example = str(R.string.library_natural_example_1)
        rule.onNodeWithText(example).performClick()
        assertEquals(example, text)
        rule.onNodeWithText(str(R.string.common_action_save)).assertIsNotEnabled()
    }

    @Test
    fun clauses_comprises_et_apercu() {
        val calls = mutableListOf<String>()
        render(
            understood,
            NaturalActions(
                onToggleClause = { calls += "clause=$it" },
                onPlaySong = { calls += "song=${it.id}" },
                onPlay = { calls += "play" },
                onSave = { calls += "save" },
            ),
        )
        rule.onNodeWithText(str(R.string.library_natural_understood)).assertIsDisplayed()
        rule.onNodeWithText("rock").performClick()
        rule.onNodeWithText("Brume").performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.common_action_play)).performClick()
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        assertEquals(listOf("clause=0", "song=2", "play", "save"), calls)
    }
}
