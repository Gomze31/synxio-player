package fr.synxio.player.ui.nav

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import fr.synxio.player.store.StoreScreens.storeDestinations
import fr.synxio.player.ui.screens.modes.AlarmsRoute
import fr.synxio.player.ui.screens.modes.DriveModeRoute
import fr.synxio.player.ui.screens.modes.NaturalPlaylistRoute
import fr.synxio.player.ui.screens.modes.PartyRoute
import fr.synxio.player.ui.screens.modes.RunRoute
import fr.synxio.player.ui.screens.detail.AlbumDetailRoute
import fr.synxio.player.ui.screens.detail.ArtistDetailRoute
import fr.synxio.player.ui.screens.detail.PlaylistDetailRoute
import fr.synxio.player.ui.screens.home.HomeRoute
import fr.synxio.player.ui.screens.library.LibraryRoute
import fr.synxio.player.ui.screens.library.RadiosRoute
import fr.synxio.player.ui.screens.search.AdvancedSearchRoute
import fr.synxio.player.ui.screens.search.SearchRoute
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.ui.screens.settings.SettingsHubRoute
import fr.synxio.player.ui.screens.settings.SettingsCenter
import fr.synxio.player.ui.screens.settings.SettingsNavigation
import fr.synxio.player.ui.screens.settings.SettingsPage
import fr.synxio.player.ui.screens.settings.SettingsPageRoute
import fr.synxio.player.ui.screens.listening.HistoryRoute
import fr.synxio.player.ui.screens.listening.RecapRoute
import fr.synxio.player.ui.screens.listening.RecentsRoute
import fr.synxio.player.ui.screens.listening.StatsRoute
import fr.synxio.player.ui.screens.listening.StatsTab
import fr.synxio.player.ui.screens.tools.AboutRoute
import fr.synxio.player.ui.screens.tools.BackupRoute
import fr.synxio.player.ui.screens.tools.DuplicatesRoute
import fr.synxio.player.ui.screens.tools.EqualizerRoute
import fr.synxio.player.ui.screens.tools.RepairRoute
import fr.synxio.player.ui.screens.tools.TagEditorRoute
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.screens.you.YouEntry
import fr.synxio.player.ui.screens.you.YouRoute
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Destination du graphe (alias court de `composable`, utilisé par toutes les routes). */
internal fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable(route = route, arguments = arguments, content = content)

