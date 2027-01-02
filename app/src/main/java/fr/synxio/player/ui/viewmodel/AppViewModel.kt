package fr.synxio.player.ui.viewmodel

import android.content.Context
import fr.synxio.player.data.repo.AuroraStore
import fr.synxio.player.data.repo.CalendarTheme
import fr.synxio.player.data.repo.Marker
import fr.synxio.player.data.repo.SavedSession
import fr.synxio.player.data.repo.SessionPreview
import android.content.Intent
import android.net.Uri
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.core.content.edit
import fr.synxio.player.R
import fr.synxio.player.playback.needsRecap
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.data.media.DeleteOutcome
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.AlbumSort
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.ArtistSort
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.data.repo.Library
import fr.synxio.player.data.repo.MusicRepository
import fr.synxio.player.data.repo.PlaylistRepository
import fr.synxio.player.data.repo.RulePlaylist
import fr.synxio.player.data.repo.RulePlaylistRepository
import fr.synxio.player.data.repo.SearchResults
import fr.synxio.player.data.repo.ShareCardRepository
import fr.synxio.player.data.repo.SimilarityRepository
import fr.synxio.player.data.repo.SmartPlaylist
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.data.repo.SmartPlaylistRepository
import fr.synxio.player.playback.AbLoopState
import fr.synxio.player.playback.PlayerConnection
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.playback.PlayerUiState
import fr.synxio.player.playback.SleepTimer
import fr.synxio.player.playback.SleepTimerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import fr.synxio.player.core.prefs.carSettings
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel partagé par tout le graphe de navigation.
 *
 * Bibliothèque, lecteur, réglages et favoris sont utilisés par presque chaque écran :
 * les regrouper évite de re-câbler les mêmes dépôts dans huit ViewModels différents.
 */
