package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.db.missingOccurrences
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import java.text.DateFormat
import java.util.Date

@Composable
internal fun PlaylistHistorySheet(viewModel: AppViewModel, id: Long, dismiss: () -> Unit) {
    val history by remember(id) { viewModel.playlistHistory(id) }.collectAsStateWithLifecycle(emptyList())
    val entries by remember(id) { viewModel.playlistEntries(id) }.collectAsStateWithLifecycle(emptyList())
    val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val index = remember(songs) { songs.associateBy { it.id } }
    var selected by remember { mutableStateOf<Long?>(null) }
    val version = history.firstOrNull { it.id == selected }
    val date = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM) }
    if (version == null) {
        CalmSheet(onDismiss = dismiss, title = stringResource(R.string.history_title)) {
            if (history.isEmpty()) Text(stringResource(R.string.playlist_history_empty), Modifier.padding(Space.screen),
                color = CalmTheme.colors.inkMuted)
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(history, key = { it.id }) { item ->
                    val count = remember(item) { item.tracks().size }
                    TrackRow(date.format(Date(item.createdAt)), stringResource(R.string.history_before, count),
                        { selected = item.id })
                }
            }
        }
        return
    }
    val previous = remember(version) { version.tracks() }
    val missing = remember(previous, entries) { missingOccurrences(previous, entries) }
    var confirm by remember { mutableStateOf(false) }
    val restore = stringResource(R.string.history_restore)
    if (confirm) {
        val expected = remember { entries }
        ConfirmSheet(restore, stringResource(R.string.history_confirm), restore, { confirm = false }, {
            viewModel.restorePlaylist(version.id, expected, null)
            dismiss()
        }, destructive = true)
    } else {
        CalmSheet(onDismiss = { selected = null }, title = date.format(Date(version.createdAt))) {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                itemsIndexed(previous) { i, row ->
                    val song = index[row.songId]?.takeIf { it.path == row.songPath }
                    val title = song?.title ?: row.songPath.substringAfterLast('/')
                    val subtitle = song?.artist ?: stringResource(R.string.history_missing)
                    val recover = i in missing && song != null
                    TrackRow("${i + 1}. $title", subtitle, {
                        if (recover) {
                            viewModel.restorePlaylist(version.id, entries, i)
                            dismiss()
                        }
                    }, trailing = {
                        if (recover) Text(stringResource(R.string.history_recover), color = CalmTheme.colors.accent)
                    })
                }
            }
            PrimaryButton(restore, { confirm = true }, Modifier.fillMaxWidth().padding(Space.screen))
        }
    }
}
