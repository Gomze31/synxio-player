package fr.synxio.player.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// Les DAO qui embarquent des méthodes @Transaction sont des classes abstraites : Room
// génère alors un vrai wrapper transactionnel, ce qu'il ne fait pas de façon fiable
// pour les méthodes par défaut d'une interface Kotlin.

@Dao
abstract class PlaylistDao {
    @Query("SELECT * FROM playlist_revisions WHERE playlistId = :id ORDER BY id DESC")
    abstract fun history(id: Long): Flow<List<PlaylistRevision>>

    @Query("SELECT * FROM playlist_revisions WHERE id = :id")
    abstract suspend fun revision(id: Long): PlaylistRevision?

    @Insert
    abstract suspend fun saveRevision(revision: PlaylistRevision)

    @Query("""
        DELETE FROM playlist_revisions WHERE playlistId = :id AND id NOT IN
        (SELECT id FROM playlist_revisions WHERE playlistId = :id ORDER BY id DESC LIMIT 20)
    """)
    abstract suspend fun pruneHistory(id: Long)

    private suspend fun record(id: Long, before: List<PlaylistSongEntity>, now: Long) {
        if (before.map { it.songId to it.songPath } == entries(id).map { it.songId to it.songPath }) return
        saveRevision(PlaylistRevision(playlistId = id, createdAt = now, snapshot = Json.encodeToString(before)))
        pruneHistory(id)
    }

    @Transaction
    open suspend fun restore(revisionId: Long, expected: List<PlaylistSongEntity>, occurrence: Int?): Boolean {
        val revision = revision(revisionId) ?: return false
        val id = revision.playlistId
        if (entries(id) != expected) return false
        val previous = revision.tracks()
        val restored = if (occurrence == null) previous else {
            if (occurrence !in missingOccurrences(previous, expected)) return false
            expected.toMutableList().apply { add(occurrence.coerceAtMost(size), previous[occurrence]) }
        }
        replaceEntries(id, restored.mapIndexed { i, row -> row.copy(rowId = 0, position = i) }, System.currentTimeMillis())
        return true
    }


    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    abstract fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    abstract fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId, position")
    abstract fun observeAllEntries(): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :id ORDER BY position")
    abstract fun observeEntries(id: Long): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :id ORDER BY position")
    abstract suspend fun entries(id: Long): List<PlaylistSongEntity>

    @Insert
    abstract suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Insert
    abstract suspend fun insertEntries(entries: List<PlaylistSongEntity>): List<Long>

    @Query("SELECT songId FROM playlist_songs WHERE playlistId = :id")
    abstract suspend fun songIds(id: Long): List<Long>

    @Query("UPDATE playlist_songs SET songId = :newId, songPath = :newPath WHERE rowId = :rowId AND songId = :oldId AND songPath = :oldPath")
    abstract suspend fun relink(rowId: Long, oldId: Long, oldPath: String, newId: Long, newPath: String): Int

    @Transaction
    open suspend fun rewriteMissing(row: PlaylistSongEntity, song: fr.synxio.player.data.model.Song): Boolean {
        val before = entries(row.playlistId)
        if (relink(row.rowId, row.songId, row.songPath, song.id, song.path) != 1) return false
        val now = System.currentTimeMillis()
        record(row.playlistId, before, now)
        touch(row.playlistId, now)
        return true
    }

    @Query("SELECT DISTINCT playlistId FROM playlist_songs WHERE songId = :songId AND songPath = :path")
    abstract suspend fun affectedPlaylists(songId: Long, path: String): List<Long>

    @Query("UPDATE playlist_songs SET songId = :newId, songPath = :newPath WHERE songId = :oldId AND songPath = :oldPath")
    abstract suspend fun replaceEverywhere(oldId: Long, oldPath: String, newId: Long, newPath: String): Int

    @Transaction
    open suspend fun replaceCopies(oldId: Long, oldPath: String, newId: Long, newPath: String): Int {
        val affected = affectedPlaylists(oldId, oldPath)
        val before = affected.associateWith { entries(it) }
        val count = replaceEverywhere(oldId, oldPath, newId, newPath)
        val now = System.currentTimeMillis()
        affected.forEach {
            record(it, before.getValue(it), now)
            touch(it, now)
        }
        return count
    }

    @Query("DELETE FROM playlist_songs WHERE rowId IN (:rowIds)")
    abstract suspend fun deleteEntries(rowIds: List<Long>)

    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :id")
    abstract suspend fun clearEntries(id: Long)

    @Query("UPDATE playlists SET name = :name, updatedAt = :now WHERE id = :id")
    abstract suspend fun rename(id: Long, name: String, now: Long)

