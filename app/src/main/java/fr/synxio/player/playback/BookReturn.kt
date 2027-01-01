package fr.synxio.player.playback

import fr.synxio.player.data.model.BookChapter
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.Song

internal data class BookReturn(
    val files: List<Song>,
    val progress: BookProgress,
    val previous: BookChapter?,
    val minutes: Int,
) {
    val point = BookPoint(files.first().folderPath, progress.chapterSongId, progress.filePositionMs)

    fun rewind(minutes: Int): BookPoint? = SleepRange(point, point).rewind(files, minutes * 60_000L)

    fun previousEnd(): BookPoint? = previous?.let {
        BookPoint(point.book, it.songId, it.startInFileMs + (it.durationMs - 60_000L).coerceAtLeast(0L))
    }
}

internal fun BookProgress.needsRecap(nowSec: Long): Boolean =
    started && !finished && lastPlayedSec > 0 && nowSec - lastPlayedSec >= 2 * 86_400L
