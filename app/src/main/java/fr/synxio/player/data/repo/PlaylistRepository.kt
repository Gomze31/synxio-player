package fr.synxio.player.data.repo

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.db.PlaylistDao
import fr.synxio.player.data.db.PlaylistEntity
import fr.synxio.player.data.db.PlaylistSongEntity
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: PlaylistDao,
    private val features: fr.synxio.player.data.db.AudioFeatureDao,
    private val musicRepository: MusicRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {

    /**
     * Les playlists ne stockent que des ids : on les recroise avec la bibliothèque
     * pour que les morceaux supprimés disparaissent tout seuls.
     */
    val playlists: StateFlow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllEntries(),
        musicRepository.songsById,
    ) { playlists, entries, index ->
        val entriesByPlaylist = entries.groupBy { it.playlistId }
        playlists.map { entity ->
            val songs = entriesByPlaylist[entity.id]
                .orEmpty()
                .sortedBy { it.position }
                .mapNotNull { index[it.songId] }
            entity.toPlaylist(songs)
        }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun observePlaylist(id: Long): Flow<Playlist?> = combine(
        dao.observePlaylist(id),
        dao.observeEntries(id),
        musicRepository.songsById,
    ) { entity, entries, index ->
        entity?.toPlaylist(entries.sortedBy { it.position }.mapNotNull { index[it.songId] })
    }

    fun missing(id: Long): Flow<List<PlaylistSongEntity>> = combine(
        dao.observeEntries(id), musicRepository.songsById,
    ) { entries, songs -> entries.filter { it.songId !in songs } }

    suspend fun suggestions(missing: PlaylistSongEntity): List<Song> = withContext(Dispatchers.Default) {
        val library = musicRepository.songsById.value.values
        val analysed = features.all().associateBy { it.songPath }
        val fingerprint = analysed[missing.songPath]?.vector?.takeIf { it.isNotBlank() }
        library.filter { song ->
            val feature = analysed[song.path]
            song.path == missing.songPath ||
                (fingerprint != null && feature?.vector == fingerprint && feature.fileModifiedSec == song.dateModifiedSec)
        }.sortedByDescending { it.path == missing.songPath }
    }

    suspend fun repair(row: PlaylistSongEntity, song: Song): Boolean {
        if (musicRepository.songById(song.id)?.path != song.path || musicRepository.songById(row.songId) != null) return false
        return dao.rewriteMissing(row, song)
    }

    suspend fun replaceEverywhere(old: Song, replacement: Song): Int {
        if (old.id == replacement.id || musicRepository.songById(replacement.id)?.path != replacement.path) return 0
        return dao.replaceCopies(old.id, old.path, replacement.id, replacement.path)
    }

    private fun PlaylistEntity.toPlaylist(songs: List<Song>) =
        Playlist(id, name, createdAt, updatedAt, songs)

    suspend fun create(name: String, songs: List<Song> = emptyList()): Long {
        val now = System.currentTimeMillis()
        val id = dao.insertPlaylist(PlaylistEntity(name = name, createdAt = now, updatedAt = now))
        // Copie ou import M3U : on garde la liste telle quelle, doublons voulus compris.
        if (songs.isNotEmpty()) addSongs(id, songs, skipExisting = false)
        return id
    }

    /**
     * Ajoute [songs] en fin de playlist, dans l'ordre donné. Avec [skipExisting], un titre
     * déjà présent (ou répété dans [songs]) n'est pas ajouté une seconde fois.
     */
    suspend fun addSongs(playlistId: Long, songs: List<Song>, skipExisting: Boolean = true): AddResult {
        if (songs.isEmpty()) return AddResult(emptyList(), 0)
        var skipped = 0
        val rowIds = dao.appendEntries(playlistId, System.currentTimeMillis()) { start, present ->
            val fresh = if (skipExisting) {
                val distinct = songs.distinctBy { it.id }
                distinct.filter { it.id !in present }.also { skipped = distinct.size - it.size }
            } else songs
            fresh.mapIndexed { i, song ->
                PlaylistSongEntity(
                    playlistId = playlistId,
                    songId = song.id,
                    songPath = song.path,
                    position = start + i,
                )
            }
        }
        return AddResult(rowIds, skipped)
    }

    suspend fun addToMany(ids: List<Long>, songs: List<Song>): Map<Long, List<Long>> =
        withContext(Dispatchers.Default) {
            val unique = songs.distinctBy { it.id }
            dao.appendToMany(ids, System.currentTimeMillis()) { id, start, present ->
                unique.filterNot { it.id in present }.mapIndexed { offset, song ->
                    PlaylistSongEntity(playlistId = id, songId = song.id, songPath = song.path, position = start + offset)
                }
            }
        }

    suspend fun undoMany(rows: Map<Long, List<Long>>) = dao.undoAppends(rows, System.currentTimeMillis())

    /** Annule un ajout : retire exactement les lignes qu'il avait créées. */
    suspend fun undoAdd(playlistId: Long, result: AddResult) {
        if (result.rowIds.isEmpty()) return
        undoMany(mapOf(playlistId to result.rowIds))
    }

    /** Retire toutes les occurrences de [songId] ; rend les lignes d'avant, pour [undoRemove]. */
    suspend fun removeSong(playlistId: Long, songId: Long): List<PlaylistSongEntity> {
        var before = emptyList<PlaylistSongEntity>()
        dao.rewriteIfExists(playlistId, System.currentTimeMillis()) { _, current ->
            before = current
            current.filterNot { it.songId == songId }.mapIndexed { i, row -> row.copy(rowId = 0, position = i) }
        }
        return before
    }

    internal suspend fun batchPreview(songs: List<Song>, sources: Set<Long>, targets: Set<Long>) =
        fr.synxio.player.data.db.batchChanges(
            dao.observeAllEntries().first().groupBy { it.playlistId }, songs, sources, targets,
        )

    internal suspend fun applyBatch(changes: Map<Long, fr.synxio.player.data.db.BatchChange>) = dao.applyBatch(changes)
    internal suspend fun undoBatch(changes: Map<Long, fr.synxio.player.data.db.BatchChange>) = dao.undoBatch(changes)

    fun history(id: Long) = dao.history(id)
    fun entries(id: Long) = dao.observeEntries(id)
    suspend fun restore(revision: Long, expected: List<PlaylistSongEntity>, occurrence: Int?) =
        dao.restore(revision, expected, occurrence)

    /** Annule un [removeSong] : l'ordre d'avant revient, les ajouts faits entre-temps restent en fin. */
    suspend fun undoRemove(playlistId: Long, before: List<PlaylistSongEntity>) {
        dao.rewriteIfExists(playlistId, System.currentTimeMillis()) { exists, current ->
            undoRemovalPlan(exists, before, current.sortedBy { it.position }) { it.songId }
                ?.mapIndexed { i, e -> e.copy(rowId = 0, position = i) }
        }
    }

    /**
     * Déplace le titre visible n° [from] à la place n° [to].
     *
     * Les indices sont ceux de la liste affichée, qui masque les titres devenus
     * indisponibles. Ces derniers restent en base, à leur place relative : un fichier
     * retrouvé (carte SD remise) réapparaît là où il était.
     */
    suspend fun moveSong(playlistId: Long, from: Int, to: Int) {
        val index = musicRepository.songsById.value
        dao.rewriteIfExists(playlistId, System.currentTimeMillis()) { _, entries ->
            val moved = moveVisible(entries, { it.songId in index }, from, to)
            if (moved === entries) null else moved.mapIndexed { i, row -> row.copy(rowId = 0, position = i) }
        }
    }

    suspend fun reorder(playlistId: Long, songIds: List<Long>) {
        val index = musicRepository.songsById.value
        dao.rewriteIfExists(playlistId, System.currentTimeMillis()) { _, current ->
            val visible = current.filter { it.songId in index }
            if (visible.groupingBy { it.songId }.eachCount() != songIds.groupingBy { it }.eachCount()) {
                return@rewriteIfExists null
            }
            val byId = visible.groupBy { it.songId }.mapValues { ArrayDeque(it.value) }
            val order = songIds.iterator()
            current.mapIndexed { i, row ->
                val item = if (row.songId in index) byId.getValue(order.next()).removeFirst() else row
                item.copy(rowId = 0, position = i)
            }
        }
    }

    suspend fun rename(playlistId: Long, name: String) =
        dao.rename(playlistId, name, System.currentTimeMillis())

    suspend fun delete(playlistId: Long) = dao.deletePlaylist(playlistId)

    suspend fun duplicate(playlist: Playlist) =
        create(text(R.string.library_playlist_copy_name, playlist.name), playlist.songs)

    /** Texte dans la langue de l'app : les messages d'échec remontent tels quels à l'écran. */
    private fun text(@StringRes id: Int, vararg args: Any): String =
        AppLocale.localized(context).getString(id, *args)

    // --- M3U ---------------------------------------------------------------------------

    /**
     * Écrit une playlist au format M3U étendu dans [target].
     * Les chemins sont absolus : c'est ce que comprennent VLC, foobar2000, Poweramp…
     */
    suspend fun exportM3u(playlist: Playlist, target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(target, "wt")?.bufferedWriter()?.use { out ->
                out.appendLine("#EXTM3U")
                out.appendLine("#PLAYLIST:${playlist.name}")
                playlist.songs.forEach { song ->
                    out.appendLine("#EXTINF:${song.durationMs / 1000},${song.displayArtist} - ${song.title}")
                    out.appendLine(song.path)
                }
            } ?: error(text(R.string.library_m3u_error_output))
            playlist.songs.size
        }
    }

    /**
     * Importe un M3U/M3U8. On associe chaque ligne à la bibliothèque par chemin absolu,
     * puis, à défaut, par nom de fichier — les playlists exportées d'un autre appareil
     * ont souvent une racine différente.
     */
    suspend fun importM3u(source: Uri, fallbackName: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            // Même lecture que l'import de l'écran Sauvegarde : taille bornée (un fichier
            // énorme choisi par erreur ne fait pas exploser la mémoire), BOM et chemins
            // file:// gérés, correspondance stricte sans doublon.
            val bytes = context.contentResolver.openInputStream(source)
                ?.use { BackupRepository.readCapped(it, M3u8Format.MAX_BYTES) }
                ?: error(text(R.string.library_m3u_error_unreadable))
            val parsed = M3u8Format.parse(bytes.toString(Charsets.UTF_8))
            if (parsed.entries.isEmpty()) error(text(R.string.library_m3u_error_empty))

            val library = musicRepository.library.value
            if (!library.hasScanned) error(text(R.string.library_m3u_error_library_loading))
            val songs = M3u8Format.match(parsed.entries, library.songs)

            if (songs.isEmpty()) error(text(R.string.library_m3u_error_no_match))
            create(uniqueName(parsed.name?.takeIf { it.isNotBlank() } ?: fallbackName), songs)
        }
    }

    /** Nom de playlist non déjà pris, en suffixant si besoin. */
    fun uniqueName(base: String): String {
        val existing = playlists.value.map { it.name }.toSet()
        if (base !in existing) return base
        var i = 2
        while ("$base ($i)" in existing) i++
        return "$base ($i)"
    }

    val playlistNames: Flow<List<String>> = playlists.map { list -> list.map { it.name } }
}