    @Query("UPDATE playlists SET updatedAt = :now WHERE id = :id")
    abstract suspend fun touch(id: Long, now: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :id")
    abstract suspend fun lastPosition(id: Long): Int

    /**
     * Ajoute des titres en fin de playlist, en une seule transaction : deux ajouts
     * rapprochés lisaient la même dernière position, et leurs titres s'entremêlaient.
     * [build] reçoit la première position libre et les ids déjà présents ; on rend les
     * `rowId` créés, de quoi annuler l'ajout exactement.
     */
    @Transaction
    open suspend fun appendEntries(
        playlistId: Long,
        now: Long,
        build: (start: Int, present: Set<Long>) -> List<PlaylistSongEntity>,
    ): List<Long> {
        val entries = build(lastPosition(playlistId) + 1, songIds(playlistId).toHashSet())
        if (entries.isEmpty()) return emptyList()
        val before = entries(playlistId)
        val rowIds = insertEntries(entries)
        if (before.isNotEmpty()) record(playlistId, before, now)
        touch(playlistId, now)
        return rowIds
    }

    @Transaction
    open suspend fun appendToMany(
        ids: List<Long>,
        now: Long,
        build: (Long, Int, Set<Long>) -> List<PlaylistSongEntity>,
    ): Map<Long, List<Long>> = ids.distinct().filter { playlistExists(it) }.associateWith { id ->
        appendEntries(id, now) { start, present -> build(id, start, present) }
    }.filterValues { it.isNotEmpty() }

    @Transaction
    open suspend fun undoAppends(rows: Map<Long, List<Long>>, now: Long) {
        rows.forEach { (id, added) ->
            val before = entries(id)
            added.chunked(900).forEach { deleteEntries(it) }
            record(id, before, now)
            touch(id, now)
        }
    }

    @Query("SELECT EXISTS(SELECT 1 FROM playlists WHERE id = :id)")
    abstract suspend fun playlistExists(id: Long): Boolean

    /**
     * Réécrit une playlist d'après [plan], qui reçoit son existence et ses lignes actuelles, le
     * tout dans une transaction : une suppression ne peut pas se glisser entre la vérification
     * et l'écriture. [plan] rend `null` pour ne rien écrire.
     */
    @Transaction
    open suspend fun rewriteIfExists(
        playlistId: Long,
        now: Long,
        plan: (exists: Boolean, current: List<PlaylistSongEntity>) -> List<PlaylistSongEntity>?,
    ) {
        val exists = playlistExists(playlistId)
        val entries = plan(exists, if (exists) entries(playlistId) else emptyList()) ?: return
        replaceEntries(playlistId, entries, now)
    }

    @Transaction
    internal open suspend fun applyBatch(changes: Map<Long, BatchChange>): Map<Long, BatchChange>? {
        if (changes.any { (id, change) -> !playlistExists(id) || entries(id) != change.before }) return null
        val now = System.currentTimeMillis()
        return changes.filterValues { it.added + it.removed > 0 }.mapValues { (id, change) ->
            replaceEntries(id, change.after, now)
            change.copy(after = entries(id))
        }
    }

    @Transaction
    internal open suspend fun undoBatch(changes: Map<Long, BatchChange>): Boolean {
        if (changes.any { (id, change) -> !playlistExists(id) || entries(id) != change.after }) return false
        val now = System.currentTimeMillis()
        changes.forEach { (id, change) -> replaceEntries(id, change.before, now) }
        return true
    }

    /** Réécrit l'ordre complet d'une playlist (glisser-déposer, tri, suppression). */
    @Transaction
    open suspend fun replaceEntries(
        playlistId: Long,
        entries: List<PlaylistSongEntity>,
        now: Long,
    ) {
        val before = entries(playlistId)
        clearEntries(playlistId)
        insertEntries(entries)
        record(playlistId, before, now)
        touch(playlistId, now)
    }
}

@Dao
interface FavoriteDao {

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun remove(songId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    suspend fun isFavorite(songId: Long): Boolean
}

@Dao
abstract class PlayStatDao {

    @Query("SELECT * FROM play_stats")
    abstract fun observeAll(): Flow<List<PlayStatEntity>>

    @Query(
        "SELECT * FROM play_stats WHERE playCount > 0 " +
            "ORDER BY playCount DESC, lastPlayedAt DESC LIMIT :limit"
    )
    abstract fun observeMostPlayed(limit: Int): Flow<List<PlayStatEntity>>

