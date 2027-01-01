package fr.synxio.player.playback

import androidx.core.net.toUri
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.data.model.Song

const val EXTRA_PATH = "fr.synxio.player.PATH"
const val EXTRA_SONG_ID = "fr.synxio.player.SONG_ID"
const val EXTRA_DURATION = "fr.synxio.player.DURATION"

/** Nettoyage intelligent des titres (Auto-Tagging passif) */
fun String.cleanTitle(): String {
    var cleaned = this
    val patterns = listOf(
        "\\[.*?\\]",
        "\\(.*?official.*?\\)",
        "\\(.*?lyric.*?\\)",
        "\\(.*?audio.*?\\)",
        "\\(.*?video.*?\\)",
        "(?i)ft\\..*", 
        "(?i)feat\\..*",
        "(?i)featuring.*"
    )
    for (pattern in patterns) {
        cleaned = cleaned.replace(Regex(pattern, RegexOption.IGNORE_CASE), "")
    }
    return cleaned.trim().removeSuffix("-").trim()
}

/**
 * Convertit un morceau en [MediaItem].
 *
 * Le `mediaId` est l'id MediaStore : c'est lui qui permet de retrouver le morceau
 * complet depuis le lecteur, la notification, le widget ou Android Auto.
 */
private const val EXTRA_PRIORITY = "fr.synxio.player.priority"

internal val MediaItem.priority: Boolean get() = mediaMetadata.extras?.getBoolean(EXTRA_PRIORITY) == true

internal fun MediaItem.withPriority(value: Boolean): MediaItem {
    if (priority == value) return this
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply { putBoolean(EXTRA_PRIORITY, value) }
    return buildUpon().setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build()).build()
}

internal fun androidx.media3.common.Player.priorityEnd(): Int {
    var end = (currentMediaItemIndex + 1).coerceAtMost(mediaItemCount)
    while (end < mediaItemCount && getMediaItemAt(end).priority) end++
    return end
}

internal const val EXTRA_SESSION_ORDER = "fr.synxio.player.sessionOrder"
internal const val EXTRA_SHORTCUT_TIMER = "fr.synxio.player.shortcutTimer"

internal fun MediaItem.withPlaybackOptions(order: IntArray? = null, timer: Int? = null): MediaItem {
    val extras = Bundle(mediaMetadata.extras ?: Bundle()).apply {
        if (order != null) putIntArray(EXTRA_SESSION_ORDER, order)
        if (timer != null) putInt(EXTRA_SHORTCUT_TIMER, timer)
    }
    return buildUpon().setMediaMetadata(mediaMetadata.buildUpon().setExtras(extras).build()).build()
}

internal const val EXTRA_TRIP = "fr.synxio.player.trip"

fun Song.toMediaItem(trip: Boolean = false): MediaItem {
    val extras = Bundle().apply {
        if (trip) putBoolean(EXTRA_TRIP, true)
        putString(EXTRA_PATH, path)
        putLong(EXTRA_SONG_ID, id)
        putLong(EXTRA_DURATION, durationMs)
    }

    val metadata = MediaMetadata.Builder()
        .setTitle(title.cleanTitle())
        .setArtist(displayArtist.cleanTitle())
        .setAlbumTitle(displayAlbum)
        .setSubtitle(displayArtist.cleanTitle())
        .setAlbumArtist(albumArtist?.cleanTitle() ?: displayArtist.cleanTitle())
        .setGenre(genre)
        .setTrackNumber(track.takeIf { it > 0 })
        .setDiscNumber(disc.takeIf { it > 0 })
        .setRecordingYear(year.takeIf { it > 0 })
        // Adresse lisible par Android Auto, l'écran de verrouillage et les casques : les
        // pochettes privées de la cascade sont des fichiers qu'eux ne peuvent pas ouvrir.
        .setArtworkUri(ArtworkProvider.publicUri(artworkUri))
        .setDurationMs(durationMs)
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
        .setExtras(extras)
        .build()

    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(metadata)
        .setRequestMetadata(
            MediaItem.RequestMetadata.Builder()
                .setMediaUri(uri)
                .setSearchQuery(null)
                .build()
        )
        .build()
}

fun List<Song>.toMediaItems(): List<MediaItem> = map { it.toMediaItem() }

/** Identifiant de lecteur d'une webradio : négatif, pour ne jamais croiser un id MediaStore. */
val RadioStation.playerId: Long
    get() = -(stationUuid.hashCode().toLong() and 0x7FFFFFFF)

/** Webradio jouable : même forme depuis l'app et depuis Android Auto. */
fun RadioStation.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setArtist(tags.ifBlank { country })
        .setSubtitle(tags.split(',').firstOrNull { it.isNotBlank() }?.trim() ?: country)
        .setAlbumTitle("Webradio")
        .setStation(name)
        .setArtworkUri(if (favicon.isNotBlank()) favicon.toUri() else null)
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
        .build()

    return MediaItem.Builder()
        .setMediaId(playerId.toString())
        .setUri(urlResolved.ifBlank { url })
        .setMediaMetadata(metadata)
        .build()
}

val MediaItem.songId: Long
    get() = mediaId.toLongOrNull() ?: -1L

val MediaItem.songPath: String?
    get() = mediaMetadata.extras?.getString(EXTRA_PATH)

/**
 * Reconstruit un objet Song basique à partir des métadonnées d'un MediaItem.
 * Utile pour les flux réseau (webradios) qui ne sont pas en base de données.
 * [unknownTitle] : le titre affiché quand le flux n'en donne pas, dans la langue de l'app.
 */
fun MediaItem.toSynthesizedSong(unknownTitle: String): Song = Song(
    id = songId,
    title = (mediaMetadata.title?.toString() ?: unknownTitle).cleanTitle(),
    artist = (mediaMetadata.artist?.toString() ?: Song.UNKNOWN_ARTIST).cleanTitle(),
    artistId = -1L,
    album = mediaMetadata.albumTitle?.toString() ?: Song.UNKNOWN_ALBUM,
    albumId = -1L,
    albumArtist = mediaMetadata.albumArtist?.toString()?.cleanTitle(),
    genre = mediaMetadata.genre?.toString(),
    durationMs = mediaMetadata.extras?.getLong(EXTRA_DURATION) ?: 0L,
    track = mediaMetadata.trackNumber ?: 0,
    disc = mediaMetadata.discNumber ?: 0,
    year = mediaMetadata.recordingYear ?: 0,
    dateAddedSec = 0L,
    dateModifiedSec = 0L,
    sizeBytes = 0L,
    mimeType = "audio/mpeg",
    path = mediaMetadata.extras?.getString(EXTRA_PATH) ?: localConfiguration?.uri?.toString() ?: ""
)

/** Nœud de navigation (album, artiste, playlist…) pour Android Auto et `MediaBrowser`. */
fun browsableItem(
    id: String,
    title: String,
    subtitle: String? = null,
    artworkUri: Uri? = null,
    mediaType: Int = MediaMetadata.MEDIA_TYPE_FOLDER_MIXED,
): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setArtworkUri(artworkUri)
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(mediaType)
            .build()
    )
    .build()
