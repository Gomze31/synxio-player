package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.db.PlaylistSongEntity
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun RepairPlaylistSheet(viewModel: AppViewModel, rows: List<PlaylistSongEntity>, dismiss: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    val row = rows.firstOrNull { it.rowId == selected }
    val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    if (row == null) {
        CalmSheet(onDismiss = dismiss, title = stringResource(R.string.aurora_repair)) {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(rows, key = { it.rowId }) { entry ->
                    TrackRow(entry.songPath.substringAfterLast('/'), entry.songPath, { selected = entry.rowId })
                }
            }
        }
    } else {
        var query by rememberSaveable(row.rowId) { mutableStateOf("") }
        var chosen by remember(row.rowId) { mutableStateOf<Song?>(null) }
        val candidates by produceState<List<Song>?>(null, row, songs) {
            value = runCatching { viewModel.suggestions(row) }.getOrDefault(emptyList())
        }
        val matches = remember(songs, query, candidates) {
            val suggested = candidates.orEmpty()
            if (query.isBlank()) suggested else (suggested + songs).distinctBy { it.id }.filter {
                it.title.contains(query, true) || it.artist.contains(query, true) || it.fileName.contains(query, true)
            }
        }
        CalmSheet(onDismiss = { selected = null }, title = row.songPath.substringAfterLast('/')) {
            val label = stringResource(R.string.aurora_find_file)
            SearchField(query, { query = it }, label, label)
            if (candidates == null) LoadingList(rows = 2)
            else LazyColumn(Modifier.weight(1f, fill = false)) {
                if (matches.isEmpty()) item {
                    Text(stringResource(R.string.aurora_no_match), Modifier.padding(Space.screen),
                        color = CalmTheme.colors.inkMuted)
                }
                items(matches, key = { it.id }) { song ->
                    val reason = when {
                        song.path == row.songPath -> stringResource(R.string.aurora_same_path)
                        song in candidates.orEmpty() -> stringResource(R.string.aurora_fingerprint)
                        else -> song.displayArtist
                    }
                    TrackRow(song.title, "$reason · ${song.path}", { chosen = song }, artworkModel = song.artworkUri)
                }
            }
            CalmTextButton(stringResource(R.string.aurora_repair), { selected = null }, Modifier.fillMaxWidth())
        }
        chosen?.let { song ->
            ConfirmSheet(
                title = stringResource(R.string.aurora_repair),
                message = "${row.songPath}\n→ ${song.path}",
                confirmLabel = stringResource(R.string.common_action_save),
                destructive = false,
                onDismiss = { chosen = null },
                onConfirm = {
                    viewModel.repairTrack(row, song)
                    selected = null
                },
            )
        }
    }
}

@Composable
internal fun TripSheet(viewModel: AppViewModel, songs: List<Song>, dismiss: () -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(45) }
    var locked by rememberSaveable(songs.map { it.id }) { mutableStateOf(emptyList<Int>()) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val plan by produceState<fr.synxio.player.playback.TripPlan?>(null, songs, minutes, locked, settings) {
        value = null
        value = withContext(Dispatchers.Default) { viewModel.planTrip(songs, locked.toSet(), minutes) }
    }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.aurora_trip)) {
        SliderRow(
            title = stringResource(R.string.aurora_duration),
            value = minutes.toFloat(),
            valueLabel = "$minutes min",
            onValueChange = { minutes = it.toInt() },
            valueRange = 1f..180f,
            steps = 178,
        )
        ChipRow {
            listOf(15, 30, 45, 60).forEach { n -> CalmChip("$n min", n == minutes, { minutes = n }) }
        }
        val current = plan
        val summary = when {
            current == null -> stringResource(R.string.tools_backup_busy)
            !current.fits -> stringResource(if (locked.isEmpty()) R.string.aurora_no_fit else R.string.aurora_too_long)
            else -> androidx.compose.ui.res.pluralStringResource(R.plurals.aurora_trip_summary, current.songs.size, current.songs.size, current.durationMs.asDuration())
        }
        Text(summary, Modifier.padding(horizontal = Space.screen, vertical = Space.s), color = CalmTheme.colors.accent)
        LazyColumn(Modifier.weight(1f, fill = false)) {
            itemsIndexed(songs, key = { index, _ -> index }) { index, song ->
                val fixed = index in locked
                val included = index in current?.indices.orEmpty()
                TrackRow(
                    title = song.title,
                    subtitle = "${song.durationMs.asDuration()} · " + stringResource(
                        if (fixed) R.string.aurora_locked else if (included) R.string.aurora_included else R.string.aurora_out,
                    ),
                    onClick = {
                        if (song.durationMs > 0) locked = if (fixed) locked - index else locked + index
                    },
                    trailing = { IconBadge(if (fixed) Icons.Rounded.Lock else Icons.Rounded.LockOpen) },
                )
            }
        }
        PrimaryButton(stringResource(R.string.aurora_play_trip), {
            current?.takeIf { it.fits }?.let { viewModel.playTrip(it.songs); dismiss() }
        }, Modifier.fillMaxWidth().padding(Space.screen), enabled = current?.fits == true)
    }
}