@Composable
internal fun AppNavHost(
    navController: NavHostController,
    viewModel: AppViewModel,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = CalmTheme.reduceMotion
    val topLevelRoutes = remember { TopLevel.entries.map { it.route }.toSet() }
    fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch() =
        initialState.destination.route in topLevelRoutes && targetState.destination.route in topLevelRoutes

    // Deux gestes de navigation, deux mouvements (Calme, sans rebond) :
    //  - entre onglets, un fondu : pas de direction, ce sont des lieux voisins ;
    //  - vers un détail, un glissement court sur l'axe horizontal qui dit « j'avance », et
    //    l'inverse au retour. Sorties à 70 % de l'entrée.
    // « Réduire les animations » : un fondu bref, rien ne glisse.
    val enter = CalmMotion.STANDARD
    val exit = CalmMotion.exit(CalmMotion.STANDARD)
    NavHost(
        navController = navController,
        startDestination = TopLevel.HOME.route,
        modifier = modifier,
        enterTransition = {
            when {
                reduceMotion -> fadeIn(CalmMotion.fade(CalmMotion.QUICK))
                isTabSwitch() -> fadeIn(CalmMotion.fade(enter))
                else -> fadeIn(CalmMotion.fade(enter)) + slideInHorizontally(CalmMotion.spatial(enter)) { it / 10 }
            }
        },
        exitTransition = {
            when {
                reduceMotion -> fadeOut(CalmMotion.fade(CalmMotion.exit(CalmMotion.QUICK)))
                isTabSwitch() -> fadeOut(CalmMotion.fade(exit))
                else -> fadeOut(CalmMotion.fade(exit)) + slideOutHorizontally(CalmMotion.spatial(exit)) { -it / 20 }
            }
        },
        popEnterTransition = {
            when {
                reduceMotion -> fadeIn(CalmMotion.fade(CalmMotion.QUICK))
                isTabSwitch() -> fadeIn(CalmMotion.fade(enter))
                else -> fadeIn(CalmMotion.fade(enter)) + slideInHorizontally(CalmMotion.spatial(enter)) { -it / 20 }
            }
        },
        popExitTransition = {
            when {
                reduceMotion -> fadeOut(CalmMotion.fade(CalmMotion.exit(CalmMotion.QUICK)))
                isTabSwitch() -> fadeOut(CalmMotion.fade(exit))
                else -> fadeOut(CalmMotion.fade(exit)) + slideOutHorizontally(CalmMotion.spatial(exit)) { it / 10 }
            }
        },
    ) {
        screen(TopLevel.HOME.route) {
            HomeRoute(
                onSearch = { navController.selectTopLevel(TopLevel.SEARCH, TopLevel.HOME) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenPlaylist = { navController.go(Routes.playlist(it)) },
                viewModel = viewModel,
                onOpenPlayer = onOpenPlayer,
                onSeeRecents = { navController.go(Routes.RECENTS) },
                onOpenBook = { navController.go(Routes.folder(it)) },
                onOpenStats = { navController.go(Routes.stats(StatsTab.INSIGHTS)) },
                onOpenRun = { navController.go(Routes.RUN_MODE) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
                onOpenSettings = { navController.go(Routes.SETTINGS) },
            )
        }

        screen(TopLevel.LIBRARY.route) {
            LibraryRoute(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenGenre = { navController.go(Routes.genre(it)) },
                onOpenFolder = { navController.go(Routes.folder(it)) },
                onEditTags = { navController.go(Routes.tags(it)) },
                onOpenPlaylist = { navController.go(Routes.playlist(it)) },
                onOpenSmartPlaylist = { navController.go(Routes.smart(it)) },
                onOpenRulePlaylist = { navController.go(Routes.rule(it)) },
                onCreateRulePlaylist = { navController.go(Routes.ruleEditor()) },
                onEditRulePlaylist = { navController.go(Routes.ruleEditor(it)) },
                onOpenRun = { navController.go(Routes.RUN_MODE) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
            )
        }

        screen(Routes.NATURAL) {
            NaturalPlaylistRoute(
                viewModel = viewModel,
                onBack = { navController.back() },
                onSave = { name, rules -> navController.go(Routes.ruleEditorDraft(name, rules)) },
            )
        }

        screen(TopLevel.SEARCH.route) {
            SearchRoute(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenGenre = { navController.go(Routes.genre(it)) },
                onNavigateToDownload = { navController.go(Routes.DOWNLOAD) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
                onOpenAdvanced = { navController.go(Routes.ADVANCED_SEARCH) },
            )
        }

        screen(TopLevel.YOU.route) {
            YouRoute(onOpen = { entry -> navController.go(entry.route()) })
        }

        // Routes secondaires depuis la 7.0 : la barre reste visible, une barre Calme avec
        // retour les coiffe. Radios : la même page que la puce de la Bibliothèque, gardée pour
        // la compatibilité.
        screen(Routes.RADIOS) {
            SecondaryRoute(title = stringResource(R.string.nav_radios), onBack = { navController.back() }) {
                RadiosRoute(viewModel = viewModel, onOpenRun = { navController.go(Routes.RUN_MODE) })
            }
        }

        // Hub et pages des Réglages : chacun porte sa propre barre Calme (pas de SecondaryRoute,
        // qui doublait l'en-tête).
        screen(Routes.SETTINGS) {
            SettingsHubRoute(
                onBack = { navController.back() },
                onOpenDestination = { destination -> navController.go(Routes.settingsPage(destination.key)) },
                trackCount = viewModel.library.collectAsStateWithLifecycle().value.songs.size,
            )
        }

        screen(Routes.SETTINGS_PAGE) { entry ->
            val key = entry.arguments?.getString("page")
            val destination = SettingsCenter.fromKey(key)
            val page = destination?.page ?: SettingsPage.fromKey(key) ?: SettingsPage.PLAYBACK
            SettingsPageRoute(
                page = page,
                destination = destination,
                viewModel = viewModel,
                nav = SettingsNavigation(
                    onBack = { navController.back() },
                    onOpenEqualizer = { navController.go(Routes.EQUALIZER) },
                    onOpenRepair = { navController.go(Routes.REPAIR) },
                    onOpenDuplicates = { navController.go(Routes.DUPLICATES) },
                    onOpenAdvancedSearch = { navController.go(Routes.ADVANCED_SEARCH) },
                    onOpenStats = { navController.go(Routes.stats()) },
                    onOpenHistory = { navController.go(Routes.HISTORY) },
                    onOpenBackup = { navController.go(Routes.BACKUP) },
                    onOpenAbout = { navController.go(Routes.ABOUT) },
                    onOpenAlarms = { navController.go(Routes.ALARMS) },
                    onOpenDownloads = { navController.go(Routes.DOWNLOAD) },
                ),
            )
        }

        screen(Routes.ALBUM) { entry ->
            val id = entry.arguments?.getString("albumId")?.toLongOrNull()
            AlbumDetailRoute(viewModel, id, detailNav(navController))
        }

        screen(Routes.ARTIST) { entry ->
            val name = entry.arguments?.getString("artistName")?.let(Routes::decode).orEmpty()
            ArtistDetailRoute(viewModel, name, detailNav(navController))
        }

        // Genres, dossiers, playlists intelligentes et à règles : LibraryDestinations.kt.
        libraryDetailDestinations(navController, viewModel)

        screen(Routes.PLAYLIST) { entry ->
            val id = entry.arguments?.getString("playlistId")?.toLongOrNull() ?: -1L
            PlaylistDetailRoute(viewModel, id, detailNav(navController))
        }

        screen(Routes.EQUALIZER) {
            EqualizerRoute(onBack = { navController.back() })
        }

        screen(Routes.REPAIR) {
            RepairRoute(onBack = { navController.back() }, onMessage = viewModel::showMessage)
        }

        screen(Routes.DUPLICATES) {
            DuplicatesRoute(onBack = { navController.back() }, onMessage = viewModel::showMessage)
        }

        screen(Routes.RECENTS) {
            RecentsRoute(
                viewModel = viewModel,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.DRIVE_MODE) {
            DriveModeRoute(
                viewModel = viewModel,
                onExit = { navController.back() }
            )
        }

        screen(Routes.RUN_MODE) {
            RunRoute(
                viewModel = viewModel,
                onExit = { navController.back() }
            )
        }

        screen(Routes.PARTY_MODE) {
            PartyRoute(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.TAGS) { entry ->
            val songId = entry.arguments?.getString("songId")?.toLongOrNull() ?: -1L
            TagEditorRoute(
                songId = songId,
                onBack = { navController.back() },
                onMessage = viewModel::showMessage,
            )
        }

        // ========================================================================
        // NOUVELLES ROUTES
        // ========================================================================

        screen(
            route = Routes.STATS,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val initialTab = entry.arguments?.getString("tab")
                ?.let { name -> StatsTab.entries.firstOrNull { it.name == name } }
                ?: StatsTab.SUMMARY
            StatsRoute(
                viewModel = viewModel,
                initialTab = initialTab,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenRecap = { navController.go(Routes.RECAP) },
                onEditTags = { navController.go(Routes.tags(it)) },
                // On reste sur l'écran : le mini-lecteur apparaît et l'on peut continuer à
                // parcourir. Le renvoyer en arrière coupait l'utilisateur dans son élan.
                onPlaySong = { songs, index -> viewModel.play(songs, index) },
            )
        }

        screen(Routes.ALARMS) {
            AlarmsRoute(appViewModel = viewModel, onBack = { navController.back() })
        }

        screen(Routes.RECAP) {
            RecapRoute(
                onBack = { navController.back() },
                onPlay = { viewModel.play(it) },
            )
        }

        screen(Routes.HISTORY) {
            HistoryRoute(
                viewModel = viewModel,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onEditTags = { navController.go(Routes.tags(it)) },
                // On reste sur l'écran : le mini-lecteur apparaît et l'on peut continuer à
                // parcourir. Le renvoyer en arrière coupait l'utilisateur dans son élan.
                onPlaySong = { songs, index -> viewModel.play(songs, index) }
            )
        }

        screen(Routes.BACKUP) {
            BackupRoute(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.ABOUT) {
            AboutRoute(onBack = { navController.back() })
        }

        screen(Routes.ADVANCED_SEARCH) {
            SecondaryRoute(title = stringResource(R.string.home_advanced_title), onBack = { navController.back() }) {
                AdvancedSearchRoute(
                    viewModel = viewModel,
                    onPlaySong = { songs, index -> viewModel.play(songs, index) },
                    onOpenArtist = { navController.go(Routes.artist(it)) },
                    onOpenAlbum = { navController.go(Routes.album(it)) },
                )
            }
        }

        // Écrans propres à la saveur (github : téléchargement, découpe ; play : aucun).
        storeDestinations(navController, viewModel)
    }
}

/** Route ouverte par chaque entrée du hub « Toi ». */
private fun YouEntry.route(): String = when (this) {
    YouEntry.STATS -> Routes.stats()
    YouEntry.RECAP -> Routes.RECAP
    YouEntry.HISTORY -> Routes.HISTORY
    YouEntry.DRIVE -> Routes.DRIVE_MODE
    YouEntry.RUN -> Routes.RUN_MODE
    YouEntry.PARTY -> Routes.PARTY_MODE
    YouEntry.ALARMS -> Routes.ALARMS
    YouEntry.EQUALIZER -> Routes.EQUALIZER
    YouEntry.REPAIR -> Routes.REPAIR
    YouEntry.DUPLICATES -> Routes.DUPLICATES
    YouEntry.BACKUP -> Routes.BACKUP
    YouEntry.DOWNLOAD -> Routes.DOWNLOAD
    YouEntry.SETTINGS -> Routes.SETTINGS
    YouEntry.ABOUT -> Routes.ABOUT
}
