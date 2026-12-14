package fr.synxio.player.ui.screens.tools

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
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class AboutScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val github = AboutState(versionName = "7.0.0", repo = "owner/app", selfUpdate = true, logBytes = 2048, crashCount = 0)

    private fun render(state: AboutState, actions: AboutActions = AboutActions()) {
        rule.setCalm { AboutScreen(state, actions) }
    }

    @Test
    fun licences_locales_sans_depot_et_selon_la_variante() {
        val opened = mutableListOf<String>()
        render(github.copy(repo = ""), AboutActions(onOpenUrl = { opened += it }))
        rule.onNodeWithText(str(R.string.legal_title)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.legal_tagger)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("jaudiotagger-2.3.15.zip").performScrollTo().assertIsDisplayed()
        val gpl = rule.onNodeWithText(str(R.string.legal_gpl))
        if (fr.synxio.player.BuildConfig.STORE == "github") gpl.performScrollTo().assertIsDisplayed()
        else gpl.assertDoesNotExist()
        rule.onNodeWithText(str(R.string.legal_lgpl)).performScrollTo().performClick()
        rule.waitUntil(10_000) {
            rule.onAllNodes(androidx.compose.ui.test.hasText("GNU LESSER GENERAL PUBLIC LICENSE", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun textes_et_archives_dans_les_assets() {
        val assets = org.robolectric.RuntimeEnvironment.getApplication().assets
        val files = assets.list("licenses").orEmpty().toSet()
        val complete = fr.synxio.player.BuildConfig.STORE == "github"
        assertEquals(complete, "GPL-3.0.txt" in files)
        assertEquals(complete, "youtubedl-android-0.18.1.zip" in files)
        assertEquals(true, "jaudiotagger-2.3.15.zip" in files)
        val native = setOf(LegalText.GPL, LegalText.LAME, LegalText.OPENSSL, LegalText.ZLIB, LegalText.RUNTIME)
        native.forEach { assertEquals(complete, it.file in files) }
        LegalText.entries.filter { complete || it !in native }.forEach {
            assertEquals(true, it.read(assets).isNotBlank())
        }
        assertEquals(true, LegalText.LGPL.read(assets).contains("Version 2.1, February 1999"))
        if (complete) assertEquals(true, LegalText.GPL.read(assets).contains("Version 3, 29 June 2007"))
    }

    @Test
    fun liens_selon_la_distribution() {
        assertEquals(
            listOf(AboutLink.SOURCE, AboutLink.LICENSE, AboutLink.RELEASE_NOTES, AboutLink.LYRICS),
            aboutLinks(repo = "owner/app", selfUpdate = true).map { it.kind },
        )
        // Play : aucune mention des mises à jour GitHub.
        assertEquals(
            listOf(AboutLink.SOURCE, AboutLink.LICENSE, AboutLink.LYRICS),
            aboutLinks(repo = "owner/app", selfUpdate = false).map { it.kind },
        )
        assertEquals(listOf(AboutLink.LYRICS), aboutLinks(repo = " ", selfUpdate = true).map { it.kind })
        assertEquals("https://github.com/owner/app/blob/main/LICENSE", aboutLinks("owner/app", true)[1].url)
    }

    @Test
    fun version_licence_et_liens() {
        val opened = mutableListOf<String>()
        render(github, AboutActions(onOpenUrl = { opened += it }))
        rule.onNodeWithText(str(R.string.onboarding_about_version, "7.0.0")).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.onboarding_about_license_title)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.onboarding_about_release_notes_title)).performScrollTo().assertIsDisplayed()
        assertEquals(listOf("https://github.com/owner/app/blob/main/LICENSE"), opened)
    }

    @Test
    fun saveur_play_sans_notes_de_version() {
        render(github.copy(selfUpdate = false))
        rule.onNodeWithText(str(R.string.onboarding_about_release_notes_title)).assertDoesNotExist()
        rule.onNodeWithText(str(R.string.onboarding_about_source_title)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun diagnostic_exporte_ou_efface_apres_confirmation() {
        val calls = mutableListOf<String>()
        render(github, AboutActions(onExportDiagnostic = { calls += "export" }, onClearDiagnostic = { calls += "clear" }))
        rule.onNodeWithText(str(R.string.onboarding_about_clear_row_text)).performScrollTo().performClick()
        assertEquals(emptyList<String>(), calls)
        rule.onNodeWithText(str(R.string.onboarding_about_clear_action)).performClick()
        rule.onNodeWithText(str(R.string.onboarding_about_export_row_text)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.onboarding_about_export_action)).performClick()
        assertEquals(listOf("clear", "export"), calls)
    }
}
