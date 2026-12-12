package fr.synxio.player.ui.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SearchFieldTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun champ_vide_montre_le_placeholder_sans_bouton_d_effacement() {
        rule.setCalm { SearchField("", {}, placeholder = "Titre, artiste", label = "Chercher", clearLabel = "Effacer") }
        rule.onNodeWithText("Titre, artiste").assertIsDisplayed()
        rule.onNodeWithContentDescription("Effacer").assertDoesNotExistCompat()
    }

    @Test
    fun saisie_remonte_le_texte_et_le_champ_fait_48dp() {
        val typed = mutableListOf<String>()
        rule.setCalm { SearchField("", { typed += it }, placeholder = "p", label = "Chercher") }
        rule.onRoot().assertHeightIsAtLeast(48.dp)
        rule.onNode(hasSetTextAction()).performTextInput("jazz")
        assertEquals(listOf("jazz"), typed)
    }

    @Test
    fun bouton_effacer_vide_le_champ() {
        var text by mutableStateOf("rock")
        rule.setCalm { SearchField(text, { text = it }, placeholder = "p", label = "Chercher", clearLabel = "Effacer") }
        rule.onNodeWithContentDescription("Effacer").performClick()
        assertEquals("", text)
    }

    @Test
    fun touche_rechercher_du_clavier_declenche_onSearch() {
        var searches = 0
        rule.setCalm { SearchField("rock", {}, placeholder = "p", label = "Chercher", onSearch = { searches++ }) }
        rule.onNode(hasSetTextAction()).performImeAction()
        assertEquals(1, searches)
    }

    @Test
    fun le_champ_est_nomme_pour_les_lecteurs_d_ecran() {
        rule.setCalm { SearchField("", {}, placeholder = "p", label = "Chercher dans la bibliothèque") }
        rule.onNodeWithContentDescription("Chercher dans la bibliothèque").assertIsDisplayed()
    }

    @Test
    fun toucher_le_conteneur_donne_le_focus_au_champ() {
        rule.setCalm { SearchField("", {}, placeholder = "Titre, artiste", label = "Chercher") }
        // Dans la marge de gauche (sous la loupe) : le champ de texte n'y reçoit pas le geste.
        rule.onRoot().performTouchInput { click(Offset(46.dp.toPx(), 24.dp.toPx())) }
        rule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun effacer_redonne_le_focus_au_champ() {
        var text by mutableStateOf("rock")
        rule.setCalm { SearchField(text, { text = it }, placeholder = "p", label = "Chercher", clearLabel = "Effacer") }
        rule.onNodeWithContentDescription("Effacer").performClick()
        rule.onNode(hasSetTextAction()).assertIsFocused()
    }
}
