package fr.synxio.player.playback

import fi.iki.elonen.NanoHTTPD
import fr.synxio.player.core.util.NetworkUtils
import fr.synxio.player.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Textes de la page web, résolus par l'appelant dans la langue de l'app : le serveur n'a pas
 * de `Context`. [languageTag] renseigne l'attribut `lang` de la page.
 */
data class PartyTexts(
    val languageTag: String,
    val idleTitle: String,
    val idleArtist: String,
    val waitingTitle: String,
    val live: String,
    val paused: String,
    val footer: String,
    val queueTitle: String,
    val queueEmpty: String,
    val searchHint: String,
    val noResults: String,
    val add: String,
    val vote: String,
    val added: String,
    val yours: String,
    val locked: String,
    val errorRate: String,
    val errorPending: String,
    val errorQueued: String,
    val errorGeneric: String,
)

/** Version « invité » d'un morceau : le chemin du fichier et le reste du modèle ne sortent pas. */
internal fun Song.toPartyTrack() = PartyTrack(
    id = id,
    title = title,
    artist = displayArtist,
    album = displayAlbum,
    durationMs = durationMs,
)

/**
 * Page web « Synxio Party » servie aux invités du même réseau local : titre en cours, file à
 * venir, recherche dans la bibliothèque de l'hôte, ajout en fin de file et votes.
 *
 * Sécurité :
 * - le serveur se lie à l'adresse IPv4 Wi-Fi de l'appareil (jamais 0.0.0.0, qui exposerait
 *   aussi le réseau mobile ou un VPN) ; sans réseau local, il reste sur la boucle locale ;
 * - chaque démarrage tire un jeton aléatoire (128 bits, URL-safe) placé en préfixe de chemin :
 *   `http://<ip>:8080/<jeton>/`. Toute autre URL répond 404, quelle que soit la méthode ;
 * - aucun en-tête CORS : la page et son API sont servies depuis la même origine ;
 * - les modifications passent par POST, avec un corps borné, un cookie d'invité émis par le
 *   serveur (HttpOnly, SameSite=Strict) et une origine identique à celle de la page ;
 * - les règles (une voix par invité, cadence des ajouts) vivent dans [PartyJukebox] ;
 * - la page n'appelle aucune ressource externe : le jeton ne fuit vers aucun tiers.
 *
 * L'URL complète (avec jeton) est publiée dans [activeUrl] pour l'écran Party (QR code).
 */
