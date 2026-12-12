package fr.synxio.player.ui.nav

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import fr.synxio.player.ui.components.LocalNavAnimatedScope
import fr.synxio.player.ui.screens.AboutScreen
import fr.synxio.player.ui.screens.AdvancedSearchScreen
import fr.synxio.player.ui.screens.AlarmsScreen
import fr.synxio.player.ui.screens.AlbumDetailScreen
import fr.synxio.player.ui.screens.ArtistDetailScreen
import fr.synxio.player.ui.screens.AudiobooksScreen
import fr.synxio.player.ui.screens.BackupScreen
import fr.synxio.player.ui.screens.DuplicatesScreen
import fr.synxio.player.ui.screens.EqualizerScreen
import fr.synxio.player.ui.screens.HistoryScreen
import fr.synxio.player.ui.screens.HomeScreen
import fr.synxio.player.ui.screens.LibraryScreen
import fr.synxio.player.ui.screens.NaturalPlaylistScreen
import fr.synxio.player.ui.screens.PlaylistDetailScreen
import fr.synxio.player.ui.screens.RecapScreen
import fr.synxio.player.ui.screens.RecentsScreen
import fr.synxio.player.ui.screens.RepairScreen
import fr.synxio.player.ui.screens.SearchScreen
import fr.synxio.player.ui.screens.SettingsScreen
import fr.synxio.player.ui.screens.StatsScreen
import fr.synxio.player.ui.screens.StatsTab
import fr.synxio.player.ui.screens.TagEditorScreen
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.screens.you.YouEntry
import fr.synxio.player.ui.screens.you.YouRoute
import fr.synxio.player.ui.viewmodel.AppViewModel

/**
 * `composable` qui fournit aussi sa portée d'animation aux éléments partagés
 * ([LocalNavAnimatedScope]) : une pochette posée avec `sharedNavElement` voyage alors
 * d'un écran à l'autre sans que l'écran ait à connaître la navigation.
 */
internal fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable(route = route, arguments = arguments) { entry ->
    CompositionLocalProvider(LocalNavAnimatedScope provides this) { content(entry) }
}

