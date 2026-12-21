package fr.synxio.player.ui.screens.settings

import androidx.compose.material3.Text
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
class PrivacySettingsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun sauvegarde_historique_caches_a_propos_et_mises_a_jour() {
        val opened = mutableListOf<String>()
        rule.setCalm {
            PrivacySettingsScreen(
                PrivacySettingsState(versionName = "7.0.0", versionCode = 700),
                object : PrivacySettingsActions {
                    override fun openBackup() { opened += "backup" }
                    override fun openHistory() { opened += "history" }
                    override fun clearCaches() { opened += "caches" }
                    override fun openAbout() { opened += "about" }
                },
                updates = { Text("SECTION-MISES-A-JOUR") },
            )
        }
        rule.onNodeWithText(str(R.string.settings_page_privacy_title)).assertIsDisplayed()
        rule.onNodeWithText("SECTION-MISES-A-JOUR").performScrollTo().assertIsDisplayed()
        listOf(R.string.settings_backup_title, R.string.settings_history_title, R.string.settings_caches_title)
            .forEach { rule.onNodeWithText(str(it)).performScrollTo().performClick() }
        assertEquals(listOf("backup", "history"), opened)
        rule.onNodeWithText(str(R.string.settings_center_cache_confirm)).performClick()
        rule.onNodeWithText(str(R.string.settings_about_title)).performScrollTo().performClick()
        assertEquals(listOf("backup", "history", "caches", "about"), opened)
        rule.onNodeWithText(str(R.string.settings_about_subtitle, "7.0.0", 700)).performScrollTo().assertIsDisplayed()
    }
}