class PartyServer(
    private val texts: PartyTexts,
    port: Int = DEFAULT_PORT,
    private val host: PartyHost? = null,
    private val bindAddress: String = NetworkUtils.findLanIpv4Address() ?: LOOPBACK,
) : NanoHTTPD(bindAddress, port) {

    private val token: String = newToken()
    private val jukebox = PartyJukebox()

    /** Une modification à la fois : vérifier, agir sur le lecteur puis enregistrer ne se croisent pas. */
    private val mutationLock = Any()

    /** URL à partager (QR code), jeton compris. Valide une fois le serveur démarré. */
    val url: String get() = "http://$bindAddress:$listeningPort/$token/"

    override fun start(timeout: Int, daemon: Boolean) {
        super.start(timeout, daemon)
        // Chaque soirée repart ouverte : un verrou oublié la veille ne doit pas surprendre l'hôte.
        _controls.value = PartyControls()
        running = this
        // Sur la boucle locale, l'URL n'est d'aucune utilité pour les invités.
        _activeUrl.value = if (bindAddress == LOOPBACK) null else url
    }

    override fun stop() {
        val published = runCatching { url }.getOrNull()
        super.stop()
        if (running === this) running = null
        if (published != null) _activeUrl.compareAndSet(published, null)
    }

    @Volatile private var currentSong: Song? = null
    @Volatile private var isPlaying: Boolean = false
    @Volatile private var currentPosition: Long = 0
    @Volatile private var lastUpdate: Long = System.currentTimeMillis()

    /** File à venir gardée une seconde : dix invités ne font pas dix allers-retours vers le lecteur. */
    @Volatile private var cachedUpcoming: List<Long> = emptyList()
    @Volatile private var cachedAt: Long = 0

    fun updateState(song: Song?, playing: Boolean, position: Long) {
        currentSong = song
        isPlaying = playing
        currentPosition = position
        lastUpdate = System.currentTimeMillis()
        // Un changement de titre décale la file : la prochaine requête la relit.
        cachedAt = 0
    }

    override fun serve(session: IHTTPSession): Response =
        runCatching { dispatch(session) }
            .onFailure { android.util.Log.w(TAG, "Request failed", it) }
            .getOrElse { closing(secured(empty(Response.Status.INTERNAL_ERROR))) }

    private fun dispatch(session: IHTTPSession): Response {
        // Le jeton d'abord : sans lui, rien ne révèle qu'une route existe.
        val route = route(session.uri, token)
        if (route == Route.NOT_FOUND) return closing(secured(empty(Response.Status.NOT_FOUND)))

        val mutation = route == Route.ADD || route == Route.VOTE
        val allowed = if (mutation) session.method == Method.POST
        else session.method == Method.GET || session.method == Method.HEAD
        if (!allowed) return closing(secured(empty(Response.Status.METHOD_NOT_ALLOWED)))
        if ((session.queryParameterString?.length ?: 0) > MAX_QUERY_STRING) {
            return closing(secured(empty(Response.Status.BAD_REQUEST)))
        }

        // Invité = identifiant émis par ce serveur. Un cookie inconnu ou forgé est ignoré.
        var guest = guestIdFromCookie(session.headers["cookie"])?.takeIf(jukebox::touch)
        var issued: String? = null
        if (guest == null && (route == Route.PAGE || route == Route.STATUS)) {
            val fresh = newToken()
            if (jukebox.register(fresh)) {
                guest = fresh
                issued = fresh
            }
        }

        val response = when (route) {
            Route.PAGE -> newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", pageHtml())
            Route.STATUS -> statusResponse(guest)
            Route.SEARCH -> searchResponse(session, guest)
            Route.ADD -> mutationResponse(session, guest, isVote = false)
            Route.VOTE -> mutationResponse(session, guest, isVote = true)
            Route.NOT_FOUND -> empty(Response.Status.NOT_FOUND)
        }
        if (issued != null) {
            // Limité au chemin du jeton, illisible par le script, jamais envoyé depuis un autre site.
            response.addHeader("Set-Cookie", "$GUEST_COOKIE=$issued; Path=/$token/; Max-Age=$COOKIE_MAX_AGE_S; HttpOnly; SameSite=Strict")
        }
        return secured(response)
    }

    private fun empty(status: Response.Status): Response = newFixedLengthResponse(status, MIME_PLAINTEXT, "")

    private fun json(status: Response.Status, body: JSONObject): Response =
        newFixedLengthResponse(status, JSON_MIME, body.toString())

    private fun failure(status: Response.Status, code: String): Response =
        json(status, JSONObject().put("ok", false).put("error", code))

    /** Ferme la connexion : un corps refusé sans être lu polluerait la requête suivante. */
    private fun closing(response: Response): Response = response.apply { addHeader("Connection", "close") }

    /** En-têtes communs : pas de cache, pas de Referer, aucune ressource externe autorisée. */
    private fun secured(response: Response): Response = response.apply {
        addHeader("Cache-Control", "no-store")
        addHeader("Referrer-Policy", "no-referrer")
        addHeader("X-Content-Type-Options", "nosniff")
        addHeader("X-Frame-Options", "DENY")
        addHeader("Content-Security-Policy", CSP)
    }

    /** File à venir, relue au plus une fois par seconde ; l'ancienne sert si le lecteur ne répond pas. */
    private fun upcomingIds(): List<Long> {
        val now = System.currentTimeMillis()
        if (now - cachedAt < QUEUE_CACHE_MS) return cachedUpcoming
        val ids = host?.upcoming() ?: return cachedUpcoming
        cachedUpcoming = ids
        cachedAt = now
        jukebox.prune(ids)
        return ids
    }

    private fun trackJson(track: PartyTrack): JSONObject = JSONObject()
        // En chaîne : un identifiant 64 bits ne tient pas toujours dans un nombre JavaScript.
        .put("id", track.id.toString())
        .put("title", track.title)
        .put("artist", track.artist)
        .put("album", track.album)
        .put("duration", track.durationMs)

    private fun statusResponse(guest: String?): Response {
        val song = currentSong
        val playing = isPlaying
        val controls = _controls.value
        val body = JSONObject()
        body.put("title", song?.title ?: texts.idleTitle)
        body.put("artist", song?.displayArtist ?: texts.idleArtist)
        body.put("album", song?.displayAlbum ?: "")
        val estimatedPosition = if (playing) currentPosition + (System.currentTimeMillis() - lastUpdate) else currentPosition
        body.put("position", estimatedPosition.coerceAtLeast(0L))
        body.put("duration", song?.durationMs ?: 0L)
        body.put("playing", playing)
        body.put("locked", controls.locked)
        body.put("canAdd", guest != null && host != null && controls.addAllowed)
        body.put("canVote", guest != null && host != null && controls.voteAllowed)

        val upcoming = upcomingIds()
        val queue = JSONArray()
        var shown = 0
        for ((index, id) in upcoming.withIndex()) {
            if (shown >= MAX_QUEUE_ITEMS) break
            // Au-delà du début de la file, seuls les titres portés par les invités sont listés.
            if (index >= QUEUE_HEAD && !jukebox.isGuestTrack(id)) continue
            val track = host?.track(id) ?: continue
            val view = jukebox.view(guest, id)
            queue.put(
                trackJson(track)
                    .put("votes", view.votes)
                    .put("voted", view.voted)
                    .put("mine", view.mine)
            )
            shown++
        }
        body.put("queue", queue)
        body.put("queueSize", upcoming.size)

        // Pas d'en-tête CORS : seule la page servie par ce serveur (même origine) lit l'API.
        return json(Response.Status.OK, body)
    }

    private fun searchResponse(session: IHTTPSession, guest: String?): Response {
        val library = host ?: return failure(Response.Status.SERVICE_UNAVAILABLE, ERR_HOST)
        if (guest == null) return failure(Response.Status.FORBIDDEN, ERR_GUEST)
        if (!_controls.value.addAllowed) return failure(Response.Status.FORBIDDEN, ERR_LOCKED)
        val query = session.parameters["q"]?.firstOrNull()?.trim().orEmpty()
        if (query.length > MAX_QUERY_CHARS) return failure(Response.Status.BAD_REQUEST, ERR_BAD)
        val results = JSONArray()
        if (query.length >= MIN_QUERY_CHARS) {
            if (!jukebox.allowSearch(guest)) return failure(Response.Status.TOO_MANY_REQUESTS, ERR_RATE)
            library.search(query, MAX_RESULTS).take(MAX_RESULTS).forEach { results.put(trackJson(it)) }
        }
        return json(Response.Status.OK, JSONObject().put("ok", true).put("results", results))
    }

    private fun mutationResponse(session: IHTTPSession, guest: String?, isVote: Boolean): Response {
        // Le corps est lu (ou refusé) avant toute autre réponse, pour laisser la connexion propre.
        val body = readBody(session) ?: return closing(failure(Response.Status.PAYLOAD_TOO_LARGE, ERR_BAD))
        val songId = parseSongId(body) ?: return failure(Response.Status.BAD_REQUEST, ERR_BAD)
        // Un navigateur joint toujours Origin à un POST : une autre origine est un autre site.
        val origin = session.headers["origin"]
        if (origin != null && origin != "http://$bindAddress:$listeningPort") {
            return failure(Response.Status.FORBIDDEN, ERR_GUEST)
        }
        if (guest == null) return failure(Response.Status.FORBIDDEN, ERR_GUEST)
        val player = host ?: return failure(Response.Status.SERVICE_UNAVAILABLE, ERR_HOST)
        val controls = _controls.value
        if (if (isVote) !controls.voteAllowed else !controls.addAllowed) {
            return failure(Response.Status.FORBIDDEN, ERR_LOCKED)
        }
        // L'identifiant doit désigner un morceau de la bibliothèque, pas un nombre au hasard.
        if (player.track(songId) == null) return failure(Response.Status.NOT_FOUND, ERR_UNKNOWN)

        synchronized(mutationLock) {
            val upcoming = player.upcoming() ?: return failure(Response.Status.SERVICE_UNAVAILABLE, ERR_HOST)
            if (isVote) {
                when (jukebox.vote(guest, songId, upcoming)) {
                    PartyJukebox.VoteVerdict.OK -> Unit
                    PartyJukebox.VoteVerdict.UNKNOWN_GUEST -> return failure(Response.Status.FORBIDDEN, ERR_GUEST)
                    PartyJukebox.VoteVerdict.ALREADY_VOTED -> return failure(Response.Status.CONFLICT, ERR_VOTED)
                    PartyJukebox.VoteVerdict.NOT_IN_QUEUE -> return failure(Response.Status.NOT_FOUND, ERR_GONE)
                }
                player.reorder { fresh -> jukebox.plan(fresh) }
            } else {
                when (jukebox.checkAdd(guest, songId, upcoming)) {
                    PartyJukebox.AddVerdict.OK -> Unit
                    PartyJukebox.AddVerdict.UNKNOWN_GUEST -> return failure(Response.Status.FORBIDDEN, ERR_GUEST)
                    PartyJukebox.AddVerdict.RATE_LIMITED -> return failure(Response.Status.TOO_MANY_REQUESTS, ERR_RATE)
                    PartyJukebox.AddVerdict.TOO_MANY_PENDING -> return failure(Response.Status.TOO_MANY_REQUESTS, ERR_PENDING)
                    PartyJukebox.AddVerdict.ALREADY_QUEUED -> return failure(Response.Status.CONFLICT, ERR_QUEUED)
                }
                if (!player.enqueue(songId)) return failure(Response.Status.SERVICE_UNAVAILABLE, ERR_HOST)
                jukebox.recordAdd(guest, songId)
            }
            cachedAt = 0
        }
        return json(Response.Status.OK, JSONObject().put("ok", true))
    }

    /** Lit le corps annoncé par Content-Length, refusé s'il est absent ou dépasse [MAX_BODY_BYTES]. */
    private fun readBody(session: IHTTPSession): String? {
        val length = session.headers["content-length"]?.trim()?.toIntOrNull() ?: return null
        if (length !in 1..MAX_BODY_BYTES) return null
        val buffer = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = session.inputStream.read(buffer, read, length - read)
            if (n < 0) return null
            read += n
        }
        return String(buffer, Charsets.UTF_8)
    }

    private fun pageHtml(): String {
        // Textes insérés dans le script : JSONObject.quote échappe guillemets, antislash et « </ ».
        val idleTitleJs = JSONObject.quote(texts.idleTitle)
        val liveJs = JSONObject.quote(texts.live)
        val pausedJs = JSONObject.quote(texts.paused)
        val queueEmptyJs = JSONObject.quote(texts.queueEmpty)
        val noResultsJs = JSONObject.quote(texts.noResults)
        val addJs = JSONObject.quote(texts.add)
        val voteJs = JSONObject.quote(texts.vote)
        val addedJs = JSONObject.quote(texts.added)
        val yoursJs = JSONObject.quote(texts.yours)
        val lockedJs = JSONObject.quote(texts.locked)
        val errorRateJs = JSONObject.quote(texts.errorRate)
        val errorPendingJs = JSONObject.quote(texts.errorPending)
        val errorQueuedJs = JSONObject.quote(texts.errorQueued)
        val errorGenericJs = JSONObject.quote(texts.errorGeneric)
        return """
            <!DOCTYPE html>
            <html lang="${escapeHtml(texts.languageTag)}">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Synxio Party</title>
                <style>
                    * { box-sizing: border-box; margin: 0; padding: 0; }
                    [hidden] { display: none !important; }
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, Roboto, sans-serif;
                        background: radial-gradient(circle at 50% 0%, #201736, #0e0d13 70%) fixed;
                        background-color: #0e0d13;
                        color: #ffffff;
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        min-height: 100vh;
                        padding: 16px 14px 96px;
                        overflow-x: hidden;
                    }
                    .card {
                        background: rgba(30, 26, 44, 0.72);
                        border: 1px solid rgba(255, 255, 255, 0.12);
                        border-radius: 28px;
                        box-shadow: 0 16px 40px rgba(0, 0, 0, 0.5);
                        width: 100%;
                        max-width: 460px;
                        padding: 20px;
                        margin-bottom: 14px;
                    }
                    .now { text-align: center; }
                    .live-badge {
                        display: inline-flex;
                        align-items: center;
                        gap: 8px;
                        background: rgba(255, 255, 255, 0.08);
                        padding: 6px 14px;
                        border-radius: 20px;
                        font-size: 0.8rem;
                        font-weight: 600;
                        letter-spacing: 0.5px;
                        margin-bottom: 16px;
                    }
                    .dot {
                        width: 8px;
                        height: 8px;
                        border-radius: 50%;
                        background: #4ade80;
                        box-shadow: 0 0 10px #4ade80;
                    }
                    .dot.paused { background: #f59e0b; box-shadow: 0 0 10px #f59e0b; }
                    .artwork-disc {
                        width: 96px;
                        height: 96px;
                        margin: 0 auto 16px;
                        border-radius: 50%;
                        background: linear-gradient(135deg, #7c3aed, #ec4899);
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        box-shadow: 0 8px 24px rgba(124, 58, 237, 0.4);
                        border: 3px solid rgba(255, 255, 255, 0.2);
                    }
                    .spinning { animation: rotate 15s linear infinite; }
                    @keyframes rotate { from { transform: rotate(0deg); } to { transform: rotate(360deg); } }
                    @media (prefers-reduced-motion: reduce) { .spinning { animation: none; } }
                    .disc-center {
                        width: 28px;
                        height: 28px;
                        background: #12101a;
                        border-radius: 50%;
                        border: 3px solid rgba(255, 255, 255, 0.3);
                    }
                    h1 { font-size: 1.3rem; font-weight: 700; line-height: 1.25; margin-bottom: 4px; overflow-wrap: anywhere; }
                    h2 { font-size: 1rem; font-weight: 600; color: #c4b5fd; margin-bottom: 2px; overflow-wrap: anywhere; }
                    h3 { font-size: 0.8rem; font-weight: 700; letter-spacing: 1.2px; text-transform: uppercase; color: #c4b5fd; margin-bottom: 8px; }
                    .album { font-size: 0.85rem; color: #94a3b8; margin-bottom: 14px; overflow-wrap: anywhere; }
                    .progress-container { width: 100%; background: rgba(255, 255, 255, 0.1); height: 6px; border-radius: 3px; overflow: hidden; }
                    .progress-fill { height: 100%; background: linear-gradient(90deg, #8b5cf6, #d946ef); width: 0%; border-radius: 3px; transition: width 0.4s linear; }
                    .time-labels { display: flex; justify-content: space-between; font-size: 0.78rem; font-weight: 600; color: #94a3b8; margin-top: 8px; }
                    .notice { text-align: center; color: #fbbf24; font-weight: 600; font-size: 0.92rem; }
                    input {
                        width: 100%;
                        min-height: 48px;
                        border-radius: 24px;
                        border: 1px solid rgba(255, 255, 255, 0.16);
                        background: rgba(255, 255, 255, 0.06);
                        color: #ffffff;
                        font-size: 1rem;
                        padding: 0 18px;
                        outline: none;
                    }
                    input:focus { border-color: #8b5cf6; }
                    input::placeholder { color: #94a3b8; }
                    ul { list-style: none; }
                    .row { display: flex; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px solid rgba(255, 255, 255, 0.07); }
                    .row:last-child { border-bottom: none; }
                    .row-text { flex: 1; min-width: 0; }
                    .row-title { font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                    .row-meta { font-size: 0.84rem; color: #94a3b8; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
                    .empty { color: #94a3b8; font-size: 0.9rem; padding: 10px 0; text-align: center; }
                    button {
                        flex: none;
                        min-width: 48px;
                        min-height: 48px;
                        padding: 0 14px;
                        border-radius: 24px;
                        border: 1px solid rgba(255, 255, 255, 0.16);
                        background: rgba(255, 255, 255, 0.08);
                        color: #ffffff;
                        font-size: 0.95rem;
                        font-weight: 700;
                    }
                    button.add { background: linear-gradient(135deg, #7c3aed, #d946ef); border: none; font-size: 1.3rem; }
                    button.voted { background: rgba(139, 92, 246, 0.35); border-color: #8b5cf6; }
                    button:disabled { opacity: 0.55; }
                    button.voted:disabled { opacity: 1; }
                    .toast {
                        position: fixed;
                        left: 50%;
                        bottom: 24px;
                        transform: translateX(-50%);
                        max-width: 90%;
                        background: #2a2040;
                        border: 1px solid rgba(255, 255, 255, 0.16);
                        border-radius: 20px;
                        padding: 12px 18px;
                        font-size: 0.92rem;
                        opacity: 0;
                        pointer-events: none;
                        transition: opacity 0.2s ease;
                    }
                    .toast.show { opacity: 1; }
                    .footer { margin-top: 6px; font-size: 0.78rem; color: #64748b; }
                </style>
            </head>
            <body>
                <div class="card now">
                    <div class="live-badge">
                        <span class="dot" id="live-dot"></span>
                        <span id="live-text">${escapeHtml(texts.live)}</span>
                    </div>
                    <div class="artwork-disc spinning" id="disc"><div class="disc-center"></div></div>
                    <h1 id="title">${escapeHtml(texts.waitingTitle)}</h1>
                    <h2 id="artist">Synxio Media Player</h2>
                    <p class="album" id="album"></p>
                    <div class="progress-container"><div class="progress-fill" id="progress"></div></div>
                    <div class="time-labels">
                        <span id="current-time">0:00</span>
                        <span id="total-time">0:00</span>
                    </div>
                </div>

                <div class="card notice" id="notice" hidden>${escapeHtml(texts.locked)}</div>

                <div class="card" id="search" hidden>
                    <input id="q" type="search" maxlength="$MAX_QUERY_CHARS" autocomplete="off" placeholder="${escapeHtml(texts.searchHint)}" aria-label="${escapeHtml(texts.searchHint)}">
                    <ul id="results"></ul>
                </div>

                <div class="card">
                    <h3>${escapeHtml(texts.queueTitle)}</h3>
                    <ul id="queue"></ul>
                </div>

                <p class="footer">${escapeHtml(texts.footer)}</p>
                <div class="toast" id="toast" role="status" aria-live="polite"></div>

                <script>
                (function () {
                    var API = '/$token/api/';
                    var T = {
                        idle: $idleTitleJs, live: $liveJs, paused: $pausedJs,
                        queueEmpty: $queueEmptyJs, noResults: $noResultsJs,
                        add: $addJs, vote: $voteJs, added: $addedJs, yours: $yoursJs,
                        errGeneric: $errorGenericJs
                    };
                    var ERR = { rate: $errorRateJs, pending: $errorPendingJs, queued: $errorQueuedJs, locked: $lockedJs };
                    var last = null, lastAt = 0, queueKey = null, searchTimer = null, toastTimer = null;

                    function byId(id) { return document.getElementById(id); }

                    // Tout texte passe par textContent : rien de ce qui vient du serveur n'est interprété.
                    function el(tag, cls, text) {
                        var e = document.createElement(tag);
                        if (cls) e.className = cls;
                        if (text != null) e.textContent = text;
                        return e;
                    }

                    function formatTime(ms) {
                        if (ms <= 0 || isNaN(ms)) return '0:00';
                        var total = Math.floor(ms / 1000);
                        var seconds = total % 60;
                        return Math.floor(total / 60) + ':' + (seconds < 10 ? '0' : '') + seconds;
                    }

                    function toast(message) {
                        var t = byId('toast');
                        t.textContent = message;
                        t.classList.add('show');
                        clearTimeout(toastTimer);
                        toastTimer = setTimeout(function () { t.classList.remove('show'); }, 2600);
                    }

                    function meta(t) { return t.album ? t.artist + ' · ' + t.album : t.artist; }

                    function row(t, button, prefix) {
                        var li = el('li', 'row');
                        var text = el('div', 'row-text');
                        text.appendChild(el('div', 'row-title', t.title));
                        text.appendChild(el('div', 'row-meta', prefix ? prefix + ' · ' + meta(t) : meta(t)));
                        li.appendChild(text);
                        li.appendChild(button);
                        return li;
                    }

                    function send(path, id, onOk, onFail) {
                        fetch(API + path, {
                            method: 'POST',
                            cache: 'no-store',
                            credentials: 'same-origin',
                            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                            body: 'id=' + encodeURIComponent(id)
                        }).then(function (r) { return r.json(); }).then(function (d) {
                            if (d.ok) { onOk(); } else { toast(ERR[d.error] || T.errGeneric); onFail(); }
                            refresh();
                        }).catch(function () { toast(T.errGeneric); onFail(); });
                    }

                    function paintProgress() {
                        if (!last || last.duration <= 0) {
                            byId('progress').style.width = '0%';
                            byId('current-time').textContent = '0:00';
                            byId('total-time').textContent = '0:00';
                            return;
                        }
                        var position = last.position + (last.playing ? Date.now() - lastAt : 0);
                        position = Math.min(last.duration, Math.max(0, position));
                        byId('current-time').textContent = formatTime(position);
                        byId('total-time').textContent = formatTime(last.duration);
                        byId('progress').style.width = (position / last.duration * 100) + '%';
                    }

                    function renderQueue(d) {
                        var key = JSON.stringify([d.queue, d.queueSize, d.canVote]);
                        if (key === queueKey) return;
                        queueKey = key;
                        var list = byId('queue');
                        list.textContent = '';
                        if (!d.queue.length) { list.appendChild(el('li', 'empty', T.queueEmpty)); return; }
                        d.queue.forEach(function (t) {
                            var b = el('button', t.voted ? 'vote voted' : 'vote', '▲ ' + t.votes);
                            b.type = 'button';
                            b.setAttribute('aria-label', T.vote + ' (' + t.votes + ')');
                            b.disabled = !d.canVote || t.voted;
                            b.addEventListener('click', function () {
                                b.disabled = true;
                                send('vote', t.id, function () {}, function () { queueKey = null; });
                            });
                            list.appendChild(row(t, b, t.mine ? T.yours : null));
                        });
                        var rest = d.queueSize - d.queue.length;
                        if (rest > 0) list.appendChild(el('li', 'empty', '+ ' + rest));
                    }

                    function renderResults(items) {
                        var list = byId('results');
                        list.textContent = '';
                        if (!items.length) { list.appendChild(el('li', 'empty', T.noResults)); return; }
                        items.forEach(function (t) {
                            var b = el('button', 'add', '+');
                            b.type = 'button';
                            b.setAttribute('aria-label', T.add);
                            b.addEventListener('click', function () {
                                b.disabled = true;
                                send('add', t.id, function () { toast(T.added); }, function () { b.disabled = false; });
                            });
                            list.appendChild(row(t, b, null));
                        });
                    }

                    function search() {
                        var q = byId('q').value.trim();
                        if (q.length < $MIN_QUERY_CHARS) { byId('results').textContent = ''; return; }
                        fetch(API + 'search?q=' + encodeURIComponent(q), { cache: 'no-store', credentials: 'same-origin' })
                            .then(function (r) { return r.ok ? r.json() : null; })
                            .then(function (d) { if (d && d.ok && byId('q').value.trim() === q) renderResults(d.results); })
                            .catch(function () {});
                    }

                    function render(d) {
                        byId('title').textContent = d.title || T.idle;
                        byId('artist').textContent = d.artist || '';
                        byId('album').textContent = d.album || '';
                        byId('disc').classList.toggle('spinning', d.playing);
                        byId('live-dot').classList.toggle('paused', !d.playing);
                        byId('live-text').textContent = d.playing ? T.live : T.paused;
                        byId('notice').hidden = !d.locked;
                        byId('search').hidden = !d.canAdd;
                        paintProgress();
                        renderQueue(d);
                    }

                    function refresh() {
                        fetch(API + 'status', { cache: 'no-store', credentials: 'same-origin' })
                            .then(function (r) { return r.json(); })
                            .then(function (d) { last = d; lastAt = Date.now(); render(d); })
                            .catch(function () {});
                    }

                    byId('q').addEventListener('input', function () {
                        clearTimeout(searchTimer);
                        searchTimer = setTimeout(search, 350);
                    });
                    setInterval(refresh, 2000);
                    setInterval(paintProgress, 500);
                    refresh();
                })();
                </script>
            </body>
            </html>
        """.trimIndent()
    }

    internal enum class Route { PAGE, STATUS, SEARCH, ADD, VOTE, NOT_FOUND }

    companion object {
        const val DEFAULT_PORT = 8080

        /** Attente maximale du fil du lecteur par une requête d'invité. */
        const val HOST_TIMEOUT_MS = 2_000L

        private const val TAG = "PartyServer"
        private const val LOOPBACK = "127.0.0.1"
        private const val JSON_MIME = "application/json; charset=utf-8"
        private const val CSP =
            "default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; form-action 'none'; frame-ancestors 'none'"

        private const val GUEST_COOKIE = "sxp"
        private const val COOKIE_MAX_AGE_S = 43_200

        /** Corps d'un POST : un identifiant de morceau tient en quelques octets. */
        private const val MAX_BODY_BYTES = 2_048
        private const val MAX_QUERY_STRING = 512
        private const val MAX_QUERY_CHARS = 64
        private const val MIN_QUERY_CHARS = 2
        private const val MAX_RESULTS = 30

        /** Début de file toujours montré ; au-delà, seuls les titres ajoutés ou votés. */
        private const val QUEUE_HEAD = 40
        private const val MAX_QUEUE_ITEMS = 80
        private const val QUEUE_CACHE_MS = 1_000L

        private const val ERR_BAD = "bad"
        private const val ERR_GUEST = "guest"
        private const val ERR_HOST = "host"
        private const val ERR_LOCKED = "locked"
        private const val ERR_UNKNOWN = "unknown"
        private const val ERR_RATE = "rate"
        private const val ERR_PENDING = "pending"
        private const val ERR_QUEUED = "queued"
        private const val ERR_VOTED = "voted"
        private const val ERR_GONE = "gone"

        private val _activeUrl = MutableStateFlow<String?>(null)

        /** URL (jeton compris) du serveur Party en cours, ou null s'il est arrêté / hors réseau local. */
        val activeUrl: StateFlow<String?> = _activeUrl.asStateFlow()

        private val _startFailed = MutableStateFlow(false)

        /** Vrai quand aucun port n'a pu être ouvert : l'écran le dit au lieu d'attendre sans fin. */
        val startFailed: StateFlow<Boolean> = _startFailed.asStateFlow()

        private val _controls = MutableStateFlow(PartyControls())

        /** Réglages de l'hôte, lus à chaque requête : un changement s'applique tout de suite. */
        val controls: StateFlow<PartyControls> = _controls.asStateFlow()

        fun updateControls(transform: (PartyControls) -> PartyControls) = _controls.update(transform)

        @Volatile private var running: PartyServer? = null

        /** Invités vus ces dernières secondes sur le serveur en cours (0 s'il est arrêté). */
        fun connectedGuests(): Int = running?.jukebox?.recentGuests() ?: 0

        /** Démarre sur le premier port libre à partir de [DEFAULT_PORT] ; null si tous sont pris. */
        fun startOnFreePort(texts: PartyTexts, host: PartyHost? = null): PartyServer? {
            for (port in DEFAULT_PORT until DEFAULT_PORT + PORT_ATTEMPTS) {
                val server = runCatching { PartyServer(texts, port, host).apply { start() } }
                    .onFailure { android.util.Log.w(TAG, "Port $port unavailable", it) }
                    .getOrNull()
                if (server != null) {
                    _startFailed.value = false
                    return server
                }
            }
            _startFailed.value = true
            return null
        }

        private const val PORT_ATTEMPTS = 5

        /** Texte inséré dans le HTML de la page : les caractères actifs sont neutralisés. */
        internal fun escapeHtml(text: String): String = buildString(text.length) {
            for (c in text) when (c) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                // Guillemet droit, par son code : un littéral de caractère tromperait le compteur de textes.
                else -> if (c.code == 34) append("&quot;") else append(c)
            }
        }

        private val random = SecureRandom()

        /** Jeton aléatoire de 128 bits, encodé en Base64 URL-safe sans remplissage (22 caractères). */
        internal fun newToken(): String {
            val bytes = ByteArray(16).also(random::nextBytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        private val SONG_ID = Regex("id=([0-9]{1,18})")
        private val GUEST_ID = Regex("[A-Za-z0-9_-]{22}")

        /** Corps `id=<nombre>` d'un ajout ou d'un vote ; tout autre contenu est refusé. */
        internal fun parseSongId(body: String?): Long? =
            body?.trim()?.let(SONG_ID::matchEntire)?.groupValues?.get(1)?.toLongOrNull()

        /** Identifiant d'invité lu dans l'en-tête Cookie, seulement s'il a la forme d'un jeton émis ici. */
        internal fun guestIdFromCookie(header: String?): String? {
            if (header == null || header.length > 4_096) return null
            for (part in header.split(';')) {
                val name = part.substringBefore('=').trim()
                if (name != GUEST_COOKIE || '=' !in part) continue
                val value = part.substringAfter('=').trim()
                if (GUEST_ID.matches(value)) return value
            }
            return null
        }

        /**
         * Associe un chemin de requête à une ressource. Le premier segment doit être le jeton
         * (comparaison à temps constant) ; tout le reste répond 404.
         */
        internal fun route(uri: String?, token: String): Route {
            val path = uri?.removePrefix("/") ?: return Route.NOT_FOUND
            val first = path.substringBefore('/')
            val rest = if ('/' in path) path.substringAfter('/') else ""
            if (token.isEmpty() || !MessageDigest.isEqual(first.toByteArray(), token.toByteArray())) {
                return Route.NOT_FOUND
            }
            return when (rest) {
                "" -> Route.PAGE
                "api/status" -> Route.STATUS
                "api/search" -> Route.SEARCH
                "api/add" -> Route.ADD
                "api/vote" -> Route.VOTE
                else -> Route.NOT_FOUND
            }
        }
    }
}
