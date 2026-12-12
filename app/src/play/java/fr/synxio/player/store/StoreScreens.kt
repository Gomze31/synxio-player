package fr.synxio.player.store

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import fr.synxio.player.ui.viewmodel.AppViewModel

/**
 * Saveur Play Store : ni téléchargement yt-dlp, ni découpe FFmpeg, ni mise à jour hors du
 * Play Store. Mêmes signatures que la version github ; tout est vide.
 */
object StoreScreens {

    /** Aucune route propre à la saveur. */
    @Suppress("UnusedReceiverParameter", "UNUSED_PARAMETER")
    fun NavGraphBuilder.storeDestinations(navController: NavController, viewModel: AppViewModel) {}

    /** Les mises à jour passent par le Play Store. */
    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun StartupUpdateCheck(snackbarHost: SnackbarHostState) {}

    /** Pas de section « Mises à jour » dans les réglages. */
    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun UpdateSettingsSection(onMessage: (String) -> Unit, modifier: Modifier = Modifier) {}
}
