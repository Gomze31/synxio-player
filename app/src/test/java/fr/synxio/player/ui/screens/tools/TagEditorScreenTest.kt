package fr.synxio.player.ui.screens.tools

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.data.repo.MetadataMatch
import fr.synxio.player.data.repo.TagEdit
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.TagEditorUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class TagEditorScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val track = song(id = 7, title = "Aube", path = "/music/rips/aube.mp3")
    private val loaded = TagEditorUiState(loading = false, song = track, edit = TagEdit(title = "Aube", artist = "Alice", year = "1999"))

    private fun render(state: TagEditorUiState, actions: TagEditorActions = TagEditorActions(), rating: Int = 0) {
        rule.setCalm { TagEditorScreen(state, rating, actions) }
    }

    @Test
    fun champs_numeriques_valides_ou_signales() {
        assertNull(tagNumberError("", allowSlash = false))
        assertNull(tagNumberError("1999", allowSlash = false))
        assertEquals(R.string.tools_tageditor_error_number, tagNumberError("19a9", allowSlash = false))
        assertNull(tagNumberError("3/12", allowSlash = true))
        assertEquals(R.string.tools_tageditor_error_number_slash, tagNumberError("3/", allowSlash = true))
        assertEquals(R.string.tools_tageditor_error_number, tagNumberError("3/12", allowSlash = false))
    }

    @Test
    fun charge_montre_le_fichier_et_ses_tags() {
        render(loaded)
        rule.onNodeWithText("aube.mp3").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.tools_tageditor_notice)).assertIsDisplayed()
        rule.onNodeWithText("Alice").assertIsDisplayed()
    }

    @Test
    fun chargement_puis_titre_introuvable() {
        render(TagEditorUiState(loading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertExists()
    }

    @Test
    fun titre_introuvable_est_un_etat_vide() {
        render(TagEditorUiState(loading = false))
        rule.onNodeWithText(str(R.string.tools_tageditor_song_not_found)).assertIsDisplayed()
    }

    @Test
    fun annee_invalide_bloque_l_enregistrement() {
        var saved = 0
        render(loaded.copy(edit = loaded.edit.copy(year = "19a9")), TagEditorActions(onSave = { saved++ }))
        rule.onNodeWithText(str(R.string.tools_tageditor_error_number)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        assertEquals(0, saved)
        rule.onNodeWithText(str(R.string.tools_tageditor_error_form)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun enregistrer_et_chercher_en_ligne() {
        val calls = mutableListOf<String>()
        render(loaded, TagEditorActions(onSave = { calls += "save" }, onSearchOnline = { calls += "search" }))
        rule.onNodeWithText(str(R.string.tools_tageditor_search_action)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        assertEquals(listOf("search", "save"), calls)
    }

    @Test
    fun enregistrement_en_cours_ne_relance_rien() {
        var saved = 0
        render(loaded.copy(saving = true), TagEditorActions(onSave = { saved++ }))
        rule.onNodeWithText(str(R.string.tools_tageditor_saving)).performClick()
        assertEquals(0, saved)
    }

    @Test
    fun correspondance_choisie_appliquee_avec_pochette() {
        val match = MetadataMatch("Aube", "Alice", "Lever", albumId = 3, durationSec = 181, artworkUrl = null, durationDeltaSec = 1)
        var applied: Pair<MetadataMatch, Boolean>? = null
        render(loaded.copy(matches = listOf(match)), TagEditorActions(onApplyMatch = { m, art -> applied = m to art }))
        rule.onNodeWithText(str(R.string.tools_tageditor_matches_title)).assertIsDisplayed()
        rule.onNodeWithText("Alice · Lever").performClick()
        assertEquals(match to true, applied)
    }
}
