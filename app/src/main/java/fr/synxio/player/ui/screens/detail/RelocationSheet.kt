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
import fr.synxio.player.data.repo.Relocation
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun RelocationSheet(viewModel: AppViewModel) {
    val open by viewModel.movesOpen.collectAsStateWithLifecycle()
    if (!open) return
    var selected by remember { mutableStateOf(emptySet<Long>()) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val moves by produceState<List<Relocation>?>(null) {
        try {
            value = viewModel.findMoves()
            selected = value.orEmpty().mapTo(hashSetOf()) { it.old.id }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    val error = stringResource(R.string.aurora_failed)
    val dismiss = { viewModel.movesOpen.value = false }
    CalmSheet(onDismiss = { if (!busy) dismiss() }, title = stringResource(R.string.move_title)) {
        val current = moves
        if (failed || current.isNullOrEmpty()) {
            val label = when {
                failed -> R.string.aurora_failed
                current == null -> R.string.tools_backup_busy
                else -> R.string.move_empty
            }
            Text(stringResource(label), Modifier.padding(Space.screen), color = CalmTheme.colors.inkMuted)
        } else {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(current, key = { it.old.id }) { move ->
                    val counts = move.counts
                    SwitchRow(move.target.title, move.old.id in selected, {
                        selected = if (it) selected + move.old.id else selected - move.old.id
                    }, subtitle = stringResource(R.string.move_summary, counts.playlists, counts.favorites,
                        counts.bookmarks, counts.positions), enabled = !busy)
                    Text("${move.old.path}\n→ ${move.target.path}", Modifier.padding(horizontal = Space.screen),
                        color = CalmTheme.colors.inkMuted, style = CalmTheme.type.caption)
                }
            }
            PrimaryButton(stringResource(R.string.move_apply, selected.size), {
                busy = true
                scope.launch {
                    try {
                        viewModel.restoreMoves(current.filter { it.old.id in selected })
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        viewModel.showMessage(error)
                    } finally {
                        busy = false
                        dismiss()
                    }
                }
            }, Modifier.fillMaxWidth().padding(Space.screen), enabled = !busy && selected.isNotEmpty())
        }
    }
}
