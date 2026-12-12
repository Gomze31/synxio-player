package fr.synxio.player.ui.screens.library

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import fr.synxio.player.data.model.LibraryTab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** La puce affichée suit le choix en cours, mais la valeur persistée (Réglages compris) gagne. */
@RunWith(RobolectricTestRunner::class)
class LibraryChipChoiceTest {
    @get:Rule
    val rule = createComposeRule()

    private var lastChip by mutableStateOf<String?>("SONGS")
    private var shown by mutableStateOf(true)
    private lateinit var choice: LibraryChipChoice

    private fun render() {
        rule.setContent {
            if (shown) {
                choice = rememberLibraryChipChoice(lastChip, LibraryTab.SONGS)
                Text("puce ${choice.chip.name}")
            }
        }
    }

    @Test
    fun le_choix_s_affiche_tout_de_suite() {
        render()
        rule.runOnIdle { choice.pick(LibraryChip.ALBUMS) }
        rule.onNodeWithText("puce ALBUMS").assertExists()
    }

    @Test
    fun un_changement_des_reglages_l_emporte_sur_le_choix_en_cours() {
        render()
        rule.runOnIdle { choice.pick(LibraryChip.ALBUMS) }
        // Réglages : onglet par défaut Radios (réécrit library_last_chip).
        rule.runOnIdle { lastChip = "RADIOS" }
        rule.onNodeWithText("puce RADIOS").assertExists()
    }

    @Test
    fun au_retour_la_valeur_persistee_est_relue() {
        render()
        rule.runOnIdle {
            choice.pick(LibraryChip.ALBUMS)
            lastChip = "ALBUMS"
        }
        // Départ vers les Réglages, qui fixent l'onglet par défaut sur Genres, puis retour.
        rule.runOnIdle { shown = false }
        rule.runOnIdle { lastChip = "GENRES" }
        rule.runOnIdle { shown = true }
        rule.onNodeWithText("puce GENRES").assertExists()
    }
}
