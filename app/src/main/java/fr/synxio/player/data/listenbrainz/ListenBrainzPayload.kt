package fr.synxio.player.data.listenbrainz

import fr.synxio.player.data.lastfm.PendingScrobble
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Corps JSON de `submit-listens`, pur : aucun accès réseau ni Android, donc testable sur la JVM
 * (`org.json` n'y est qu'un bouchon, d'où kotlinx.serialization).
 */
object ListenBrainzPayload {

    const val CLIENT_NAME = "Synxio Player"

    const val TYPE_PLAYING_NOW = "playing_now"
    const val TYPE_SINGLE = "single"
    const val TYPE_IMPORT = "import"

    /** ListenBrainz exige exactement une écoute pour `single` ; plusieurs passent par `import`. */
    fun listenType(count: Int): String = if (count == 1) TYPE_SINGLE else TYPE_IMPORT

    /** Envoi d'écoutes terminées, datées par leur début. */
    fun listens(batch: List<PendingScrobble>): String = buildJsonObject {
        put("listen_type", listenType(batch.size))
        putJsonArray("payload") {
            batch.forEach { entry ->
                addJsonObject {
                    put("listened_at", entry.timestampSec)
                    metadata(entry)
                }
            }
        }
    }.toString()

    /** Annonce « en écoute » : même forme, mais sans `listened_at`, que l'API refuse ici. */
    fun playingNow(entry: PendingScrobble): String = buildJsonObject {
        put("listen_type", TYPE_PLAYING_NOW)
        putJsonArray("payload") {
            addJsonObject { metadata(entry) }
        }
    }.toString()

    /**
     * Réponse de `validate-token` : le nom du compte si le jeton est accepté (vide si l'API ne
     * le donne pas), `null` si le jeton est refusé ou la réponse illisible.
     */
    fun validatedUser(body: String): String? = runCatching {
        val json = Json.parseToJsonElement(body).jsonObject
        if (json["valid"]?.jsonPrimitive?.booleanOrNull != true) return@runCatching null
        json["user_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }.getOrNull()

    private fun JsonObjectBuilder.metadata(entry: PendingScrobble) {
        putJsonObject("track_metadata") {
            put("artist_name", entry.artist)
            put("track_name", entry.track)
            // Un album vide serait enregistré tel quel : mieux vaut l'omettre.
            if (entry.album.isNotBlank()) put("release_name", entry.album)
            putJsonObject("additional_info") {
                if (entry.durationSec > 0) put("duration_ms", entry.durationSec * 1000)
                put("media_player", CLIENT_NAME)
                put("submission_client", CLIENT_NAME)
            }
        }
    }
}
