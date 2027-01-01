package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.repo.SessionPreview
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
internal fun SessionSheet(viewModel: AppViewModel, dismiss: () -> Unit) {
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    var preview by remember { mutableStateOf<SessionPreview?>(null) }
    var empty by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val error = stringResource(R.string.aurora_sync_error)
    val sent = stringResource(R.string.session_sent)
    val title = stringResource(R.string.session_title)
    val hint = stringResource(R.string.session_hint)
    val send = stringResource(R.string.session_send)
    val button = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)
    fun run(operation: suspend () -> Unit) {
        busy = true
        scope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                preview = null
                viewModel.showMessage(error)
            } finally {
                busy = false
            }
        }
    }
    if (confirm) {
        ConfirmSheet(title, hint, send, { confirm = false }, {
            confirm = false
            run {
                viewModel.publishSession()
                viewModel.showMessage(sent)
                dismiss()
            }
        })
        return
    }
    CalmSheet(onDismiss = { if (!busy) dismiss() }, title = title) {
        val session = preview
        if (session == null) {
            Text(if (empty) stringResource(R.string.session_empty) else hint,
                Modifier.padding(Space.screen), color = CalmTheme.colors.inkMuted)
            PrimaryButton(send, { confirm = true }, button,
                enabled = !busy && player.connected && player.queue.isNotEmpty())
            SecondaryButton(stringResource(R.string.session_check), {
                run {
                    preview = viewModel.sync.sessionPreview()
                    empty = preview == null
                }
            }, button, enabled = !busy)
        } else {
            val source = session.source
            val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(source.created))
            Text(date, Modifier.padding(horizontal = Space.screen), color = CalmTheme.colors.inkMuted)
            Text(source.tracks[source.index].title, Modifier.padding(Space.screen), color = CalmTheme.colors.ink,
                style = CalmTheme.type.bodyStrong)
            Text(stringResource(R.string.session_details, source.tracks.size, source.priority.size,
                source.positionMs.asDuration()), Modifier.padding(horizontal = Space.screen), color = CalmTheme.colors.ink)
            if (source.order.isNotEmpty()) Text(stringResource(R.string.session_shuffle),
                Modifier.padding(Space.screen), color = CalmTheme.colors.accent)
            if (session.missing.isNotEmpty()) {
                Text(stringResource(R.string.session_missing, session.missing.size), Modifier.padding(Space.screen),
                    color = CalmTheme.colors.accent)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(session.missing) { Text(it.file, Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                        color = CalmTheme.colors.inkMuted) }
                }
            }
            if (!session.playable) Text(stringResource(R.string.session_unplayable), Modifier.padding(Space.screen),
                color = CalmTheme.colors.danger)
            PrimaryButton(stringResource(R.string.session_resume), {
                run {
                    viewModel.resumeSession(session)
                    dismiss()
                }
            }, button, enabled = !busy && session.playable && player.connected)
        }
    }
}
