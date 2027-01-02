package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.data.model.BookChapter
import fr.synxio.player.data.repo.Marker
import fr.synxio.player.data.repo.editMarkers
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import java.util.Locale

data class ChapterRequest(val songId: Long, val at: Long, val existing: BookChapter? = null, val reset: Boolean = false)

internal fun parseChapterTime(text: String): Long? {
    val parts = text.trim().split(':')
    if (parts.size != 3 || parts.any { it.length !in 1..5 || !it.all(Char::isDigit) }) return null
    val (hours, minutes, seconds) = parts.map { it.toLong() }
    if (minutes > 59 || seconds > 59) return null
    return (hours * 3600 + minutes * 60 + seconds) * 1000
}

@Composable
internal fun ChapterEditor(vm: AppViewModel, book: PlayerBook, request: ChapterRequest, dismiss: () -> Unit) {
    val file = book.files.firstOrNull { it.id == request.songId } ?: return
    val original = request.existing
    val previous = original?.startInFileMs
    val base = remember(book, file) {
        val chapters = book.chapters.filter { it.songId == file.id }.map { Marker(it.startInFileMs, it.title) }
        if (chapters.firstOrNull()?.start == 0L) chapters else listOf(Marker(0L, file.title)) + chapters
    }
    val delete = stringResource(R.string.common_action_delete)
    var deleting by remember { mutableStateOf(false) }
    if (request.reset || deleting) {
        ConfirmSheet(
            if (request.reset) stringResource(R.string.a95_chapter_reset) else delete,
            if (request.reset) stringResource(R.string.a95_chapter_reset_info)
            else stringResource(R.string.a95_delete, original?.title.orEmpty()),
            if (request.reset) stringResource(R.string.common_action_save) else delete,
            dismiss, {
                if (request.reset) vm.resetChapters(file) else vm.changeChapter(file, base, previous, null)
                dismiss()
            }, destructive = true,
        )
        return
    }
    val seconds = request.at / 1000
    val initial = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    var name by remember { mutableStateOf(original?.title.orEmpty()) }
    var time by remember { mutableStateOf(initial) }
    val start = if (time == initial) request.at else parseChapterTime(time)
    val marker = start?.let { Marker(it, name.trim()) }
    val valid = marker != null && runCatching { editMarkers(base, file.durationMs, previous, marker) }.isSuccess
    CalmSheet(dismiss, title = stringResource(if (original == null) R.string.a95_add_chapter else R.string.a95_edit_chapter)) {
        Column(Modifier.padding(Space.screen).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            CalmTextField(name, { name = it.take(100) }, stringResource(R.string.a95_chapter_name))
            if (previous != 0L) {
                CalmTextField(time, { time = it.take(11) }, stringResource(R.string.a95_chapter_time),
                    error = if (!valid && name.isNotBlank()) stringResource(R.string.a95_chapter_invalid) else null)
            }
            PrimaryButton(stringResource(R.string.common_action_save), {
                vm.changeChapter(file, base, previous, marker)
                dismiss()
            }, Modifier.fillMaxWidth(), enabled = valid)
            if (previous != null && previous != 0L) DangerButton(delete, { deleting = true }, Modifier.fillMaxWidth())
        }
    }
}
