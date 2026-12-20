package fr.synxio.player.ui.screens

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import fr.synxio.player.R
import fr.synxio.player.data.repo.Release
import fr.synxio.player.data.repo.matches
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.UpdateUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UpdateSheetsTest {
    @get:Rule val rule = createComposeRule()
    private val release = Release("9.0.0", "## Changes\n- One\n- Two\n- Three\n- Four", "", 1000, "2026-12-14")

    @Test fun proposition_de_mise_a_jour() {
        var confirmed = 0
        var later = 0
        var details = 0
        rule.setCalm { UpdateOfferSheet("7.0.1", "Corrections", { confirmed++ }, { later++ }, { details++ }) }
        rule.onNodeWithText(str(R.string.home_update_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_update_message, "7.0.1", "Corrections")).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.update_details)).performClick()
        rule.onNodeWithText(str(R.string.home_update_confirm)).performClick()
        rule.onNodeWithText(str(R.string.home_update_later)).performClick()
        assertEquals(1, confirmed)
        assertEquals(1, later)
        assertEquals(1, details)
    }

    @Test fun telechargement_avancement_et_annulation() {
        var cancelled = 0
        var hidden = 0
        rule.setCalm {
            UpdatePage(UpdateUiState(available = release, downloading = true, progress = 0.25f),
                true, 0L, { hidden++ }, {}, { cancelled++ }, {})
        }
        rule.onNodeWithText(str(R.string.tools_percent, 25)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.update_hide)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.common_action_cancel)).performScrollTo().performClick()
        assertEquals(1, cancelled)
        assertEquals(1, hidden)
    }

    @Test fun notes_extensibles_et_verification_automatique() {
        var auto = true
        rule.setCalm {
            UpdatePage(UpdateUiState(checked = true, installedRelease = release), true, 0L, {}, { auto = it }, {}, {})
        }
        rule.onNodeWithText("Four").assertDoesNotExist()
        rule.onNodeWithText(str(R.string.update_more)).performScrollTo().performClick()
        rule.onNodeWithText("Four").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.update_less)).performScrollTo().performClick()
        rule.onNodeWithText("Four").assertDoesNotExist()
        rule.onNodeWithText(str(R.string.update_auto)).performScrollTo().performClick()
        assertFalse(auto)
    }

    @Test fun verification_sans_action_installation() {
        rule.setCalm {
            UpdatePage(UpdateUiState(available = release, verifying = true), false, 0L, {}, {}, {}, {})
        }
        rule.onNodeWithText(str(R.string.update_verify)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.update_install)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.home_update_confirm)).assertDoesNotExist()
    }

    @Test fun erreur_reessayable() {
        var attempts = 0
        rule.setCalm {
            UpdatePage(UpdateUiState(message = "Offline"), null, 0L, {}, {}, {}, { attempts++ })
        }
        rule.onNodeWithText("Offline").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.update_retry)).performScrollTo().performClick()
        assertEquals(1, attempts)
    }

    @Test fun resume_markdown() {
        assertEquals(listOf("Flow et file", "Paroles"),
            releaseHighlights("# Version\n- **Flow** et [file](https://example.org)\n<!-- hidden -->\n* Paroles"))
        assertTrue(releaseHighlights("  ").isEmpty())
    }

    @Test fun integrite_du_telechargement() {
        val pinned = release.copy(digest = "a".repeat(64))
        assertTrue(pinned.matches(1000, "A".repeat(64)))
        assertFalse(pinned.matches(1000, "b".repeat(64)))
        assertFalse(pinned.matches(999, "a".repeat(64)))
        assertFalse(release.matches(0, ""))
        assertFalse(release.matches(1000, ""))
    }
}
