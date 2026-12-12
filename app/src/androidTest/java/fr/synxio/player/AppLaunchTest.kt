package fr.synxio.player

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import fr.synxio.player.ui.nav.AppShellTags
import fr.synxio.player.ui.nav.TopLevel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Lancement réel de [MainActivity] sur appareil (spec 7.0, §6) : l'écran de Bienvenue ou la coquille
 * de navigation s'affiche, puis chacune des quatre destinations s'ouvre.
 *
 * L'autorisation de lire l'audio est accordée avant le lancement : l'écran attendu est donc la
 * coquille (Accueil). Si le système la refuse quand même, le second test échoue (la Bienvenue
 * n'est tolérée que par le premier).
 *
 * Se lance avec `connectedGithubDebugAndroidTest` (un appareil autorisé en ADB est requis).
 */
@RunWith(AndroidJUnit4::class)
class AppLaunchTest {

    @get:Rule(order = 0)
    val permissions: GrantPermissionRule = GrantPermissionRule.grant(*permissionsToGrant())

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun le_lancement_affiche_la_bienvenue_ou_la_barre_de_navigation() {
        waitForFirstScreen()
        assertTrue(
            "ni la coquille de navigation ni l'écran de Bienvenue n'est affiché",
            shellIsShown() || welcomeIsShown(),
        )
    }

    @Test
    fun les_quatre_destinations_s_ouvrent_l_une_apres_l_autre() {
        waitForFirstScreen()
        // Permission accordée par la règle : la Bienvenue ici est un échec, pas un cas à ignorer.
        assertTrue("Bienvenue affichée malgré l'autorisation audio accordée", shellIsShown())

        val nav = hasAnyAncestor(hasTestTag(AppShellTags.BAR) or hasTestTag(AppShellTags.RAIL))
        // Parcours dans l'ordre, puis retour à l'Accueil : chaque clic sélectionne sa destination
        // et affiche un élément propre à son écran (hors barre de navigation).
        (TopLevel.entries + TopLevel.HOME).forEach { destination ->
            val label = compose.activity.getString(destination.labelRes)
            val item = compose.onNode(hasText(label) and nav)
            item.performClick()
            compose.waitForIdle()
            item.assertIsSelected()
            val own = when (destination) {
                TopLevel.HOME -> hasContentDescription(compose.activity.getString(R.string.nav_settings))
                TopLevel.LIBRARY -> hasText(compose.activity.getString(R.string.library_header_title)) and !nav
                TopLevel.SEARCH -> hasText(compose.activity.getString(R.string.home_search_title)) and !nav
                TopLevel.YOU -> hasText(label) and !nav
            }
            compose.waitUntil(timeoutMillis = 5_000L) {
                compose.onAllNodes(own).fetchSemanticsNodes().isNotEmpty()
            }
        }
    }

    private fun waitForFirstScreen() {
        compose.waitUntil(timeoutMillis = FIRST_SCREEN_TIMEOUT_MS) { shellIsShown() || welcomeIsShown() }
    }

    private fun shellIsShown(): Boolean =
        compose.onAllNodesWithTag(AppShellTags.BAR).fetchSemanticsNodes().isNotEmpty() ||
            compose.onAllNodesWithTag(AppShellTags.RAIL).fetchSemanticsNodes().isNotEmpty()

    private fun welcomeIsShown(): Boolean {
        val allow = compose.activity.getString(R.string.welcome_allow)
        return compose.onAllNodesWithText(allow).fetchSemanticsNodes().isNotEmpty()
    }

    private companion object {
        const val FIRST_SCREEN_TIMEOUT_MS = 15_000L

        fun permissionsToGrant(): Array<String> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
    }
}
