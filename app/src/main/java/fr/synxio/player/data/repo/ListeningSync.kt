package fr.synxio.player.data.repo

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.AtomicFile
import androidx.core.content.edit
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.data.db.BookmarkEntity
import fr.synxio.player.data.db.PlaylistEntity
import fr.synxio.player.data.db.PlaylistSongEntity
import fr.synxio.player.data.db.PodcastProgressEntity
import fr.synxio.player.data.db.SynxioDatabase
import fr.synxio.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class SyncTrack(val file: String, val title: String, val artist: String, val duration: Long) {
    constructor(song: Song) : this(song.fileName, song.title, song.artist, song.durationMs)

    fun matches(song: Song): Boolean = duration > 0 && kotlin.math.abs(song.durationMs - duration) < 1500 &&
        (song.fileName.equals(file, true) ||
            (song.title.normalizeForSearch() == title.normalizeForSearch() &&
                song.artist.normalizeForSearch() == artist.normalizeForSearch()))
}

@Serializable
internal data class SyncPlaylist(val name: String, val tracks: List<SyncTrack>)

@Serializable
internal data class SyncMark(val track: SyncTrack, val position: Long, val note: String, val created: Long)

@Serializable
internal data class SyncPosition(val track: SyncTrack, val position: Long, val updated: Long)

@Serializable
internal data class SyncDocument(
    val version: Int,
    val author: String,
    val playlists: List<SyncPlaylist>,
    val marks: List<SyncMark>,
    val positions: List<SyncPosition>,
    val session: SharedSession? = null,
) {
    fun validate() {
        session?.validate()
        require(version == 1 && author.length in 1..64)
        require(playlists.size <= 5000 && playlists.sumOf { it.tracks.size } <= 100_000)
        require(positions.size <= 20_000 && marks.size <= 20_000)
        require(playlists.all { it.name.isNotBlank() && it.name.length <= 250 })
        require(positions.all { it.position >= 0 && it.updated >= 0 })
        require(positions.map { it.track }.distinct().size == positions.size)
        require(marks.all { it.position >= 0 && it.note.length <= 200 && it.created >= 0 })
    }
}

internal data class SyncConflict(
    val song: Song,
    val local: PodcastProgressEntity,
    val remote: PodcastProgressEntity,
)

internal data class SyncDraft(
    val folder: Uri,
    val local: SyncDocument,
    val remote: SyncDocument?,
    val conflicts: List<SyncConflict>,
    val positions: List<PodcastProgressEntity>,
    val marks: List<BookmarkEntity>,
    val playlists: List<Pair<String, List<Song>>>,
    val unmatched: Set<SyncTrack>,
    val skipped: Int = unmatched.size,
    val baseline: SyncBaseline? = null,
)

@Serializable
internal data class SyncBaseline(
    val folder: String,
    val positions: List<SyncPosition>,
    val playlists: List<SyncPlaylist>,
)

/** Seules les occurrences ajoutées depuis le dernier échange sont de nouveaux titres. */
internal fun remoteAdditions(
    tracks: List<Song>,
    current: List<SyncTrack>,
    previous: List<SyncTrack>,
): List<Song> {
    val existing = current.groupingBy { it }.eachCount()
    val baseline = previous.groupingBy { it }.eachCount()
    val seen = mutableMapOf<SyncTrack, Int>()
    return tracks.filter { song ->
        val ref = SyncTrack(song)
        val count = seen.getOrDefault(ref, 0) + 1
        seen[ref] = count
        count > maxOf(existing.getOrDefault(ref, 0), baseline.getOrDefault(ref, 0))
    }
}

