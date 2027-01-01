package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel

@Composable
internal fun BookReturnSheet(viewModel: AppViewModel) {
    val pending by viewModel.recap.collectAsStateWithLifecycle()
    val request = pending ?: return
    var minutes by rememberSaveable(request.point.book) { mutableIntStateOf(request.minutes) }
    val progress = request.progress
    CalmSheet(onDismiss = { viewModel.recap.value = null }, title = stringResource(R.string.recap_title)) {
        Text("${progress.chapterTitle} · ${progress.chapterPositionMs.asDuration()}",
            Modifier.padding(Space.screen), color = CalmTheme.colors.inkMuted)
        val button = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)
        PrimaryButton(stringResource(R.string.recap_direct), { viewModel.resumeWithRecap(null, false) }, button)
        request.previous?.let {
            SecondaryButton(stringResource(R.string.recap_previous), { viewModel.resumeWithRecap(null, true) }, button)
        }
        SliderRow(stringResource(R.string.recap_duration), minutes.toFloat(), { minutes = it.toInt() },
            "$minutes min", valueRange = 1f..15f, steps = 13)
        SecondaryButton(stringResource(R.string.recap_back, minutes), { viewModel.resumeWithRecap(minutes, false) },
            button, enabled = request.rewind(minutes) != null)
    }
}
