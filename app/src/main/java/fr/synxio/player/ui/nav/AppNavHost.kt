package fr.synxio.player.ui.nav

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import fr.synxio.player.R
import fr.synxio.player.data.repo.SmartPlaylistId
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
import fr.synxio.player.ui.screens.RulePlaylistEditorScreen
import fr.synxio.player.ui.screens.SearchScreen
import fr.synxio.player.ui.screens.SettingsScreen
import fr.synxio.player.ui.screens.SongListScreen
import fr.synxio.player.ui.screens.StatsScreen
import fr.synxio.player.ui.screens.StatsTab
import fr.synxio.player.ui.screens.TagEditorScreen
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map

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

        screen(TopLevel.RADIOS.route) {
            fr.synxio.player.ui.screens.RadiosScreen(
                viewModel = viewModel,
            )
        }

        screen(TopLevel.SETTINGS.route) {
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

        screen(Routes.GENRE) { entry ->
            val name = entry.arguments?.getString("genreName")?.let(Routes::decode).orEmpty()
            // Bibliothèque observée : après une restauration de processus ou une édition de tags,
            // l'écran se remplit ou se met à jour au lieu de rester sur un instantané vide.
            val library by viewModel.library.collectAsStateWithLifecycle()
            val genre = remember(library, name) { viewModel.genreByName(name) }
            SongListScreen(
                viewModel = viewModel,
                title = name,
                subtitle = stringResource(R.string.home_detail_genre),
                eyebrow = stringResource(R.string.home_detail_genre),
                songs = genre?.songs.orEmpty(),
                artworkModel = genre?.artworkUris?.firstOrNull(),
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.FOLDER) { entry ->
            val path = entry.arguments?.getString("folderPath")?.let(Routes::decode).orEmpty()
            val library by viewModel.library.collectAsStateWithLifecycle()
            val folder = remember(library, path) { viewModel.folderByPath(path) }
            val songs = folder?.songs.orEmpty()
            // Un dossier de livre audio est un livre : on y montre où en est l'écoute, et
            // le bouton principal reprend au chapitre en cours plutôt qu'au premier.
            val isBook = songs.isNotEmpty() && songs.all { it.isAudiobook }
            val bookProgress by viewModel.bookProgress.collectAsStateWithLifecycle()
            val progress = if (isBook) bookProgress[path] else null
            val resumable = progress != null && progress.started && !progress.finished
            val bookFallbackLabel = stringResource(R.string.home_detail_book_fallback)
            SongListScreen(
                viewModel = viewModel,
                title = folder?.name ?: stringResource(R.string.home_detail_folder),
                subtitle = path,
                eyebrow = stringResource(if (isBook) R.string.home_label_audiobook else R.string.home_detail_folder),
                songs = songs,
                artworkModel = songs.firstOrNull()?.artworkUri,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
                showTrackNumbers = isBook,
                playLabel = stringResource(if (resumable) R.string.home_action_resume else R.string.common_action_play),
                onPlay = if (isBook) ({ viewModel.resumeBook(songs) }) else null,
                topBarActions = {
                    if (isBook) {
                        val finished = progress?.finished == true
                        IconButton(
                            onClick = {
                                viewModel.setPlayed(songs, played = !finished, label = folder?.name ?: bookFallbackLabel)
                            },
                        ) {
                            Icon(
                                if (finished) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
                                contentDescription = stringResource(
                                    if (finished) R.string.home_book_mark_unplayed else R.string.home_book_mark_played
                                ),
                            )
                        }
                    }
                },
                headerExtras = {
                    if (isBook) fr.synxio.player.ui.screens.BookHeaderExtras(viewModel, songs, progress)
                },
            )
        }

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

        screen(Routes.SMART) { entry ->
            // L'identifiant vient de l'URL : une valeur inconnue (raccourci obsolète,
            // lien restauré) ne doit pas faire planter la navigation.
            val id = entry.arguments?.getString("smartId")
                ?.let { name -> SmartPlaylistId.entries.firstOrNull { it.name == name } }
            val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
            val smart = remember(smartPlaylists, id) { smartPlaylists.firstOrNull { it.id == id } }
            SongListScreen(
                viewModel = viewModel,
                title = smart?.title?.resolve() ?: stringResource(R.string.home_smart_fallback_title),
                subtitle = smart?.description?.resolve() ?: stringResource(R.string.home_smart_fallback_subtitle),
                eyebrow = stringResource(R.string.home_section_for_you),
                songs = smart?.songs.orEmpty(),
                artworkModel = smart?.artworkUris?.firstOrNull(),
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
            )
        }

        screen(
            route = Routes.RULE,
            arguments = listOf(navArgument("ruleId") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("ruleId") ?: -1L
            val rulePlaylists by viewModel.rulePlaylists.collectAsStateWithLifecycle()
            val rule = rulePlaylists.firstOrNull { it.id == id }
            var menuExpanded by remember { mutableStateOf(false) }
            var deleting by remember { mutableStateOf(false) }

            SongListScreen(
                viewModel = viewModel,
                title = rule?.name ?: stringResource(R.string.home_rule_fallback_title),
                subtitle = stringResource(R.string.home_rule_playlist),
                eyebrow = stringResource(R.string.home_rule_playlist),
                songs = rule?.songs.orEmpty(),
                artworkModel = rule?.songs?.distinctBy { it.albumId }?.take(4)?.map { it.artworkUri },
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                topBarActions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.home_rule_options))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_action_edit)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.go(Routes.ruleEditor(id))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_action_delete)) },
                                onClick = {
                                    menuExpanded = false
                                    deleting = true
                                },
                            )
                        }
                    }
                },
            )

            if (deleting && rule != null) {
                AlertDialog(
                    onDismissRequest = { deleting = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = { Text(stringResource(R.string.home_rule_delete_title), style = MaterialTheme.typography.headlineSmall) },
                    text = { Text(stringResource(R.string.home_rule_delete_message, rule.name)) },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.deleteRulePlaylist(rule)
                            deleting = false
                            navController.popBackStack()
                        }) { Text(stringResource(R.string.common_action_delete), color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.common_action_cancel)) }
                    },
                )
            }
        }

        screen(
            route = Routes.RULE_EDITOR,
            arguments = listOf(
                navArgument("ruleId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("draft") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val id = entry.arguments?.getLong("ruleId") ?: -1L
            val draft = remember(entry) { Routes.decodeRuleDraft(entry.arguments?.getString("draft")) }
            RulePlaylistEditorScreen(
                ruleId = id,
                onBack = { navController.back() },
                draft = draft,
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
