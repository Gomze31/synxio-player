package fr.synxio.player.ui.components

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.data.meta.EnrichPhase
import fr.synxio.player.data.meta.EnrichProgress
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Composants partagés passés en Calme : rendu et relais des gestes. */
@RunWith(RobolectricTestRunner::class)
class SharedComponentsTest {
    @get:Rule
    val rule = createComposeRule()

    private fun stars(n: Int) = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.rating_stars, n, n)

    @Test
    fun starRating_toucher_une_etoile_donne_la_note() {
        val rated = mutableListOf<Int>()
        rule.setCalm { StarRating(rating = 0, onRate = { rated += it }) }
        rule.onNodeWithContentDescription(str(R.string.rating_none)).assertIsDisplayed()
        rule.onNodeWithContentDescription(stars(3)).performClick()
        assertEquals(listOf(3), rated)
    }

    @Test
    fun addBookmarkDialog_affiche_l_endroit_et_valide_la_note() {
        val notes = mutableListOf<String>()
        rule.setCalm { AddBookmarkDialog(place = "Chapitre 2 · 3:00", onConfirm = { notes += it }, onDismiss = {}) }
        rule.waitForIdle()
        rule.onNodeWithText("Chapitre 2 · 3:00").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("Belle scène")
        rule.onNodeWithText(str(R.string.bookmarks_add_confirm)).performClick()
        assertEquals(listOf("Belle scène"), notes)
    }

    @Test
    fun reorderSongsSheet_termine_ferme_et_descendre_deplace() {
        val moves = mutableListOf<Pair<Int, Int>>()
        var dismissed = 0
        val songs = listOf(song(id = 1, title = "Un"), song(id = 2, title = "Deux"))
        rule.setCalm { ReorderSongsSheet(title = "Mix", songs = songs, onMove = { a, b -> moves += a to b }, onDismiss = { dismissed++ }) }
        rule.waitForIdle()
        val moveDown = str(R.string.reorder_move_down)
        val first = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions))[0].fetchSemanticsNode()
        rule.runOnIdle { first.config[SemanticsActions.CustomActions].first { it.label == moveDown }.action() }
        assertEquals(listOf(0 to 1), moves)
        rule.onNodeWithText(str(R.string.common_action_done)).performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun metadataProgressPill_affiche_l_etape_et_le_compte() {
        rule.setCalm { MetadataProgressPill(EnrichProgress(EnrichPhase.ONLINE, done = 2, total = 5, label = "Disque bleu")) }
        rule.onNodeWithText("Disque bleu").assertIsDisplayed()
        rule.onNodeWithText("2/5").assertIsDisplayed()
    }

    @Test
    fun songRow_relaie_le_clic_et_le_menu() {
        val calls = mutableListOf<String>()
        rule.setCalm {
            SongRow(song(id = 4, title = "Rivage"), onClick = { calls += "play" }, onMenuClick = { calls += "menu" })
        }
        rule.onNodeWithText("Rivage").performClick()
        rule.onNodeWithContentDescription(str(R.string.lists_options_for, "Rivage")).performClick()
        assertEquals(listOf("play", "menu"), calls)
    }

    @Test
    fun songRow_numero_de_piste_a_la_place_de_la_pochette() {
        rule.setCalm { SongRow(song(id = 5, title = "Piste"), onClick = {}, showArtwork = false, trackNumber = 7) }
        rule.onNodeWithText("7").assertIsDisplayed()
    }

    @Test
    fun emptyState_et_sectionHeader_historiques_relaient_leur_action() {
        val calls = mutableListOf<String>()
        rule.setCalm {
            androidx.compose.foundation.layout.Column {
                SectionHeader("Récents", actionLabel = "Tout voir", onAction = { calls += "all" })
                EmptyState(title = "Rien", subtitle = "Vide ici", actionLabel = "Retour", onAction = { calls += "back" })
            }
        }
        rule.onNodeWithText("Vide ici").assertIsDisplayed()
        rule.onNodeWithText("Tout voir").performClick()
        rule.onNodeWithText("Retour").performClick()
        assertEquals(listOf("all", "back"), calls)
    }
}
