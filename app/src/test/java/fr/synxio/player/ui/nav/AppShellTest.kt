package fr.synxio.player.ui.nav

import androidx.compose.material3.Text
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class AppShellTest {
    @get:Rule
    val rule = createComposeRule()

    private fun label(tab: TopLevel) = str(tab.labelRes)

    @Test
    fun barre_affiche_les_quatre_destinations() {
        rule.setCalm { AppShell(selected = TopLevel.HOME, onSelect = {}) { Text("contenu") } }
        rule.onNodeWithTag(AppShellTags.BAR).assertIsDisplayed()
        rule.onNodeWithTag(AppShellTags.RAIL).assertDoesNotExist()
        assertEquals(4, TopLevel.entries.size)
        TopLevel.entries.forEach { rule.onNodeWithText(label(it)).assertIsDisplayed() }
        rule.onNodeWithText("contenu").assertIsDisplayed()
    }

    @Test
    fun clic_sur_une_destination_appelle_le_callback() {
        val clicked = mutableListOf<TopLevel>()
        rule.setCalm { AppShell(selected = TopLevel.HOME, onSelect = { clicked += it }) {} }
        rule.onNodeWithText(label(TopLevel.YOU)).performClick()
        rule.onNodeWithText(label(TopLevel.SEARCH)).performClick()
        assertEquals(listOf(TopLevel.YOU, TopLevel.SEARCH), clicked)
    }

    @Test
    fun destination_courante_est_selectionnee() {
        rule.setCalm { AppShell(selected = TopLevel.LIBRARY, onSelect = {}) {} }
        rule.onNodeWithText(label(TopLevel.LIBRARY)).assertIsSelected()
        rule.onNodeWithText(label(TopLevel.HOME)).assertIsNotSelected()
    }

    @Test
    fun sans_navigation_ni_barre_ni_rail() {
        rule.setCalm { AppShell(selected = TopLevel.HOME, onSelect = {}, showNav = false) { Text("plein écran") } }
        rule.onNodeWithTag(AppShellTags.BAR).assertDoesNotExist()
        rule.onNodeWithTag(AppShellTags.RAIL).assertDoesNotExist()
        rule.onNodeWithText("plein écran").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w700dp-h900dp")
    fun rail_au_dessus_de_600_dp() {
        val clicked = mutableListOf<TopLevel>()
        rule.setCalm { AppShell(selected = TopLevel.HOME, onSelect = { clicked += it }) {} }
        rule.onNodeWithTag(AppShellTags.RAIL).assertIsDisplayed()
        rule.onNodeWithTag(AppShellTags.BAR).assertDoesNotExist()
        TopLevel.entries.forEach { rule.onNodeWithText(label(it)).assertIsDisplayed() }
        rule.onNodeWithText(label(TopLevel.LIBRARY)).performClick()
        assertEquals(listOf(TopLevel.LIBRARY), clicked)
    }

    @Test
    @Config(qualifiers = "w359dp-h760dp")
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun libelles_sur_une_ligne_a_359_dp() {
        rule.setCalm { AppShell(selected = TopLevel.HOME, onSelect = {}) {} }
        TopLevel.entries.forEach { tab ->
            val node = rule.onNodeWithText(label(tab), useUnmergedTree = true).fetchSemanticsNode()
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            val layout = layouts.single()
            assertEquals("${label(tab)} passe à la ligne", 1, layout.lineCount)
            assertFalse("${label(tab)} est tronqué", layout.hasVisualOverflow)
        }
    }
}
