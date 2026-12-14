package fr.synxio.player.data.listenbrainz

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.data.lastfm.PendingScrobble
import fr.synxio.player.data.lastfm.ScrobbleQueue
import fr.synxio.player.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** Verdict de `validate-token`. */
sealed interface ListenBrainzTokenCheck {
    /** Jeton accepté ; [userName] peut être vide si l'API ne le renvoie pas. */
    data class Valid(val userName: String) : ListenBrainzTokenCheck
    object Invalid : ListenBrainzTokenCheck
    /** Pas de réponse exploitable : on ne sait pas, le jeton n'est pas condamné. */
    object Unreachable : ListenBrainzTokenCheck
}

/**
 * Scrobbling ListenBrainz, à côté de Last.fm et avec la même règle : un morceau compte au-delà
 * de la moitié de sa durée ou de 4 minutes, s'il dure au moins 30 secondes.
 *
 * Aucun compte applicatif : l'utilisateur colle son jeton personnel, qui ne doit jamais
 * apparaître dans un journal.
 */
@Singleton
class ListenBrainzScrobbler @Inject constructor(
    private val http: OkHttpClient,
    private val settings: SettingsRepository,
    @ApplicationContext private val context: Context,
) {

    /** Un seul envoi à la fois : la file est lue, complétée puis réécrite d'un bloc. */
    private val queueMutex = Mutex()
    private val pendingFile get() = File(context.filesDir, PENDING_FILE)

    /**
     * Jeton refusé par l'API (HTTP 401). Gardé en mémoire : tant que l'utilisateur ne l'a pas
     * changé, on ne rappelle pas le serveur, mais les écoutes continuent de s'empiler sur disque.
     */
    @Volatile
    private var rejectedToken: String? = null
    private val _tokenRejected = MutableStateFlow(false)
    val tokenRejected: StateFlow<Boolean> = _tokenRejected.asStateFlow()

    fun qualifies(song: Song, listenedMs: Long): Boolean =
        song.durationMs >= 30_000 &&
            (listenedMs >= song.durationMs / 2 || listenedMs >= 4 * 60_000)

    /** Enregistre (ou efface, si vide) le jeton ; un nouveau jeton repart sans soupçon. */
    suspend fun setToken(token: String) {
        val clean = token.trim()
        if (!settings.setListenBrainzToken(clean)) return
        clearRejection()
        // Jeton retiré : les écoutes en attente appartenaient à ce compte, pas au suivant.
        // Un jeton simplement remplacé (régénéré après un refus) garde la file.
        if (clean.isBlank()) withContext(Dispatchers.IO) { queueMutex.withLock { pendingFile.delete() } }
    }

    suspend fun validateToken(token: String): ListenBrainzTokenCheck =
        withContext(Dispatchers.IO) {
            val clean = token.trim()
            if (clean.isBlank()) return@withContext ListenBrainzTokenCheck.Invalid
            val verdict = runCatching<ListenBrainzTokenCheck> {
                val request = Request.Builder()
                    .url(VALIDATE_URL)
                    .header(AUTH_HEADER, AUTH_SCHEME + clean)
                    .get()
                    .build()
                http.newCall(request).execute().use { response ->
                    // Hors 200, l'API ne se prononce pas sur le jeton (limite de débit, panne).
                    if (response.code != 200) return@use ListenBrainzTokenCheck.Unreachable
                    val user = ListenBrainzPayload.validatedUser(response.body.string())
                    if (user == null) ListenBrainzTokenCheck.Invalid else ListenBrainzTokenCheck.Valid(user)
                }
            }.onFailure { Log.w(TAG, "Token check failed", it) }
                .getOrDefault(ListenBrainzTokenCheck.Unreachable)
            // Seul le jeton enregistré compte pour l'envoi : un verdict sur un autre n'y change rien.
            if (clean == settings.settings.first().listenBrainzToken) {
                if (verdict is ListenBrainzTokenCheck.Valid) clearRejection()
                if (verdict is ListenBrainzTokenCheck.Invalid) markRejected(clean)
            }
            verdict
        }

    suspend fun updateNowPlaying(song: Song): Result<Unit> =
        withContext(Dispatchers.IO) {
            val current = settings.settings.first()
            val token = current.listenBrainzToken
            if (!current.listenBrainzEnabled || token.isBlank() || rejectedToken == token) {
                return@withContext Result.success(Unit)
            }
            runCatching {
                val code = post(token, ListenBrainzPayload.playingNow(song.toPending(timestampSec = 0)))
                if (code == HTTP_UNAUTHORIZED) markRejected(token)
                if (code !in 200..299) throw ListenBrainzHttpException(code)
            }.onFailure { Log.w(TAG, "Now playing not sent", it) }
        }

    /**
     * Déclare l'écoute, avec toutes celles restées en attente. Sans réseau, tout est gardé sur
     * disque et repart au prochain titre.
     */
    suspend fun scrobble(song: Song, startedAtSec: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            val current = settings.settings.first()
            val token = current.listenBrainzToken
            if (!current.listenBrainzEnabled || token.isBlank()) {
                return@withContext Result.success(Unit)
            }
            queueMutex.withLock {
                val stored = runCatching { ScrobbleQueue.decode(pendingFile.readText()) }.getOrDefault(emptyList())
                var pending = ScrobbleQueue.prune(stored + song.toPending(startedAtSec), System.currentTimeMillis() / 1000)
                val result = runCatching {
                    // Jeton déjà refusé : inutile de rappeler l'API, la file attend le prochain jeton.
                    if (rejectedToken == token) throw ListenBrainzHttpException(HTTP_UNAUTHORIZED)
                    while (pending.isNotEmpty()) {
                        val batch = pending.take(ScrobbleQueue.BATCH_SIZE)
                        val code = post(token, ListenBrainzPayload.listens(batch))
                        when {
                            code in 200..299 -> Unit
                            // Corps refusé : ce lot ne passera jamais, il ne doit pas bloquer la file.
                            code == HTTP_BAD_REQUEST -> Log.w(TAG, "Batch rejected, dropped (${batch.size})")
                            code == HTTP_UNAUTHORIZED -> {
                                markRejected(token)
                                throw ListenBrainzHttpException(code)
                            }
                            else -> throw ListenBrainzHttpException(code)
                        }
                        pending = pending.drop(batch.size)
                    }
                }.onFailure { Log.w(TAG, "Listens kept for later (${pending.size} pending)", it) }
                runCatching {
                    if (pending.isEmpty()) pendingFile.delete() else pendingFile.writeText(ScrobbleQueue.encode(pending))
                }.onFailure { Log.w(TAG, "Pending listens not saved", it) }
                result
            }
        }

    /** Renvoie le code HTTP ; une panne réseau lève une `IOException`. */
    private fun post(token: String, json: String): Int {
        val request = Request.Builder()
            .url(SUBMIT_URL)
            .header(AUTH_HEADER, AUTH_SCHEME + token)
            .post(json.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        return http.newCall(request).execute().use { it.code }
    }

    private fun markRejected(token: String) {
        rejectedToken = token
        _tokenRejected.value = true
    }

    private fun clearRejection() {
        rejectedToken = null
        _tokenRejected.value = false
    }

    private fun Song.toPending(timestampSec: Long) = PendingScrobble(
        timestampSec = timestampSec,
        artist = displayArtist,
        track = title,
        album = displayAlbum,
        durationSec = durationMs / 1000,
    )

    /** Le message ne porte que le code : jamais d'en-tête, donc jamais le jeton. */
    private class ListenBrainzHttpException(val code: Int) : Exception("ListenBrainz HTTP $code")

    private companion object {
        const val TAG = "ListenBrainzScrobbler"
        const val PENDING_FILE = "listenbrainz_pending.tsv"
        const val SUBMIT_URL = "https://api.listenbrainz.org/1/submit-listens"
        const val VALIDATE_URL = "https://api.listenbrainz.org/1/validate-token"
        const val AUTH_HEADER = "Authorization"
        const val AUTH_SCHEME = "Token "
        const val HTTP_BAD_REQUEST = 400
        const val HTTP_UNAUTHORIZED = 401
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
