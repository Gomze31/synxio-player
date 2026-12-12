package fr.synxio.player.ui.screens.tools

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DownloadScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(state: DownloadState, actions: DownloadActions = DownloadActions()) {
        rule.setCalm { DownloadScreen(state, actions) }
    }

    @Test
    fun action_selon_l_etat() {
        assertEquals(DownloadAction.NO_VIDEO, DownloadState().action)
        assertEquals(DownloadAction.READY, DownloadState(videoOpen = true).action)
        assertEquals(DownloadAction.DOWNLOADING, DownloadState(videoOpen = true, downloading = true).action)
        assertEquals(false, DownloadState(downloading = true).canUpdateEngine)
        assertEquals(false, DownloadState(engineUpdating = true).canUpdateEngine)
        assertEquals(true, DownloadState(pageProgress = 40).pageLoading)
        assertEquals(false, DownloadState(pageProgress = 100).pageLoading)
    }

    @Test
    fun sans_video_on_explique_et_le_moteur_est_visible() {
        render(DownloadState(engineVersion = "2026.11.01"))
        rule.onNodeWithText(str(R.string.tools_download_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_download_action_open_video)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_download_action_download)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.tools_download_engine_version, "2026.11.01")).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.tools_download_web_previous)).assertIsNotEnabled()
    }

    @Test
    fun video_ouverte_telechargement_relaye() {
        var downloads = 0
        render(DownloadState(videoOpen = true, canGoBack = true), DownloadActions(onDownload = { downloads++ }))
        rule.onNodeWithContentDescription(str(R.string.tools_download_web_previous)).assertIsEnabled()
        rule.onNodeWithText(str(R.string.tools_download_action_download)).performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun telechargement_en_cours_avancement_et_moteur_bloque() {
        render(DownloadState(videoOpen = true, downloading = true, progress = 42f))
        rule.onNodeWithText(str(R.string.tools_download_status_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_percent, 42)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_download_progress_ongoing, 42)).assertIsNotEnabled()
        rule.onNodeWithText(str(R.string.tools_download_engine_update)).assertIsNotEnabled()
    }

    @Test
    fun moteur_perime_et_mise_a_jour() {
        var updates = 0
        render(DownloadState(engineOutdated = true), DownloadActions(onUpdateEngine = { updates++ }))
        rule.onNodeWithText(str(R.string.tools_download_engine_outdated)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_download_engine_version_unknown)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_download_engine_update)).performClick()
        assertEquals(1, updates)
    }

    @Test
    fun barre_d_adresse_et_navigation_web() {
        val typed = mutableListOf<String>()
        var opened = 0
        var home = 0
        var pasted = 0
        render(
            DownloadState(),
            DownloadActions(onAddressChange = { typed += it }, onOpen = { opened++ }, onHome = { home++ }, onPaste = { pasted++ }),
        )
        rule.onNodeWithContentDescription(str(R.string.tools_download_field_placeholder)).performTextInput("lofi")
        assertEquals(listOf("lofi"), typed)
        rule.onNodeWithContentDescription(str(R.string.tools_download_field_open)).performClick()
        rule.onNodeWithContentDescription(str(R.string.tools_download_web_home)).performClick()
        rule.onNodeWithContentDescription(str(R.string.tools_download_field_paste)).performClick()
        assertEquals(listOf(1, 1, 1), listOf(opened, home, pasted))
    }
}
