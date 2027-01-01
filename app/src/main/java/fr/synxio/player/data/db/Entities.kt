package fr.synxio.player.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "playlist_songs",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("playlistId"), Index(value = ["playlistId", "position"])],
)
@kotlinx.serialization.Serializable
data class PlaylistSongEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val playlistId: Long,
    val songId: Long,
    /** Chemin conservé pour retrouver le morceau si MediaStore réattribue les ids. */
    val songPath: String,
    val position: Int,
)

@Entity(
    tableName = "playlist_revisions",
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class, parentColumns = ["id"], childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("playlistId")],
)
data class PlaylistRevision(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val createdAt: Long,
    val snapshot: String,
) {
    fun tracks(): List<PlaylistSongEntity> = kotlinx.serialization.json.Json.decodeFromString(snapshot)
}

internal fun missingOccurrences(before: List<PlaylistSongEntity>, current: List<PlaylistSongEntity>): Set<Int> {
    val counts = current.groupingBy { it.songId to it.songPath }.eachCount().toMutableMap()
    return before.indices.filterTo(mutableSetOf()) { index ->
        val key = before[index].let { it.songId to it.songPath }
        val count = counts[key] ?: 0
        if (count > 0) counts[key] = count - 1
        count == 0
    }
}

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val songPath: String,
    val addedAt: Long,
)

/**
 * Statistiques d'écoute par morceau. [skipCount] alimente le classement « à revoir »
 * et permet plus tard d'exclure les titres systématiquement zappés du mode aléatoire.
 */
@Entity(
    tableName = "play_stats",
    // « Récemment écoutés » trie sur lastPlayedAt, « Les plus écoutés » sur le couple
    // (playCount, lastPlayedAt) : sans index, chaque émission relisait toute la table.
    indices = [Index("lastPlayedAt"), Index(value = ["playCount", "lastPlayedAt"])],
)
data class PlayStatEntity(
    @PrimaryKey val songId: Long,
    val songPath: String,
    val playCount: Int,
    val skipCount: Int,
    val lastPlayedAt: Long,
    val totalListenedMs: Long,
)

/** File d'attente persistée : restaurée telle quelle au prochain démarrage. */
@Entity(tableName = "queue")
data class QueueEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val songId: Long,
    val position: Int,
)

@Entity(tableName = "playback_state")
data class PlaybackStateEntity(
    @PrimaryKey val id: Int = 0,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatMode: Int,
    val queueTitle: String,
    /**
     * Lecture en cours au moment de la persistance.
     *
     * Sert au widget, qui n'a pas de session media : sans cette valeur il ne peut pas
     * savoir s'il doit afficher « lecture » ou « pause ».
     */
    val isPlaying: Boolean = false,
)

/** Cache local des paroles récupérées en ligne, pour éviter de re-télécharger. */
@Entity(tableName = "lyrics_cache", indices = [Index("songPath", unique = true)])
data class LyricsCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songPath: String,
    val content: String,
    val synced: Boolean,
    val source: String,
    val fetchedAt: Long,
)

/**
 * Profil d'égaliseur associé à une sortie audio.
 *
 * On indexe par nom de périphérique (« HONOR Earbuds 3 Pro ») plutôt que par adresse
 * MAC : l'adresse demanderait la permission BLUETOOTH_CONNECT, et le nom suffit très
 * largement pour reconnaître un casque appairé.
 */
@Entity(tableName = "device_profiles")
data class DeviceProfileEntity(
    @PrimaryKey val deviceName: String,
    val curveId: String,
    val updatedAt: Long,
)

/** Dossiers exclus du scan (sonneries, enregistrements vocaux, podcasts...). */
@Entity(tableName = "excluded_folders")
data class ExcludedFolderEntity(
    @PrimaryKey val path: String,
)

/** Dossiers exclus de la bibliothèque principale, traités comme des livres audio. */
@Entity(tableName = "audiobook_folders")
data class AudiobookFolderEntity(
    @PrimaryKey val path: String,
)

/** Historique de lecture. */
@Entity(
    tableName = "play_history",
    // Toutes les lectures trient ou filtrent par date ; l'historique d'un titre filtre par id.
    indices = [Index("playedAt"), Index("songId")],
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val songPath: String,
    val playedAt: Long,  // Timestamp en secondes
    val listenedMs: Long,
    val durationMs: Long,
)

