package fr.synxio.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PushPin
import fr.synxio.player.ui.design.IconAction
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.ArtworkMosaic
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.MenuRow
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun List<Long>.toggle(id: Long) = if (id in this) this - id else this + id

@Composable
private fun ChoiceMark(checked: Boolean) {
    Icon(
        if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        contentDescription = null,
        tint = if (checked) CalmTheme.colors.accent else CalmTheme.colors.inkMuted,
    )
}

@Composable
private fun Modifier.choiceModifier(checked: Boolean) = this
    .background(if (checked) CalmTheme.colors.surfaceSunken else androidx.compose.ui.graphics.Color.Transparent)
    .semantics { selected = checked }

@Composable
private fun ConfirmSelection(count: Int, confirm: () -> Unit) {
    PrimaryButton(
        stringResource(R.string.pick_done, count), confirm,
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
        enabled = count > 0,
    )
}

@Composable
private fun NoMatches() {
    Text(stringResource(R.string.pick_none), Modifier.padding(Space.screen),
        style = CalmTheme.type.body, color = CalmTheme.colors.inkMuted)
}

@Composable
internal fun PlaylistDestinations(
    playlists: List<Playlist>,
    songs: List<Song>,
    query: String,
    change: (String) -> Unit,
    create: () -> Unit,
    dismiss: () -> Unit,
    select: (Playlist) -> Unit,
    batch: (List<Long>) -> Unit,
    pinned: Set<Long>,
    onPin: (Long) -> Unit,
) {
    var multiple by rememberSaveable { mutableStateOf(false) }
    var selectedIds by rememberSaveable { mutableStateOf(listOf<Long>()) }
    val ids = remember(songs) { songs.mapTo(hashSetOf()) { it.id } }
    val counts by produceState(emptyMap<Long, Int>(), playlists, ids) {
        value = withContext(Dispatchers.Default) {
            playlists.associate { list ->
                list.id to list.songs.asSequence().map { it.id }.filter { it in ids }.distinct().count()
            }
        }
    }
    val visible = remember(playlists, query, pinned) {
        val key = query.trim().normalizeForSearch()
        playlists.filter { it.name.normalizeForSearch().contains(key) }.sortedWith(compareByDescending<Playlist> { it.id in pinned }.thenByDescending { it.updatedAt })
    }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.song_sheet_add_to_playlist)) {
        val focus = LocalFocusManager.current
        if (playlists.isNotEmpty()) {
            val label = stringResource(R.string.pick_lists)
            SearchField(query, change, label, label, onSearch = { focus.clearFocus() })
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            if (playlists.size > 1 || multiple) item {
                ChipRow {
                    CalmChip(stringResource(R.string.pick_single), !multiple, { multiple = false })
                    CalmChip(stringResource(R.string.pick_many), multiple, { multiple = true })
                }
            }
            if (!multiple) item {
                MenuRow(Icons.Rounded.Add, stringResource(R.string.playlist_sheet_new_ellipsis), onClick = create)
            }
            if (visible.isEmpty() && query.isNotBlank()) item { NoMatches() }
            items(visible, key = { it.id }) { list ->
                val present = counts[list.id] ?: 0
                val checked = list.id in selectedIds
                TrackRow(
                    title = list.name,
                    subtitle = when {
                        present == 0 -> "${songsCount(list.songCount)} · ${list.durationMs.asDuration()}"
                        present == ids.size -> stringResource(R.string.pick_present)
                        else -> stringResource(R.string.pick_partial, present, ids.size)
                    },
                    modifier = if (multiple) Modifier.choiceModifier(checked) else Modifier,
                    onClick = {
                        if (multiple) selectedIds = selectedIds.toggle(list.id)
                        else { select(list); dismiss() }
                    },
                    leading = { ArtworkMosaic(list.artworkUris, 48.dp) },
                    trailing = {
                        if (multiple) ChoiceMark(checked)
                        else {
                            val pin = list.id in pinned
                            IconAction(
                                Icons.Rounded.PushPin,
                                stringResource(if (pin) R.string.aurora_unpin else R.string.aurora_pin, list.name),
                                { onPin(list.id) },
                                tint = if (pin) CalmTheme.colors.accent else CalmTheme.colors.inkMuted,
                            )
                        }
                    },
                )
            }
        }
        if (multiple) ConfirmSelection(selectedIds.size) { batch(selectedIds); dismiss() }
    }
}

@Composable
internal fun TrackPicker(playlist: Playlist, songs: List<Song>, dismiss: () -> Unit, add: (List<Song>) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedIds by rememberSaveable { mutableStateOf(listOf<Long>()) }
    val available by produceState<Map<Long, Song>?>(null, songs, playlist.songs) {
        value = withContext(Dispatchers.Default) {
            val existing = playlist.songs.mapTo(hashSetOf()) { it.id }
            songs.filterNot { it.id in existing }.associateBy { it.id }
        }
    }
    val candidates = available.orEmpty()
    val all = remember(candidates) { candidates.values.toList() }
    // Ne construire l’index que si l’utilisateur commence à chercher.
    val results = if (query.isBlank()) all else {
        val index by produceState(emptyList<Pair<Song, String>>(), all) {
            value = withContext(Dispatchers.Default) {
                all.map { it to "${it.title} ${it.artist} ${it.album}".normalizeForSearch() }
            }
        }
        val matches by produceState<List<Song>?>(null, index, query) {
            value = withContext(Dispatchers.Default) {
                val terms = query.normalizeForSearch().split(' ').filter(String::isNotBlank)
                index.filter { (_, text) -> terms.all { it in text } }.map { it.first }
            }
        }
        matches
    }
    val chosen = remember(selectedIds, candidates) { selectedIds.mapNotNull(candidates::get) }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.pick_tracks)) {
        val focus = LocalFocusManager.current
        val label = stringResource(R.string.pick_find)
        SearchField(query, { query = it }, label, label, onSearch = { focus.clearFocus() })
        LazyColumn(Modifier.weight(1f, fill = false)) {
            if (available == null || results == null) item {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else if (results.isEmpty()) item {
                if (songs.isNotEmpty() && candidates.isEmpty()) {
                    Text(stringResource(R.string.pick_all_present), Modifier.padding(Space.screen), color = CalmTheme.colors.inkMuted)
                } else NoMatches()
            }
            items(results.orEmpty(), key = { it.id }) { song ->
                val checked = song.id in selectedIds
                TrackRow(
                    song.title, "${song.displayArtist} · ${song.displayAlbum}",
                    onClick = { selectedIds = selectedIds.toggle(song.id) },
                    modifier = Modifier.choiceModifier(checked), artworkModel = song.artworkUri,
                    trailing = { ChoiceMark(checked) },
                )
            }
        }
        ConfirmSelection(chosen.size) { add(chosen) }
    }
}
