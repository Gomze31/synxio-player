package fr.synxio.player.ui.nav

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TopLevelNavigationTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var nav: NavHostController

    private fun host() {
        rule.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = TopLevel.HOME.route) {
                TopLevel.entries.forEach { tab -> composable(tab.route) { Text(tab.route) } }
                composable(Routes.ALBUM) { Text("album") }
                composable(Routes.SETTINGS) { Text("settings") }
            }
        }
        rule.waitForIdle()
    }

    private fun route() = nav.currentBackStackEntry?.destination?.route
    private fun routes() = nav.currentBackStack.value.mapNotNull { it.destination.route }.filter { !it.startsWith("graph") && it != "null" }

    private fun ui(block: () -> Unit) {
        rule.runOnUiThread(block)
        rule.waitForIdle()
    }

    @Test
    fun toucher_l_onglet_actif_depuis_un_detail_revient_a_sa_racine() {
        host()
        ui { nav.selectTopLevel(TopLevel.LIBRARY, TopLevel.HOME) }
        ui { nav.navigate(Routes.album(1)) }
        assertEquals(Routes.ALBUM, route())
        ui { nav.selectTopLevel(TopLevel.LIBRARY, TopLevel.LIBRARY) }
        assertEquals("library", route())
        // La pile est vidée jusqu'à la racine de l'onglet : un retour ne rouvre pas l'album.
        assertEquals(false, routes().contains(Routes.ALBUM))
    }

    @Test
    fun toucher_l_onglet_actif_depuis_une_route_secondaire_revient_a_sa_racine() {
        host()
        ui { nav.selectTopLevel(TopLevel.YOU, TopLevel.HOME) }
        ui { nav.navigate(Routes.SETTINGS) }
        assertEquals(Routes.SETTINGS, route())
        ui { nav.selectTopLevel(TopLevel.YOU, TopLevel.YOU) }
        assertEquals("you", route())
    }

    @Test
    fun toucher_l_onglet_actif_a_la_racine_ne_change_rien() {
        host()
        ui { nav.selectTopLevel(TopLevel.HOME, TopLevel.HOME) }
        assertEquals("home", route())
    }

    @Test
    fun changer_d_onglet_garde_l_etat_de_l_autre() {
        host()
        ui { nav.selectTopLevel(TopLevel.LIBRARY, TopLevel.HOME) }
        ui { nav.navigate(Routes.album(1)) }
        ui { nav.selectTopLevel(TopLevel.SEARCH, TopLevel.LIBRARY) }
        assertEquals("search", route())
        ui { nav.selectTopLevel(TopLevel.LIBRARY, TopLevel.SEARCH) }
        assertEquals(Routes.ALBUM, route())
    }
}
