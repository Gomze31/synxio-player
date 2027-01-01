package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.EpisodeState
import fr.synxio.player.data.model.statusText
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Fluid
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

internal enum class Shelf(val label: Int) {
    ALL(R.string.shelf_all), STARTED(R.string.shelf_started), NEW(R.string.shelf_new), DONE(R.string.shelf_done)
}

internal fun LibraryBook.shelf() = when {
    progress?.finished == true -> Shelf.DONE
    progress?.started == true -> Shelf.STARTED
    else -> Shelf.NEW
}

@Composable
private fun BookList(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    var shelf by rememberSaveable { mutableStateOf(Shelf.ALL) }
    val books = remember(state.books, shelf) {
        when (shelf) {
            Shelf.ALL -> state.books
            Shelf.STARTED -> state.books.filter { it.shelf() == shelf }.sortedByDescending { it.progress?.lastPlayedSec }
            else -> state.books.filter { it.shelf() == shelf }
        }
    }
    val featured = remember(books) {
        books.filter { it.shelf() == Shelf.STARTED }.maxByOrNull { it.progress?.lastPlayedSec ?: 0L }
    }
    val rest = remember(books, featured) { books.filterNot { it.path == featured?.path } }
    val episodes = remember(state.podcasts) { state.podcasts.map { it.song } }
    LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
        if (state.books.isNotEmpty()) item(key = "shelves") {
            ChipRow {
                Shelf.entries.forEach { option ->
                    CalmChip(stringResource(option.label), shelf == option, { shelf = option })
                }
            }
        }
        val series = actions.onSeries
        if (series != null && state.books.isNotEmpty()) item(key = "series") {
            fr.synxio.player.ui.design.SecondaryButton(
                stringResource(R.string.series_title), series, Modifier.fillMaxWidth().padding(horizontal = Space.screen),
            )
        }
        if (books.isEmpty() && state.books.isNotEmpty()) item {
            Text(stringResource(R.string.shelf_empty), Modifier.padding(Space.screen),
                style = CalmTheme.type.body, color = CalmTheme.colors.inkMuted)
        }
        if (featured != null) item(key = "featured-${featured.path}") {
            val playing = state.isPlaying && featured.chapters.any { it.id == state.currentSongId }
            ResumeBook(featured, playing, actions)
        }
        items(rest, key = { "book-${it.path}" }, contentType = { "book" }) { book ->
            val progress = book.progress
            val chapters = progress?.chapterCount ?: book.chapters.size
            val current = book.chapters.any { it.id == state.currentSongId }
            val playing = current && state.isPlaying
            val label = when {
                playing -> R.string.shelf_pause
                current || book.shelf() == Shelf.STARTED -> R.string.shelf_resume
                else -> R.string.shelf_start
            }
            TrackRow(
                title = book.name,
                subtitle = book.progress?.statusText()?.resolve()
                    ?: "${pluralStringResource(R.plurals.book_chapters_count, chapters, chapters)} · ${longDuration(book.durationMs)}",
                artworkModel = book.chapters.firstOrNull()?.artworkUri,
                isCurrent = current,
                onClick = { actions.onOpenFolder(book.path) },
                trailing = {
                    IconAction(
                        if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(label, book.name), { actions.onPlayBook(book) }, tint = CalmTheme.colors.accent,
                    )
                },
            )
            if (progress != null && progress.started && !progress.finished) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.xs),
                    color = CalmTheme.colors.accent, trackColor = CalmTheme.colors.hairline,
                )
            }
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

@Composable
private fun ResumeBook(book: LibraryBook, playing: Boolean, actions: LibraryActions) {
    val progress = book.progress ?: return
    val c = CalmTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m)
            .clip(Fluid.Dock).background(Fluid.mixVeil(c))
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.home_book_open)) {
                actions.onOpenFolder(book.path)
            }
            .padding(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Artwork(book.chapters.firstOrNull()?.artworkUri, 72.dp, seed = book.chapters.firstOrNull()?.title.orEmpty())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(stringResource(if (playing) R.string.home_now_playing else R.string.home_book_title),
                    style = CalmTheme.type.caption, color = c.accent)
                Text(book.name, style = CalmTheme.type.bodyStrong, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(progress.statusText()?.resolve().orEmpty(), style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
            }
            IconAction(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                stringResource(if (playing) R.string.shelf_pause else R.string.shelf_resume, book.name),
                { actions.onPlayBook(book) }, Modifier.background(c.accent, CircleShape), tint = c.onAccent,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            LinearProgressIndicator(
                progress = { progress.fraction }, modifier = Modifier.weight(1f),
                color = c.accent, trackColor = c.hairline,
            )
            Text(stringResource(R.string.library_book_percent, progress.percent),
                style = CalmTheme.type.label.tabular(), color = c.ink)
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
