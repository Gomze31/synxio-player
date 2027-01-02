package fr.synxio.player.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.repo.SavedSession
import fr.synxio.player.data.repo.SessionPreview
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException

@Composable
internal fun SavedSessions(vm: AppViewModel, dismiss: () -> Unit) {
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val player by vm.playerState.collectAsStateWithLifecycle()
    val canSave = player.queue.isNotEmpty()
    var selected by remember { mutableStateOf<SavedSession?>(null) }
    var creating by remember { mutableStateOf(false) }
    val item = selected
    val title = stringResource(R.string.a95_new_session)
    if (creating) {
        NameSheet(title, stringResource(R.string.common_action_save), "", { creating = false },
            { vm.saveSession(it); creating = false }, label = stringResource(R.string.a95_session_name))
    } else if (item != null) {
        SessionDetails(vm, item, canSave, { selected = null }, dismiss)
    } else {
        CalmSheet(dismiss, title = stringResource(R.string.a95_sessions)) {
            LazyColumn(contentPadding = PaddingValues(Space.screen), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                item {
                    Text(stringResource(R.string.a95_session_hint), style = CalmTheme.type.body, color = CalmTheme.colors.inkMuted)
                    PrimaryButton(title, { creating = true }, Modifier.fillMaxWidth(), enabled = canSave && sessions.size < 30)
                }
                items(sessions.asReversed(), key = { it.name }) { saved ->
                    val q = saved.queue
                    SecondaryButton(saved.name, { selected = saved }, Modifier.fillMaxWidth())
                    Text(
                        stringResource(R.string.a95_queue, songsCount(q.tracks.size), q.positionMs.asDuration()) + " · " + q.tracks[q.index].title,
                        style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted,
                    )
                }
            }
        }
    }
}

private enum class Action { RENAME, KEEP, DELETE, UPDATE }

@Composable
private fun SessionDetails(vm: AppViewModel, session: SavedSession, canSave: Boolean, back: () -> Unit, close: () -> Unit) {
    var action by remember { mutableStateOf<Action?>(null) }
    val preview by produceState<SessionPreview?>(null, session) {
        try {
            value = vm.sessionPreview(session)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            value = null
        }
    }
    val q = session.queue
    val result = preview
    val save = stringResource(R.string.common_action_save)
    val update = stringResource(R.string.a95_refresh)
    val rename = stringResource(R.string.a95_rename)
    val keep = stringResource(R.string.a95_keep)
    val cancel = { action = null }
    when (action) {
        Action.RENAME -> NameSheet(rename, save, session.name, cancel,
            { vm.saveSession(it, session); back() }, label = stringResource(R.string.a95_session_name))
        Action.KEEP -> NameSheet(keep, save, "", cancel,
            { result?.let { preview -> vm.playSession(session, preview, it); close() } },
            label = stringResource(R.string.a95_session_name))
        Action.DELETE -> ConfirmSheet(stringResource(R.string.common_action_delete),
            stringResource(R.string.a95_delete, session.name), stringResource(R.string.common_action_delete),
            cancel, { vm.deleteSession(session); back() }, destructive = true)
        Action.UPDATE -> ConfirmSheet(update, stringResource(R.string.a95_update_info), save, cancel,
            { vm.saveSession(session.name, session, refresh = true); back() })
        null -> CalmSheet(back, title = session.name) {
            Column(Modifier.padding(Space.screen).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Text(q.tracks[q.index].title, style = CalmTheme.type.title)
                Text(stringResource(R.string.a95_queue, songsCount(q.tracks.size), q.positionMs.asDuration()))
                if (result != null && result.missing.isNotEmpty()) {
                    Text(stringResource(R.string.a95_missing, result.missing.size), color = CalmTheme.colors.danger)
                    result.missing.take(5).forEach { Text(it.title, style = CalmTheme.type.caption) }
                }
                if (result?.playable == true) {
                    if (canSave) Text(stringResource(R.string.a95_replace))
                    PrimaryButton(stringResource(R.string.a95_play),
                        { vm.playSession(session, result, null); close() }, Modifier.fillMaxWidth())
                    if (canSave) SecondaryButton(keep, { action = Action.KEEP }, Modifier.fillMaxWidth())
                } else if (result != null) {
                    Text(stringResource(R.string.a95_unplayable))
                }
                SecondaryButton(rename, { action = Action.RENAME }, Modifier.fillMaxWidth())
                if (canSave) SecondaryButton(update, { action = Action.UPDATE }, Modifier.fillMaxWidth())
                DangerButton(stringResource(R.string.common_action_delete), { action = Action.DELETE }, Modifier.fillMaxWidth())
            }
        }
    }
}
