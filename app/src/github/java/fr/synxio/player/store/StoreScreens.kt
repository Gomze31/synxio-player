package fr.synxio.player.store

import androidx.lifecycle.ViewModelStoreOwner
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import fr.synxio.player.ui.nav.Routes
import fr.synxio.player.ui.components.LocalNavAnimatedScope
import fr.synxio.player.ui.screens.DownloadScreen
import fr.synxio.player.ui.screens.StartupUpdateDialogs
import fr.synxio.player.ui.screens.tools.TrimScreen
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.DownloadViewModel
import fr.synxio.player.ui.viewmodel.TrimViewModel

/**
 * Écrans de la saveur github : téléchargement yt-dlp, découpe et mises à jour GitHub.
 *
 * Même nom qualifié et mêmes signatures que la version play (vide) : `main` n'atteint ces
 * écrans que par cet objet.
 */
object StoreScreens {

    /** Ajoute au graphe les routes propres à la saveur : téléchargement et découpe. */
    fun NavGraphBuilder.storeDestinations(navController: NavController, viewModel: AppViewModel) {
        composable(Routes.DOWNLOAD) {
            CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                DownloadScreen(
                    viewModel = activityViewModel<DownloadViewModel>(),
                    onMessage = viewModel::showMessage,
                    onLibraryChanged = { viewModel.rescan() },
                    onBack = { navController.back() },
                )
            }
        }

        composable(Routes.TRIM) { entry ->
            CompositionLocalProvider(LocalNavAnimatedScope provides this) {
                val songId = entry.arguments?.getString("songId")?.toLongOrNull() ?: -1L
                val library by viewModel.library.collectAsStateWithLifecycle()
                val song = library.songs.find { it.id == songId }
                val trimViewModel = activityViewModel<TrimViewModel>()
                if (song != null) {
                    TrimScreen(
                        song = song,
                        onTrim = { startMs, endMs ->
                            trimViewModel.trimSong(song, startMs, endMs, viewModel::showMessage) { viewModel.rescan() }
                        },
                        onBack = { navController.back() },
                    )
                } else {
                    // Naviguer hors composition : un popBackStack direct ici serait rejoué
                    // à chaque recomposition.
                    LaunchedEffect(Unit) { navController.back() }
                }
            }
        }
    }

    /** Vérification de mise à jour au démarrage, avec ses dialogues. */
    @Composable
    fun StartupUpdateCheck(snackbarHost: SnackbarHostState) {
        StartupUpdateDialogs(snackbarHost)
    }

    /** Section « Mises à jour » des réglages (Système & à propos). */
    @Composable
    fun UpdateSettingsSection(onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
        fr.synxio.player.ui.screens.UpdateSettingsSection(onMessage = onMessage, modifier = modifier)
    }

    /**
     * ViewModel rattaché à l'activité et non à l'entrée de navigation : un téléchargement ou
     * une découpe en cours survit à la fermeture de son écran, comme dans `AppViewModel`.
     */
    @Composable
    private inline fun <reified VM : androidx.lifecycle.ViewModel> activityViewModel(): VM =
        hiltViewModel<VM>(viewModelStoreOwner = LocalActivity.current as ViewModelStoreOwner)

    /** Retour gardé : deux appuis rapides ne vident pas la pile (voir `SynxioRoot`). */
    private fun NavController.back() {
        if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) popBackStack()
    }
}
