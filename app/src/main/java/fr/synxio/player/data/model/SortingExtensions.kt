package fr.synxio.player.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale

// ============================================================================
// NOUVEAUX MODÈLES POUR LES STATISTIQUES ET L'HISTORIQUE
// ============================================================================

/** Période pour les statistiques */
enum class StatsPeriod {
    TODAY,
    WEEK,
    MONTH,
    YEAR,
    ALL_TIME
}

/** Type de tri pour les playlists */
enum class PlaylistSort {
    NAME,
    CREATION_DATE,
    UPDATE_DATE,
    SONG_COUNT,
    TOTAL_DURATION
}

// ============================================================================
// STATISTIQUES
// ============================================================================

/** Statistiques pour un artiste */
data class ArtistStats(
    val artist: Artist,
    val playCount: Int,
    val totalListenedMs: Long
) {
    val percentage: Float get() = if (playCount > 0) 1f else 0f
}

/** Statistiques pour un album */
data class AlbumStats(
    val album: Album,
    val playCount: Int
)

/** Résumé des statistiques */
data class StatsSummary(
    val totalSongs: Int = 0,
    val totalPlayTimeMs: Long = 0,
    val totalPlayCount: Int = 0,
    val topArtists: List<ArtistStats> = emptyList(),
    val topAlbums: List<AlbumStats> = emptyList(),
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val recentActivity: List<PlayHistory> = emptyList()
)

// ============================================================================
// HISTORIQUE
// ============================================================================

/** Élément d'historique de lecture */
data class PlayHistory(
    val song: Song,
    val playedAt: java.time.Instant,
    val listenedMs: Long
)

// ============================================================================
// BACKUP
// ============================================================================

/** Données de sauvegarde */
@kotlinx.serialization.Serializable
data class BackupData(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val playlists: List<BackupPlaylist> = emptyList(),
    val favorites: List<BackupFavorite> = emptyList(),
    val stats: List<BackupPlayStat> = emptyList(),
    val history: List<BackupPlayHistory> = emptyList(),
    val settings: BackupSettings? = null,
    val ratings: List<BackupRating> = emptyList(),
    /** Positions de reprise des podcasts et livres audio (sauvegardes 5.5 et suivantes). */
    val positions: List<BackupPosition> = emptyList(),
    val bookmarks: List<BackupBookmark> = emptyList(),
)

@kotlinx.serialization.Serializable
data class BackupPosition(
    val songId: Long,
    val songPath: String,
    val positionMs: Long,
    val lastPlayedSec: Long,
)

@kotlinx.serialization.Serializable
data class BackupBookmark(
    val songId: Long,
    val songPath: String,
    val bookPath: String,
    val positionMs: Long,
    val note: String = "",
    val createdAt: Long = 0,
)

@kotlinx.serialization.Serializable
data class BackupRating(
    val songId: Long,
    val songPath: String,
    val stars: Int,
    val updatedAt: Long = 0,
)

@kotlinx.serialization.Serializable
data class BackupPlaylist(
    val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val songs: List<BackupPlaylistSong> = emptyList()
)

@kotlinx.serialization.Serializable
data class BackupPlaylistSong(
    val songId: Long,
    val songPath: String,
    val position: Int
)

@kotlinx.serialization.Serializable
data class BackupFavorite(
    val songId: Long,
    val songPath: String,
    val addedAt: Long
)

@kotlinx.serialization.Serializable
data class BackupPlayStat(
    val songId: Long,
    val songPath: String,
    val playCount: Int,
    val skipCount: Int,
    val lastPlayedAt: Long,
    val totalListenedMs: Long
)

@kotlinx.serialization.Serializable
data class BackupPlayHistory(
    val songId: Long,
    val songPath: String,
    val playedAt: Long,
    val listenedMs: Long
)

@kotlinx.serialization.Serializable
data class BackupSettings(
    val themeMode: String,
    val accentSource: String,
    /** Plus lu depuis la 7.0 ; écrit pour les versions d'avant, qui l'exigent. */
    val nowPlayingSkin: String,
    /** Couleur personnalisée d'avant la 7.0 : convertie en teinte fixe à la restauration. */
    val primaryColor: String? = null,
    val secondaryColor: String? = null,
    val textSize: String? = null,
    /** Teinte de l'accent fixe (7.0). */
    val accentFixed: Int? = null,
    /** Fond du lecteur teinté (7.0). */
    val playerTint: Boolean? = null,
    val homeLayout: String? = null,
    val compactRows: Boolean? = null,
    val quickPlaylist: Boolean? = null,
    val albumGridColumns: Int? = null,
) {
    companion object {
        const val LEGACY_SKIN = "IMMERSIVE"
    }
}

/** Taille du texte */
enum class TextSize(val scale: Float) {
    SMALL(0.8f),
    NORMAL(1.0f),
    LARGE(1.2f),
    XLARGE(1.5f)
}

// ============================================================================
// FILTRES DE RECHERCHE
// ============================================================================

/** Filtre pour la recherche avancée */
data class SearchFilter(
    val query: String = "",
    val artists: Set<String> = emptySet(),
    val albums: Set<String> = emptySet(),
    val genres: Set<String> = emptySet(),
    val minDurationMs: Long = 0,
    val maxDurationMs: Long = Long.MAX_VALUE,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val favoriteOnly: Boolean = false
)

// ============================================================================
// NOTIFICATIONS
// ============================================================================

/** Type de notification */
enum class NotificationType {
    PLAYBACK,
    SLEEP_TIMER,
    BACKUP
}

// ============================================================================
// UTILITAIRES
// ============================================================================

/** Convertit des millisecondes en durée lisible */
fun Long.asDuration(): String {
    val hours = this / (1000 * 60 * 60)
    val minutes = (this % (1000 * 60 * 60)) / (1000 * 60)
    val seconds = (this % (1000 * 60)) / 1000
    return when {
        hours > 0 -> String.format(Locale.getDefault(), "%dh %02dmin %02ds", hours, minutes, seconds)
        minutes > 0 -> String.format(Locale.getDefault(), "%dmin %02ds", minutes, seconds)
        else -> String.format(Locale.getDefault(), "%ds", seconds)
    }
}

/** Formate une date */
fun java.time.Instant.formatDate(): String {
    val date = java.util.Date(this.toEpochMilli())
    val format = java.text.SimpleDateFormat.getDateInstance()
    return format.format(date)
}

/** Formate une date et heure */
fun java.time.Instant.formatDateTime(): String {
    val date = java.util.Date(this.toEpochMilli())
    val format = java.text.SimpleDateFormat.getDateTimeInstance()
    return format.format(date)
}
