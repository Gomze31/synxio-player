package fr.synxio.player.data.repo

import androidx.room.withTransaction
import fr.synxio.player.data.db.DisplacedSong
import fr.synxio.player.data.db.MoveCounts
import fr.synxio.player.data.db.SynxioDatabase
import fr.synxio.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

internal data class Relocation(val old: DisplacedSong, val target: Song, val counts: MoveCounts)

internal fun findMoves(old: List<DisplacedSong>, songs: List<Song>): List<Pair<DisplacedSong, Song>> {
    val bySize = songs.groupBy { it.sizeBytes to it.durationMs }
    val result = old.mapNotNull { item ->
        if (item.sizeBytes <= 0L || item.durationMs <= 0L) return@mapNotNull null
        val candidates = bySize[item.sizeBytes to item.durationMs].orEmpty().filter {
            it.path != item.path && (it.fileName.equals(item.path.substringAfterLast('/'), true) ||
                it.title.equals(item.title, true) && it.artist.equals(item.artist, true))
        }
        val exact = candidates.filter { it.fileName.equals(item.path.substringAfterLast('/'), true) }
        val match = (exact.ifEmpty { candidates }).singleOrNull() ?: return@mapNotNull null
        item to match
    }
    val counts = result.groupingBy { it.second.id }.eachCount()
    return result.filter { counts[it.second.id] == 1 }
}

class LibraryRelocation @Inject constructor(private val database: SynxioDatabase, private val music: MusicRepository) {
    private val dao = database.relocationDao()

    internal suspend fun preview(): List<Relocation> = withContext(Dispatchers.IO) {
        val songs = music.songsById.value.values.toList()
        findMoves(dao.displaced(), songs).mapNotNull { (old, target) ->
            val counts = dao.counts(old.id, old.path)
            if (counts == MoveCounts(0, 0, 0, 0)) null else Relocation(old, target, counts)
        }
    }

    internal suspend fun apply(changes: List<Relocation>) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val progress = database.podcastProgressDao()
            changes.forEach { (old, target, counts) ->
                check(dao.counts(old.id, old.path) == counts)
                check(database.librarySongDao().byId(target.id)?.path == target.path)
                check(dao.forget(old.id, old.path) == 1)
                database.playlistDao().replaceCopies(old.id, old.path, target.id, target.path)
                if (counts.favorites > 0) {
                    if (dao.favorite(old.id, old.path, target.id, target.path) == 0) dao.removeFavorite(old.id, old.path)
                }
                if (counts.bookmarks > 0) {
                    if (old.id != target.id) dao.removeDuplicateMarks(old.id, old.path, target.id, target.path)
                    dao.bookmarks(old.id, old.path, target.id, target.path, target.folderPath)
                }
                if (target.isAudiobook) {
                    dao.relocateSpeed("book:" + old.path.substringBeforeLast('/'), "book:" + target.folderPath)
                }
                if (old.id != target.id) {
                    val previous = progress.getProgress(old.id)
                    if (previous != null) {
                        val current = progress.getProgress(target.id)
                        if (current == null || previous.lastPlayedSec > current.lastPlayedSec) {
                            progress.saveProgress(previous.copy(songId = target.id))
                        }
                        dao.removeProgress(old.id)
                    }
                }
            }
        }
    }
}
