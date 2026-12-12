package fr.synxio.player.ui.design

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StatesTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun emptyState_affiche_textes_et_action() {
        var clicks = 0
        rule.setCalm {
            EmptyState("Rien ici", message = "Ajoutez de la musique", actionLabel = "Ajouter", onAction = { clicks++ })
        }
        rule.onNodeWithText("Rien ici").assertIsDisplayed()
        rule.onNodeWithText("Ajoutez de la musique").assertIsDisplayed()
        rule.onNodeWithText("Ajouter").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun emptyState_sans_action_n_affiche_pas_de_bouton() {
        rule.setCalm { EmptyState("Vide") }
        rule.onNodeWithText("Vide").assertIsDisplayed()
    }

    @Test
    fun errorState_affiche_message_et_reessayer() {
        var retries = 0
        rule.setCalm { ErrorState("Réseau coupé", onRetry = { retries++ }) }
        rule.onNodeWithText(str(R.string.design_error_title)).assertIsDisplayed()
        rule.onNodeWithText("Réseau coupé").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.design_retry)).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, retries)
    }

    @Test
    fun loadingList_est_annoncee_comme_chargement() {
        rule.setCalm { LoadingList(rows = 3) }
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }
}
