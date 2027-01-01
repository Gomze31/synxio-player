package fr.synxio.player.data.db

import androidx.room.Dao
import androidx.room.Query

data class MoveCounts(val playlists: Int, val favorites: Int, val bookmarks: Int, val positions: Int)

@Dao
interface RelocationDao {
    @Query("SELECT * FROM displaced_songs ORDER BY path")
    suspend fun displaced(): List<DisplacedSong>

    @Query("""
        SELECT (SELECT count(*) FROM playlist_songs WHERE songId = :id AND songPath = :path) AS playlists,
            (SELECT count(*) FROM favorites WHERE songId = :id AND songPath = :path) AS favorites,
            (SELECT count(*) FROM bookmarks WHERE songId = :id AND songPath = :path) AS bookmarks,
            (SELECT count(*) FROM podcast_progress WHERE songId = :id) AS positions
    """)
    suspend fun counts(id: Long, path: String): MoveCounts

    @Query("UPDATE OR IGNORE favorites SET songId = :target, songPath = :newPath WHERE songId = :id AND songPath = :oldPath")
    suspend fun favorite(id: Long, oldPath: String, target: Long, newPath: String): Int

    @Query("DELETE FROM favorites WHERE songId = :id AND songPath = :oldPath")
    suspend fun removeFavorite(id: Long, oldPath: String)

    @Query("""
        DELETE FROM bookmarks WHERE songId = :target AND songPath = :newPath AND EXISTS (
            SELECT 1 FROM bookmarks AS previous WHERE previous.songId = :id AND previous.songPath = :oldPath
                AND previous.positionMs = bookmarks.positionMs AND previous.note = bookmarks.note
        )
    """)
    suspend fun removeDuplicateMarks(id: Long, oldPath: String, target: Long, newPath: String)

    @Query("UPDATE OR IGNORE show_speeds SET showKey = :newKey WHERE showKey = :oldKey")
    suspend fun relocateSpeed(oldKey: String, newKey: String)

    @Query("UPDATE bookmarks SET songId = :target, songPath = :newPath, bookPath = :book WHERE songId = :id AND songPath = :oldPath")
    suspend fun bookmarks(id: Long, oldPath: String, target: Long, newPath: String, book: String)

    @Query("DELETE FROM podcast_progress WHERE songId = :id")
    suspend fun removeProgress(id: Long)

    @Query("DELETE FROM displaced_songs WHERE id = :id AND path = :path")
    suspend fun forget(id: Long, path: String): Int
}
