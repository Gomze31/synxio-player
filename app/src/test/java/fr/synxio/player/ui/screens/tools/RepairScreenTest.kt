package fr.synxio.player.ui.screens.tools

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import fr.synxio.player.R
import fr.synxio.player.data.meta.BackupSession
import fr.synxio.player.data.meta.EnrichProgress
import fr.synxio.player.data.meta.FieldFix
import fr.synxio.player.data.meta.FixField
import fr.synxio.player.data.meta.FixOrigin
import fr.synxio.player.data.meta.TrackFix
import fr.synxio.player.data.meta.WorkshopReport
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.res
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.WorkshopFilter
import fr.synxio.player.ui.viewmodel.WorkshopPhase
import fr.synxio.player.ui.viewmodel.WorkshopUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1600dp")
@RunWith(RobolectricTestRunner::class)
class RepairScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val doubt: UiText = res(R.string.tools_repair_doubt_title_only)
    private val fix = TrackFix(
        songId = 1, path = "/m/a.mp3", fileName = "a.mp3", displayTitle = "Aube", displayArtist = "Alice",
        fixes = listOf(
            FieldFix(FixField.ARTIST, current = "alice", proposed = "Alice", origin = FixOrigin.ONLINE),
            FieldFix(FixField.YEAR, current = null, proposed = "1999", origin = FixOrigin.ONLINE, doubt = doubt),
        ),
        artworkPath = null, previewUri = null,
    )
    private val review = WorkshopUiState(
        phase = WorkshopPhase.REVIEW,
        fixes = listOf(fix),
        selection = mapOf(fix.path to setOf(FixField.ARTIST)),
        backupBytes = 4_000_000,
    )
    private val session = BackupSession(id = "s1", createdAt = 0L, files = emptyList(), totalBytes = 1_000)

    private fun render(state: WorkshopUiState, actions: RepairActions = RepairActions(), cascade: EnrichProgress = EnrichProgress()) {
        rule.setCalm { RepairScreen(state, cascade, actions) }
    }

    @Test
    fun accueil_explique_puis_prepare_les_corrections() {
        var started = 0
        render(WorkshopUiState(), RepairActions(onAnalyse = { started++ }))
        rule.onNodeWithText(str(R.string.tools_repair_intro_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_repair_start_action)).performClick()
        assertEquals(1, started)
    }

    @Test
    fun rien_a_ecrire_est_un_etat_vide() {
        render(WorkshopUiState(phase = WorkshopPhase.EMPTY))
        rule.onNodeWithText(str(R.string.tools_repair_empty_title)).assertIsDisplayed()
    }

    @Test
    fun analyse_montre_l_avancement_et_s_arrete() {
        var stopped = 0
        render(WorkshopUiState(phase = WorkshopPhase.ANALYSING, done = 3, total = 10), RepairActions(onCancel = { stopped++ }))
        rule.onNodeWithText(str(R.string.tools_repair_progress_songs, 3, 10)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_repair_stop_action)).performClick()
        assertEquals(1, stopped)
    }

    @Test
    fun ecriture_ne_peut_pas_etre_interrompue() {
        render(WorkshopUiState(phase = WorkshopPhase.WRITING, done = 1, total = 2))
        rule.onNodeWithText(str(R.string.tools_repair_writing)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_repair_stop_action)).assertDoesNotExist()
    }

    @Test
    fun revue_champ_par_champ_avec_doute_decoche() {
        val toggled = mutableListOf<String>()
        render(
            review,
            RepairActions(
                onToggleField = { _, f -> toggled += f.name },
                onFilter = { toggled += it.name },
            ),
        )
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_repair_doubt_title_only)).assertIsDisplayed()
        rule.onNodeWithText("1999").performClick()
        rule.onNodeWithText("${str(R.string.tools_repair_filter_check)} · 1").performClick()
        assertEquals(listOf("YEAR", WorkshopFilter.CHECK.name), toggled)
    }

    @Test
    fun ecrire_et_sauvegarde_des_originaux() {
        val calls = mutableListOf<String>()
        render(review, RepairActions(onApply = { calls += "apply" }, onBackup = { calls += "backup=$it" }))
        rule.onNodeWithText(str(R.string.tools_repair_backup_toggle)).assertIsOn().performClick()
        rule.onNodeWithText(plural(R.plurals.tools_repair_write_action, 1)).performClick()
        assertEquals(listOf("backup=false", "apply"), calls)
    }

    @Test
    fun pas_de_place_pas_de_sauvegarde() {
        render(review.copy(backupFits = false))
        rule.onNodeWithText(str(R.string.tools_repair_backup_toggle)).assertIsOff()
    }

    @Test
    fun bilan_propose_d_annuler_la_seance() {
        val calls = mutableListOf<String>()
        render(
            WorkshopUiState(phase = WorkshopPhase.DONE, report = WorkshopReport(ok = 2, failed = listOf("b.mp3" to "refus"), backup = session)),
            RepairActions(onRestore = { calls += "restore=${it.id}" }, onBack = { calls += "close" }),
        )
        rule.onNodeWithText("b.mp3").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_repair_undo_action)).performClick()
        rule.onNodeWithText(str(R.string.common_action_done)).performClick()
        assertEquals(listOf("restore=s1", "close"), calls)
    }

    @Test
    fun supprimer_une_sauvegarde_demande_confirmation() {
        val deleted = mutableListOf<String>()
        render(review.copy(phase = WorkshopPhase.INTRO, backups = listOf(session)), RepairActions(onDeleteBackup = { deleted += it.id }))
        rule.onNodeWithContentDescription(str(R.string.tools_repair_backups_action)).performClick()
        rule.onNodeWithContentDescription(str(R.string.tools_repair_backup_delete)).performClick()
        assertEquals(emptyList<String>(), deleted)
        rule.onNodeWithText(str(R.string.common_action_delete)).performClick()
        assertEquals(listOf("s1"), deleted)
    }
}