@OptIn(kotlinx.coroutines.FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playlistRepository: PlaylistRepository,
    private val relocation: fr.synxio.player.data.repo.LibraryRelocation,
    private val trackTraits: fr.synxio.player.data.repo.TrackTraitsRepository,
    private val passages: fr.synxio.player.data.repo.PassageRepository,
    internal val sync: fr.synxio.player.data.repo.ListeningSync,
    private val settingsRepository: SettingsRepository,
    private val player: PlayerConnection,
    private val sleepTimer: SleepTimer,
    private val listeningMemory: fr.synxio.player.playback.ListeningMemory,
    private val shareCardRepository: ShareCardRepository,
    private val similarityRepository: SimilarityRepository,
    private val rulePlaylistRepository: RulePlaylistRepository,
    private val radioRepository: fr.synxio.player.data.repo.RadioRepository,
    private val moodRadioRepository: fr.synxio.player.data.repo.MoodRadioRepository,
    private val equalizerController: fr.synxio.player.playback.EqualizerController,
    audioOutputMonitor: fr.synxio.player.playback.AudioOutputMonitor,
    smartPlaylistRepository: SmartPlaylistRepository,
    dailyMixRepository: fr.synxio.player.data.repo.DailyMixRepository,
    memoryRepository: fr.synxio.player.data.repo.MemoryRepository,
    insightsRepository: fr.synxio.player.data.repo.InsightsRepository,
    budsMonitor: fr.synxio.player.buds.BudsMonitor,
    private val ratingRepository: fr.synxio.player.data.repo.RatingRepository,
    private val showSpeedDao: fr.synxio.player.data.db.ShowSpeedDao,
    private val podcastProgressDao: fr.synxio.player.data.db.PodcastProgressDao,
    private val aurora: AuroraStore,
    private val chapterRepository: fr.synxio.player.data.repo.ChapterRepository,
    private val bookmarkDao: fr.synxio.player.data.db.BookmarkDao,
    private val diagnostics: fr.synxio.player.core.diag.Diagnostics,
    carDetector: fr.synxio.player.core.car.CarDetector,
    private val runSession: fr.synxio.player.playback.RunSession,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    /** Texte dans la langue de l'app (et non celle du système). */
    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocale.localized(appContext).getString(id, *args)

    private fun qty(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        AppLocale.localized(appContext).resources.getQuantityString(id, count, *args)

    /** Voiture Bluetooth connectée, pour le mode voiture. */
    val carConnected: StateFlow<fr.synxio.player.core.car.CarDevice?> = carDetector.connected

    /** « Quitter avec la voiture » : une émission à chaque déconnexion qui le demande. */
    val carExitRequests: Flow<Unit> = carDetector.connected
        .runningFold<fr.synxio.player.core.car.CarDevice?, Pair<fr.synxio.player.core.car.CarDevice?, fr.synxio.player.core.car.CarDevice?>>(null to null) { acc, now -> acc.second to now }
        .filter { (before, now) -> before != null && now == null }
        .filter {
            fr.synxio.player.core.car.carActions(
                fr.synxio.player.core.car.CarEvent.DISCONNECTED,
                settingsRepository.settings.first().carSettings(),
                foreground = true,
            ).contains(fr.synxio.player.core.car.CarAction.ExitDriveMode)
        }
        .map { }

    /** Positions de reprise des podcasts et chapitres, par identifiant de morceau. */
    val listeningPositions: StateFlow<Map<Long, fr.synxio.player.data.db.PodcastProgressEntity>> =
        podcastProgressDao.observeAll()
            .map { list -> list.associateBy { it.songId } }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /**
     * Progression de chaque livre audio, par chemin de dossier (un dossier = un livre).
     *
     * Tirée des positions enregistrées par le service : elle suit la lecture à dix
     * secondes près, et chaque pause.
     */
    /**
     * Chapitres intégrés aux fichiers de livres audio (m4b, mp3 à trames CHAP), par
     * identifiant de morceau. Seuls les fichiers qui en déclarent figurent ici.
     */
    internal val calendar = aurora.theme.stateIn(viewModelScope, SharingStarted.Eagerly, CalendarTheme())
    internal val sessions = aurora.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    internal val chapterEdits = aurora.chapters.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    internal fun changeCalendar(change: (CalendarTheme) -> CalendarTheme) = saveAurora {
        aurora.updateTheme(change)
    }

    private fun saveAurora(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emit(str(R.string.a95_invalid))
            }
        }
    }

    internal fun saveSession(name: String, previous: SavedSession? = null, refresh: Boolean = false) = saveAurora {
        val saved = if (previous == null || refresh) player.saveSession(name) else previous.copy(name = name)
        aurora.updateSessions { list ->
            require(previous == null || previous in list)
            list.filterNot { it == previous } + saved
        }
        emit(str(R.string.a95_saved))
    }

    internal fun deleteSession(item: SavedSession) = saveAurora {
        aurora.updateSessions { it - item }
    }

    internal suspend fun sessionPreview(item: SavedSession): SessionPreview =
        withContext(Dispatchers.IO) { item.preview(musicRepository.songsById.value, sync.resolverForLibrary()) }

    internal fun playSession(item: SavedSession, preview: SessionPreview, keep: String?) = saveAurora {
        require(sessionPreview(item) == preview && preview.playable)
        if (keep != null) {
            val current = player.saveSession(keep)
            aurora.updateSessions { it + current }
        }
        player.resumeSession(preview)
    }

    internal fun changeChapter(song: Song, base: List<Marker>, previous: Long?, marker: Marker?) = saveAurora {
        aurora.updateChapter(song, base, previous, marker)
    }

    internal fun resetChapters(song: Song) = saveAurora { aurora.resetChapters(song.id) }

    val embeddedChapters: StateFlow<Map<Long, List<fr.synxio.player.data.media.Chapter>>> =
        combine(musicRepository.library.map { it.audiobooks }.distinctUntilChanged(), chapterEdits) { books, edits ->
            books to edits
        }.mapLatest { (books, edits) ->
            val chapters = chapterRepository.chaptersOf(books).toMutableMap()
            books.forEach { book -> edits[book.id]?.chapters(book)?.let { chapters[book.id] = it } }
            chapters
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val bookProgress: StateFlow<Map<String, fr.synxio.player.data.model.BookProgress>> = combine(
        musicRepository.library.map { it.audiobooks }.distinctUntilChanged(),
        listeningPositions,
        embeddedChapters,
    ) { books, byId, embedded ->
        books.groupBy { it.folderPath }.mapNotNull { (path, chapters) ->
            fr.synxio.player.data.model.BookProgress.of(chapters.inBookOrder(), byId, embedded)?.let { path to it }
        }.toMap()
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val profilePrefs = appContext.getSharedPreferences("listening_profiles", Context.MODE_PRIVATE)
    private val profilesJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
    val profiles = kotlinx.coroutines.flow.MutableStateFlow(
        runCatching {
            profilesJson.decodeFromString<fr.synxio.player.data.model.ListeningProfiles>(
                profilePrefs.getString("profiles", null) ?: "{}",
            )
        }.getOrDefault(fr.synxio.player.data.model.ListeningProfiles())
    )
    internal val nextVolume = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    internal val profilePanel = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    private fun saveProfiles(value: fr.synxio.player.data.model.ListeningProfiles) {
        profilePrefs.edit { putString("profiles", profilesJson.encodeToString(
            fr.synxio.player.data.model.ListeningProfiles.serializer(), value,
        )) }
        profiles.value = value
    }

    fun saveShortcut(item: fr.synxio.player.data.model.ListeningShortcut, previous: String? = null) {
        if (!item.valid()) return
        val current = profiles.value
        saveProfiles(current.copy(shortcuts = current.shortcuts.filterNot { it.name == previous || it.name == item.name } + item))
    }

    fun removeShortcut(name: String) {
        val current = profiles.value
        saveProfiles(current.copy(shortcuts = current.shortcuts.filterNot { it.name == name }))
    }

    fun saveSeries(series: fr.synxio.player.data.model.BookSeries, previous: String? = null) {
        val current = profiles.value
        if (series.name.isBlank() || series.volumes.isEmpty()) return
        val updated = current.series.filterNot { it.name == previous || it.name == series.name }
            .map { it.copy(volumes = it.volumes - series.volumes.toSet()) }.filter { it.volumes.isNotEmpty() }
        saveProfiles(current.copy(series = updated + series))
    }

    fun removeSeries(name: String) {
        val current = profiles.value
        saveProfiles(current.copy(series = current.series.filterNot { it.name == name }))
    }

    fun playShortcut(item: fr.synxio.player.data.model.ListeningShortcut) {
        val files = if (item.book != null) library.value.audiobooks.filter { it.folderPath == item.book }.inBookOrder()
        else playlists.value.firstOrNull { it.id == item.playlist }?.songs.orEmpty()
        if (!item.valid() || files.isEmpty()) {
            showMessage(str(R.string.profile_missing))
            return
        }
        viewModelScope.launch {
            settingsRepository.applyListeningShortcut(item)
            if (item.book != null) {
                val key = fr.synxio.player.data.model.ShowKeys.of(files.first()) ?: return@launch
                showSpeedDao.put(fr.synxio.player.data.db.ShowSpeedEntity(key, item.speed))
                val saved = bookProgress.value[item.book]?.takeUnless { it.finished }
                player.playShortcut(files, saved?.fileIndex ?: 0, saved?.filePositionMs ?: 0L, false, item.minutes)
            } else player.playShortcut(files, 0, 0L, item.shuffle, item.minutes)
            if (item.minutes > 0) emit(str(R.string.player_msg_sleep_in, item.minutes))
        }
    }

    private val recapPrefs = appContext.getSharedPreferences("book_recaps", Context.MODE_PRIVATE)
    internal val recap = kotlinx.coroutines.flow.MutableStateFlow<fr.synxio.player.playback.BookReturn?>(null)

    /** Un livre fini repart du premier chapitre, une absence prolongée propose un rappel. */
    fun resumeBook(chapters: List<Song>) {
        if (chapters.isEmpty()) return
        val ordered = chapters.inBookOrder()
        val progress = bookProgress.value[ordered.first().folderPath]
        if (progress != null && progress.needsRecap(System.currentTimeMillis() / 1000)) {
            val previous = fr.synxio.player.data.model.bookChapters(ordered, embeddedChapters.value)
                .getOrNull(progress.chapterIndex - 1)
            val minutes = recapPrefs.getInt(ordered.first().folderPath, 2).coerceIn(1, 15)
            recap.value = fr.synxio.player.playback.BookReturn(ordered, progress, previous, minutes)
            return
        }
        val index = if (progress == null || progress.finished) 0 else progress.fileIndex
        val position = progress?.takeUnless { it.finished }?.filePositionMs ?: 0L
        player.playAt(ordered, index.coerceIn(0, ordered.lastIndex), position)
    }

    /**
     * Saute à [positionMs] dans le fichier [songId] d'un livre (chapitre, signet).
     *
     * Transmettre la position avec la file évite de démarrer le fichier à zéro.
     * Enregistrer aussi la cible pour les chapitres commençant à zéro.
     */
    fun jumpInBook(files: List<Song>, songId: Long, positionMs: Long) {
        val ordered = files.inBookOrder()
        val index = ordered.indexOfFirst { it.id == songId }
        if (index < 0) return
        if (player.state.value.currentSong?.id == songId) {
            player.seekTo(positionMs)
            player.resume()
            return
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                podcastProgressDao.saveProgress(
                    fr.synxio.player.data.db.PodcastProgressEntity(
                        songId = songId,
                        positionMs = positionMs.coerceAtLeast(0L),
                        lastPlayedSec = System.currentTimeMillis() / 1000,
                    )
                )
            }
            player.playAt(ordered, index, positionMs)
        }
    }

    /** Signets du livre rangé dans [bookPath], dans l'ordre de création. */
    fun bookmarks(bookPath: String): kotlinx.coroutines.flow.Flow<List<fr.synxio.player.data.db.BookmarkEntity>> =
        bookmarkDao.observeFor(bookPath)

    /** Pose un signet dans le fichier [song] d'un livre, à [positionMs], avec une note facultative. */
    fun addBookmark(song: Song, positionMs: Long, note: String) {
        if (!song.isAudiobook) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                bookmarkDao.insert(
                    fr.synxio.player.data.db.BookmarkEntity(
                        songId = song.id,
                        songPath = song.path,
                        bookPath = song.folderPath,
                        positionMs = positionMs.coerceAtLeast(0L),
                        note = note.trim(),
                        createdAt = System.currentTimeMillis(),
                    )
                )
            }
            _messages.emit(str(R.string.player_msg_bookmark_added, positionMs.asDuration()))
        }
    }

    /** Supprime un signet et propose « Annuler », qui le remet tel quel (spec 7.0 §3). */
    fun deleteBookmarkWithUndo(bookmark: fr.synxio.player.data.db.BookmarkEntity) = viewModelScope.launch {
        withContext(Dispatchers.IO) { bookmarkDao.delete(bookmark.id) }
        _actionMessages.emit(
            ActionMessage(str(R.string.player_msg_bookmark_deleted), str(R.string.common_action_cancel)) {
                viewModelScope.launch { withContext(Dispatchers.IO) { bookmarkDao.restore(bookmark) } }
            }
        )
    }

    /**
     * Saute à un signet. Le fichier est retrouvé par son identifiant, sinon par son chemin
     * (identifiant changé après une réindexation).
     */
    fun openBookmark(files: List<Song>, bookmark: fr.synxio.player.data.db.BookmarkEntity) {
        val file = files.firstOrNull { it.id == bookmark.songId } ?: files.firstOrNull { it.path == bookmark.songPath }
        if (file == null) {
            viewModelScope.launch { _messages.emit(str(R.string.player_msg_bookmark_file_missing)) }
            return
        }
        jumpInBook(files, file.id, bookmark.positionMs)
    }

    /**
     * Marque des épisodes ou les chapitres d'un livre comme lus (chacun à sa fin) ou non
     * lus (position oubliée). [label] nomme ce qui a été marqué dans la confirmation.
     */
    fun setPlayed(songs: List<Song>, played: Boolean, label: String) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (played) {
                    podcastProgressDao.saveAll(
                        fr.synxio.player.data.model.markedPlayed(songs, System.currentTimeMillis() / 1000)
                    )
                } else {
                    podcastProgressDao.deleteFor(songs.map { it.id })
                }
            }
            _messages.emit(str(if (played) R.string.player_msg_marked_played else R.string.player_msg_marked_unplayed, label))
        }
    }

    val similarityProgress = similarityRepository.progress
    val similarityAnalysedCount = similarityRepository.analysedCount
    
    fun analyseLibrary() = similarityRepository.analyseLibrary(library.value.songs)
    
    fun playMoodRadio(mood: fr.synxio.player.data.repo.Mood) {
        val mix = moodRadioRepository.generateMix(mood, library.value.songs)
        if (mix.isNotEmpty()) {
            player.play(mix, 0)
        } else {
            viewModelScope.launch { _messages.emit(str(R.string.player_msg_radio_not_enough_data)) }
        }
    }

    val topRadios: StateFlow<List<fr.synxio.player.data.model.RadioStation>> = kotlinx.coroutines.flow.flow {
        emit(radioRepository.getTopRadios(100))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteRadios: StateFlow<List<fr.synxio.player.data.model.RadioStation>> = radioRepository.favoriteStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Sortie audio active (casque, Bluetooth, voiture). Le lecteur et les profils
     * partagent la même observation de la sortie Android.
     */
    val audioOutput: StateFlow<fr.synxio.player.playback.AudioOutput> = audioOutputMonitor.output
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), fr.synxio.player.playback.AudioOutput.Speaker)

    /** Galaxy Buds connectés (modèle, batterie), pour la pastille de sortie du lecteur. */
    val buds: StateFlow<fr.synxio.player.buds.BudsState?> = budsMonitor.state

    fun toggleRadioFavorite(station: fr.synxio.player.data.model.RadioStation) {
        radioRepository.toggleFavorite(station)
    }

    suspend fun searchRadios(query: String): List<fr.synxio.player.data.model.RadioStation> {
        return radioRepository.searchRadios(query)
    }

    suspend fun getRadiosByTag(tag: String): List<fr.synxio.player.data.model.RadioStation> {
        return radioRepository.getRadiosByTag(tag)
    }

    suspend fun getTopWorldRadios(): List<fr.synxio.player.data.model.RadioStation> {
        return radioRepository.getTopWorldRadios()
    }

    val smartPlaylists: StateFlow<List<SmartPlaylist>> = smartPlaylistRepository.playlists
    val dailyMixes: StateFlow<List<fr.synxio.player.data.model.DailyMix>> = dailyMixRepository.mixes
    val memories: StateFlow<List<fr.synxio.player.data.model.Memory>> = memoryRepository.memories
    /** Insights d'écoute pour la puce de l'accueil ; `null` tant que rien n'est calculé. */
    val insights: StateFlow<fr.synxio.player.data.model.Insights?> = insightsRepository.insights
    val rulePlaylists: StateFlow<List<RulePlaylist>> = rulePlaylistRepository.rulePlaylists

    val library: StateFlow<Library> = musicRepository.library

    /** Date et génération du dernier scan MediaStore (Réglages → Bibliothèque). */
    val scanState: StateFlow<fr.synxio.player.data.db.LibraryScanStateEntity?> =
        musicRepository.scanState.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val playerState: StateFlow<PlayerUiState> = player.state

    init {
        viewModelScope.launch {
            playerState.map { state ->
                state.currentSong?.takeIf { it.isAudiobook && state.ended }?.folderPath
            }.distinctUntilChanged().collect { path ->
                nextVolume.value = path?.let { book ->
                    profiles.value.series.firstNotNullOfOrNull { it.next(book) }
                        ?.takeIf { next -> library.value.audiobooks.any { it.folderPath == next } }
                }
            }
        }
    }

    /** Position de lecture, à collecter seulement là où elle s'affiche. */
    val position: StateFlow<PlayerPosition> = player.position
    val spectrum get() = player.pulse

    private val _miniPlayerHidden = MutableStateFlow(false)
    /** Mini-lecteur balayé vers le bas : masqué jusqu'à la prochaine reprise de la lecture. */
    val miniPlayerHidden: StateFlow<Boolean> = _miniPlayerHidden.asStateFlow()

    init {
        // Toute reprise (bouton, notification, Auto, écouteurs) fait réapparaître la barre.
        viewModelScope.launch {
            player.state.map { it.isPlaying }.distinctUntilChanged().filter { it }.collect { _miniPlayerHidden.value = false }
        }
    }

    /** Balayage vers le bas du mini-lecteur : pause, masquage, et une chance de se raviser. */
    fun dismissMiniPlayer() {
        // « Annuler » ne relance que ce qui jouait : un titre déjà en pause le reste.
        val wasPlaying = playerState.value.isPlaying
        player.pause()
        _miniPlayerHidden.value = true
        viewModelScope.launch {
            _actionMessages.emit(ActionMessage(str(R.string.player_msg_playback_stopped), str(R.string.common_action_cancel)) {
                _miniPlayerHidden.value = false
                if (wasPlaying) player.resume()
            })
        }
    }

    /**
     * Identifiant du titre en cours, seul.
     *
     * Les listes n'ont besoin que de lui pour surligner la ligne active : en lisant tout
     * [playerState], chaque ligne visible se recomposait à chaque tic de position (4×/s).
     */
    val currentSongId: StateFlow<Long?> = player.state
        .map { it.currentSong?.id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Lecture demandée (vrai aussi pendant le chargement), sans la position. */
    val isPlaying: StateFlow<Boolean> = player.state
        .map { it.isPlaying }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Titre du morceau en cours, sans la position (utilisé notamment pour identifier la radio active). */
    val currentSongTitle: StateFlow<String?> = player.state
        .map { it.currentSong?.title }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val playlists: StateFlow<List<Playlist>> = playlistRepository.playlists
    val favoriteIds: StateFlow<Set<Long>> = musicRepository.favoriteIds
    val favoriteSongs: StateFlow<List<Song>> = musicRepository.favoriteSongs
    val recentlyAdded: StateFlow<List<Song>> = musicRepository.recentlyAdded
    val mostPlayed: StateFlow<List<Song>> = musicRepository.mostPlayed
    val recentlyPlayed: StateFlow<List<Song>> = musicRepository.recentlyPlayed
    val listeningState = listeningMemory.state
    fun switchQueue() = player.switchQueue()

    fun setOutputProfile(output: fr.synxio.player.playback.AudioOutput, enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setOutputProfile(output, enabled)
    }

    fun setProfileFade(seconds: Int) = viewModelScope.launch { settingsRepository.setCrossfadeMs(seconds * 1000) }
    fun setProfileNormalization(enabled: Boolean) = viewModelScope.launch { settingsRepository.setNormalizeVolume(enabled) }
    fun setProfileTarget(db: Float) = viewModelScope.launch { settingsRepository.setNormalizeTargetDbfs(db) }
    fun setProfileEq(enabled: Boolean) = viewModelScope.launch { settingsRepository.setEqualizerEnabled(enabled) }
    fun rewindSleep(point: fr.synxio.player.playback.BookPoint) = player.rewindSleep(point)

    val sleepTimerState: StateFlow<SleepTimerState> = sleepTimer.state

    // --- Course au tempo : l'écran commande, le service mesure et choisit (RunController).
    val runState: StateFlow<fr.synxio.player.playback.RunState> = runSession.state
    /** `true` dès qu'une course a été lancée une fois : conditionne la carte « Course » de l'accueil. */
    val runDone: StateFlow<Boolean> = settingsRepository.runDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    fun startRun(sensorAllowed: Boolean) {
        runSession.start(sensorAllowed)
        viewModelScope.launch { settingsRepository.markRunDone() }
    }
    fun stopRun() = runSession.stop()
    fun lockRun(bpm: Float) = runSession.lock(bpm)
    fun lockRunToCadence() = runSession.lockToCadence()
    fun followRun() = runSession.follow()
    fun setRunSensorAllowed(allowed: Boolean) = runSession.setSensorAllowed(allowed)

    val settings: StateFlow<Settings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    /** Messages porteurs d'une action (« Annuler »…), affichés plus longtemps. */
    private val _actionMessages = MutableSharedFlow<ActionMessage>(extraBufferCapacity = 4)
    val actionMessages: SharedFlow<ActionMessage> = _actionMessages

    /**
     * Intents de partage à lancer.
     *
     * Le ViewModel ne connaît pas d'Activity : il produit l'intent, l'UI le démarre.
     * C'est ce qui permet de générer la carte depuis n'importe quel écran.
     */
    private val _shareIntents = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val shareIntents: SharedFlow<Intent> = _shareIntents

    init {
        viewModelScope.launch {
            val crashed = withContext(Dispatchers.IO) { diagnostics.hasUnseenCrash() }
            if (crashed) {
                // Sans abonné, un SharedFlow sans replay perd l'émission : on attend la snackbar.
                _actionMessages.subscriptionCount.first { it > 0 }
                _actionMessages.emit(
                    ActionMessage(
                        text = str(R.string.player_msg_crash_detected),
                        actionLabel = str(R.string.player_action_export),
                        onAction = { exportDiagnostic() },
                    )
                )
                diagnostics.markCrashesSeen()
            }
        }
    }

    fun exportDiagnostic() = viewModelScope.launch {
        val intent = withContext(Dispatchers.IO) { diagnostics.exportIntent() }
        if (intent != null) _shareIntents.emit(intent)
    }

    private val _deleteIntentSenders = MutableSharedFlow<android.content.IntentSender>(extraBufferCapacity = 1)
    val deleteIntentSenders: SharedFlow<android.content.IntentSender> = _deleteIntentSenders

    // Les listes de la bibliothèque, ne réémises que si le scan en a produit de nouvelles :
    // une bibliothèque recopiée (drapeau de chargement) ne relance aucun tri.
    private val librarySongs = library.map { it.songs }.distinctUntilChanged { a, b -> a === b }
    private val libraryAlbums = library.map { it.albums }.distinctUntilChanged { a, b -> a === b }
    private val libraryArtists = library.map { it.artists }.distinctUntilChanged { a, b -> a === b }

    /**
     * Titres triés selon la préférence courante.
     *
     * Seuls les champs de tri sont suivis dans les réglages : changer de thème ou de
     * vitesse ne doit pas retrier toute la bibliothèque. Le tri tourne hors du thread
     * principal.
     */
    val sortedSongs: StateFlow<List<Song>> = combine(
        librarySongs,
        settings.map { it.songSort to it.songSortDescending }.distinctUntilChanged(),
    ) { songs, (sort, descending) ->
        musicRepository.sortSongs(songs, sort, descending)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    
    val podcasts: StateFlow<List<Song>> = library
        .map { it.podcasts }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val audiobooks: StateFlow<List<Song>> = library
        .map { it.audiobooks }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val audiobookFolders: StateFlow<List<String>> = musicRepository.audiobookFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addAudiobookFolder(path: String) = viewModelScope.launch {
        musicRepository.addAudiobookFolder(path)
    }

    fun removeAudiobookFolder(path: String) = viewModelScope.launch {
        musicRepository.removeAudiobookFolder(path)
    }

    val sortedAlbums: StateFlow<List<Album>> = combine(
        libraryAlbums,
        settings.map { it.albumSort to it.albumSortDescending }.distinctUntilChanged(),
    ) { albums, (sort, descending) ->
        musicRepository.sortAlbums(albums, sort, descending)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sortedArtists: StateFlow<List<Artist>> = combine(
        libraryArtists,
        settings.map { it.artistSort to it.artistSortDescending }.distinctUntilChanged(),
    ) { artists, (sort, descending) ->
        musicRepository.sortArtists(artists, sort, descending)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Section « Albums » de l'accueil : les 20 derniers ajouts, triés hors composition. */
    val recentAlbums: StateFlow<List<Album>> = libraryAlbums
        .map { albums -> albums.sortedByDescending { it.dateAddedSec }.take(HOME_SECTION_SIZE) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Section « Artistes » de l'accueil : les 20 artistes les plus fournis. */
    val topArtists: StateFlow<List<Artist>> = libraryArtists
        .map { artists ->
            musicRepository.sortArtists(artists, ArtistSort.SONG_COUNT, descending = true)
                .take(HOME_SECTION_SIZE)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- Recherche -----------------------------------------------------------------------

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    /**
     * Résultats de recherche, calculés sur Dispatchers.Default.
     *
     * `mapLatest` annule le classement en cours dès qu'une frappe plus récente arrive ;
     * suivre la bibliothèque rafraîchit les résultats après un rescan.
     */
    val searchResults: StateFlow<SearchResults> = combine(
        _query.debounce(180).distinctUntilChanged(),
        library,
    ) { q, lib -> q to lib }
        .mapLatest { (q, lib) -> musicRepository.searchCancellable(q, library = lib) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    fun onQueryChange(value: String) { _query.value = value }

    /** Filtre de la recherche avancée : insensible aux accents, hors du thread principal. */
    suspend fun filterSongs(query: String, lib: Library = library.value): List<Song> =
        withContext(Dispatchers.Default) { musicRepository.filterSongs(query, lib) }

    // --- Permission ----------------------------------------------------------------------

    fun onPermissionGranted() = musicRepository.onPermissionGranted()

    /** Permission révoquée dans les paramètres Android : cache et bibliothèque vidés. */
    fun onPermissionLost() = musicRepository.onPermissionLost()

    /** Scan complet explicite : relit toute la musique de l'appareil (pas seulement le différentiel). */
    fun rescan() = viewModelScope.launch {
        musicRepository.rescan()
        _messages.emit(str(R.string.player_msg_library_refreshed))
    }

    // --- Lecture -------------------------------------------------------------------------

    /** Un souvenir est une séquence chronologique, même si la file précédente était aléatoire. */
    fun replayHistory(songs: List<Song>) = player.playInOrder(songs, clearSingleRepeat = true)

    fun play(songs: List<Song>, index: Int = 0) = player.play(songs, index)
    fun playSong(song: Song, context: List<Song>) = player.playSong(song, context)
    fun playRadio(station: fr.synxio.player.data.model.RadioStation) = player.playRadio(station)
    /**
     * Le filtrage se fait ici et non dans [PlayerConnection] : c'est un choix de
     * bibliothèque, pas une mécanique de lecteur, et il dépend des réglages.
     */
    /** Aléatoire par album : les albums dans le désordre, chacun joué en entier et dans l'ordre. */
    fun shuffleAlbums(albums: List<fr.synxio.player.data.model.Album>) =
        player.playInOrder(albums.shuffled().flatMap { it.songs })

    fun shufflePlay(songs: List<Song>) {
        val pool = if (settings.value.shuffleSkipsDisliked) {
            musicRepository.withoutDisliked(songs)
        } else {
            songs
        }
        val removed = songs.size - pool.size
        if (removed > 0) emit(qty(R.plurals.player_msg_skipped_removed, removed, removed))
        player.shufflePlay(pool)
    }
    internal fun resumeWithRecap(minutes: Int?, previous: Boolean) {
        val request = recap.value ?: return
        val target = when {
            previous -> request.previousEnd()
            minutes != null -> request.rewind(minutes)
            else -> request.point
        } ?: return
        if (minutes != null) recapPrefs.edit { putInt(target.book, minutes) }
        recap.value = null
        jumpInBook(request.files, target.songId, target.positionMs)
    }

    fun togglePlayPause() {
        val state = player.state.value
        val song = state.currentSong
        if (!state.isPlaying && song?.isAudiobook == true &&
            bookProgress.value[song.folderPath]?.needsRecap(System.currentTimeMillis() / 1000) == true
        ) {
            val files = library.value.audiobooks.filter { it.folderPath == song.folderPath }
            if (files.isNotEmpty()) {
                resumeBook(files)
                return
            }
        }
        player.togglePlayPause()
    }

    /**
     * Parcourt la répétition A-B : poser A, poser B, effacer.
     *
     * Le message dit à chaque étape ce qui vient de se passer — sans lui, poser « A »
     * ne produit aucun retour visible hors du bouton lui-même.
     */
    fun cycleAbLoop() {
        player.cycleAbLoop()
        emit(
            when (playerState.value.loopState) {
                AbLoopState.START_SET -> str(R.string.player_msg_loop_start_set)
                AbLoopState.LOOPING -> str(R.string.player_msg_loop_active)
                AbLoopState.OFF -> str(R.string.player_msg_loop_cleared)
            }
        )
    }
    fun next() = player.next()
    fun previous() = player.previous()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun seekToProgress(progress: Float) = player.seekToProgress(progress)
    fun toggleShuffle() = player.toggleShuffle()
    fun cycleRepeat() = player.cycleRepeat()
    fun skipToQueueIndex(index: Int) = player.skipTo(index)
    /**
     * Retire le titre [index] de la file et propose « Annuler » (spec 7.0 §3) : l'annulation le
     * remet à sa place si la file n'a pas bougé entre-temps, sinon à la fin ([QueueRemoval]).
     */
    fun removeFromQueueWithUndo(index: Int) {
        val listed = fr.synxio.player.playback.QueueRemoval.of(playerState.value.queue, index) ?: return
        // L'élément du lecteur, pas le morceau : une webradio garde son adresse à l'annulation.
        val removal = listed.copy(item = player.removeFromQueue(index))
        viewModelScope.launch {
            _actionMessages.emit(
                ActionMessage(str(R.string.player_queue_removed, removal.song.title), str(R.string.common_action_cancel)) {
                    player.insertInQueue(removal.reinsertIndex(playerState.value.queue), removal.itemToRestore())
                }
            )
        }
    }

    fun changePriority(index: Int) = player.changePriority(index)
    fun moveInQueue(from: Int, to: Int) = player.moveInQueue(from, to)
    /** Flow (étape 7) : bascule l'enchaînement par tempo et tonalité sur ce qui suit le titre courant. */
    fun toggleFlow() = player.toggleFlow()
    fun setFlowArc(arc: fr.synxio.player.data.model.FlowArc) = player.toggleFlow(arc)
    /** Vide la file et propose « Annuler », qui la rétablit telle quelle (titre en cours et position). */
    fun clearQueueWithUndo() {
        val state = playerState.value
        if (state.queue.isEmpty()) return
        val snapshot = fr.synxio.player.playback.QueueSnapshot.afterClear(
            state.queue, state.queueIndex, position.value.positionMs, state.isPlaying,
            cleared = player.clearQueue(),
        ) ?: return
        viewModelScope.launch {
            _actionMessages.emit(
                ActionMessage(str(R.string.player_queue_cleared), str(R.string.common_action_cancel)) {
                    player.restoreQueue(snapshot)
                }
            )
        }
    }

    fun playNext(songs: List<Song>) {
        player.playNext(songs)
        emit(
            if (songs.size == 1) str(R.string.player_msg_play_next_one)
            else qty(R.plurals.player_msg_play_next_count, songs.size, songs.size)
        )
    }

    fun addToQueue(songs: List<Song>) {
        player.addToQueue(songs)
        emit(
            if (songs.size == 1) str(R.string.player_msg_queue_added_one)
            else qty(R.plurals.player_msg_queue_added_count, songs.size, songs.size)
        )
    }

    /**
     * Sur un podcast ou un livre audio, la vitesse est mémorisée pour toute l'émission et
     * la vitesse globale (musique) ne bouge pas.
     */
    fun setSpeedAndPitch(speed: Float, pitch: Float) {
        player.setSpeedAndPitch(speed, pitch)
        val showKey = fr.synxio.player.data.model.ShowKeys.of(player.state.value.currentSong)
        viewModelScope.launch {
            if (showKey != null) showSpeedDao.put(fr.synxio.player.data.db.ShowSpeedEntity(showKey, speed))
            else settingsRepository.setSpeed(speed)
            settingsRepository.setPitch(pitch)
        }
    }

    /** Note du titre en cours, 0 s'il n'est pas noté. */
    val currentRating: StateFlow<Int> = combine(currentSongId, ratingRepository.ratings) { id, ratings ->
        id?.let { ratings[it] } ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Toucher la note déjà attribuée l'efface. */
    fun rateCurrent(stars: Int) {
        val song = player.state.value.currentSong ?: return
        val next = if (stars == currentRating.value) 0 else stars
        viewModelScope.launch { ratingRepository.setRating(song, next) }
    }

    /** La file d'attente devient une playlist (nom rendu unique au besoin). */
    fun saveQueueAsPlaylist(name: String) {
        val queue = player.state.value.queue
        if (queue.isEmpty()) {
            emit(str(R.string.player_msg_queue_empty))
            return
        }
        createPlaylist(name, queue)
    }

    // --- Radio : morceaux au son proche ---------------------------------------------------

    /**
     * Lance une file de morceaux qui ressemblent a [seed].
     *
     * Le morceau de depart ouvre la file : partir directement sur un voisin donnerait
     * l'impression d'avoir saute une piste.
     */
    fun startRadio(seed: Song) = viewModelScope.launch {
        if (!similarityRepository.hasFingerprint(seed)) {
            _messages.emit(str(R.string.player_msg_radio_not_analysed))
            return@launch
        }

        val similar = similarityRepository.similarTo(seed, library.value.songs)
        if (similar.isEmpty()) {
            _messages.emit(str(R.string.player_msg_radio_no_neighbours))
            return@launch
        }

        player.play(listOf(seed) + similar, 0)
        _messages.emit(qty(R.plurals.player_msg_radio_started, similar.size, similar.size))
    }

    // --- Partage -------------------------------------------------------------------------

    fun shareSong(song: Song) = viewModelScope.launch {
        val intent = shareCardRepository.createShareIntent(song)
        if (intent != null) _shareIntents.emit(intent)
        else _messages.emit(str(R.string.player_msg_share_card_failed))
    }

    // --- Playlists intelligentes ----------------------------------------------------------

    fun smartPlaylist(id: SmartPlaylistId): SmartPlaylist? =
        smartPlaylists.value.firstOrNull { it.id == id }

    // --- Playlists à règles ----------------------------------------------------------

    fun rulePlaylist(id: Long): RulePlaylist? =
        rulePlaylists.value.firstOrNull { it.id == id }

    fun deleteRulePlaylist(playlist: RulePlaylist) = viewModelScope.launch {
        rulePlaylistRepository.delete(playlist.id)
        _messages.emit(str(R.string.player_msg_rule_deleted, playlist.name))
    }

    // --- Favoris -------------------------------------------------------------------------

    fun toggleFavorite(song: Song) = viewModelScope.launch {
        val added = musicRepository.toggleFavorite(song)
        _messages.emit(str(if (added) R.string.player_msg_favorite_added else R.string.player_msg_favorite_removed))
    }

    fun isFavorite(song: Song?): Boolean = song != null && song.id in favoriteIds.value

    // --- Minuterie -----------------------------------------------------------------------

    /**
     * Veille à la fin du chapitre en cours d'un livre. Un chapitre qui est tout un fichier
     * s'arrête exactement sur la fin de piste ; un chapitre intégré, à la position [endMs].
     */
    fun sleepAtChapterEnd(endMs: Long?) {
        player.startSleepTimer(0L, finishCurrentTrack = endMs == null, chapterEndMs = endMs)
        emit(str(R.string.player_msg_sleep_chapter_end))
    }

    fun startSleepTimer(minutes: Int, finishTrack: Boolean, adaptive: Boolean = false) {
        player.startSleepTimer(minutes * 60_000L, finishTrack, adaptive)
        emit(str(if (adaptive) R.string.player_msg_sleep_adaptive else R.string.player_msg_sleep_in, minutes))
    }

    fun cancelSleepTimer() {
        player.cancelSleepTimer()
        emit(str(R.string.player_msg_sleep_cancelled))
    }

    // --- Playlists -----------------------------------------------------------------------

    fun quickAdd(song: Song, choose: () -> Unit) {
        val target = settings.value.lastPlaylist
        if (target == null || playlists.value.none { it.id == target }) choose()
        else addToPlaylist(target, listOf(song))
    }

    fun saveHome(layout: String, pins: Set<String>) = viewModelScope.launch {
        settingsRepository.saveHome(layout, pins)
    }

    fun togglePlaylistPin(id: Long) = viewModelScope.launch { settingsRepository.togglePlaylistPin(id) }

    fun createPlaylist(name: String, songs: List<Song> = emptyList()) = viewModelScope.launch {
        // Le nom réellement retenu : « Mix (2) » si « Mix » existait déjà.
        val unique = playlistRepository.uniqueName(name)
        val id = playlistRepository.create(unique, songs)
        if (songs.isNotEmpty()) settingsRepository.rememberPlaylist(id)
        _messages.emit(str(R.string.player_msg_playlist_created, unique))
    }

    /**
     * Ajoute [songs] à une playlist en sautant ceux qui y sont déjà. Le message propose
     * d'annuler l'ajout, ou, si tout était déjà là, de l'ajouter quand même.
     */
    fun addToPlaylist(playlistId: Long, songs: List<Song>, skipExisting: Boolean = true): Job = viewModelScope.launch {
        if (songs.isEmpty()) return@launch
        val name = playlists.value.firstOrNull { it.id == playlistId }?.name ?: str(R.string.player_playlist_fallback_name)
        val result = playlistRepository.addSongs(playlistId, songs, skipExisting)
        settingsRepository.rememberPlaylist(playlistId)
        if (result.added == 0) {
            _actionMessages.emit(
                ActionMessage(
                    text = str(
                        if (result.skipped == 1) R.string.player_msg_playlist_already_one
                        else R.string.player_msg_playlist_already_all,
                        name,
                    ),
                    actionLabel = str(R.string.player_action_add_anyway),
                ) { addToPlaylist(playlistId, songs, skipExisting = false) }
            )
            return@launch
        }
        val text = buildString {
            append(
                if (result.added == 1) str(R.string.player_msg_playlist_added_one, name)
                else qty(R.plurals.player_msg_playlist_added_count, result.added, result.added, name)
            )
            if (result.skipped > 0) {
                append(" · ")
                append(qty(R.plurals.player_msg_playlist_skipped, result.skipped, result.skipped))
            }
        }
        _actionMessages.emit(
            ActionMessage(text, actionLabel = str(R.string.common_action_cancel)) {
                viewModelScope.launch { playlistRepository.undoAdd(playlistId, result) }
            }
        )
    }

    fun addToPlaylists(ids: List<Long>, songs: List<Song>) = viewModelScope.launch {
        val added = playlistRepository.addToMany(ids, songs)
        if (added.isEmpty()) {
            showMessage(str(R.string.pick_all_present))
        } else {
            _actionMessages.emit(
                ActionMessage(str(R.string.pick_updated, added.size), actionLabel = str(R.string.common_action_cancel)) {
                    viewModelScope.launch { playlistRepository.undoMany(added) }
                }
            )
        }
    }

    fun moveInPlaylist(playlistId: Long, from: Int, to: Int) = viewModelScope.launch {
        playlistRepository.moveSong(playlistId, from, to)
    }

    /**
     * Retire [song] de la playlist (toutes ses occurrences) et propose « Annuler », qui rétablit
     * l'ordre d'avant en gardant ce qui a été ajouté entre-temps (spec 7.0 §3).
     */
    fun removeFromPlaylistWithUndo(playlistId: Long, song: Song) = viewModelScope.launch {
        val before = playlistRepository.removeSong(playlistId, song.id)
        _actionMessages.emit(
            ActionMessage(str(R.string.player_msg_playlist_song_removed, song.title), str(R.string.common_action_cancel)) {
                viewModelScope.launch { playlistRepository.undoRemove(playlistId, before) }
            }
        )
    }

    fun renamePlaylist(playlistId: Long, name: String) = viewModelScope.launch {
        playlistRepository.rename(playlistId, name)
    }

    fun deletePlaylist(playlist: Playlist) = viewModelScope.launch {
        playlistRepository.delete(playlist.id)
        _messages.emit(str(R.string.player_msg_playlist_deleted, playlist.name))
    }

    fun reorderPlaylist(playlistId: Long, songIds: List<Long>) = viewModelScope.launch {
        playlistRepository.reorder(playlistId, songIds)
    }

    fun missingTracks(id: Long) = playlistRepository.missing(id)
    suspend fun suggestions(row: fr.synxio.player.data.db.PlaylistSongEntity) = playlistRepository.suggestions(row)
    fun repairTrack(row: fr.synxio.player.data.db.PlaylistSongEntity, song: Song) = viewModelScope.launch {
        val success = runCatching { playlistRepository.repair(row, song) }.getOrDefault(false)
        showMessage(str(if (success) R.string.aurora_relinked else R.string.aurora_failed))
    }

    fun planTrip(songs: List<Song>, locked: Set<Int>, minutes: Int): fr.synxio.player.playback.TripPlan {
        val s = settings.value
        return fr.synxio.player.playback.planTrip(songs, locked, minutes, s.crossfadeMs,
            s.crossfadeEnergyAligned, s.playbackSpeed, trackTraits::traitsFor)
    }

    internal suspend fun publishSession() = sync.publishSession(player.exportSession())

    internal suspend fun resumeSession(preview: fr.synxio.player.data.repo.SessionPreview) {
        check(sync.sessionPreview() == preview)
        player.resumeSession(preview)
    }

    internal suspend fun autoSync() {
        if (!player.state.value.isPlaying) sync.autoSync(onPause = false) { draft, remote ->
            withContext(Dispatchers.Main) { applySync(draft, remote) }
        }
    }

    internal suspend fun applySync(draft: fr.synxio.player.data.repo.SyncDraft, remote: Set<Long>) {
        check(!player.state.value.isPlaying)
        sync.commit(draft, remote)
        val active = player.state.value.currentSong ?: return
        val newPosition = draft.conflicts.firstOrNull { it.song.id == active.id && active.id in remote }?.remote
            ?: draft.positions.firstOrNull { it.songId == active.id }
        if (newPosition != null && !player.state.value.isPlaying) player.seekTo(newPosition.positionMs)
    }

    internal suspend fun checkTrip(songs: List<Song>, locked: Set<Int>, minutes: Int) =
        withContext(Dispatchers.IO) {
            fr.synxio.player.playback.checkTrip(songs, locked, library.value.songs, { song ->
                try {
                    appContext.contentResolver.openAssetFileDescriptor(song.uri, "r")?.use {
                        it.length != 0L
                    } == true
                } catch (_: java.io.IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                } catch (_: IllegalArgumentException) {
                    false
                }
            }) { list, fixed -> planTrip(list, fixed, minutes) }
        }

    fun playTrip(songs: List<Song>) = player.playTrip(songs)
    suspend fun searchPassages(query: String) = passages.search(query, musicRepository.songsById.value.values)
    fun playPassage(hit: fr.synxio.player.data.repo.Passage) {
        val song = hit.song
        if (song.isAudiobook) jumpInBook(library.value.audiobooks.filter { it.folderPath == song.folderPath },
            song.id, hit.timeMs ?: 0L)
        else player.playAt(listOf(song), 0, hit.timeMs ?: 0L)
    }

    internal val movesOpen = kotlinx.coroutines.flow.MutableStateFlow(false)

    internal suspend fun findMoves() = relocation.preview()

    internal suspend fun restoreMoves(moves: List<fr.synxio.player.data.repo.Relocation>) {
        relocation.apply(moves)
        val paths = moves.filter { it.target.isAudiobook }.associate {
            it.old.path.substringBeforeLast('/') to it.target.folderPath
        }
        if (paths.isNotEmpty()) {
            val current = profiles.value
            saveProfiles(current.copy(
                shortcuts = current.shortcuts.map { it.copy(book = paths[it.book] ?: it.book) },
                series = current.series.map { series ->
                    series.copy(volumes = series.volumes.map { paths[it] ?: it }.distinct())
                },
            ))
        }
        showMessage(str(R.string.move_done, moves.size))
    }

    internal val bulkSelection = kotlinx.coroutines.flow.MutableStateFlow<List<Song>?>(null)

    internal suspend fun previewBatch(songs: List<Song>, sources: Set<Long>, targets: Set<Long>) =
        playlistRepository.batchPreview(songs, sources, targets)

    internal suspend fun applyBatch(changes: Map<Long, fr.synxio.player.data.db.BatchChange>) {
        val applied = playlistRepository.applyBatch(changes)
        if (applied.isNullOrEmpty()) {
            showMessage(str(R.string.history_changed))
            return
        }
        showUndo(str(R.string.batch_done, applied.size)) {
            viewModelScope.launch {
                val restored = playlistRepository.undoBatch(applied)
                showMessage(str(if (restored) R.string.history_restored else R.string.history_changed))
            }
        }
    }

    fun playlistHistory(id: Long) = playlistRepository.history(id)
    fun playlistEntries(id: Long) = playlistRepository.entries(id)

    fun restorePlaylist(revision: Long, expected: List<fr.synxio.player.data.db.PlaylistSongEntity>, index: Int?) {
        viewModelScope.launch {
            val restored = playlistRepository.restore(revision, expected, index)
            showMessage(str(if (restored) R.string.history_restored else R.string.history_changed))
        }
    }

    fun observePlaylist(id: Long) = playlistRepository.observePlaylist(id)

    fun exportPlaylist(playlist: Playlist, target: Uri) = viewModelScope.launch {
        playlistRepository.exportM3u(playlist, target)
            .onSuccess { _messages.emit(qty(R.plurals.player_msg_playlist_exported, it, it)) }
            .onFailure { _messages.emit(str(R.string.player_msg_export_failed, it.message.orEmpty())) }
    }

    fun importPlaylist(source: Uri) = viewModelScope.launch {
        playlistRepository.importM3u(source, str(R.string.player_msg_playlist_imported))
            .onSuccess { _messages.emit(str(R.string.player_msg_playlist_imported)) }
            .onFailure { _messages.emit(str(R.string.player_msg_import_failed, it.message.orEmpty())) }
    }

    // --- Réglages ------------------------------------------------------------------------

    fun setSongSort(sort: SongSort, descending: Boolean) = viewModelScope.launch {
        settingsRepository.setSongSort(sort, descending)
    }

    fun setAlbumSort(sort: AlbumSort, descending: Boolean) = viewModelScope.launch {
        settingsRepository.setAlbumSort(sort, descending)
    }

    fun setArtistSort(sort: ArtistSort, descending: Boolean) = viewModelScope.launch {
        settingsRepository.setArtistSort(sort, descending)
    }

    fun setLibraryLastChip(chip: String) = viewModelScope.launch {
        settingsRepository.setLibraryLastChip(chip)
    }

    fun setLibraryGrid(grid: Boolean) = viewModelScope.launch {
        settingsRepository.setLibraryGrid(grid)
    }

    fun toggleKaraoke() = viewModelScope.launch {
        val current = settings.value.karaokeEnabled
        settingsRepository.setKaraokeEnabled(!current)
        _messages.emit(str(if (!current) R.string.player_msg_karaoke_on else R.string.player_msg_karaoke_off))
    }

    fun togglePartyMode() = viewModelScope.launch {
        val current = settings.value.partyEnabled
        settingsRepository.setPartyEnabled(!current)
        _messages.emit(str(if (!current) R.string.player_msg_party_on else R.string.player_msg_party_off))
    }

    // --- Résolution pour les écrans de détail ---------------------------------------------

    fun albumById(id: Long) = musicRepository.albumById(id)
    fun artistByName(name: String) = musicRepository.artistByName(name)
    fun genreByName(name: String) = musicRepository.genreByName(name)
    fun folderByPath(path: String) = musicRepository.folderByPath(path)
    fun songById(id: Long) = musicRepository.songById(id)

    /** Pochette du morceau courant : source des couleurs dynamiques du thème. */
    val currentArtworkUri: StateFlow<Uri?> = playerState
        .map { it.currentSong?.artworkUri }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Point d'entrée public du bandeau de message.
     *
     * Les écrans imbriqués n'ont pas de `Scaffold` à eux : leur afficher un
     * `SnackbarHost` local le rendrait au fil de la liste, et il disparaîtrait au
     * défilement. Le seul host correctement positionné est celui de `MainScaffold`.
     */
    fun showMessage(text: String) = emit(text)

    /** Message avec « Annuler » pour un écran qui a agi sur des données et peut les remettre. */
    fun showUndo(text: String, onUndo: () -> Unit) {
        viewModelScope.launch {
            _actionMessages.emit(ActionMessage(text, str(R.string.common_action_cancel), onUndo))
        }
    }

    // --- Métadonnées -----------------------------------------------------------------

    val metadataProgress: StateFlow<fr.synxio.player.data.meta.EnrichProgress> = musicRepository.metadataProgress
    val metadataStats: StateFlow<fr.synxio.player.data.meta.MetadataStats?> = musicRepository.metadataStats

    /** « Récupérer les infos et la pochette » d'un titre ou d'un album. */
    fun refetchMetadata(songs: List<Song>, label: String) = viewModelScope.launch {
        if (songs.isEmpty()) return@launch
        val result = musicRepository.refetchMetadata(songs, label)
        emit(refetchMessage(AppLocale.localized(appContext), label, result))
    }

    fun reanalyseMetadata() {
        musicRepository.reanalyseMetadata()
        emit(str(R.string.player_msg_reanalyse_started))
    }

    /** Morceaux en attente du consentement système pour leur suppression. */
    private var pendingDeletion: List<Song> = emptyList()

    fun deleteSong(song: Song) = deleteSongs(listOf(song))

    fun deleteSongs(songs: List<Song>) = viewModelScope.launch {
        if (songs.isEmpty()) return@launch
        pendingDeletion = songs
        handleDeleteOutcome(withContext(Dispatchers.IO) { musicRepository.deleteSongs(songs) })
    }

    /** Retour de la boîte de confirmation système. */
    fun onDeleteConsentResult(granted: Boolean) = viewModelScope.launch {
        if (!granted) {
            pendingDeletion = emptyList()
            emit(str(R.string.player_msg_delete_cancelled))
            return@launch
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            // La corbeille système a déjà agi en acceptant.
            onSongsDeleted()
        } else {
            // Android 10 : le consentement ouvre seulement l'accès, la suppression reste à faire.
            handleDeleteOutcome(withContext(Dispatchers.IO) { musicRepository.deleteSongs(pendingDeletion) })
        }
    }

    private suspend fun handleDeleteOutcome(outcome: DeleteOutcome) {
        when (outcome) {
            DeleteOutcome.Deleted -> onSongsDeleted()
            is DeleteOutcome.NeedsConsent -> _deleteIntentSenders.emit(outcome.intentSender)
            DeleteOutcome.Failed -> {
                pendingDeletion = emptyList()
                emit(str(R.string.player_msg_delete_failed))
            }
        }
    }

    private suspend fun onSongsDeleted() {
        val deleted = pendingDeletion
        pendingDeletion = emptyList()
        player.removeSongsFromQueue(deleted.mapTo(HashSet()) { it.id })
        musicRepository.refresh()
        emit(
            if (deleted.size > 1) qty(R.plurals.player_msg_deleted_count, deleted.size, deleted.size)
            else str(R.string.player_msg_deleted_one)
        )
    }

    private fun emit(message: String) {
        viewModelScope.launch { _messages.emit(message) }
    }

    private companion object {
        /** Nombre de cartes des carrousels de l'accueil. */
        const val HOME_SECTION_SIZE = 20
    }
}

/** Bilan affiché après une récupération manuelle. */
internal fun refetchMessage(
    context: Context,
    label: String,
    result: fr.synxio.player.data.meta.RefetchResult,
): String {
    if (result.total == 0) return context.getString(R.string.player_refetch_not_found)
    val online = if (result.onlineSkipped) " · " + context.getString(R.string.player_refetch_online_unavailable) else ""
    if (result.total == 1) {
        val art = context.getString(
            if (result.withArtwork > 0) R.string.player_refetch_artwork_found else R.string.player_refetch_artwork_none
        )
        val artist = context.getString(
            if (result.withArtist > 0) R.string.player_refetch_artist_found else R.string.player_refetch_artist_unknown
        )
        return context.getString(R.string.player_refetch_single, label, art, artist) + online
    }
    return context.getString(
        R.string.player_refetch_many,
        label, result.withArtwork, result.total, result.withArtist, result.total,
    ) + online
}

/** Message de snackbar avec un bouton d'action ; [onAction] n'est appelé que si on le touche. */
class ActionMessage(val text: String, val actionLabel: String, val onAction: () -> Unit)
