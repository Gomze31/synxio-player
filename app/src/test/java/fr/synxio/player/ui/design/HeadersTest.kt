package fr.synxio.player.ui.design

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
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
class HeadersTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun destinationHeader_affiche_titre_et_actions() {
        var clicks = 0
        rule.setCalm {
            DestinationHeader("Accueil") {
                IconAction(Icons.Rounded.Search, "Recherche", onClick = { clicks++ })
            }
        }
        rule.onNodeWithText("Accueil").assertIsDisplayed()
        rule.onNodeWithContentDescription("Recherche").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun detailHeader_affiche_les_textes_et_relaie_les_trois_actions() {
        val calls = mutableListOf<String>()
        rule.setCalm {
            DetailHeader(
                title = "Album X", subtitle = "Artiste Y", artworkModel = null,
                onPlay = { calls += "play" }, onShuffle = { calls += "shuffle" }, onMore = { calls += "more" },
            )
        }
        rule.onNodeWithText("Album X").assertIsDisplayed()
        rule.onNodeWithText("Artiste Y").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.design_play)).performClick()
        rule.onNodeWithText(str(R.string.design_shuffle)).performClick()
        rule.onNodeWithContentDescription(str(R.string.design_more)).performClick()
        assertEquals(listOf("play", "shuffle", "more"), calls)
    }

    @Test
    fun topBar_retour_decrit_et_declenche() {
        var back = 0
        rule.setCalm { CalmTopBar("Détail", onBack = { back++ }) }
        rule.onNodeWithText("Détail").assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        assertEquals(1, back)
    }

    @Test
    fun topBar_sans_retour_n_affiche_pas_la_fleche() {
        rule.setCalm { CalmTopBar("Seul", onBack = null) }
        rule.onNodeWithContentDescription(str(R.string.design_back)).assertDoesNotExistCompat()
    }

    @Test
    fun sectionHeader_tout_voir_est_cliquable() {
        var seeAll = 0
        rule.setCalm { SectionHeader("Récents", onSeeAll = { seeAll++ }) }
        rule.onNodeWithText("Récents").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.design_see_all)).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, seeAll)
    }

    @Test
    fun sectionHeader_sans_lien_n_affiche_pas_tout_voir() {
        rule.setCalm { SectionHeader("Récents") }
        rule.onNodeWithText(str(R.string.design_see_all)).assertDoesNotExistCompat()
    }
    @Test
    fun detailHeader_affiche_la_meta_et_rend_le_sous_titre_cliquable() {
        var opened = 0
        rule.setCalm {
            DetailHeader(
                title = "Album X", subtitle = "Artiste Y", artworkModel = null,
                onPlay = {}, onShuffle = {}, onMore = {},
                meta = "2001 · 12 titres",
                onSubtitleClick = { opened++ },
                subtitleClickLabel = "Voir l'artiste",
            )
        }
        rule.onNodeWithText("2001 · 12 titres").assertIsDisplayed()
        rule.onNodeWithText("Artiste Y").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun detailHeader_libelle_de_lecture_personnalise_et_mosaique() {
        var played = 0
        rule.setCalm {
            DetailHeader(
                title = "Livre", subtitle = null, artworkModel = listOf("a", "b", "c", "d"),
                onPlay = { played++ }, onShuffle = {}, onMore = {},
                playLabel = "Reprendre",
            )
        }
        rule.onNodeWithText("Reprendre").performClick()
        assertEquals(1, played)
        rule.onNodeWithText(str(R.string.design_play)).assertDoesNotExistCompat()
    }
}
