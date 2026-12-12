package fr.synxio.player.ui.design

import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArtworkTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun artwork_sans_modele_affiche_le_repli_a_la_taille_demandee() {
        rule.setCalm { Artwork(model = null, size = 48.dp, contentDescription = "Pochette") }
        rule.onNodeWithContentDescription("Pochette")
            .assertIsDisplayed().assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun artwork_avec_modele_se_compose_sans_planter() {
        rule.setCalm { Artwork(model = "https://invalid.test/a.jpg", size = 64.dp, contentDescription = "Pochette") }
        rule.onNodeWithContentDescription("Pochette").assertIsDisplayed()
    }

    @Test
    fun mosaique_de_quatre_pochettes_tient_dans_la_taille_demandee() {
        rule.setCalm { ArtworkMosaic(models = listOf("a", "b", "c", "d"), size = 96.dp, contentDescription = "Mosaïque") }
        rule.onNodeWithContentDescription("Mosaïque")
            .assertIsDisplayed().assertWidthIsEqualTo(96.dp).assertHeightIsEqualTo(96.dp)
    }

    @Test
    fun mosaique_d_une_seule_pochette_retombe_sur_une_pochette() {
        rule.setCalm { ArtworkMosaic(models = listOf(null), size = 48.dp, contentDescription = "Seule") }
        rule.onNodeWithContentDescription("Seule").assertWidthIsEqualTo(48.dp)
    }
}
