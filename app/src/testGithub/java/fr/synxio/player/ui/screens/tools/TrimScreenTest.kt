package fr.synxio.player.ui.screens.tools

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1600dp")
@RunWith(RobolectricTestRunner::class)
class TrimScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val full = TrimRange(startMs = 0, endMs = 10_000, totalMs = 10_000)
    private val state = TrimState(title = "Aube", artist = "Alice", artworkModel = null, range = full)

    private fun render(state: TrimState, actions: TrimActions = TrimActions()) {
        rule.setCalm { TrimContent(state, actions) }
    }

    @Test
    fun reglages_fins_bornes() {
        assertFalse(full.canStartEarlier)
        assertFalse(full.canEndLater)
        assertEquals(1_000L, full.startLater().startMs)
        assertEquals(9_000L, full.endEarlier().endMs)
        assertEquals(full, full.startEarlier())
        val tight = TrimRange(4_000, 5_000, 10_000)
        assertFalse(tight.canStartLater)
        assertFalse(tight.canEndEarlier)
        assertEquals(tight, tight.startLater())
        assertTrue(tight.canSave)
        assertFalse(TrimRange(4_000, 4_500, 10_000).canSave)
        assertEquals(2_000L..4_000L, TrimRange(2_000, 4_000, 10_000).headWindow())
        assertEquals(7_000L..10_000L, TrimRange(2_000, 10_000, 10_000).tailWindow())
    }

    @Test
    fun titre_duree_et_bornes() {
        render(state)
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_trim_total_duration, "0:10")).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.tools_trim_range_description)).assertExists()
    }

    @Test
    fun reglage_fin_et_pre_ecoute() {
        val calls = mutableListOf<String>()
        render(
            state,
            TrimActions(
                onRange = { calls += "range=${it.startMs}-${it.endMs}" },
                onPreviewAll = { calls += "all" },
                onPreviewHead = { calls += "head" },
            ),
        )
        rule.onNodeWithContentDescription(str(R.string.tools_trim_start_later)).performClick()
        rule.onNodeWithContentDescription(str(R.string.tools_trim_start_earlier)).assertIsNotEnabled()
        rule.onNodeWithText(str(R.string.tools_trim_preview_play)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.tools_trim_preview_start)).performClick()
        assertEquals(listOf("range=1000-10000", "all", "head"), calls)
    }

    @Test
    fun sauvegarder_puis_en_cours() {
        var saved = 0
        render(state, TrimActions(onSave = { saved++ }))
        rule.onNodeWithText(str(R.string.tools_trim_save_action)).performClick()
        assertEquals(1, saved)
    }

    @Test
    fun ecriture_en_cours_desactive_la_sauvegarde() {
        render(state.copy(processing = true))
        rule.onNodeWithText(str(R.string.tools_trim_saving)).assertIsNotEnabled()
    }
}
