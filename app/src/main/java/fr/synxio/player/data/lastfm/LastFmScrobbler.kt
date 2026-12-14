package fr.synxio.player.data.lastfm

import android.util.Log
import fr.synxio.player.BuildConfig
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * Scrobbling Last.fm (API 2.0).
 *
 * Règle officielle : un morceau compte quand il a été écouté au-delà de la moitié
 * de sa durée ou plus de 4 minutes, et qu'il dure au moins 30 secondes.
 */
@Singleton
class LastFmScrobbler @Inject constructor(
    private val http: OkHttpClient,
    private val settings: SettingsRepository,
    @ApplicationContext private val context: Context,
) {

    /** Un seul envoi à la fois : la file est lue, complétée puis réécrite d'un bloc. */
    private val queueMutex = Mutex()
    private val pendingFile get() = File(context.filesDir, PENDING_FILE)

    val isConfigured: Boolean
        get() = BuildConfig.LASTFM_API_KEY.isNotBlank() && BuildConfig.LASTFM_SECRET.isNotBlank()

    fun qualifies(song: Song, listenedMs: Long): Boolean =
        song.durationMs >= 30_000 &&
            (listenedMs >= song.durationMs / 2 || listenedMs >= 4 * 60_000)

    /** Authentification « mobile » : identifiants échangés une fois contre une clé de session. */
    suspend fun login(username: String, password: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val params = mapOf(
                    "method" to "auth.getMobileSession",
                    "username" to username,
                    "password" to password,
                    "api_key" to BuildConfig.LASTFM_API_KEY,
                )
                val json = post(params)
                val sessionKey = json.getJSONObject("session").getString("key")
                val name = json.getJSONObject("session").optString("name", username)
                check(sessionKey.isNotBlank()) { "Empty Last.fm session" }
                check(settings.setLastFmSession(sessionKey, name)) { "Last.fm session not saved" }
                sessionKey
            }
        }

    suspend fun logout() {
        if (!settings.setLastFmSession("", "")) return
        // Les écoutes en attente appartenaient à ce compte : pas question de les verser au suivant.
        withContext(Dispatchers.IO) { queueMutex.withLock { pendingFile.delete() } }
    }

    suspend fun updateNowPlaying(song: Song) = send(song, timestampSec = null)

    /**
     * Déclare l'écoute, avec toutes celles restées en attente. Sans réseau, tout est gardé sur
     * disque et repart au prochain titre : une écoute hors ligne n'est plus perdue.
     */
    suspend fun scrobble(song: Song, startedAtSec: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            val current = settings.settings.first()
            if (!isConfigured || !current.scrobbleEnabled || current.lastFmSessionKey.isBlank()) {
                return@withContext Result.success(Unit)
            }
            queueMutex.withLock {
                val entry = PendingScrobble(
                    timestampSec = startedAtSec,
                    artist = song.displayArtist,
                    track = song.title,
                    album = song.displayAlbum,
                    durationSec = song.durationMs / 1000,
                )
                val stored = runCatching { ScrobbleQueue.decode(pendingFile.readText()) }.getOrDefault(emptyList())
                var pending = ScrobbleQueue.prune(stored + entry, System.currentTimeMillis() / 1000)
                val result = runCatching {
                    while (pending.isNotEmpty()) {
                        val batch = pending.take(ScrobbleQueue.BATCH_SIZE)
                        try {
                            post(
                                ScrobbleQueue.batchParams(batch) + mapOf(
                                    "method" to "track.scrobble",
                                    "api_key" to BuildConfig.LASTFM_API_KEY,
                                    "sk" to current.lastFmSessionKey,
                                )
                            )
                        } catch (e: LastFmApiException) {
                            // Paramètres refusés : ce lot ne passera jamais, il ne doit pas bloquer la file.
                            if (e.code != ERROR_INVALID_PARAMETERS) throw e
                            Log.w(TAG, "Batch rejected, dropped (${batch.size})", e)
                        }
                        pending = pending.drop(batch.size)
                    }
                }.onFailure { Log.w(TAG, "Scrobble kept for later (${pending.size} pending)", it) }
                runCatching {
                    if (pending.isEmpty()) pendingFile.delete() else pendingFile.writeText(ScrobbleQueue.encode(pending))
                }.onFailure { Log.w(TAG, "Pending scrobbles not saved", it) }
                result
            }
        }

    private suspend fun send(song: Song, timestampSec: Long?): Result<Unit> =
        withContext(Dispatchers.IO) {
            val current = settings.settings.first()
            if (!isConfigured || !current.scrobbleEnabled || current.lastFmSessionKey.isBlank()) {
                return@withContext Result.success(Unit)
            }

            runCatching {
                val params = buildMap {
                    put("method", if (timestampSec == null) "track.updateNowPlaying" else "track.scrobble")
                    put("artist", song.displayArtist)
                    put("track", song.title)
                    put("album", song.displayAlbum)
                    put("duration", (song.durationMs / 1000).toString())
                    put("api_key", BuildConfig.LASTFM_API_KEY)
                    put("sk", current.lastFmSessionKey)
                    timestampSec?.let { put("timestamp", it.toString()) }
                }
                post(params)
                Unit
            }.onFailure { Log.w(TAG, "Scrobble échoué pour ${song.title}", it) }
        }

    private fun post(params: Map<String, String>): JSONObject {
        val signed = params + ("api_sig" to signature(params)) + ("format" to "json")
        val body = FormBody.Builder().apply { signed.forEach { (k, v) -> add(k, v) } }.build()
        val request = Request.Builder().url(ENDPOINT).post(body).build()

        http.newCall(request).execute().use { response ->
            val payload = response.body.string().orEmpty()
            val json = JSONObject(payload)
            if (json.has("error")) throw LastFmApiException(json.optInt("error"), json.optString("message"))
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return json
        }
    }

    /** Signature Last.fm : concaténation clé+valeur triée par clé, suffixée du secret, en MD5. */
    private fun signature(params: Map<String, String>): String {
        val raw = params.toSortedMap().entries.joinToString("") { "${it.key}${it.value}" } +
            BuildConfig.LASTFM_SECRET
        return MessageDigest.getInstance("MD5")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private class LastFmApiException(val code: Int, message: String) : Exception("Last.fm $code: $message")

    private companion object {
        const val TAG = "LastFmScrobbler"
        const val PENDING_FILE = "lastfm_pending.tsv"
        const val ERROR_INVALID_PARAMETERS = 6
        const val ENDPOINT = "https://ws.audioscrobbler.com/2.0/"
    }
}