/** Bilan d'un ajout à une playlist : lignes créées (pour l'annuler) et titres déjà présents. */
data class AddResult(val rowIds: List<Long>, val skipped: Int) {
    val added: Int get() = rowIds.size
}

/**
 * Déplace l'élément visible n° [from] à la place visible n° [to], sans toucher à l'ordre
 * relatif des éléments masqués. Rend [entries] tel quel si le déplacement est impossible.
 */
internal fun <E> moveVisible(entries: List<E>, isVisible: (E) -> Boolean, from: Int, to: Int): List<E> {
    val visible = entries.indices.filter { isVisible(entries[it]) }
    if (from !in visible.indices || to !in visible.indices || from == to) return entries
    val result = entries.toMutableList()
    val item = result.removeAt(visible[from])
    val visibleAfter = result.indices.filter { isVisible(result[it]) }
    val insertAt = if (to < visibleAfter.size) {
        // Vers le bas, on se place juste après l'élément qui occupait la place visée.
        if (to > from) visibleAfter[to - 1] + 1 else visibleAfter[to]
    } else {
        visibleAfter.last() + 1
    }
    result.add(insertAt, item)
    return result
}

/**
 * Rétablit l'état d'avant un retrait ([snapshot]) et garde à la fin ce que [current] contient en
 * plus (ajouté pendant que « Annuler » était proposé), en comptant les occurrences par [keyOf].
 */
/**
 * Ce que l'annulation d'un retrait réécrit, ou `null` pour ne rien faire : rien n'avait été
 * retiré, ou la playlist a été supprimée pendant que « Annuler » restait proposé (réinsérer ses
 * lignes violerait la clé étrangère).
 */
internal fun <E, K> undoRemovalPlan(
    playlistExists: Boolean,
    snapshot: List<E>,
    current: List<E>,
    keyOf: (E) -> K,
): List<E>? = if (!playlistExists || snapshot.isEmpty()) null else restoreRemoved(snapshot, current, keyOf)

internal fun <E, K> restoreRemoved(snapshot: List<E>, current: List<E>, keyOf: (E) -> K): List<E> {
    val unclaimed = snapshot.groupingBy(keyOf).eachCount().toMutableMap()
    val addedMeanwhile = current.filter { entry ->
        val key = keyOf(entry)
        val left = unclaimed[key] ?: 0
        if (left > 0) unclaimed[key] = left - 1
        left == 0
    }
    return snapshot + addedMeanwhile
}