/**
 * Décalage manuel des paroles synchronisées, en millisecondes.
 *
 * Indexé par chemin et non par id MediaStore : le décalage est une propriété du
 * fichier, et MediaStore réattribue les ids après une réindexation complète.
 * Positif = les paroles sont en retard et doivent être avancées.
 */
@Entity(tableName = "lyrics_offsets")
data class LyricsOffsetEntity(
    @PrimaryKey val songPath: String,
    val offsetMs: Long,
    val updatedAt: Long,
)

/**
 * Niveau sonore mesure d'un morceau, en dBFS.
 *
 * Indexe par chemin : c'est une propriete du fichier, et une reindexation MediaStore
 * reattribue les identifiants. Une mesure coute quelques centaines de millisecondes,
 * donc on ne la refait jamais tant que le fichier n'a pas change.
 */
@Entity(tableName = "loudness")
data class LoudnessEntity(
    @PrimaryKey val songPath: String,
    val dbfs: Float,
    /** Date de modification du fichier au moment de la mesure, pour la perimer. */
    val fileModifiedSec: Long,
    val analysedAt: Long,
)

/**
 * Empreinte sonore d'un morceau, pour la recherche de titres similaires.
 *
 * Le vecteur est serialise en texte : Room ne stocke pas nativement un FloatArray, et un
 * blob binaire rendrait la base illisible au debogage pour aucun gain a cette echelle.
 */
@Entity(tableName = "audio_features")
data class AudioFeatureEntity(
    @PrimaryKey val songPath: String,
    /** Valeurs separees par des virgules. */
    val vector: String,
    val fileModifiedSec: Long,
    val analysedAt: Long,
    // Empreinte sonore 2 (Synxio 6.0). Valeurs par défaut = « pas encore analysé en v2 ».
    @ColumnInfo(defaultValue = "0") val bpm: Float = 0f,
    @ColumnInfo(defaultValue = "0") val bpmConfidence: Float = 0f,
    @ColumnInfo(defaultValue = "-1") val keyIndex: Int = -1,
    @ColumnInfo(defaultValue = "0") val keyConfidence: Float = 0f,
    @ColumnInfo(defaultValue = "0") val energy: Float = 0f,
    @ColumnInfo(defaultValue = "0") val introMs: Long = 0L,
    @ColumnInfo(defaultValue = "0") val outroMs: Long = 0L,
    @ColumnInfo(defaultValue = "1") val analysisVersion: Int = 1,
)

/**
 * Une playlist à règles créée par l'utilisateur.
 *
 * [rulesJson] sérialise un `RulePlaylistRules` (data/model/RulePlaylistRules.kt) : les
 * règles ne sont pas interrogées en SQL, l'évaluation se fait en mémoire via
 * `RulePlaylistEngine`.
 */
@Entity(tableName = "rule_playlists")
data class RulePlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rulesJson: String,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Cache pour les couleurs des pochettes. */
@Entity(tableName = "artwork_colors")
data class ArtworkColorEntity(
    @PrimaryKey val artworkUri: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val backgroundColor: Int,
    val onPrimaryColor: Int,
    val onSecondaryColor: Int,
    val onBackgroundColor: Int,
)

/**
 * Note de 1 à 5 étoiles d'un titre. Pas de ligne = pas de note.
 *
 * [songPath] sert à retrouver le titre après une restauration : l'identifiant MediaStore
 * change quand la bibliothèque est réindexée sur un autre téléphone.
 */
@Entity(tableName = "song_ratings")
data class SongRatingEntity(
    @PrimaryKey val songId: Long,
    val songPath: String,
    val stars: Int,
    val updatedAt: Long,
)

/** Vitesse de lecture mémorisée pour une émission (podcast) ou un livre audio. */
@Entity(tableName = "show_speeds")
data class ShowSpeedEntity(
    @PrimaryKey val showKey: String,
    val speed: Float,
)

/**
 * Signet dans un livre audio : une position dans un fichier, avec une note facultative.
 *
 * [bookPath] (dossier du livre) regroupe les signets d'un livre ; [songPath] retrouve le
 * fichier si son identifiant MediaStore change après une réindexation.
 */
@Entity(tableName = "bookmarks", indices = [Index("bookPath")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val songId: Long,
    val songPath: String,
    val bookPath: String,
    val positionMs: Long,
    val note: String,
    val createdAt: Long,
)
