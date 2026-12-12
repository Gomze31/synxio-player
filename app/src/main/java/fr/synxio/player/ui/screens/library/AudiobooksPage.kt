package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.data.model.EpisodeState
import fr.synxio.player.data.model.statusText
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Page Livres audio : un livre par dossier déclaré (où l'on en est, ou chapitres et durée),
 * l'accès aux dossiers de livres, puis les podcasts et leur état d'écoute.
 */
@Composable
internal fun AudiobooksPage(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    val nothing = state.books.isEmpty() && state.podcasts.isEmpty()
    when {
        state.isLoading -> LoadingList(modifier)
        // Deux vides, deux remèdes : sans dossier déclaré il faut en choisir un ; avec des
        // dossiers mais rien dedans, vérifier leur contenu ou relancer le scan.
        nothing && !state.hasAudiobookFolders -> EmptyState(
            title = stringResource(R.string.library_audiobooks_empty_title),
            message = stringResource(R.string.library_audiobooks_empty_subtitle),
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            actionLabel = stringResource(R.string.library_audiobooks_pick_folder),
            onAction = actions.onManageAudiobookFolders,
            modifier = modifier,
        )
        nothing -> EmptyState(
            title = stringResource(R.string.library_audiobooks_empty_folders_title),
            message = stringResource(R.string.library_audiobooks_empty_folders_subtitle),
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            actionLabel = stringResource(R.string.library_action_rescan),
            onAction = actions.onRescan,
            modifier = modifier,
        )
        else -> BookList(state, actions, modifier)
    }
}

@Composable
private fun BookList(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    val episodes = state.podcasts.map { it.song }
    LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
        items(state.books, key = { "book-${it.path}" }, contentType = { "book" }) { book ->
            val chapters = book.chapters.size
            TrackRow(
                title = book.name,
                subtitle = book.progress?.statusText()?.resolve()
                    ?: "${pluralStringResource(R.plurals.book_chapters_count, chapters, chapters)} · ${longDuration(book.durationMs)}",
                artworkModel = book.chapters.firstOrNull()?.artworkUri,
                onClick = { actions.onOpenFolder(book.path) },
            )
        }
        item(key = "manage") {
            NavRow(Icons.Rounded.FolderOpen, stringResource(R.string.library_audiobooks_manage_folders), actions.onManageAudiobookFolders)
        }
        if (state.podcasts.isNotEmpty()) {
            item(key = "podcasts-title") { SectionHeader(stringResource(R.string.enum_librarytab_podcasts)) }
            items(state.podcasts, key = { "episode-${it.song.id}" }, contentType = { "episode" }) { episode ->
                TrackRow(
                    title = episode.song.title,
                    subtitle = episode.song.displayArtist,
                    artworkModel = episode.song.artworkUri,
                    isCurrent = episode.song.id == state.currentSongId,
                    onClick = { actions.onPlaySong(episode.song, episodes) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EpisodeBadge(episode)
                            OptionsButton(episode.song.title) { actions.onSongMenu(episode.song) }
                        }
                    },
                )
            }
        }
    }
}

/** Épisode lu : une coche ; entamé : le temps qu'il reste ; jamais écouté : rien. */
@Composable
private fun EpisodeBadge(episode: PodcastEpisode) {
    val c = CalmTheme.colors
    when (episode.state) {
        EpisodeState.PLAYED -> Icon(
            Icons.Rounded.Check,
            contentDescription = stringResource(R.string.library_episode_played),
            tint = c.accent,
            modifier = Modifier.padding(horizontal = Space.xs),
        )
        EpisodeState.IN_PROGRESS -> Text(
            stringResource(R.string.book_remaining, longDuration(episode.remainingMs)),
            style = CalmTheme.type.caption.tabular(),
            color = c.accent,
            maxLines = 1,
        )
        EpisodeState.NEW -> Unit
    }
}