/** Synchronisation volontaire par dossier SAF. Un seul fichier de données, sans chemins ni identifiants MediaStore. */
@Singleton
class ListeningSync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: SynxioDatabase,
    private val music: MusicRepository,
) {
    private val prefs = context.getSharedPreferences("listening_sync", Context.MODE_PRIVATE)
    private val author = prefs.getString("author", null) ?: UUID.randomUUID().toString().also {
        prefs.edit { putString("author", it) }
    }
    private val resolver = context.contentResolver
    private val json = Json { encodeDefaults = true }
    private val playlistDao = database.playlistDao()
    private val positionDao = database.podcastProgressDao()
    private val bookmarkDao = database.bookmarkDao()

    private val baselineFile = AtomicFile(context.noBackupFilesDir.resolve("sync-baseline.json"))
    private val lock = Mutex()

    private fun baseline(directory: Uri): SyncBaseline {
        val saved = try {
            json.decodeFromString<SyncBaseline>(baselineFile.readFully().decodeToString())
        } catch (_: java.io.FileNotFoundException) {
            null
        }
        if (saved?.folder == directory.toString()) return saved
        val positions = prefs.getString("baseline", null)?.let { json.decodeFromString<List<SyncPosition>>(it) }.orEmpty()
        return SyncBaseline(directory.toString(), positions, emptyList())
    }

    private fun rememberBaseline(directory: Uri, data: SyncDocument) {
        if (folder() != directory) return
        val bytes = json.encodeToString(SyncBaseline(directory.toString(), data.positions, data.playlists)).encodeToByteArray()
        val out = baselineFile.startWrite()
        try {
            out.write(bytes)
            baselineFile.finishWrite(out)
        } catch (failure: Exception) {
            baselineFile.failWrite(out)
            throw failure
        }
        prefs.edit { remove("baseline") }
    }

    internal val pending = MutableStateFlow<SyncDraft?>(null)
    internal val failed = MutableStateFlow(false)
    internal val manual = MutableStateFlow(false)
    internal val automatic get() = prefs.getBoolean("automatic", false)

    fun setAutomatic(enabled: Boolean) {
        prefs.edit { putBoolean("automatic", enabled) }
        if (!enabled) pending.value = null
        failed.value = false
    }

    fun folder(): Uri? = prefs.getString("folder", null)?.let(Uri::parse)

    fun connect(folder: Uri) {
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        resolver.takePersistableUriPermission(folder, flags)
        if (folder != folder()) {
            baselineFile.delete()
            prefs.edit { putString("folder", folder.toString()).remove("baseline") }
            pending.value = null
        }
    }

    private fun find(folder: Uri): Uri? {
        val id = DocumentsContract.getTreeDocumentId(folder)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, id)
        val columns = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return requireNotNull(resolver.query(children, columns, null, null, null)).use { cursor ->
            var found: Uri? = null
            while (cursor.moveToNext()) {
                if (cursor.getString(1) != FILE) continue
                require(found == null)
                found = DocumentsContract.buildDocumentUriUsingTree(folder, cursor.getString(0))
            }
            found
        }
    }

    private fun read(folder: Uri): SyncDocument? {
        val file = find(folder) ?: return null
        val bytes = requireNotNull(resolver.openInputStream(file)).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(output.size() + count <= MAX_BYTES)
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return json.decodeFromString<SyncDocument>(bytes.decodeToString(throwOnInvalidSequence = true)).also { it.validate() }
    }

    private fun write(folder: Uri, data: SyncDocument) {
        data.validate()
        val bytes = json.encodeToString(SyncDocument.serializer(), data).encodeToByteArray()
        require(bytes.size <= MAX_BYTES)
        val parent = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
        val file = find(folder) ?: requireNotNull(DocumentsContract.createDocument(resolver, parent, "application/json", FILE))
        requireNotNull(resolver.openOutputStream(file, "wt")).use { it.write(bytes) }
        check(read(folder) == data)
    }

    internal suspend fun publishSession(session: SharedSession) = withContext(Dispatchers.IO) {
        lock.withLock {
            val directory = requireNotNull(folder())
            val shared = read(directory)
            val document = shared ?: database.withTransaction { snapshot() }
            check(read(directory) == shared && folder() == directory)
            write(directory, document.copy(session = session.copy(author = author)))
        }
    }

    internal suspend fun sessionPreview(): SessionPreview? = withContext(Dispatchers.IO) {
        val session = read(requireNotNull(folder()))?.session ?: return@withContext null
        val matching = resolverForLibrary()
        val available = mutableMapOf<Long, Boolean>()
        previewSession(session) { ref ->
            matching(ref)?.takeIf { song ->
                available.getOrPut(song.id) {
                    try {
                        resolver.openAssetFileDescriptor(song.uri, "r")?.use { it.length != 0L } == true
                    } catch (_: java.io.IOException) {
                        false
                    } catch (_: SecurityException) {
                        false
                    } catch (_: IllegalArgumentException) {
                        false
                    }
                }
            }
        }
    }

    private suspend fun snapshot(): SyncDocument {
        val songs = music.songsById.value
        val entries = playlistDao.observeAllEntries().first().groupBy { it.playlistId }
        val lists = playlistDao.observePlaylists().first().map { playlist ->
            val tracks = entries[playlist.id].orEmpty().mapNotNull { songs[it.songId]?.let(::SyncTrack) }
            SyncPlaylist(playlist.name, tracks)
        }
        val positions = positionDao.observeAll().first().mapNotNull { p ->
            songs[p.songId]?.takeIf { it.isAudiobook || it.isPodcast }?.let {
                SyncPosition(SyncTrack(it), p.positionMs, p.lastPlayedSec)
            }
        }
        val marks = bookmarkDao.all().mapNotNull { mark ->
            songs[mark.songId]?.let { SyncMark(SyncTrack(it), mark.positionMs, mark.note, mark.createdAt) }
        }
        return SyncDocument(1, author, lists, marks, positions)
    }

    internal suspend fun prepare(folder: Uri): SyncDraft = withContext(Dispatchers.IO) {
        val remote = read(folder)
        val local = database.withTransaction { snapshot() }
        val resolve = resolverForLibrary()
        val existing = positionDao.observeAll().first().associateBy { it.songId }
        val positions = mutableListOf<PodcastProgressEntity>()
        val conflicts = mutableListOf<SyncConflict>()
        val skipped = mutableSetOf<SyncTrack>()
        for (ref in remote?.positions.orEmpty()) {
            val song = resolve(ref.track)?.takeIf { it.isAudiobook || it.isPodcast }
            if (song == null || ref.position > song.durationMs + 3000L) {
                skipped += ref.track
                continue
            }
            require(positions.none { it.songId == song.id } && conflicts.none { it.song.id == song.id })
            val other = PodcastProgressEntity(song.id, ref.position.coerceAtMost(song.durationMs), ref.updated)
            val here = existing[song.id]
            if (here == null) positions += other
            else if (here.positionMs != other.positionMs) conflicts += SyncConflict(song, here, other)
        }
        val present = bookmarkDao.all().mapTo(hashSetOf()) { Triple(it.songId, it.positionMs, it.note) }
        val marks = remote?.marks.orEmpty().mapNotNull { mark ->
            val song = resolve(mark.track)
            if (song == null || mark.position > song.durationMs + 3000L) {
                skipped += mark.track
                return@mapNotNull null
            }
            if (!present.add(Triple(song.id, mark.position, mark.note))) return@mapNotNull null
            BookmarkEntity(songId = song.id, songPath = song.path, bookPath = song.folderPath,
                positionMs = mark.position, note = mark.note, createdAt = mark.created)
        }
        val playlists = remote?.playlists.orEmpty().mapNotNull { list ->
            val resolved = list.tracks.mapNotNull { ref -> resolve(ref) ?: run { skipped += ref; null } }
            if (resolved.size != list.tracks.size) null else list.name to resolved
        }
        SyncDraft(folder, local, remote, conflicts, positions, marks, playlists, skipped)
    }

    internal fun resolverForLibrary(): (SyncTrack) -> Song? {
        val songs = music.songsById.value.values
        val byFile = songs.groupBy { it.fileName.lowercase() }
        val byTitle = songs.groupBy { it.title.normalizeForSearch() }
        val cache = mutableMapOf<SyncTrack, Song?>()
        fun resolve(ref: SyncTrack): Song? = cache.getOrPut(ref) {
            val files = byFile[ref.file.lowercase()].orEmpty().filter { ref.matches(it) }
            if (files.size == 1) files.single()
            else byTitle[ref.title.normalizeForSearch()].orEmpty().filter { ref.matches(it) }.singleOrNull()
        }

        return ::resolve
    }

    internal suspend fun commit(draft: SyncDraft, useRemote: Set<Long>) = withContext(Dispatchers.IO) {
        lock.withLock { applyDraft(draft, useRemote) }
    }

    // Une pause peut survenir sans activité Android. Seuls les changements locaux
    // certains sont publiés en arrière-plan, les imports attendent le lecteur.
    internal suspend fun autoSync(onPause: Boolean, apply: suspend (SyncDraft, Set<Long>) -> Unit = { _, _ -> }) =
        withContext(Dispatchers.IO) { runAutomatic(onPause, apply) }

    private suspend fun runAutomatic(onPause: Boolean, apply: suspend (SyncDraft, Set<Long>) -> Unit) {
        if (!automatic || manual.value) return
        val directory = folder() ?: return
        try {
            // Laisser le rattachement confirmer les anciennes références avant d’importer
            // des signets ou une position sur le nouvel identifiant.
            val displaced = database.relocationDao().displaced()
            if (displaced.isNotEmpty() && findMoves(displaced, music.songsById.value.values.toList()).isNotEmpty()) return
            val draft = prepare(directory).copy(baseline = baseline(directory))
            if (!automatic || manual.value || folder() != directory) return
            val base = requireNotNull(draft.baseline)
            val byTrack = base.positions.associateBy { it.track }
            val remoteIds = mutableSetOf<Long>()
            val conflicts = draft.conflicts.filter { conflict ->
                val old = byTrack[SyncTrack(conflict.song)]?.position
                when {
                    old == conflict.remote.positionMs -> false
                    old == conflict.local.positionMs -> {
                        remoteIds += conflict.song.id
                        false
                    }
                    else -> true
                }
            }
            failed.value = false
            if (conflicts.isNotEmpty()) {
                pending.value = draft.copy(conflicts = conflicts, positions = draft.positions +
                    draft.conflicts.filter { it.song.id in remoteIds }.map { it.remote })
                return
            }
            pending.value = null
            if (draft.local.copy(author = draft.remote?.author ?: author, session = draft.remote?.session) == draft.remote) {
                if (base.positions != draft.local.positions || base.playlists != draft.local.playlists) {
                    lock.withLock { rememberBaseline(directory, draft.local) }
                }
                return
            }
            if (onPause) {
                if (remoteIds.isEmpty() && draft.positions.isEmpty() && draft.marks.isEmpty() &&
                    draft.playlists.all { (name, songs) ->
                        val local = draft.local.playlists.firstOrNull { it.name == name }
                        val old = base.playlists.firstOrNull { it.name == name }
                        (local != null || old != null) &&
                            remoteAdditions(songs, local?.tracks.orEmpty(), old?.tracks.orEmpty()).isEmpty()
                    }
                ) commit(draft, emptySet())
            } else {
                apply(draft, remoteIds)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed.value = true
        }
    }

    private suspend fun applyDraft(draft: SyncDraft, useRemote: Set<Long>) {
        check(folder() == draft.folder)
        check(read(draft.folder) == draft.remote)
        val result = database.withTransaction {
            check(snapshot() == draft.local)
            val lists = playlistDao.observePlaylists().first().associateBy { it.name }.toMutableMap()
            val now = System.currentTimeMillis()
            val previous = draft.baseline?.playlists.orEmpty().associateBy { it.name }
            val local = draft.local.playlists.associateBy { it.name }
            for ((name, tracks) in draft.playlists) {
                val old = previous[name]
                val incoming = if (old == null) tracks else remoteAdditions(tracks, local[name]?.tracks.orEmpty(), old.tracks)
                if (old != null && incoming.isEmpty()) continue
                val list = lists[name] ?: PlaylistEntity(name = name, createdAt = now, updatedAt = now).let {
                    it.copy(id = playlistDao.insertPlaylist(it)).also { created -> lists[name] = created }
                }
                val counts = playlistDao.songIds(list.id).groupingBy { it }.eachCount().toMutableMap()
                val additions = incoming.filter { song ->
                    val count = counts[song.id] ?: 0
                    if (count > 0) counts[song.id] = count - 1
                    count == 0
                }
                playlistDao.appendEntries(list.id, now) { start, _ ->
                    additions.mapIndexed { i, song ->
                        PlaylistSongEntity(playlistId = list.id, songId = song.id, songPath = song.path, position = start + i)
                    }
                }
            }
            positionDao.saveAll(draft.positions + draft.conflicts.filter { it.song.id in useRemote }.map { it.remote })
            draft.marks.forEach { bookmarkDao.insert(it) }
            snapshot()
        }
        // Un appareil sans le fichier audio ne doit pas faire disparaître les données de l'autre.
        val remote = draft.remote
        val merged = if (remote == null) result else result.copy(
            session = remote.session,
            playlists = result.playlists + remote.playlists.filter { other -> draft.playlists.none { it.first == other.name } },
            marks = (result.marks + remote.marks.filter { it.track in draft.unmatched })
                .distinctBy { Triple(it.track, it.position, it.note) },
            positions = result.positions + remote.positions.filter { it.track in draft.unmatched },
        )
        check(read(draft.folder) == remote)
        write(draft.folder, merged)
        rememberBaseline(draft.folder, merged)
        pending.value = null
        failed.value = false
    }

    private companion object {
        const val FILE = "Synxio-Sync.json"
        const val MAX_BYTES = 16 * 1024 * 1024
    }
}
