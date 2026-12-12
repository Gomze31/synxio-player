package fr.synxio.player.ui.screens.you

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class YouScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private fun render(showDownload: Boolean, onOpen: (YouEntry) -> Unit = {}) {
        rule.setCalm { YouScreen(YouState(showDownload = showDownload), YouActions(onOpen = onOpen)) }
    }

    @Test
    fun affiche_le_titre_et_les_sections() {
        render(showDownload = true)
        rule.onNodeWithText(str(R.string.nav_you)).assertIsDisplayed()
        listOf(R.string.you_section_listening, R.string.you_section_modes, R.string.you_section_tools).forEach {
            rule.onNodeWithText(str(it)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun affiche_toutes_les_entrees_avec_telechargement() {
        render(showDownload = true)
        YouEntry.entries.forEach { entry ->
            rule.onNodeWithText(str(entry.titleRes)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun telechargement_masque_sans_la_fonction() {
        render(showDownload = false)
        rule.onNodeWithText(str(YouEntry.DOWNLOAD.titleRes)).assertDoesNotExist()
        YouEntry.entries.filter { it != YouEntry.DOWNLOAD }.forEach { entry ->
            rule.onNodeWithText(str(entry.titleRes)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun chaque_entree_transmet_son_identifiant() {
        val opened = mutableListOf<YouEntry>()
        render(showDownload = true) { opened += it }
        YouEntry.entries.forEach { entry ->
            rule.onNodeWithText(str(entry.titleRes)).performScrollTo().performClick()
        }
        assertEquals(YouEntry.entries.toList(), opened)
    }

    @Test
    fun reglages_et_a_propos_ferment_la_liste() {
        val last = YouEntry.entries.takeLast(2)
        assertEquals(listOf(YouEntry.SETTINGS, YouEntry.ABOUT), last)
        assertEquals(null, YouEntry.SETTINGS.section)
        assertEquals(null, YouEntry.ABOUT.section)
    }
}
