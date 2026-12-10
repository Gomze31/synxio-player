package fr.synxio.player.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.data.lastfm.LastFmScrobbler
import fr.synxio.player.data.model.AccentSource
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.NowPlayingSkin
import fr.synxio.player.data.model.ThemeColor
import fr.synxio.player.data.model.ThemeMode
import fr.synxio.player.data.model.TextSize
import fr.synxio.player.data.repo.ArtworkColorRepository
import fr.synxio.player.data.repo.AnalysisProgress
import fr.synxio.player.data.repo.LoudnessProgress
import fr.synxio.player.data.repo.LoudnessRepository
import fr.synxio.player.data.repo.MusicRepository
import fr.synxio.player.data.repo.SimilarityRepository
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "SettingsViewModel"

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val scrobbler: LastFmScrobbler,
    private val listenBrainz: fr.synxio.player.data.listenbrainz.ListenBrainzScrobbler,
    @ApplicationContext private val context: Context,
    private val artworkColorRepository: ArtworkColorRepository,
    private val loudness: LoudnessRepository,
    private val similarity: SimilarityRepository,
    private val music: MusicRepository,
    private val budsMonitor: fr.synxio.player.buds.BudsMonitor,
    private val carDetector: fr.synxio.player.core.car.CarDetector,
    private val playlistRepository: fr.synxio.player.data.repo.PlaylistRepository,
    private val trackTraits: fr.synxio.player.data.repo.TrackTraitsRepository,
    private val widgetUpdater: fr.synxio.player.widget.WidgetUpdater,
    @ApplicationScope private val appScope: kotlinx.coroutines.CoroutineScope,
) : ViewModel() {

    /**
     * Change la langue de l'app. AppCompat recrée l'activité ; le rafraîchissement des widgets
     * part sur la portée application pour survivre à la recréation.
     */
    fun setAppLanguage(choice: fr.synxio.player.core.util.AppLanguageChoice) {
        if (choice == fr.synxio.player.core.util.AppLocale.selectedChoice()) return
        fr.synxio.player.core.util.AppLocale.apply(choice)
        appScope.launch {
            runCatching { widgetUpdater.refresh() }
                .onFailure { Log.w(TAG, "Widgets non rafraîchis après changement de langue", it) }
        }
    }

    // ========================================================================
    // EMPREINTES SONORES
    // ========================================================================

    val similarityProgress: StateFlow<AnalysisProgress> = similarity.progress

    fun pendingFingerprintCount(): Int = similarity.pendingCount(music.library.value.songs)

    fun analyseFingerprints() = similarity.analyseLibrary(music.library.value.songs)

    fun cancelFingerprints() = similarity.cancel()

    /** Efface et relance : garder des empreintes perimees n'aurait aucun interet. */
    fun resetFingerprints() = viewModelScope.launch {
        similarity.clear()
        similarity.analyseLibrary(music.library.value.songs)
    }

    // ========================================================================
    // NORMALISATION DU VOLUME
    // ========================================================================

    val loudnessProgress: StateFlow<LoudnessProgress> = loudness.progress

    /** Morceaux encore sans mesure : sert a annoncer le travail restant. */
    fun pendingLoudnessCount(): Int = loudness.pendingCount(music.library.value.songs)

    fun setNormalizeVolume(value: Boolean) = viewModelScope.launch {
        settings.setNormalizeVolume(value)
        // Activer l'option sans mesure ne changerait rien : on lance l'analyse dans la
        // foulee plutot que de laisser l'utilisateur devant un reglage sans effet.
        if (value) loudness.analyseLibrary(music.library.value.songs)
    }

    fun setNormalizeTargetDbfs(value: Float) = viewModelScope.launch {
        settings.setNormalizeTargetDbfs(value)
    }

    fun setAnalyseOnlyWhenCharging(value: Boolean) = viewModelScope.launch {
        settings.setAnalyseOnlyWhenCharging(value)
    }

    fun analyseLoudness() = loudness.analyseLibrary(music.library.value.songs)

    fun cancelLoudnessAnalysis() = loudness.cancel()

    /** Efface les mesures et relance immediatement : un effacement seul laisserait
     *  la normalisation active mais sans effet. */
    fun resetLoudness() = viewModelScope.launch {
        loudness.clear()
        loudness.analyseLibrary(music.library.value.songs)
    }

    fun setShuffleSkipsDisliked(value: Boolean) = viewModelScope.launch {
        settings.setShuffleSkipsDisliked(value)
    }

    /** Sans clé d'API compilée, l'option Last.fm est masquée plutôt que cassée. */
    val lastFmAvailable: Boolean get() = scrobbler.isConfigured

    // ========================================================================
    // APPARENCE
    // ========================================================================

    fun setThemeMode(value: ThemeMode) = update { settings.setThemeMode(value) }

    /**
     * Thème visuel complet : tonalité de base + accent + traitement des surfaces.
     *
     * On bascule aussi la source d'accent : sinon la teinte extraite de la pochette
     * continuerait d'écraser la couleur du thème, et choisir un thème n'aurait
     * aucun effet visible.
     */
    fun setThemePreset(value: fr.synxio.player.ui.theme.ThemePreset) = update {
        settings.setThemePreset(value.name)
        settings.setAccentSource(AccentSource.SYNXIO)
    }
    fun setAccentSource(value: AccentSource) = update { settings.setAccentSource(value) }
    fun setSkin(value: NowPlayingSkin) = update { settings.setNowPlayingSkin(value) }
    fun setBlurBackground(value: Boolean) = update { settings.setBlurBackground(value) }
    fun setShowVisualizer(value: Boolean) = update { settings.setShowVisualizer(value) }
    fun setAlbumColumns(value: Int) = update { settings.setAlbumColumns(value) }

    /** Couleur primaire personnalisée */
    fun setPrimaryColor(value: ThemeColor) = update { settings.setPrimaryColor(value.value) }
    fun setPrimaryColorString(value: String) = update { settings.setPrimaryColor(value) }

    /** Couleur secondaire personnalisée */
    fun setSecondaryColor(value: ThemeColor) = update { settings.setSecondaryColor(value.value) }
    fun setSecondaryColorString(value: String) = update { settings.setSecondaryColor(value) }

    /** Taille du texte */
    fun setTextSize(value: TextSize) = update { settings.setTextSize(value.name) }

    // ========================================================================
    // LECTURE
    // ========================================================================

    fun setCrossfade(ms: Int) = update { settings.setCrossfadeMs(ms) }
    fun setCrossfadeCurve(value: fr.synxio.player.playback.engine.CrossfadeCurve) = update { settings.setCrossfadeCurve(value) }
    fun setCrossfadeEnergyAligned(value: Boolean) = update { settings.setCrossfadeEnergyAligned(value) }

    /** Vrai dès qu'un titre a ses bornes de son (intro/outro) : « Caler sur l'énergie » a alors un effet. */
    fun hasAnalysedTraits(): Boolean = trackTraits.traits.value.isNotEmpty()
    fun setSkipSilence(value: Boolean) = update { settings.setSkipSilence(value) }
    fun setAutoDj(value: Boolean) = update { settings.setAutoDj(value) }
    fun setRememberQueue(value: Boolean) = update { settings.setRememberQueue(value) }

    /** Reprendre la lecture quand un casque est branché ou appairé */
    fun setResumeOnHeadsetConnect(value: Boolean) =
        update { settings.setResumeOnHeadsetConnect(value) }

    /** Double et triple appui sur la télécommande du casque */
    fun setHeadsetMultiClick(value: Boolean) = update { settings.setHeadsetMultiClick(value) }

    // ========================================================================
    // GALAXY BUDS
    // ========================================================================

    val buds: StateFlow<fr.synxio.player.buds.BudsState?> = budsMonitor.state

    fun hasBluetoothPermission(): Boolean = budsMonitor.hasBluetoothPermission()

    /** Réponse à la demande BLUETOOTH_CONNECT : batterie et codec s'écoutent dès l'accord. */
    fun onBluetoothPermissionResult() {
        budsMonitor.onPermissionChanged()
        carDetector.onPermissionChanged()
    }

    fun spatialStatus(): fr.synxio.player.buds.SpatialStatus = fr.synxio.player.buds.SpatialAudio.status(context)
    fun isWearableInstalled(): Boolean = fr.synxio.player.buds.GalaxyWearable.isInstalled(context)
    fun openWearable() = fr.synxio.player.buds.GalaxyWearable.open(context)

    fun setBudsAutoEq(value: Boolean) = update { settings.setBudsAutoEq(value) }
    fun setBudsDoubleTap(value: fr.synxio.player.buds.BudsTapAction) = update { settings.setBudsDoubleTap(value) }
    fun setBudsTripleTap(value: fr.synxio.player.buds.BudsTapAction) = update { settings.setBudsTripleTap(value) }
    fun setBudsConnectSource(value: fr.synxio.player.buds.BudsConnectSource) = update { settings.setBudsConnectSource(value) }
    fun setBudsBatteryAlert(value: Boolean) = update { settings.setBudsBatteryAlert(value) }

    // ========================================================================
    // VOITURE
    // ========================================================================

    fun setCarNotify(value: Boolean) = update { settings.setCarNotify(value) }
    fun setCarAutoPlay(value: Boolean) = update { settings.setCarAutoPlay(value) }
    fun setCarPlaySource(value: fr.synxio.player.core.car.CarPlaySource) = update { settings.setCarPlaySource(value) }
    fun setCarPlaylistId(value: Long) = update { settings.setCarPlaylistId(value) }
    fun setCarOpenDriveMode(value: Boolean) = update { settings.setCarOpenDriveMode(value) }
    fun setCarExitWithCar(value: Boolean) = update { settings.setCarExitWithCar(value) }
    fun setCarPauseOnDisconnect(value: Boolean) = update { settings.setCarPauseOnDisconnect(value) }

    val car: StateFlow<fr.synxio.player.core.car.CarDevice?> = carDetector.connected
    val playlists: StateFlow<List<fr.synxio.player.data.model.Playlist>> = playlistRepository.playlists
    fun bondedDevices(): List<fr.synxio.player.core.car.CarDevice> = carDetector.bondedDevices()

    /** Coche ou décoche une voiture dans « Mes voitures ». */
    fun setCarChosen(address: String, chosen: Boolean) = update {
        val current = settings.settings.first().carAddresses
        settings.setCarAddresses(if (chosen) current + address else current - address)
    }
    fun setSpatialAudio(value: Boolean) = update { settings.setSpatialAudio(value) }

    /** Arrêter après inactivité (en minutes, 0 = désactivé) */
    fun setStopAfterInactivity(value: Int) = update { settings.setStopAfterInactivity(value) }
    fun setStillnessPauseMin(value: Int) = update { settings.setStillnessPauseMin(value) }

    /** Limiter le volume maximum */
    fun setMaxVolumeLimit(value: Boolean) = update { settings.setMaxVolumeLimit(value) }
    fun setMaxVolumeValue(value: Float) = update { settings.setMaxVolumeValue(value) }

    // ========================================================================
    // BIBLIOTHÈQUE
    // ========================================================================

    fun setMinDuration(seconds: Int) = update { settings.setMinDurationSec(seconds) }
    fun setDefaultTab(tab: LibraryTab) = update { settings.setDefaultTab(tab) }

    // ========================================================================
    // PLAYLISTS
    // ========================================================================

    /** Afficher la durée totale des playlists */
    fun setShowPlaylistDuration(value: Boolean) = update { settings.setShowPlaylistDuration(value) }

    /** Autoriser les doublons dans les playlists */
    fun setAllowDuplicateSongs(value: Boolean) = update { settings.setAllowDuplicateSongs(value) }

    // ========================================================================
    // PAROLES ET SCROBBLING
    // ========================================================================

    fun setLyricsOnline(value: Boolean) = update { settings.setLyricsOnline(value) }
    fun setAutoTranslateLyrics(value: Boolean) = update { settings.setAutoTranslateLyrics(value) }
    fun setOnlineMetadata(value: Boolean) = update { settings.setOnlineMetadata(value) }
    fun setScrobbleEnabled(value: Boolean) = update { settings.setScrobbleEnabled(value) }

    /** Vrai quand ListenBrainz a refusé le jeton enregistré : l'écran invite à le remplacer. */
    val listenBrainzTokenRejected: StateFlow<Boolean> = listenBrainz.tokenRejected

    fun setListenBrainzEnabled(value: Boolean) = update { settings.setListenBrainzEnabled(value) }
    fun setListenBrainzToken(value: String) = update { listenBrainz.setToken(value) }

    fun checkListenBrainzToken(
        token: String,
        onResult: (fr.synxio.player.data.listenbrainz.ListenBrainzTokenCheck) -> Unit,
    ) {
        viewModelScope.launch { onResult(listenBrainz.validateToken(token)) }
    }

    // ========================================================================
    // STOCKAGE
    // ========================================================================

    /** Effacer le cache des pochettes */
    fun clearArtworkCache() = viewModelScope.launch {
        artworkColorRepository.clearCache()
    }

    /** Effacer le cache des paroles */
    fun clearLyricsCache() = update { 
        // À implémenter dans LyricsRepository
    }

    // ========================================================================
    // ACCESSIBILITÉ
    // ========================================================================

    /** Réduire les animations */
    fun setReduceAnimations(value: Boolean) = update { settings.setReduceAnimations(value) }
    fun setGlowEffects(value: Boolean) = update { settings.setGlowEffects(value) }
    fun setSceneReactive(value: Boolean) = update { settings.setSceneReactive(value) }
    fun setCanvasAnimated(value: Boolean) = update { settings.setCanvasAnimated(value) }
    /** Remet le drapeau à faux : les shaders seront réessayés au prochain dessin. */
    fun retryShaders() = update { settings.setShadersUnavailable(false) }
    fun setHapticsEnabled(value: Boolean) = update { settings.setHapticsEnabled(value) }

    // ========================================================================
    // LECTURE & AFFICHAGE AVANCÉS
    // ========================================================================

    fun setAutoRewindSec(value: Int) = update { settings.setAutoRewindSec(value) }
    fun setKeepScreenOnNowPlaying(value: Boolean) = update { settings.setKeepScreenOnNowPlaying(value) }

    /** Nettoyer tous les caches (pochettes, temporaires) */
    fun clearAllCaches(onComplete: () -> Unit = {}) = viewModelScope.launch {
        artworkColorRepository.clearCache()
        withContext(Dispatchers.IO) {
            runCatching {
                context.cacheDir.deleteRecursively()
                context.cacheDir.mkdirs()
            }
        }
        onComplete()
    }

    // ========================================================================
    // UTILITAIRES
    // ========================================================================

    fun loginLastFm(username: String, password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(scrobbler.login(username, password).isSuccess)
        }
    }

    fun logoutLastFm() = update { scrobbler.logout() }

    /**
     * Récupère l'espace utilisé par les caches.
     */
    val usedStorage: StateFlow<Long> = MutableStateFlow(0L).asStateFlow()
    // À implémenter : calculer l'espace utilisé

    /**
     * Version de l'application.
     */
    val appVersion: String by lazy {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "2.0.0"
        } catch (e: Exception) {
            "2.0.0"
        }
    }

    private fun update(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