@Composable
internal fun AppNavHost(
    navController: NavHostController,
    viewModel: AppViewModel,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val topLevelRoutes = remember { TopLevel.entries.map { it.route }.toSet() }
    fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch() =
        initialState.destination.route in topLevelRoutes && targetState.destination.route in topLevelRoutes

    // Deux gestes de navigation, deux mouvements :
    //  - entre onglets, un fondu enchaîné (« fade through ») : pas de direction, ce sont
    //    des lieux voisins ;
    //  - vers un détail, un glissement court sur l'axe horizontal (« shared axis ») qui
    //    dit « j'avance », et l'inverse au retour.
    // Le défaut de Navigation était un fondu de 700 ms, deux fois plus lent que le reste.
    NavHost(
        navController = navController,
        startDestination = TopLevel.HOME.route,
        modifier = modifier,
        enterTransition = {
            when {
                reduceMotion -> fadeIn(Motion.enter(Motion.SHORT))
                isTabSwitch() -> fadeIn(Motion.enter()) + scaleIn(Motion.enter(), initialScale = 0.97f)
                else -> fadeIn(Motion.enter()) + slideInHorizontally(Motion.enter()) { it / 10 }
            }
        },
        exitTransition = {
            when {
                reduceMotion || isTabSwitch() -> fadeOut(Motion.exit())
                else -> fadeOut(Motion.exit()) + slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { -it / 20 }
            }
        },
        popEnterTransition = {
            when {
                reduceMotion -> fadeIn(Motion.enter(Motion.SHORT))
                isTabSwitch() -> fadeIn(Motion.enter())
                else -> fadeIn(Motion.enter()) + slideInHorizontally(Motion.enter()) { -it / 20 }
            }
        },
        popExitTransition = {
            when {
                reduceMotion || isTabSwitch() -> fadeOut(Motion.exit())
                else -> fadeOut(Motion.exit()) + slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { it / 10 }
            }
        },
    ) {
        screen(TopLevel.HOME.route) {
            HomeScreen(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenPlayer = onOpenPlayer,
                // Comme un appui sur l'onglet : sans ces options, « Tout voir » empilait une
                // seconde bibliothèque par-dessus celle de la barre de navigation.
                onSeeAll = { navController.navigateToTopLevel(TopLevel.LIBRARY.route) },
                onSeeRecents = { navController.go(Routes.RECENTS) },
                onOpenSmartPlaylist = { navController.go(Routes.smart(it)) },
                onOpenBook = { navController.go(Routes.folder(it)) },
                onOpenInsights = { navController.go(Routes.stats(StatsTab.INSIGHTS)) },
                onOpenRun = { navController.go(Routes.RUN_MODE) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
                onOpenSettings = { navController.go(Routes.SETTINGS) },
            )
        }

        screen(TopLevel.LIBRARY.route) {
            LibraryScreen(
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
                onOpenAudiobooks = { navController.go(Routes.AUDIOBOOKS) },
                onOpenRadios = { navController.go(Routes.RADIOS) },
                onOpenRun = { navController.go(Routes.RUN_MODE) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
            )
        }

        screen(Routes.NATURAL) {
            NaturalPlaylistScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onSave = { name, rules -> navController.go(Routes.ruleEditorDraft(name, rules)) },
            )
        }

        screen(Routes.AUDIOBOOKS) {
            AudiobooksScreen(
                viewModel = viewModel,
                onOpenFolder = { navController.go(Routes.folder(it)) },
                onBack = { navController.back() },
            )
        }

        screen(TopLevel.SEARCH.route) {
            SearchScreen(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenGenre = { navController.go(Routes.genre(it)) },
                onNavigateToDownload = { navController.go(Routes.DOWNLOAD) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
            )
        }

        screen(TopLevel.YOU.route) {
            YouRoute(onOpen = { entry -> navController.go(entry.route()) })
        }

        // Routes secondaires depuis la 7.0 : la barre reste visible, une barre Calme avec
        // retour les coiffe (provisoire, voir SecondaryRoute).
        screen(Routes.RADIOS) {
            SecondaryRoute(title = stringResource(R.string.nav_radios), onBack = { navController.back() }) {
                fr.synxio.player.ui.screens.RadiosScreen(viewModel = viewModel)
            }
        }

        screen(Routes.SETTINGS) {
            SecondaryRoute(title = stringResource(R.string.nav_settings), onBack = { navController.back() }) {
            SettingsScreen(
                viewModel = viewModel,
                onOpenEqualizer = { navController.go(Routes.EQUALIZER) },
                onOpenRepair = { navController.go(Routes.REPAIR) },
                onOpenDuplicates = { navController.go(Routes.DUPLICATES) },
                onNavigateToStats = { navController.go(Routes.stats()) },
                onNavigateToHistory = { navController.go(Routes.HISTORY) },
                onNavigateToBackup = { navController.go(Routes.BACKUP) },
                onNavigateToAbout = { navController.go(Routes.ABOUT) },
                onNavigateToAdvancedSearch = { navController.go(Routes.ADVANCED_SEARCH) },
                onOpenAlarms = { navController.go(Routes.ALARMS) },
            )
            }
        }

        screen(Routes.ALBUM) { entry ->
            val id = entry.arguments?.getString("albumId")?.toLongOrNull()
            AlbumDetailScreen(
                viewModel = viewModel,
                albumId = id,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.ARTIST) { entry ->
            val name = entry.arguments?.getString("artistName")?.let(Routes::decode).orEmpty()
            ArtistDetailScreen(
                viewModel = viewModel,
                artistName = name,
                onBack = { navController.back() },
                onOpenAlbum = { navController.go(Routes.album(it)) },
            )
        }

        // Genres, dossiers, playlists intelligentes et à règles : LibraryDestinations.kt.
        libraryDetailDestinations(navController, viewModel)

        screen(Routes.PLAYLIST) { entry ->
            val id = entry.arguments?.getString("playlistId")?.toLongOrNull() ?: -1L
            PlaylistDetailScreen(
                viewModel = viewModel,
                playlistId = id,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.EQUALIZER) {
            EqualizerScreen(onBack = { navController.back() })
        }

        screen(Routes.REPAIR) {
            RepairScreen(onBack = { navController.back() })
        }

        screen(Routes.DUPLICATES) {
            DuplicatesScreen(onBack = { navController.back() })
        }

        screen(Routes.RECENTS) {
            RecentsScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.DRIVE_MODE) {
            fr.synxio.player.ui.screens.DriveModeScreen(
                viewModel = viewModel,
                onExit = { navController.back() }
            )
        }

        screen(Routes.RUN_MODE) {
            fr.synxio.player.ui.screens.RunScreen(
                viewModel = viewModel,
                onExit = { navController.back() }
            )
        }

        screen(Routes.PARTY_MODE) {
            fr.synxio.player.ui.screens.PartyScreen(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.TAGS) { entry ->
            val songId = entry.arguments?.getString("songId")?.toLongOrNull() ?: -1L
            TagEditorScreen(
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
            StatsScreen(
                viewModel = viewModel,
                initialTab = initialTab,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                // On reste sur l'écran : le mini-lecteur apparaît et l'on peut continuer à
                // parcourir. Le renvoyer en arrière coupait l'utilisateur dans son élan.
                onPlaySong = { songs, index -> viewModel.play(songs, index) },
                onOpenRecap = { navController.go(Routes.RECAP) },
            )
        }

        screen(Routes.ALARMS) {
            AlarmsScreen(onBack = { navController.back() })
        }

        screen(Routes.RECAP) {
            RecapScreen(
                onBack = { navController.back() },
                onPlay = { viewModel.play(it) },
            )
        }

        screen(Routes.HISTORY) {
            HistoryScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                // On reste sur l'écran : le mini-lecteur apparaît et l'on peut continuer à
                // parcourir. Le renvoyer en arrière coupait l'utilisateur dans son élan.
                onPlaySong = { songs, index -> viewModel.play(songs, index) }
            )
        }

        screen(Routes.BACKUP) {
            BackupScreen(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.ABOUT) {
            AboutScreen(
                onBack = { navController.back() }
            )
        }

        screen(Routes.ADVANCED_SEARCH) {
            AdvancedSearchScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onPlaySong = { songs, index -> viewModel.play(songs, index) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) }
            )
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
