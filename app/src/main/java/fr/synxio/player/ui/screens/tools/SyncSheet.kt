package fr.synxio.player.ui.screens.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.repo.SyncDraft
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@Composable
internal fun SyncSheet(viewModel: AppViewModel, preview: SyncDraft? = null, dismiss: () -> Unit) {
    val sync = viewModel.sync
    if (preview == null) DisposableEffect(sync) {
        sync.manual.value = true
        onDispose { sync.manual.value = false }
    }
    var sessions by remember { mutableStateOf(false) }
    if (sessions) {
        SessionSheet(viewModel) { sessions = false }
        return
    }
    var folder by remember { mutableStateOf(sync.folder()) }
    var draft by remember(preview) { mutableStateOf(preview) }
    var auto by remember { mutableStateOf(sync.automatic) }
    var choices by remember(preview) { mutableStateOf(emptyMap<Long, Boolean>()) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(sync.failed.value) }
    val scope = rememberCoroutineScope()
    val done = stringResource(R.string.aurora_sync_done)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            failed = runCatching { sync.connect(uri) }.isFailure
            if (!failed) {
                folder = uri
                draft = null
            }
        }
    }
    fun runSync(operation: suspend () -> Unit) {
        busy = true
        failed = false
        scope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                draft = null
            } finally {
                busy = false
            }
        }
    }
    CalmSheet(onDismiss = { if (!busy) dismiss() }, title = stringResource(R.string.aurora_sync)) {
        val current = draft
        val directory = folder
        val text = when {
            failed -> stringResource(R.string.aurora_sync_error)
            busy -> stringResource(R.string.tools_backup_busy)
            current == null -> stringResource(R.string.aurora_sync_hint)
            else -> stringResource(R.string.aurora_sync_preview, current.playlists.size, current.marks.size,
                current.positions.size, current.skipped)
        }
        Text(text, Modifier.padding(Space.screen), color = CalmTheme.colors.inkMuted)
        if (current == null) {
            SecondaryButton(
                stringResource(R.string.aurora_sync_folder), { pick.launch(directory) },
                Modifier.fillMaxWidth().padding(horizontal = Space.screen), enabled = !busy,
            )
            if (directory != null) {
                Text(directory.lastPathSegment.orEmpty(), Modifier.padding(Space.screen), color = CalmTheme.colors.inkMuted)
                SecondaryButton(stringResource(R.string.session_title), { sessions = true },
                    Modifier.fillMaxWidth().padding(horizontal = Space.screen), enabled = !busy)
                SwitchRow(stringResource(R.string.sync_auto), auto, {
                    auto = it
                    sync.setAutomatic(it)
                    if (it) {
                        runSync {
                            choices = emptyMap()
                            draft = sync.prepare(directory)
                        }
                    }
                }, subtitle = stringResource(R.string.sync_auto_hint), enabled = !busy)
                PrimaryButton(stringResource(R.string.aurora_sync_review), {
                    runSync {
                        choices = emptyMap()
                        draft = sync.prepare(directory)
                    }
                }, Modifier.fillMaxWidth().padding(Space.screen), enabled = !busy)
            }
        } else {
            if (current.conflicts.isNotEmpty()) {
                Text(stringResource(R.string.aurora_sync_conflicts), Modifier.padding(horizontal = Space.screen),
                    color = CalmTheme.colors.accent)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(current.conflicts, key = { it.song.id }) { conflict ->
                        val id = conflict.song.id
                        Column(Modifier.padding(vertical = Space.s)) {
                            Text(conflict.song.title, Modifier.padding(horizontal = Space.screen),
                                color = CalmTheme.colors.ink, style = CalmTheme.type.bodyStrong)
                            ChipRow {
                                CalmChip(stringResource(R.string.aurora_sync_local, conflict.local.positionMs.asDuration()),
                                    choices[id] == false, { choices = choices + (id to false) })
                                CalmChip(stringResource(R.string.aurora_sync_remote, conflict.remote.positionMs.asDuration()),
                                    choices[id] == true, { choices = choices + (id to true) })
                            }
                        }
                    }
                }
            }
            PrimaryButton(stringResource(R.string.aurora_sync_go), {
                runSync {
                    viewModel.applySync(current, choices.filterValues { it }.keys)
                    viewModel.showMessage(done)
                    dismiss()
                }
            }, Modifier.fillMaxWidth().padding(Space.screen), enabled = !busy && choices.size == current.conflicts.size)
        }
    }
}

@Composable
internal fun AutomaticSync(viewModel: AppViewModel) {
    val sync = viewModel.sync
    val foreground by fr.synxio.player.core.util.AppVisibility.foreground.collectAsState()
    val library by viewModel.library.collectAsState()
    val player by viewModel.playerState.collectAsState()
    val pending by sync.pending.collectAsState()
    val manual by sync.manual.collectAsState()
    val error by sync.failed.collectAsState()
    val recap by viewModel.recap.collectAsState()
    val ready = foreground && library.hasScanned && player.connected && !player.isPlaying
    LaunchedEffect(foreground, library.hasScanned, player.connected) {
        if (foreground && library.hasScanned && player.connected) {
            snapshotFlow { player.isPlaying }.first { !it }
            viewModel.autoSync()
        }
    }
    val message = stringResource(R.string.aurora_sync_error)
    LaunchedEffect(error, foreground) {
        if (error && foreground) viewModel.showMessage(message)
    }
    if (ready && !manual && recap == null) {
        pending?.let { preview ->
            SyncSheet(viewModel, preview) { sync.pending.value = null }
        }
    }
}
