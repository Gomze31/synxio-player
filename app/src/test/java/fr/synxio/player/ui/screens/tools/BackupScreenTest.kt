package fr.synxio.player.ui.screens.tools

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import fr.synxio.player.R
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.repo.BackupRepository
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class BackupScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val mix = Playlist(id = 4, name = "Mix", createdAt = 0, updatedAt = 0, songs = emptyList())
    private val idle = BackupScreenState(playlists = listOf(mix))

    private fun render(state: BackupScreenState, actions: BackupActions = BackupActions()) {
        rule.setCalm { BackupScreen(state, actions) }
    }

    @Test
    fun nom_de_fichier_sur() {
        assertEquals("A_B_ C", safeFileName("A/B: C"))
        assertEquals("playlist", safeFileName("  "))
    }

    @Test
    fun export_complet_et_sections() {
        var exported = 0
        render(idle, BackupActions(onExportAll = { exported++ }))
        rule.onNodeWithText(str(R.string.tools_backup_hero_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_backup_export_all)).performClick()
        rule.onNodeWithText(str(R.string.tools_backup_restore_title)).performScrollTo().assertIsDisplayed()
        assertEquals(1, exported)
    }

    @Test
    fun sans_playlist_l_export_m3u_est_grise() {
        render(BackupScreenState())
        rule.onNodeWithText(str(R.string.tools_backup_playlist_export_empty)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_backup_playlist_export_title)).assertIsNotEnabled()
    }

    @Test
    fun operation_en_cours_desactive_les_actions() {
        render(idle.copy(busy = true))
        rule.onNodeWithContentDescription(str(R.string.tools_backup_busy)).assertExists()
        rule.onNodeWithText(str(R.string.tools_backup_export_all)).assertIsNotEnabled()
    }

    @Test
    fun exporter_une_playlist_choisie() {
        var picked: Playlist? = null
        render(idle, BackupActions(onExportPlaylist = { picked = it }))
        rule.onNodeWithText(str(R.string.tools_backup_playlist_export_title)).performScrollTo().performClick()
        rule.onNodeWithText("Mix").performClick()
        assertEquals(mix, picked)
    }

    @Test
    fun tout_effacer_passe_par_une_confirmation() {
        var cleared = 0
        render(idle, BackupActions(onClear = { cleared++ }))
        rule.onNodeWithText(str(R.string.tools_backup_clear_title)).performScrollTo().performClick()
        assertEquals(0, cleared)
        rule.onNodeWithText(str(R.string.tools_backup_clear_confirm)).performClick()
        assertEquals(1, cleared)
    }

    @Test
    fun apercu_de_sauvegarde_avant_restauration() {
        val uri = Uri.parse("content://backup/1")
        var restored: Uri? = null
        val info = BackupRepository.BackupInfo(
            uri = uri, version = 3, exportedAt = "12/12/2026", playlistCount = 2, favoriteCount = 5,
            statsCount = 1, historyCount = 9, hasSettings = true,
        )
        render(idle.copy(info = info), BackupActions(onConfirmRestore = { restored = it }))
        rule.onNodeWithText(str(R.string.tools_backup_restore_dialog_title)).assertIsDisplayed()
        rule.onNodeWithText("12/12/2026").assertIsDisplayed()
        rule.onNode(hasText(str(R.string.tools_backup_action_restore)) and hasClickAction()).performClick()
        assertEquals(uri, restored)
    }

    @Test
    fun import_m3u_nomme_avant_import() {
        var imported: String? = null
        render(idle.copy(m3uName = "Soirée"), BackupActions(onConfirmM3u = { imported = it }))
        rule.onNode(hasSetTextAction()).performTextReplacement("Été")
        rule.onNodeWithText(str(R.string.tools_backup_action_import)).performClick()
        assertEquals("Été", imported)
    }
}
