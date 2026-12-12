package fr.synxio.player.ui.nav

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import fr.synxio.player.R
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.screens.RulePlaylistEditorScreen
import fr.synxio.player.ui.screens.SongListScreen
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.viewmodel.AppViewModel

/**
 * Détails de la bibliothèque sans écran dédié : genre, dossier (ou livre audio), playlist
 * intelligente, playlist à règles et son éditeur. Tous reposent sur `SongListScreen`.
 */
internal fun NavGraphBuilder.libraryDetailDestinations(navController: NavHostController, viewModel: AppViewModel) {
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
}
