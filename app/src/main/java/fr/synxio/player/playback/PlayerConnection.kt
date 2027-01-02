package fr.synxio.player.playback

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.Util
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.FlowArc
import fr.synxio.player.data.model.FlowEngine
import fr.synxio.player.data.model.FlowTrack
import fr.synxio.player.data.model.RepeatMode
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.toFlowTrack
import fr.synxio.player.data.repo.MusicRepository
import fr.synxio.player.data.repo.TrackTraitsRepository
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Position de lecture, échantillonnée à part de [PlayerUiState].
 *
 * Elle change quatre fois par seconde : la garder dans l'état principal faisait
 * recomposer toute l'interface à ce rythme. Seuls la barre de progression, les paroles,
 * les chapitres et la barre fine du mini-lecteur la lisent.
 */
data class PlayerPosition(
    val positionMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val durationMs: Long = 0L,
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val buffered: Float
        get() = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

data class PlayerUiState(
    val connected: Boolean = false,
    val currentSong: Song? = null,
    /**
     * Lecture demandée : vrai aussi pendant la mise en mémoire tampon.
     *
     * C'est ce qui pilote l'icône lecture/pause. Basé sur `Player.isPlaying`, le bouton
     * clignotait sur « lecture » à chaque chargement et ne permettait pas de mettre en
     * pause une radio qui se connecte.
     */
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val ended: Boolean = false,
    val durationMs: Long = 0,
    val queue: List<Song> = emptyList(),
    val queueIndex: Int = -1,
    val priorityCount: Int = 0,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val speed: Float = 1f,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    /** Début de la boucle A-B, null si aucun point posé. */
    val loopStartMs: Long? = null,
    /** Fin de la boucle A-B, null tant que le second point n'est pas posé. */
    val loopEndMs: Long? = null,
    /** La file après le titre courant a été ordonnée par le Flow ; voir [PlayerConnection.toggleFlow]. */
    val flowActive: Boolean = false,
    val flowArc: FlowArc = FlowArc.STEADY,
    /**
     * « 127 → 129 BPM · 8A → 9A, voisines · énergie +0,1 » : pourquoi le titre suivant, en Flow.
     * Porté comme [UiText] ([FlowExplanation.summary]) ; l'écran le met en phrase.
     */
    val flowReason: UiText? = null,
) {
    val loopState: AbLoopState
        get() = when {
            loopStartMs != null && loopEndMs != null -> AbLoopState.LOOPING
            loopStartMs != null -> AbLoopState.START_SET
            else -> AbLoopState.OFF
        }
}

/** Étapes du cycle de la répétition A-B, dans l'ordre où le bouton les parcourt. */
enum class AbLoopState { OFF, START_SET, LOOPING }

/**
 * Pont entre l'UI Compose et [PlaybackService].
 *
 * Toute la lecture passe par un `MediaController` : l'UI n'a jamais de référence
 * directe à ExoPlayer, ce qui évite les fuites et garde une seule source de vérité.
 */
@Singleton
class PlayerConnection @Inject constructor(
    @ApplicationContext private val context: Context,
    private val musicRepository: MusicRepository,
    private val trackTraits: TrackTraitsRepository,
    @ApplicationScope private val scope: CoroutineScope,
    pulseSource: fr.synxio.player.playback.pulse.PulseSource,
) {

    /**
     * Flow en cours : l'arc, l'ordre d'avant (pour le second appui) et l'instantané des
     * identifiants de la file tel que le Flow l'a laissée. En mémoire seulement : après un
     * redémarrage du processus la file restaurée garde l'ordre, pas l'explication.
     */
    private class FlowState(
        val arc: FlowArc,
        val start: Int,
        val previous: List<MediaItem>?,
        val ids: List<String>,
    )

    private var flow: FlowState? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _position = MutableStateFlow(PlayerPosition())
    /** Position, tampon et durée du titre en cours ; voir [PlayerPosition]. */
    val position: StateFlow<PlayerPosition> = _position.asStateFlow()

    /** Pouls de la musique à 30 Hz, muet sans abonné ou en pause. Voir `PulseSource`. */
    val pulse: StateFlow<fr.synxio.player.playback.pulse.AudioPulse> = pulseSource.pulse

    /**
     * Erreurs de lecture, à montrer à l'utilisateur.
     *
     * Sans message, un titre illisible passait au suivant (ou la lecture s'arrêtait) sans
     * que personne ne sache pourquoi. Le code d'erreur aide aussi au diagnostic.
     */
    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errors: SharedFlow<String> = _errors

    private var controller: MediaController? = null

    /**
     * Commande émise avant que le MediaController ne soit connecté.
     *
     * Cas concret : un raccourci d'écran d'accueil déclenche « Tout mélanger » dès le
     * démarrage à froid, alors que la connexion au service prend encore quelques
     * centaines de millisecondes. Sans mise en attente, la commande était perdue.
     */
    private val pendingCommands = ArrayList<() -> Unit>()

    private inline fun whenConnected(crossinline block: () -> Unit) {
        if (controller != null) {
            block()
        } else {
            pendingCommands += { block() }
            // Service arrêté pendant que l'app était en arrière-plan : la commande le relance.
            scope.launch { connect() }
        }
    }

    /** Connexion en cours : évite d'en ouvrir une seconde en parallèle. */
    private var connecting = false

    /** Libération différée du contrôleur, voir [releaseIfIdle]. */
    private var idleReleaseJob: Job? = null

    /**
     * Commandes qui n'ont de sens que sur une file : suivant, précédent, aléatoire,
     * répétition, favori.
     *
     * Au démarrage à froid (appui sur le widget, processus éteint), la file sauvegardée
     * n'est relue qu'après le scan de la bibliothèque. Une commande arrivée avant agissait
     * sur un lecteur vide (« suivant » sans effet), ou était écrasée par la restauration
     * (l'aléatoire repassait à son ancienne valeur). Elle attend donc la file, au plus
     * [QUEUE_WAIT_MS] : sans file sauvegardée, elle s'exécute quand même.
     */
    private val pendingUntilQueue = ArrayList<() -> Unit>()
    private var queueWaitStarted = false

    private fun whenQueueReady(block: () -> Unit) = whenConnected {
        val c = controller ?: return@whenConnected
        if (c.mediaItemCount > 0) {
            block()
            return@whenConnected
        }
        pendingUntilQueue += block
        if (!queueWaitStarted) {
            queueWaitStarted = true
            scope.launch(Dispatchers.Main) {
                delay(QUEUE_WAIT_MS)
                flushQueueCommands()
            }
        }
    }

    private fun flushQueueCommands() {
        queueWaitStarted = false
        if (pendingUntilQueue.isEmpty()) return
        val commands = pendingUntilQueue.toList()
        pendingUntilQueue.clear()
        commands.forEach { it() }
        // releaseIfIdle attendait ces commandes pour lâcher le service.
        if (PlaybackService.stopRequested.value) scheduleIdleRelease()
    }

    init {
        // Une injection en arrière-plan (réveil, widget) ne doit pas démarrer les deux platines.
        // Les commandes explicites passent par whenConnected, même sans activité.
        if (fr.synxio.player.core.util.AppVisibility.foreground.value) scope.launch { connect() }
        scope.launch { tickPosition() }
        // Retour au premier plan après un arrêt du service : l'écran doit retrouver le lecteur.
        (context as? Application)?.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityStarted(activity: Activity) {
                    idleReleaseJob?.cancel()
                    if (controller == null) scope.launch { connect() }
                }
                override fun onActivityStopped(activity: Activity) = scheduleIdleRelease()
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            }
        )
        scope.launch(Dispatchers.Main) {
            PlaybackService.stopRequested.collect { if (it) scheduleIdleRelease() }
        }
        // La file affichée est reconstruite quand la bibliothèque change (tags édités,
        // rescan) : sinon elle gardait anciens titres et pochettes, ou les fiches
        // provisoires créées avant la fin du scan, jusqu'au prochain changement de file.
        scope.launch {
            musicRepository.library.collect {
                withContext(Dispatchers.Main) { syncState(rebuildQueue = true) }
            }
        }
    }

    /**
     * Ouvre la connexion au service, ce qui le crée s'il ne tourne pas.
     *
     * Sans effet si une connexion existe ou s'ouvre déjà : premier plan, commande et
     * reconnexion peuvent la demander au même moment.
     */
    private suspend fun connect(): Unit = withContext(Dispatchers.Main) {
        if (controller != null || connecting) return@withContext
        connecting = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                // Service tué (mémoire, mise à jour) ou arrêté de lui-même (inactivité,
                // app balayée sans lecture). Se reconnecter aussitôt le recréait sans
                // fin, app en arrière-plan comprise : on ne le fait donc que si l'écran
                // est affiché. Sinon, la prochaine commande ou le retour au premier plan
                // rouvre la connexion.
                override fun onDisconnected(controller: MediaController) {
                    // Contrôleur libéré volontairement (releaseIfIdle) ou déjà remplacé.
                    if (this@PlayerConnection.controller !== controller) return
                    this@PlayerConnection.controller = null
                    _state.value = _state.value.copy(connected = false, isPlaying = false)
                    _position.value = PlayerPosition()
                    if (!isAppInForeground()) return
                    scope.launch {
                        delay(RECONNECT_DELAY_MS)
                        connect()
                    }
                }
            })
            .buildAsync()
        future.addListener(
            {
                connecting = false
                runCatching { future.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(ControllerListener())
                    syncState(rebuildQueue = true)
                    // Toutes les commandes en attente, dans l'ordre : n'en garder qu'une
                    // perdait par exemple « lire » suivi de « ajouter à la file ».
                    val commands = pendingCommands.toList()
                    pendingCommands.clear()
                    commands.forEach { it() }
                }.onFailure { e ->
                    // Service injoignable (démarrage en arrière-plan refusé, processus tué) : les
                    // commandes en attente ne doivent pas partir toutes ensemble plus tard,
                    // à la prochaine ouverture de l'appli.
                    android.util.Log.w("PlayerConnection", "Connexion au service de lecture impossible", e)
                    pendingCommands.clear()
                }
            },
            androidx.core.content.ContextCompat.getMainExecutor(context),
        )
    }

    /** Laisse passer une rotation ou un changement d'activité avant de juger l'app quittée. */
    private fun scheduleIdleRelease() {
        idleReleaseJob?.cancel()
        idleReleaseJob = scope.launch(Dispatchers.Main) {
            delay(IDLE_RELEASE_DELAY_MS)
            releaseIfIdle()
        }
    }

    /**
     * Lâche le service quand il a demandé son arrêt (app balayée sans lecture, inactivité).
     *
     * Un contrôleur lié empêche stopSelf de détruire le service : le nôtre vivait aussi
     * longtemps que le processus. On ne le libère pas à chaque pause en arrière-plan pour
     * autant : sans liaison, un service en pause n'est plus au premier plan et Android
     * l'arrête au bout d'une minute environ, emportant notification et reprise Bluetooth.
     * Le retour au premier plan ou la prochaine commande rouvrent la connexion.
     */
    private fun releaseIfIdle() {
        val c = controller ?: return
        if (!PlaybackService.stopRequested.value) return
        if (isAppInForeground() || !Util.shouldShowPlayButton(c)) return
        if (pendingCommands.isNotEmpty() || pendingUntilQueue.isNotEmpty()) return
        controller = null
        _state.value = _state.value.copy(connected = false, isPlaying = false)
        _position.value = PlayerPosition()
        c.release()
    }

    /** Une activité de l'app est visible au premier plan. */
    private fun isAppInForeground(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    /**
     * Position et buffer ne génèrent pas d'événements : on les échantillonne.
     *
     * L'échantillonnage sert aussi à refermer la boucle A-B. La cadence passe à
     * [LOOP_TICK_MS] quand une boucle est active : à 250 ms, on dépasserait le point B
     * d'un quart de seconde audible avant de revenir.
     */
    private suspend fun tickPosition() {
        while (scope.isActive) {
            val looping = _state.value.loopState == AbLoopState.LOOPING
            delay(
                when {
                    !_state.value.isPlaying -> 1_000
                    looping -> LOOP_TICK_MS
                    else -> 250
                }
            )
            withContext(Dispatchers.Main) {
                val c = controller ?: return@withContext
                val position = c.currentPosition.coerceAtLeast(0)

                val start = _state.value.loopStartMs
                val end = _state.value.loopEndMs
                if (start != null && end != null && position >= end) {
                    c.seekTo(start)
                    _position.value = _position.value.copy(positionMs = start)
                    return@withContext
                }

                _position.value = PlayerPosition(
                    positionMs = position,
                    bufferedMs = c.bufferedPosition.coerceAtLeast(0),
                    durationMs = c.duration.takeIf { it > 0 } ?: 0,
                )
            }
        }
    }

    /**
     * Parcourt le cycle : poser A, poser B, effacer.
     *
     * Si le second point tombe avant le premier, les deux sont échangés plutôt que
     * refusés : reculer puis marquer la fin est un geste naturel, et produire une boucle
     * vide serait une impasse silencieuse.
     */
    fun cycleAbLoop() {
        val c = controller ?: return
        val position = c.currentPosition.coerceAtLeast(0)
        val state = _state.value

        _state.value = when (state.loopState) {
            AbLoopState.OFF -> state.copy(loopStartMs = position, loopEndMs = null)

            AbLoopState.START_SET -> {
                val start = state.loopStartMs ?: 0L
                val low = minOf(start, position)
                val high = maxOf(start, position)
                // Une boucle plus courte qu'une seconde ne produirait qu'un hoquet.
                if (high - low < MIN_LOOP_MS) {
                    state.copy(loopStartMs = null, loopEndMs = null)
                } else {
                    state.copy(loopStartMs = low, loopEndMs = high)
                }
            }

            AbLoopState.LOOPING -> state.copy(loopStartMs = null, loopEndMs = null)
        }
    }

    /**
     * Reconstruit l'état depuis le contrôleur.
     *
     * La file n'est relue que si la timeline a changé : la reconstruire à chaque pause ou
     * avancée coûtait une recherche par morceau sur le thread principal, soit des milliers
     * d'opérations pour une grande file.
     */
    private fun syncState(rebuildQueue: Boolean) {
        val c = controller ?: return
        // Résolu seulement si un élément hors bibliothèque (webradio, fichier ouvert) en a besoin.
        val unknownTitle by lazy(LazyThreadSafetyMode.NONE) { text(R.string.playback_unknown_title) }
        val previous = _state.value
        val queue = if (rebuildQueue || previous.queue.size != c.mediaItemCount) {
            // La file a changé autrement que par le Flow (ajout, retrait, nouvelle liste) :
            // l'ordre mémorisé ne vaut plus rien, l'explication non plus.
            flow?.let { if (queueIds(c) != it.ids) flow = null }
            (0 until c.mediaItemCount).mapNotNull {
                val item = c.getMediaItemAt(it)
                musicRepository.songById(item.songId) ?: item.toSynthesizedSong(unknownTitle)
            }
        } else {
            previous.queue
        }
        val current = c.currentMediaItem?.let { item ->
            musicRepository.songById(item.songId) ?: item.toSynthesizedSong(unknownTitle)
        }

        // Cet état est reconstruit à chaque événement du lecteur, y compris une simple
        // pause. La boucle A-B n'existe que côté contrôleur : sans ce report explicite,
        // le premier appui sur pause l'effacerait. Elle appartient en revanche à la
        // piste, et ne survit donc pas à un changement de morceau.
        val sameTrack = current != null && current.id == previous.currentSong?.id

        _state.value = PlayerUiState(
            connected = true,
            currentSong = current,
            isPlaying = !Util.shouldShowPlayButton(c),
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            ended = c.playbackState == Player.STATE_ENDED,
            durationMs = c.duration.takeIf { it > 0 } ?: 0,
            queue = queue,
            queueIndex = c.currentMediaItemIndex,
            priorityCount = (c.priorityEnd() - c.currentMediaItemIndex - 1).coerceAtLeast(0),
            shuffleEnabled = c.shuffleModeEnabled,
            repeatMode = when (c.repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                else -> RepeatMode.OFF
            },
            speed = c.playbackParameters.speed,
            hasNext = c.hasNextMediaItem(),
            hasPrevious = c.hasPreviousMediaItem(),
            loopStartMs = previous.loopStartMs.takeIf { sameTrack },
            loopEndMs = previous.loopEndMs.takeIf { sameTrack },
            flowActive = flow != null,
            flowArc = flow?.arc ?: FlowArc.STEADY,
            flowReason = flow?.takeIf { c.currentMediaItemIndex + 1 >= it.start }?.let { flowReason(c.currentMediaItemIndex, queue) },
        )
        _position.value = PlayerPosition(
            positionMs = c.currentPosition.coerceAtLeast(0),
            bufferedMs = c.bufferedPosition.coerceAtLeast(0),
            durationMs = c.duration.takeIf { it > 0 } ?: 0,
        )
    }

    /** Texte des ressources dans la langue de l'app (le contexte d'application garde celle du système). */
    private fun text(id: Int, vararg args: Any): String = AppLocale.localized(context).getString(id, *args)

    private inner class ControllerListener : Player.Listener {
        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            val title = controller?.currentMediaItem?.mediaMetadata?.title?.toString()
                ?: text(R.string.playback_error_this_song)
            _errors.tryEmit(text(R.string.playback_error_cannot_play, title, error.errorCodeName))
        }

        override fun onEvents(player: Player, events: Player.Events) {
            syncState(rebuildQueue = events.contains(Player.EVENT_TIMELINE_CHANGED))
            // File restaurée : les commandes du widget en attente peuvent partir.
            if (player.mediaItemCount > 0 && pendingUntilQueue.isNotEmpty()) flushQueueCommands()
        }
    }

    // --- Commandes ----------------------------------------------------------------------

    /** Remplace la file par [songs] et démarre à [startIndex]. */
    fun play(songs: List<Song>, startIndex: Int = 0) = playAt(songs, startIndex, 0L)

    fun playShortcut(songs: List<Song>, index: Int, positionMs: Long, shuffle: Boolean, minutes: Int) = whenConnected {
        val c = controller ?: return@whenConnected
        val items = songs.toMediaItems().toMutableList()
        val start = if (shuffle) items.indices.random() else index.coerceIn(items.indices)
        items[start] = items[start].withPlaybackOptions(timer = minutes)
        c.shuffleModeEnabled = false
        c.repeatMode = Player.REPEAT_MODE_OFF
        c.setMediaItems(items, start, positionMs.coerceAtLeast(0L))
        c.shuffleModeEnabled = shuffle
        c.prepare()
        c.play()
    }

    fun playAt(songs: List<Song>, startIndex: Int, positionMs: Long) {
        if (songs.isEmpty()) return
        whenConnected {
            val c = controller ?: return@whenConnected
            c.setMediaItems(songs.toMediaItems(), startIndex.coerceIn(songs.indices), positionMs.coerceAtLeast(0L))
            c.prepare()
            c.play()
        }
    }

    /**
     * Lecture d'un réveil : le service passe sur le flux alarme et monte le gain en
     * [rampSeconds], puis la file démarre. Les deux commandes partent dans l'ordre sur le
     * même canal, le mode alarme est donc en place avant le premier son.
     */
    fun playAlarm(songs: List<Song>, rampSeconds: Int) {
        if (songs.isEmpty()) return
        whenConnected {
            val c = controller ?: return@whenConnected
            c.sendCustomCommand(
                SessionCommand(PlaybackService.CMD_ALARM_MODE, Bundle.EMPTY),
                Bundle().apply { putInt(PlaybackService.ARG_RAMP_SECONDS, rampSeconds) },
            )
            c.setMediaItems(songs.toMediaItems(), 0, 0L)
            c.prepare()
            c.play()
        }
    }

    fun playSong(song: Song, context: List<Song>? = null) {
        val queue = context ?: listOf(song)
        play(queue, queue.indexOf(song).coerceAtLeast(0))
    }

    /** Démarre la lecture d'une webradio. */
    fun playRadio(station: fr.synxio.player.data.model.RadioStation) {
        whenConnected {
            val c = controller ?: return@whenConnected
            c.setMediaItem(station.toMediaItem())
            c.prepare()
            c.play()
        }
    }

    /**
     * Lit un fichier ouvert depuis une autre app (« Ouvrir avec Synxio »).
     *
     * Si le fichier fait partie de la bibliothèque, on le joue comme tel (stats, pochette,
     * favoris). Sinon on le lit tel quel, avec son nom de fichier pour titre.
     */
    fun playExternalUri(uri: android.net.Uri, displayName: String?) {
        val known = uri.lastPathSegment?.toLongOrNull()
            ?.takeIf { uri.authority == android.provider.MediaStore.AUTHORITY }
            ?.let(musicRepository::songById)
        if (known != null) return play(listOf(known))

        whenConnected {
            val c = controller ?: return@whenConnected
            val title = displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
                ?: text(R.string.playback_audio_file_title)
            val item = MediaItem.Builder()
                .setMediaId((-(uri.toString().hashCode().toLong() and 0x7FFFFFFF) - 1).toString())
                .setUri(uri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(title)
                        .setIsPlayable(true)
                        .build()
                )
                .build()
            c.setMediaItem(item)
            c.prepare()
            c.play()
        }
    }

    /** Lit [songs] dans l'ordre donné, aléatoire coupé (albums mélangés, titres dans l'ordre). */
    fun playTrip(songs: List<Song>) {
        if (songs.isEmpty()) return
        whenConnected {
            val c = controller ?: return@whenConnected
            c.shuffleModeEnabled = false
            c.repeatMode = Player.REPEAT_MODE_OFF
            c.setMediaItems(songs.map { it.toMediaItem(trip = true) }, 0, 0L)
            c.prepare()
            c.play()
        }
    }

    fun playInOrder(songs: List<Song>, clearSingleRepeat: Boolean = false) {
        if (songs.isEmpty()) return
        whenConnected {
            val c = controller ?: return@whenConnected
            c.shuffleModeEnabled = false
            if (clearSingleRepeat && c.repeatMode == Player.REPEAT_MODE_ONE) c.repeatMode = Player.REPEAT_MODE_OFF
            c.setMediaItems(songs.toMediaItems(), 0, 0L)
            c.prepare()
            c.play()
        }
    }

    /** Lance la sélection en aléatoire, en démarrant sur un titre au hasard. */
    fun shufflePlay(songs: List<Song>) {
        if (songs.isEmpty()) return
        whenConnected {
            val c = controller ?: return@whenConnected
            // Aléatoire coupé puis rétabli après la nouvelle file : le service fige alors
            // le titre de départ en tête de l'ordre aléatoire. Activé avant, l'ordre
            // tiré au hasard sautait tous les titres placés avant le point de départ.
            c.shuffleModeEnabled = false
            c.setMediaItems(songs.toMediaItems(), songs.indices.random(), 0L)
            c.shuffleModeEnabled = true
            c.prepare()
            c.play()
        }
    }

    internal fun saveSession(name: String): fr.synxio.player.data.repo.SavedSession {
        val queue = exportSession()
        return fr.synxio.player.data.repo.SavedSession(name, queue, queueItems(requireNotNull(controller)).map { it.songId })
    }

    internal fun exportSession(): fr.synxio.player.data.repo.SharedSession {
        val c = requireNotNull(controller)
        val items = queueItems(c)
        require(items.size in 1..5000 && c.currentMediaItemIndex in items.indices)
        val tracks = items.map {
            fr.synxio.player.data.repo.SyncTrack(requireNotNull(musicRepository.songById(it.songId)))
        }
        val timeline = c.currentTimeline
        val order = mutableListOf<Int>()
        if (c.shuffleModeEnabled) {
            var next = timeline.getFirstWindowIndex(true)
            while (next in items.indices && order.size < items.size) {
                order += next
                next = timeline.getNextWindowIndex(next, Player.REPEAT_MODE_OFF, true)
            }
            require(order.size == items.size)
        }
        val index = c.currentMediaItemIndex
        return fr.synxio.player.data.repo.SharedSession(
            "local", System.currentTimeMillis(), tracks, index, c.currentPosition.coerceIn(0L, tracks[index].duration),
            order, items.indices.filter { items[it].priority }, c.repeatMode,
        ).also { it.validate() }
    }

    internal fun resumeSession(preview: fr.synxio.player.data.repo.SessionPreview) {
        require(preview.playable)
        val c = requireNotNull(controller)
        val items = preview.songs.mapIndexed { i, song ->
            val item = song.toMediaItem().withPriority(i in preview.priority)
            if (i == preview.index && preview.order.isNotEmpty()) item.withPlaybackOptions(order = preview.order.toIntArray())
            else item
        }
        c.shuffleModeEnabled = false
        c.setMediaItems(items, preview.index, preview.source.positionMs.coerceAtMost(preview.songs[preview.index].durationMs))
        c.repeatMode = preview.source.repeat
        c.shuffleModeEnabled = preview.order.isNotEmpty()
        c.prepare()
        c.play()
    }

    fun playNext(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        if (c.mediaItemCount == 0) return play(songs)
        val at = c.priorityEnd()
        val added = songs.map { it.toMediaItem().withPriority(true) }
        flow?.takeIf { it.start == at }?.let { active ->
            val ids = active.ids.toMutableList().apply { addAll(at, added.map { it.mediaId }) }
            flow = FlowState(active.arc, at + added.size, active.previous, ids)
        }
        c.addMediaItems(at, added)
    }

    fun addToQueue(songs: List<Song>) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        if (c.mediaItemCount == 0) return play(songs)
        c.addMediaItems(songs.toMediaItems())
    }

    /**
     * Gère aussi les cas où `play()` seul ne fait rien : après une erreur (IDLE) il faut
     * préparer, et en fin de file (ENDED) revenir au début.
     */
    fun togglePlayPause() = whenConnected {
        val c = controller ?: return@whenConnected
        Util.handlePlayPauseButtonAction(c)
    }

    fun pause() { controller?.pause() }

    /** Reprend la lecture si elle est arrêtée ; ne fait rien si elle tourne déjà. */
    fun resume() = whenConnected {
        val c = controller ?: return@whenConnected
        if (!c.isPlaying) Util.handlePlayPauseButtonAction(c)
    }

    /** Avance (ou recule, [deltaMs] négatif) depuis la position réelle du lecteur. */
    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        if (!c.isCurrentMediaItemSeekable) return
        val duration = c.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: Long.MAX_VALUE
        seekTo((c.currentPosition + deltaMs).coerceIn(0L, duration))
    }

    fun next() = whenQueueReady {
        val c = controller ?: return@whenQueueReady
        c.seekToNextMediaItem()
        // Après une erreur le lecteur reste IDLE : changer de piste ne relançait rien.
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
    }

    /**
     * Retour arrière : redémarre le morceau au-delà de 3 secondes, sinon piste précédente.
     * `seekToPrevious` redémarre aussi le premier morceau, où l'ancien code ne faisait rien.
     */
    fun previous() = whenQueueReady {
        val c = controller ?: return@whenQueueReady
        c.seekToPrevious()
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _position.value = _position.value.copy(positionMs = positionMs)
    }

    fun seekToProgress(progress: Float) {
        val duration = _state.value.durationMs
        if (duration > 0) seekTo((duration * progress).toLong())
    }

    fun seekForward() { controller?.seekForward() }
    fun seekBack() { controller?.seekBack() }

    fun skipTo(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.seekTo(index, 0L)
    }

    fun toggleShuffle() = whenQueueReady {
        val c = controller ?: return@whenQueueReady
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun setShuffle(enabled: Boolean) = whenQueueReady {
        controller?.shuffleModeEnabled = enabled
    }

    fun cycleRepeat() = whenQueueReady {
        val c = controller ?: return@whenQueueReady
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    /** Retire l'élément [index] de la file ; rend l'élément retiré tel quel (pour « Annuler »), nul hors file. */
    fun removeFromQueue(index: Int): MediaItem? {
        val c = controller ?: return null
        if (index !in 0 until c.mediaItemCount) return null
        val item = c.getMediaItemAt(index)
        c.removeMediaItem(index)
        return item
    }

    /** Remet [item] dans la file à [index] (annulation d'un retrait), borné à la taille de la file. */
    fun insertInQueue(index: Int, item: MediaItem) {
        val c = controller ?: return
        c.addMediaItem(index.coerceIn(0, c.mediaItemCount), item)
    }

    /** Retire de la file tous les éléments de ces morceaux (fichiers supprimés). */
    fun removeSongsFromQueue(songIds: Set<Long>) {
        val c = controller ?: return
        for (index in c.mediaItemCount - 1 downTo 0) {
            if (c.getMediaItemAt(index).mediaId.toLongOrNull() in songIds) c.removeMediaItem(index)
        }
    }

    fun changePriority(index: Int) {
        val c = controller ?: return
        val start = c.currentMediaItemIndex + 1
        val end = c.priorityEnd()
        if (index !in start until c.mediaItemCount) return
        val promote = index >= end
        val destination = if (promote) end else end - 1
        val first = minOf(index, destination)
        val last = maxOf(index, destination)
        val items = (first..last).map(c::getMediaItemAt).toMutableList()
        val moved = items.removeAt(index - first).withPriority(promote)
        items.add(destination - first, moved)
        c.replaceMediaItems(first, last + 1, items)
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) {
            val start = c.currentMediaItemIndex + 1
            val end = c.priorityEnd()
            if (from < start - 1 && to == end - 1) {
                val item = c.getMediaItemAt(from).withPriority(true)
                c.removeMediaItem(from)
                c.addMediaItem(to, item)
                return
            }
            if (from in start until end && to !in start until end ||
                to in start until end && from !in start until end || from == start - 1 && end > start
            ) return
            c.moveMediaItem(from, to)
        }
    }

    /**
     * Vide la file ; rend ses éléments tels que le lecteur les avait (webradios et fichiers externes
     * compris). Nul sans lecteur connecté : rien n'a été vidé, il n'y a rien à annuler.
     */
    fun clearQueue(): List<MediaItem>? {
        val c = controller ?: return null
        val items = queueItems(c)
        c.clearMediaItems()
        return items
    }

    /**
     * Rétablit une file vidée ([QueueSnapshot]) : mêmes éléments, même titre en cours, même position.
     * Ce qui a été ajouté depuis le vidage est gardé, à la suite ([QueueSnapshot.itemsToRestore]).
     */
    fun restoreQueue(snapshot: QueueSnapshot) {
        whenConnected {
            val c = controller ?: return@whenConnected
            val items = snapshot.itemsToRestore(addedSince = queueItems(c))
            c.setMediaItems(items, snapshot.index.coerceIn(items.indices), snapshot.positionMs)
            c.prepare()
            if (snapshot.playing) c.play()
        }
    }

    /**
     * Flow (6.0, étape 7) : réordonne les titres **après** le courant par tempo, tonalité et
     * énergie ([FlowEngine]).
     *
     * [arc] null = bascule : active en « Stable », ou désactive et rétablit l'ordre d'avant si
     * la file n'a pas bougé depuis. [arc] donné = active ou change l'arc, en gardant l'ordre
     * d'origine en mémoire. Le réordonnancement passe par `replaceMediaItems` sur la seule
     * plage après le courant : la lecture ne s'interrompt pas, un seul événement de timeline.
     * Le mode aléatoire est coupé : un ordre calculé n'a pas de sens mélangé.
     */
    fun toggleFlow(arc: FlowArc? = null) {
        val c = controller ?: return
        val active = flow
        if (arc == null && active != null) {
            flow = null
            if (active.previous != null && queueIds(c) == active.ids && active.start <= c.mediaItemCount) {
                c.replaceMediaItems(active.start, c.mediaItemCount, active.previous)
            } else {
                syncState(rebuildQueue = false)
            }
            return
        }
        val start = c.priorityEnd()
        val items = (start until c.mediaItemCount).map { c.getMediaItemAt(it) }
        if (items.size < 2) return
        val tracks = items.mapIndexed { index, item ->
            val song = musicRepository.songById(item.songId)
            song?.toFlowTrack(index.toLong(), trackTraits.traitsFor(song)) ?: FlowTrack(index.toLong(), "", 0f, -1, 0f)
        }
        if (tracks.count { it.hasData } < 2) {
            _errors.tryEmit(text(R.string.playback_flow_not_enough_analysed))
            return
        }
        val currentSong = c.getMediaItemAt(start - 1).let { musicRepository.songById(it.songId) }
        val head = currentSong?.toFlowTrack(-1L, trackTraits.traitsFor(currentSong))
        val chosen = arc ?: FlowArc.STEADY
        val order = FlowEngine.order(listOfNotNull(head) + tracks, startId = head?.id, arc = chosen).filter { it >= 0 }
        val reordered = order.map { items[it.toInt()] }
        val before = (0 until start).map { c.getMediaItemAt(it).mediaId }
        if (c.shuffleModeEnabled) c.shuffleModeEnabled = false
        flow = FlowState(chosen, start, active?.previous ?: items, before + reordered.map { it.mediaId })
        c.replaceMediaItems(start, c.mediaItemCount, reordered)
    }

    private fun queueItems(c: MediaController): List<MediaItem> =
        (0 until c.mediaItemCount).map(c::getMediaItemAt)

    private fun queueIds(c: MediaController): List<String> =
        (0 until c.mediaItemCount).map { c.getMediaItemAt(it).mediaId }

    private fun flowReason(index: Int, queue: List<Song>): UiText? {
        val current = queue.getOrNull(index) ?: return null
        val next = queue.getOrNull(index + 1) ?: return null
        return FlowEngine.explain(
            current.toFlowTrack(0L, trackTraits.traitsFor(current)),
            next.toFlowTrack(1L, trackTraits.traitsFor(next)),
        ).summary
    }

    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        controller?.playbackParameters = PlaybackParameters(speed, pitch)
    }

    fun toggleFavorite() = whenQueueReady { sendCommand(PlaybackService.CMD_TOGGLE_FAVORITE) }

    fun startSleepTimer(
        durationMs: Long, finishCurrentTrack: Boolean, adaptive: Boolean = false, chapterEndMs: Long? = null,
    ) = sendCommand(
        PlaybackService.CMD_SLEEP_TIMER,
        Bundle().apply {
            putLong(PlaybackService.ARG_DURATION_MS, durationMs)
            if (chapterEndMs != null) putLong(PlaybackService.ARG_CHAPTER_END_MS, chapterEndMs)
            putBoolean(PlaybackService.ARG_FINISH_TRACK, finishCurrentTrack)
            putBoolean(PlaybackService.ARG_ADAPTIVE, adaptive)
        },
    )

    fun switchQueue() = sendCommand(PlaybackService.CMD_SWITCH_QUEUE)

    fun rewindSleep(point: BookPoint) = sendCommand(PlaybackService.CMD_REWIND_SLEEP, Bundle().apply {
        putLong("songId", point.songId)
        putLong("position", point.positionMs)
    })

    fun cancelSleepTimer() = sendCommand(PlaybackService.CMD_CANCEL_SLEEP_TIMER)

    // En attente si le contrôleur se connecte encore : une commande du widget arrive
    // souvent processus froid, avant la fin de la connexion au service.
    private fun sendCommand(action: String, args: Bundle = Bundle.EMPTY) = whenConnected {
        controller?.sendCustomCommand(SessionCommand(action, Bundle.EMPTY), args)
    }

    /** L'identifiant de session audio courant, pour brancher un visualiseur. */
    val currentMediaItem: MediaItem? get() = controller?.currentMediaItem

    private companion object {
        /** Attente maximale de la file restaurée pour une commande du widget. */
        const val QUEUE_WAIT_MS = 6_000L

        /** Cadence d'échantillonnage quand une boucle A-B est active. */
        const val LOOP_TICK_MS = 60L
        /** En dessous, la boucle ne produirait qu'un hoquet au lieu d'une phrase. */
        const val MIN_LOOP_MS = 1_000L
        const val RECONNECT_DELAY_MS = 1_000L
        const val IDLE_RELEASE_DELAY_MS = 1_000L
    }
}