    @Query("SELECT * FROM play_stats WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    abstract fun observeRecentlyPlayed(limit: Int): Flow<List<PlayStatEntity>>

    @Query("SELECT * FROM play_stats WHERE songId = :songId")
    abstract suspend fun get(songId: Long): PlayStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(stat: PlayStatEntity)

    @Query("DELETE FROM play_stats")
    abstract suspend fun clear()

    @Transaction
    open suspend fun registerPlay(songId: Long, path: String, listenedMs: Long, now: Long) {
        val existing = get(songId)
        upsert(
            PlayStatEntity(
                songId = songId,
                songPath = path,
                playCount = (existing?.playCount ?: 0) + 1,
                skipCount = existing?.skipCount ?: 0,
                lastPlayedAt = now,
                totalListenedMs = (existing?.totalListenedMs ?: 0L) + listenedMs,
            )
        )
    }

    @Transaction
    open suspend fun registerSkip(songId: Long, path: String, listenedMs: Long) {
        val existing = get(songId)
        upsert(
            PlayStatEntity(
                songId = songId,
                songPath = path,
                playCount = existing?.playCount ?: 0,
                skipCount = (existing?.skipCount ?: 0) + 1,
                lastPlayedAt = existing?.lastPlayedAt ?: 0L,
                totalListenedMs = (existing?.totalListenedMs ?: 0L) + listenedMs,
            )
        )
    }
}

@Dao
abstract class QueueDao {

    @Query("SELECT * FROM queue ORDER BY position")
    abstract suspend fun queue(): List<QueueEntity>

    @Query("SELECT * FROM queue ORDER BY position")
    abstract fun observeQueue(): Flow<List<QueueEntity>>

    @Query("SELECT * FROM playback_state WHERE id = 0")
    abstract fun observeState(): Flow<PlaybackStateEntity?>

    @Query("DELETE FROM queue")
    abstract suspend fun clear()

    @Insert
    abstract suspend fun insert(items: List<QueueEntity>)

    @Query("SELECT * FROM playback_state WHERE id = 0")
    abstract suspend fun state(): PlaybackStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveState(state: PlaybackStateEntity)

    /**
     * Met a jour le seul drapeau de lecture.
     *
     * Le widget le lit pour choisir entre icone lecture et icone pause. Le rafraichir
     * juste avant de redessiner evite de dependre de l instant ou un callback du lecteur
     * a pris son instantane : selon l ordre des evenements, la derniere persistance
     * pouvait capturer un etat transitoire faux.
     */
    @Query("UPDATE playback_state SET isPlaying = :playing WHERE id = 0")
    abstract suspend fun setPlaying(playing: Boolean)

    /** File d'attente et position enregistrées d'un bloc : jamais l'une sans l'autre. */
    @Transaction
    open suspend fun persist(songIds: List<Long>, state: PlaybackStateEntity) {
        clear()
        insert(songIds.mapIndexed { index, id -> QueueEntity(songId = id, position = index) })
        saveState(state)
    }
}

@Dao
interface LyricsDao {

    @Query("SELECT * FROM lyrics_cache WHERE songPath = :path")
    suspend fun get(path: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: LyricsCacheEntity)

    @Query("DELETE FROM lyrics_cache WHERE songPath = :path")
    suspend fun delete(path: String)

    @Query("DELETE FROM lyrics_cache")
    suspend fun clear()
}

@Dao
interface DeviceProfileDao {

    @Query("SELECT * FROM device_profiles ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DeviceProfileEntity>>

    @Query("SELECT * FROM device_profiles WHERE deviceName = :name")
    suspend fun forDevice(name: String): DeviceProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(profile: DeviceProfileEntity)

    @Query("DELETE FROM device_profiles WHERE deviceName = :name")
    suspend fun remove(name: String)
}

@Dao
interface ExcludedFolderDao {

    @Query("SELECT * FROM excluded_folders")
    fun observeAll(): Flow<List<ExcludedFolderEntity>>

    @Query("SELECT path FROM excluded_folders")
    suspend fun paths(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(folder: ExcludedFolderEntity)

    @Query("DELETE FROM excluded_folders WHERE path = :path")
    suspend fun remove(path: String)
}

@Dao
interface AudiobookFolderDao {

    @Query("SELECT * FROM audiobook_folders")
    fun observeAll(): Flow<List<AudiobookFolderEntity>>

