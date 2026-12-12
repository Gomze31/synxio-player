package fr.synxio.player.ui.design

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DialogsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun menuRow_affiche_libelle_sous_titre_et_clique() {
        var clicks = 0
        rule.setCalm { MenuRow(Icons.Rounded.Edit, "Renommer", subtitle = "Changer le nom", onClick = { clicks++ }) }
        rule.onNodeWithText("Changer le nom").assertIsDisplayed()
        rule.onNodeWithText("Renommer").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun menuRow_desactivee_ne_reagit_pas() {
        var clicks = 0
        rule.setCalm { MenuRow(Icons.Rounded.Delete, "Supprimer", destructive = true, enabled = false, onClick = { clicks++ }) }
        rule.onNodeWithText("Supprimer").assertIsNotEnabled().performClick()
        assertEquals(0, clicks)
    }

    @Test
    fun nameSheet_refuse_un_nom_vide_puis_valide_le_nom_saisi() {
        val confirmed = mutableListOf<String>()
        rule.setCalm {
            NameSheet(title = "Renommer", confirmLabel = "Valider", initialName = "Mix", onDismiss = {}, onConfirm = { confirmed += it })
        }
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNodeWithText("Valider").performClick()
        rule.onNodeWithText(str(R.string.library_playlist_name_required)).assertIsDisplayed()
        assertEquals(emptyList<String>(), confirmed)
        rule.onNode(hasSetTextAction()).performTextInput("  Soir  ")
        rule.onNodeWithText("Valider").performClick()
        assertEquals(listOf("Soir"), confirmed)
    }

    @Test
    fun confirmSheet_annuler_et_confirmer() {
        val calls = mutableListOf<String>()
        rule.setCalm {
            ConfirmSheet(
                title = "Supprimer ?", message = "Définitif.", confirmLabel = "Supprimer",
                onDismiss = { calls += "cancel" }, onConfirm = { calls += "ok" },
            )
        }
        rule.waitForIdle()
        rule.onNodeWithText("Définitif.").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.common_action_cancel)).performClick()
        rule.onNodeWithText("Supprimer").performClick()
        assertEquals(listOf("cancel", "ok"), calls)
    }

    @Test
    fun optionsSheet_masque_les_options_desactivees_et_ferme_au_choix() {
        val calls = mutableListOf<String>()
        rule.setCalm {
            OptionsSheet(
                title = "Playlist",
                options = listOf(
                    SheetOption("Lire") { calls += "play" },
                    SheetOption("Exporter", enabled = false) { calls += "export" },
                ),
                onDismiss = { calls += "dismiss" },
            )
        }
        rule.waitForIdle()
        rule.onNodeWithText("Exporter").assertDoesNotExistCompat()
        rule.onNodeWithText("Lire").performClick()
        assertEquals(listOf("dismiss", "play"), calls)
    }
}
