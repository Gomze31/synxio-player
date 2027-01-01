package fr.synxio.player.data.repo

import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.data.db.BookmarkDao
import fr.synxio.player.data.db.LyricsOffsetDao
import fr.synxio.player.data.model.LyricLine
import fr.synxio.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class Passage(val song: Song, val text: String, val timeMs: Long?, val note: Boolean)

@Singleton
class PassageRepository @Inject constructor(
    private val lyrics: LyricsRepository,
    private val offsets: LyricsOffsetDao,
    private val bookmarks: BookmarkDao,
) {
    private data class CachedLines(val version: Long, val lines: List<LyricLine>)
    private val index = object : LinkedHashMap<String, CachedLines>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedLines>) = size > 2000
    }

    private suspend fun lines(song: Song): List<LyricLine> {
        val base = song.path.substringBeforeLast('.')
        val version = song.dateModifiedSec + listOf(".lrc", ".LRC", ".txt").sumOf { File(base + it).lastModified() }
        synchronized(index) { index[song.path]?.takeIf { it.version == version }?.let { return it.lines } }
        val lines = lyrics.lyricsFor(song, allowOnline = false).lyrics.lines
        synchronized(index) { index[song.path] = CachedLines(version, lines) }
        return lines
    }

    suspend fun search(query: String, tracks: Collection<Song>): List<Passage> = withContext(Dispatchers.IO) {
        val term = query.trim().normalizeForSearch()
        if (term.length < 2) return@withContext emptyList()
        val byPath = tracks.associateBy { it.path }
        val hits = mutableListOf<Passage>()
        for (mark in bookmarks.all()) {
            val song = byPath[mark.songPath] ?: continue
            if (mark.note.normalizeForSearch().contains(term)) {
                hits += Passage(song, mark.note, mark.positionMs, true)
                if (hits.size >= MAX_HITS) return@withContext hits
            }
        }
        for (song in tracks) {
            ensureActive()
            if (song.isAudiobook || song.isPodcast) continue
            val matched = lines(song).filter { it.text.normalizeForSearch().contains(term) }
            if (matched.isEmpty()) continue
            val offset = offsets.offsetFor(song.path) ?: 0L
            for (line in matched) {
                val at = line.timeMs?.let { (it - offset).coerceIn(0L, song.durationMs.coerceAtLeast(0L)) }
                hits += Passage(song, line.text, at, false)
                if (hits.size >= MAX_HITS) return@withContext hits
            }
        }
        hits
    }

    private companion object { const val MAX_HITS = 100 }
}
