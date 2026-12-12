package fr.synxio.player.ui.screens.tools

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.synxio.player.R
import fr.synxio.player.data.repo.DuplicateGroup
import fr.synxio.player.data.repo.DuplicateKind
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.DuplicatesUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1200dp")
@RunWith(RobolectricTestRunner::class)
class DuplicatesScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val keeper = song(id = 1, title = "Aube", path = "/music/aube.flac", mimeType = "audio/flac")
    private val copy = song(id = 2, title = "Aube", path = "/music/aube copie.mp3")
    private val group = DuplicateGroup(DuplicateKind.SAME_TRACK, keeper, listOf(copy), selectedIds = setOf(2))
    private val results = DuplicatesUiState(scanned = true, groups = listOf(group))

    private fun render(state: DuplicatesUiState, actions: DuplicatesActions = DuplicatesActions()) {
        rule.setCalm { DuplicatesScreen(state, actions) }
    }

    @Test
    fun la_phase_suit_l_etat_du_modele() {
        assertEquals(DuplicatesPhase.Intro, duplicatesPhase(DuplicatesUiState()))
        assertEquals(DuplicatesPhase.Scanning, duplicatesPhase(DuplicatesUiState(scanning = true, scanned = true)))
        assertEquals(DuplicatesPhase.Empty, duplicatesPhase(DuplicatesUiState(scanned = true)))
        assertEquals(DuplicatesPhase.Results, duplicatesPhase(results))
    }

    @Test
    fun accueil_lance_l_analyse() {
        var scans = 0
        render(DuplicatesUiState(), DuplicatesActions(onScan = { scans++ }))
        rule.onNodeWithText(str(R.string.tools_duplicates_intro_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_duplicates_scan_action)).performClick()
        assertEquals(1, scans)
    }

    @Test
    fun analyse_en_cours_est_annoncee() {
        render(DuplicatesUiState(scanning = true))
        rule.onNodeWithText(str(R.string.tools_duplicates_scanning_title)).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertExists()
    }

    @Test
    fun aucun_doublon_propose_de_relancer() {
        var scans = 0
        render(DuplicatesUiState(scanned = true), DuplicatesActions(onScan = { scans++ }))
        rule.onNodeWithText(str(R.string.tools_duplicates_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_action_rescan)).performClick()
        assertEquals(1, scans)
    }

    @Test
    fun copies_cochables_et_copie_a_garder_signalee() {
        val toggled = mutableListOf<Long>()
        render(results, DuplicatesActions(onToggle = { _, s -> toggled += s.id }))
        rule.onNodeWithText(str(R.string.tools_duplicates_keeper_badge)).assertIsDisplayed()
        rule.onNodeWithText("aube copie.mp3").performClick()
        rule.onNodeWithText("aube.flac").performClick()
        assertEquals(listOf(2L, 1L), toggled)
    }

    @Test
    fun corbeille_demande_confirmation_avant_suppression() {
        var deleted = 0
        render(results, DuplicatesActions(onDelete = { deleted++ }))
        val trash = plural(R.plurals.tools_duplicates_trash_action, 1)
        rule.onNodeWithText(trash).performClick()
        assertEquals(0, deleted)
        rule.onNodeWithText(str(R.string.tools_duplicates_confirm_action)).performClick()
        assertEquals(1, deleted)
    }

    @Test
    fun rien_de_coche_rien_a_supprimer() {
        render(results.copy(groups = listOf(group.copy(selectedIds = emptySet()))))
        rule.onNodeWithText(str(R.string.tools_duplicates_trash_hint)).assertIsNotEnabled()
    }
}
