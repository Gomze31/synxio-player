package fr.synxio.player.ui.screens.library

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.produceState
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.SearchField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.design.ConfirmSheet

/**
 * Page Titres : lecture / aléatoire, puis tous les titres triés. Un appui long ouvre la
 * sélection multiple (lire, à la suite, file, playlist, favoris, supprimer).
 */
@Composable
internal fun SongsPage(
    state: LibraryState, actions: LibraryActions, modifier: Modifier,
    jump: Boolean, dismissJump: () -> Unit,
) {
    val list = rememberLazyListState()
    val songs = state.songs
    // Dans l'ordre où l'on a coché (un Set Kotlin le conserve) : c'est cet ordre qu'on retrouve
    // dans la playlist ou la file, pas celui du tri.
    var selected by rememberSaveable { mutableStateOf<Set<Long>>(emptySet()) }
    val selectionMode = selected.isNotEmpty()
    val selectedSongs = remember(selected, songs) {
        if (selected.isEmpty()) emptyList() else {
            val byId = songs.associateBy { it.id }
            selected.mapNotNull { byId[it] }
        }
    }
    BackHandler(enabled = selectionMode) { selected = emptySet() }

    when {
        state.isLoading -> LoadingList(modifier)
        songs.isEmpty() -> EmptyState(
            title = stringResource(R.string.library_songs_empty_title),
            message = stringResource(R.string.library_songs_empty_subtitle),
            icon = Icons.Rounded.LibraryMusic,
            actionLabel = stringResource(R.string.library_action_rescan),
            onAction = actions.onRescan,
            modifier = modifier,
        )
        else -> Column(modifier) {
            if (selectionMode) {
                SelectionBar(
                    count = selected.size,
                    allSelected = selected.size == songs.size,
                    onClear = { selected = emptySet() },
                    onSelectAll = { selected = songs.map { it.id }.toSet() },
                    onAction = { act ->
                        act(selectedSongs)
                        selected = emptySet()
                    },
                    actions = actions,
                )
            }
            if (jump) SongIndex(songs, dismissJump) { index ->
                list.requestScrollToItem(index + if (selectionMode) 0 else 1)
                dismissJump()
            }
            LazyColumn(Modifier.weight(1f).testTag(LIBRARY_LIST_TAG), state = list, contentPadding = PaddingValues(bottom = Space.xxl)) {
                if (!selectionMode) {
                    playShuffleItem(songs.size, { actions.onPlay(songs) }, { actions.onShuffle(songs) })
                }
                items(songs, key = { it.id }, contentType = { "song" }) { song ->
                    val isSelected = song.id in selected
                    SongLine(
                        song = song,
                        isCurrent = song.id == state.currentSongId,
                        selectionMode = selectionMode,
                        isSelected = isSelected,
                        onClick = {
                            if (selectionMode) selected = if (isSelected) selected - song.id else selected + song.id
                            else actions.onPlaySong(song, songs)
                        },
                        onLongClick = { selected = selected + song.id },
                        onQuickAdd = if (state.quickPlaylist) ({ actions.onQuickAdd(song) }) else null,
                        onChoosePlaylist = { actions.onAddToPlaylist(listOf(song)) },
                        onMenu = { actions.onSongMenu(song) },
                    )
                }
            }
        }
    }
}

/** Evenly spaced positions reflect the current sort, including date and duration. */
@Composable
private fun SongIndex(songs: List<Song>, dismiss: () -> Unit, jump: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.trim()
    val anchors = remember(songs) {
        val stride = (songs.size / 20).coerceAtLeast(1)
        ((songs.indices step stride).toList() + songs.lastIndex).distinct()
    }
    val matches by androidx.compose.runtime.key(songs, term) {
        produceState<List<Int>?>(if (term.isEmpty()) anchors else null) {
            if (term.isNotEmpty()) value = withContext(Dispatchers.Default) {
                songs.indices.filter { index ->
                    if (index % 256 == 0) ensureActive()
                    val song = songs[index]
                    song.title.contains(term, true) || song.displayArtist.contains(term, true) ||
                        song.displayAlbum.contains(term, true)
                }
            }
        }
    }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.aurora_jump)) {
        SearchField(query, { query = it }, stringResource(R.string.home_search_placeholder),
            stringResource(R.string.home_search_field_description))
        val indices = matches
        when {
            indices == null -> LoadingList(Modifier.weight(1f))
            indices.isEmpty() -> EmptyState(title = stringResource(R.string.home_search_none_title))
            else -> LazyColumn(Modifier.weight(1f, fill = false)) {
                items(indices, key = { it }) { index ->
                    val song = songs[index]
                    TrackRow(title = song.title, subtitle = song.displayArtist, artworkModel = song.artworkUri,
                        duration = (index + 1).toString(), onClick = { jump(index) })
                }
            }
        }
    }
}

