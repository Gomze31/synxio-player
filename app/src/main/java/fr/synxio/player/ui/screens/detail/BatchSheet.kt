package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.db.BatchMode
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.launch

@Composable
internal fun BatchSheet(viewModel: AppViewModel) {
    val initial by viewModel.bulkSelection.collectAsStateWithLifecycle()
    val start = initial ?: return
    val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val lists by viewModel.playlists.collectAsStateWithLifecycle()
    var selection by remember(start) { mutableStateOf(start) }
    var mode by remember { mutableStateOf(BatchMode.ADD) }
    var sources by remember { mutableStateOf(emptySet<Long>()) }
    var targets by remember { mutableStateOf(emptySet<Long>()) }
    var picking by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    val title = stringResource(R.string.batch_title)
    val button = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val error = stringResource(R.string.aurora_failed)
    val dismiss = { viewModel.bulkSelection.value = null }
    if (picking) {
        BatchTracks(songs, selection, { selection = it }) { picking = false }
        return
    }
    if (review) {
        val changes by produceState<Map<Long, fr.synxio.player.data.db.BatchChange>?>(null, selection, sources, targets) {
            value = viewModel.previewBatch(selection, sources, targets)
        }
        CalmSheet(onDismiss = { if (!busy) review = false }, title = title) {
            val current = changes
            if (current != null) {
                val changed = current.values.any { it.added + it.removed > 0 }
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(lists.filter { it.id in current }, key = { it.id }) { list ->
                        val change = current.getValue(list.id)
                        Text(list.name, Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                            style = CalmTheme.type.bodyStrong, color = CalmTheme.colors.ink)
                        Text(stringResource(R.string.batch_summary, change.added, change.removed, change.duplicates),
                            Modifier.padding(horizontal = Space.screen), color = CalmTheme.colors.inkMuted)
                    }
                }
                if (!changed) Text(stringResource(R.string.batch_no_change), Modifier.padding(Space.screen),
                    color = CalmTheme.colors.inkMuted)
                PrimaryButton(stringResource(R.string.batch_apply), {
                    busy = true
                    scope.launch {
                        try {
                            viewModel.applyBatch(current)
                            dismiss()
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            viewModel.showMessage(error)
                        } finally {
                            busy = false
                        }
                    }
                }, button, enabled = changed && !busy)
            }
        }
        return
    }
    CalmSheet(onDismiss = dismiss, title = title) {
        SecondaryButton(stringResource(R.string.batch_tracks, selection.size), { picking = true }, button)
        ChipRow {
            listOf(R.string.batch_add, R.string.batch_move, R.string.batch_remove).forEachIndexed { index, label ->
                val candidate = BatchMode.entries[index]
                CalmChip(stringResource(label), mode == candidate, {
                    mode = candidate
                    sources = emptySet()
                    targets = emptySet()
                })
            }
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            if (mode != BatchMode.ADD) {
                item { SectionHeader(stringResource(R.string.batch_from)) }
                items(lists, key = { "from-${it.id}" }) { list ->
                    SwitchRow(list.name, list.id in sources, {
                        sources = if (it) sources + list.id else sources - list.id
                        targets = targets - list.id
                    })
                }
            }
            if (mode != BatchMode.REMOVE) {
                item { SectionHeader(stringResource(R.string.batch_to)) }
                items(lists, key = { "to-${it.id}" }) { list ->
                    SwitchRow(list.name, list.id in targets, {
                        targets = if (it) targets + list.id else targets - list.id
                        sources = sources - list.id
                    })
                }
            }
        }
        PrimaryButton(stringResource(R.string.batch_review), { review = true }, button,
            enabled = selection.isNotEmpty() && (mode == BatchMode.ADD || sources.isNotEmpty()) &&
                (mode == BatchMode.REMOVE || targets.isNotEmpty()))
    }
}

@Composable
private fun BatchTracks(songs: List<Song>, selected: List<Song>, update: (List<Song>) -> Unit, dismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, songs) {
        songs.filter { it.title.contains(query, true) || it.displayArtist.contains(query, true) }
    }
    val selectedIds = remember(selected) { selected.mapTo(hashSetOf()) { it.id } }
    val label = stringResource(R.string.batch_search)
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.batch_tracks, selected.size)) {
        SearchField(query, { query = it }, label, label, Modifier.padding(horizontal = Space.screen))
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(results, key = { it.id }) { song ->
                SwitchRow(song.title, song.id in selectedIds, {
                    update(if (it) selected + song else selected.filterNot { it.id == song.id })
                }, subtitle = "${song.displayArtist} · ${song.fileName}")
            }
        }
        PrimaryButton(stringResource(R.string.batch_continue), dismiss, Modifier.fillMaxWidth().padding(Space.screen))
    }
}
