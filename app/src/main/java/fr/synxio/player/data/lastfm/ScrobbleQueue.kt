package fr.synxio.player.data.lastfm

/** Une écoute à déclarer à Last.fm, gardée tant que le réseau manque. */
data class PendingScrobble(
    val timestampSec: Long,
    val artist: String,
    val track: String,
    val album: String,
    val durationSec: Long,
)

/**
 * File des écoutes en attente, pure : une ligne par écoute, champs séparés par une tabulation.
 *
 * Last.fm refuse une écoute vieille de plus de deux semaines et accepte cinquante écoutes par
 * envoi : la file écarte les premières et se découpe selon les secondes.
 */
object ScrobbleQueue {

    const val BATCH_SIZE = 50
    const val MAX_PENDING = 500
    const val MAX_AGE_SEC = 14L * 24 * 3600

    fun encode(entries: List<PendingScrobble>): String =
        entries.joinToString("\n") { e ->
            listOf(e.timestampSec.toString(), clean(e.artist), clean(e.track), clean(e.album), e.durationSec.toString())
                .joinToString("\t")
        }

    fun decode(text: String): List<PendingScrobble> =
        text.lineSequence().mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size != 5) return@mapNotNull null
            val timestamp = parts[0].toLongOrNull() ?: return@mapNotNull null
            val duration = parts[4].toLongOrNull() ?: return@mapNotNull null
            if (parts[1].isBlank() || parts[2].isBlank()) return@mapNotNull null
            PendingScrobble(timestamp, parts[1], parts[2], parts[3], duration)
        }.toList()

    /** Ce qui vaut encore la peine d'être envoyé : ni périmé, ni en double, les plus récentes d'abord gardées. */
    fun prune(entries: List<PendingScrobble>, nowSec: Long): List<PendingScrobble> =
        entries
            .filter { nowSec - it.timestampSec <= MAX_AGE_SEC }
            .distinctBy { Triple(it.timestampSec, it.artist, it.track) }
            .sortedBy { it.timestampSec }
            .takeLast(MAX_PENDING)

    /** Paramètres d'un envoi groupé `track.scrobble` (indices `[0]` à `[49]`). */
    fun batchParams(batch: List<PendingScrobble>): Map<String, String> = buildMap {
        batch.forEachIndexed { i, e ->
            put("artist[$i]", e.artist)
            put("track[$i]", e.track)
            if (e.album.isNotBlank()) put("album[$i]", e.album)
            put("duration[$i]", e.durationSec.toString())
            put("timestamp[$i]", e.timestampSec.toString())
        }
    }

    private fun clean(value: String): String = value.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()
}