    @Query("SELECT path FROM audiobook_folders")
    suspend fun paths(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(folder: AudiobookFolderEntity)

    @Query("DELETE FROM audiobook_folders WHERE path = :path")
    suspend fun remove(path: String)
}

@Dao
interface PlayHistoryDao {

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC")
    fun observeAll(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE songId = :songId ORDER BY playedAt DESC")
    fun observeBySong(songId: Long): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE playedAt >= :startTime ORDER BY playedAt DESC")
    fun observeSince(startTime: Long): Flow<List<PlayHistoryEntity>>

    /** Les [limit] dernières écoutes, sans charger tout l'historique pour n'en garder qu'une partie. */
    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE playedAt >= :startTime ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecentSince(startTime: Long, limit: Int): Flow<List<PlayHistoryEntity>>

    @Insert
    suspend fun add(entry: PlayHistoryEntity): Long

    @Insert
    suspend fun addAll(entries: List<PlayHistoryEntity>)

    @Query("DELETE FROM play_history WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM play_history WHERE songId = :songId")
    suspend fun deleteBySong(songId: Long)

    @Query("DELETE FROM play_history")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM play_history")
    suspend fun count(): Int

    @Query("SELECT SUM(listenedMs) FROM play_history")
    suspend fun totalListenedMs(): Long

    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<PlayHistoryEntity>
}

@Dao
interface LyricsOffsetDao {

    @Query("SELECT offsetMs FROM lyrics_offsets WHERE songPath = :path")
    suspend fun offsetFor(path: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(offset: LyricsOffsetEntity)

    @Query("DELETE FROM lyrics_offsets WHERE songPath = :path")
    suspend fun remove(path: String)

    @Query("DELETE FROM lyrics_offsets")
    suspend fun clear()
}

@Dao
interface LoudnessDao {

    @Query("SELECT * FROM loudness")
    fun observeAll(): Flow<List<LoudnessEntity>>

    @Query("SELECT * FROM loudness")
    suspend fun all(): List<LoudnessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: LoudnessEntity)

    @Query("DELETE FROM loudness")
    suspend fun clear()
}

@Dao
interface AudioFeatureDao {

    @Query("SELECT * FROM audio_features")
    fun observeAll(): Flow<List<AudioFeatureEntity>>

    @Query("SELECT * FROM audio_features")
    suspend fun all(): List<AudioFeatureEntity>

    @Query("SELECT COUNT(*) FROM audio_features")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: AudioFeatureEntity)

    @Query("DELETE FROM audio_features")
    suspend fun clear()
}

@Dao
interface RulePlaylistDao {

    @Query("SELECT * FROM rule_playlists ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RulePlaylistEntity>>

    @Query("SELECT * FROM rule_playlists WHERE id = :id")
    fun observeById(id: Long): Flow<RulePlaylistEntity?>

    @Query("SELECT * FROM rule_playlists WHERE id = :id")
    suspend fun get(id: Long): RulePlaylistEntity?

    @Insert
    suspend fun insert(entity: RulePlaylistEntity): Long

    @Update
    suspend fun update(entity: RulePlaylistEntity)

    @Query("DELETE FROM rule_playlists WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ArtworkColorDao {

    @Query("SELECT * FROM artwork_colors WHERE artworkUri = :uri")
    suspend fun get(uri: String): ArtworkColorEntity?

    @Query("SELECT * FROM artwork_colors")
    fun observeAll(): Flow<List<ArtworkColorEntity>>

    @Query("SELECT artworkUri FROM artwork_colors")
    suspend fun getAllUris(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: ArtworkColorEntity)

    @Query("DELETE FROM artwork_colors WHERE artworkUri = :uri")
    suspend fun delete(uri: String)

    @Query("DELETE FROM artwork_colors")
    suspend fun clear()
}

@Dao
interface SongRatingDao {

    @Query("SELECT * FROM song_ratings")
    fun observeAll(): Flow<List<SongRatingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(rating: SongRatingEntity)

    @Query("DELETE FROM song_ratings WHERE songId = :songId")
    suspend fun remove(songId: Long)
}

@Dao
interface ShowSpeedDao {

    @Query("SELECT speed FROM show_speeds WHERE showKey = :key")
    fun observe(key: String): Flow<Float?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: ShowSpeedEntity)
}

@Dao
interface BookmarkDao {

    /** Signets d'un livre, dans l'ordre de création. */
    @Query("SELECT * FROM bookmarks WHERE bookPath = :bookPath ORDER BY createdAt")
    fun observeFor(bookPath: String): Flow<List<BookmarkEntity>>

    @Insert
    suspend fun insert(bookmark: BookmarkEntity): Long

    /** Remet un signet supprimé (Annuler) ; s'il existe déjà, il est remplacé, sans conflit. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restore(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM bookmarks")
    suspend fun all(): List<BookmarkEntity>
}