@Composable
private fun SongLine(
    song: Song,
    isCurrent: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickAdd: (() -> Unit)?,
    onChoosePlaylist: () -> Unit,
    onMenu: () -> Unit,
) {
    val c = CalmTheme.colors
    val selectionState = stringResource(if (isSelected) R.string.common_state_selected else R.string.common_state_not_selected)
    TrackRow(
        title = song.title,
        subtitle = song.displayArtist,
        artworkModel = song.artworkUri,
        isCurrent = isCurrent,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier
            .then(if (isSelected) Modifier.background(c.surfaceSunken) else Modifier)
            .then(if (selectionMode) Modifier.semantics { stateDescription = selectionState } else Modifier),
        // En sélection, la case remplace le menu : le geste n'aurait rien fait.
        trailing = {
            if (selectionMode) SelectionMark(isSelected) else Row {
                if (onQuickAdd != null) {
                    IconAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.pick_quick_song, song.title), onQuickAdd,
                        onLongClick = onChoosePlaylist,
                        onLongClickLabel = stringResource(R.string.aurora_choose_list),
                    )
                }
                OptionsButton(song.title, onMenu)
            }
        },
    )
}

/** Case décorative : l'état est annoncé par la ligne. */
@Composable
private fun SelectionMark(selected: Boolean) {
    val c = CalmTheme.colors
    Icon(
        if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (selected) c.accent else c.inkFaint,
        modifier = Modifier.padding(horizontal = Space.m).size(24.dp),
    )
}

/** Barre de la sélection multiple : compteur, tout / aucun, puis les actions groupées. */
@Composable
private fun SelectionBar(
    count: Int,
    allSelected: Boolean,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onAction: ((List<Song>) -> Unit) -> Unit,
    actions: LibraryActions,
) {
    val c = CalmTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().background(c.surfaceRaised).padding(horizontal = Space.s, vertical = Space.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.Rounded.Close, stringResource(R.string.library_selection_cancel), onClear)
            Text(
                pluralStringResource(R.plurals.library_selection_count, count, count),
                style = CalmTheme.type.bodyStrong.tabular(),
                color = c.ink,
                modifier = Modifier.weight(1f),
            )
            CalmTextButton(
                stringResource(if (allSelected) R.string.library_selection_none else R.string.library_selection_all),
                if (allSelected) onClear else onSelectAll,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            IconAction(Icons.Rounded.PlayArrow, stringResource(R.string.library_selection_play), { onAction(actions.onPlay) })
            IconAction(Icons.Rounded.SkipNext, stringResource(R.string.song_sheet_play_next), { onAction(actions.onPlayNext) })
            IconAction(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.song_sheet_add_to_queue), { onAction(actions.onAddToQueue) })
            IconAction(Icons.Rounded.Edit, stringResource(R.string.batch_title), { onAction(actions.onBulkEdit) })
            // Les titres cochés partent dans la feuille « Ajouter à une playlist » ; la sélection est vidée aussitôt.
            IconAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.song_sheet_add_to_playlist), { onAction(actions.onAddToPlaylist) })
            IconAction(Icons.Rounded.Favorite, stringResource(R.string.library_selection_toggle_favorites), { onAction(actions.onToggleFavorites) })
            IconAction(Icons.Rounded.Delete, stringResource(R.string.song_sheet_delete_from_device), {
                // Android 11+ confirme lui-même (corbeille système).
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) onAction(actions.onDeleteSongs) else confirmDelete = true
            })
        }
    }
    if (confirmDelete) {
        ConfirmSheet(
            title = pluralStringResource(R.plurals.library_selection_delete_title, count, count),
            message = stringResource(R.string.library_selection_delete_message),
            confirmLabel = stringResource(R.string.common_action_delete),
            destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onAction(actions.onDeleteSongs)
            },
        )
    }
}
