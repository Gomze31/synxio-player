package fr.synxio.player.core.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import fr.synxio.player.core.car.CarPlaySource
import fr.synxio.player.core.car.CarSettings
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.buds.BudsConnectSource
import fr.synxio.player.buds.BudsTapAction
import fr.synxio.player.core.diag.Diagnostics
import fr.synxio.player.data.model.AlbumSort
import fr.synxio.player.data.model.ArtistSort
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.libraryChipKey
import androidx.datastore.preferences.core.MutablePreferences
import fr.synxio.player.data.model.PlaylistSort
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.data.model.TextSize
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "synxio_settings")

/** MP3 encoding preference for future local downloads. */
enum class DownloadAudioQuality(val argument: String) {
    BEST("0"), STANDARD("192K"), COMPACT("128K")
}

/** Instantané complet des réglages : un seul objet à observer côté UI. */
data class Settings(
    // Apparence 7.0 (clés theme_mode, accent_source, accent_fixed, player_tint), lue à travers
    // AppearanceMigration : les valeurs d'avant (AMOLED, presets, couleur personnalisée) y sont converties.
    val themeMode: CalmThemeMode = CalmThemeMode.SYSTEM,
    val accentSource: AccentSource = AccentSource.ARTWORK,
    /** Teinte de l'accent fixe, indice dans `CalmPalettes.FixedAccents` (0 : vermillon). */
    val accentFixed: Int = 0,
    /** Fond du lecteur teinté par la pochette. */
    val playerTint: Boolean = true,

    // Taille du texte
    val textSize: String = TextSize.NORMAL.name,

    val outputProfile: Boolean = false,
    val crossfadeMs: Int = 0,
    /** Forme du fondu entre deux morceaux. */
    val crossfadeCurve: fr.synxio.player.playback.engine.CrossfadeCurve = fr.synxio.player.playback.engine.CrossfadeCurve.EQUAL_POWER,
    /** Fondu calé sur la fin réelle du son et le vrai début du suivant (titres analysés). */
    val crossfadeEnergyAligned: Boolean = false,
    val skipSilence: Boolean = false,
    val playbackSpeed: Float = 1f,
    val playbackPitch: Float = 1f,
    val audioFocusPause: Boolean = true,
    val resumeOnHeadsetConnect: Boolean = false,
    /** Double appui sur le bouton du casque : titre suivant ; triple : précédent. */
    val headsetMultiClick: Boolean = true,
    val rememberQueue: Boolean = true,

    // Galaxy Buds
    /** Courbe du modèle appliquée à la connexion, faute de profil d'appareil mémorisé. */
    val budsAutoEq: Boolean = true,
    val budsDoubleTap: BudsTapAction = BudsTapAction.DEFAULT,
    val budsTripleTap: BudsTapAction = BudsTapAction.DEFAULT,
    val budsConnectSource: BudsConnectSource = BudsConnectSource.NONE,
    val budsBatteryAlert: Boolean = true,
    /** Laisse Android spatialiser la musique (audio 360) quand la sortie le permet. */
    val spatialAudio: Boolean = true,
    
    // Nouvelle option : reprendre après un appel
    val resumeAfterCall: Boolean = true,
    
    // Nouvelle option : arrêter après inactivité (en minutes, 0 = désactivé)
    val stopAfterInactivityMin: Int = 0,
    /** Veille adaptative : minutes d'immobilité, écran éteint, avant la pause (5, 10 ou 20). */
    val stillnessPauseMin: Int = 10,
    
    // Volume
    val defaultVolume: Float = 0.8f,
    val maxVolumeLimit: Boolean = false,
    val maxVolumeValue: Float = 1.0f,

    val minDurationSec: Int = 30,
    val defaultTab: LibraryTab = LibraryTab.SONGS,
    val songSort: SongSort = SongSort.TITLE,
    val songSortDescending: Boolean = false,
    val albumSort: AlbumSort = AlbumSort.TITLE,
    val albumSortDescending: Boolean = false,
    val artistSort: ArtistSort = ArtistSort.NAME,
    val artistSortDescending: Boolean = false,
    val albumGridColumns: Int = 2,
    val homeLayout: String = "",
    val lastPlaylist: Long? = null,
    val pinnedPlaylists: Set<Long> = emptySet(),
    val homePins: Set<String> = emptySet(),
    val compactRows: Boolean = false,
    val quickPlaylist: Boolean = true,
    /** Dernière puce ouverte dans la Bibliothèque (nom de `LibraryChip`), `null` avant le premier choix. */
    val libraryLastChip: String? = null,
    /** Albums et artistes de la Bibliothèque en grille (sinon en liste). */
    val libraryGrid: Boolean = true,

    // Nouvelle option : afficher les albums vides
    val showEmptyAlbums: Boolean = false,
    
    // Nouvelle option : regrouper les albums par artiste
    val groupAlbumsByArtist: Boolean = false,
    
    // Nouvelle option : scan automatique
    val autoScan: Boolean = true,
    
    // Nouvelle option : scan en arrière-plan
    val scanInBackground: Boolean = true,
    
    // Nouvelle option : masquer les doublons
    val hideDuplicates: Boolean = false,

    /** Normalisation du volume entre morceaux. */
    val normalizeVolume: Boolean = false,
    /**
     * Niveau cible en dBFS. -14 est la valeur retenue par la plupart des plateformes
     * de streaming : assez haut pour rester dynamique, assez bas pour que la majorite
     * des fichiers puisse y etre ramenee sans ecretage.
     */
    val normalizeTargetDbfs: Float = -14f,
    /** Niveau sonore et empreintes : attendre le chargeur (WorkManager `requiresCharging`). */
    val analyseOnlyWhenCharging: Boolean = false,

    /** Ecarte de la lecture aleatoire les titres que l'on coupe systematiquement. */
    val shuffleSkipsDisliked: Boolean = false,

    /** Verification automatique des mises a jour, au plus une fois par jour. */
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheck: Long = 0L,

    /**
     * Publication du morceau en cours dans un salon Discord.
     *
     * L'URL de webhook est un secret : quiconque la detient peut ecrire dans le salon.
     */
    val discordEnabled: Boolean = false,
    val discordWebhookUrl: String = "",

    /** Statut d'activite Discord, via le client Discord installe sur l'appareil. */
    val discordPresenceEnabled: Boolean = false,

    val lyricsOnlineEnabled: Boolean = true,
    /**
     * Dernier recours de la cascade de métadonnées : MusicBrainz et Cover Art Archive pour
     * les titres que ni les tags ni le nom de fichier ne suffisent à identifier.
     */
    val onlineMetadataEnabled: Boolean = true,
    val autoTranslateLyrics: Boolean = true,
    val scrobbleEnabled: Boolean = false,
    val lastFmSessionKey: String = "",
    val lastFmUsername: String = "",
    /** ListenBrainz : jeton personnel collé par l'utilisateur, gardé dans le Keystore. */
    val listenBrainzEnabled: Boolean = false,
    val listenBrainzToken: String = "",

    val equalizerEnabled: Boolean = false,
    val equalizerPreset: Int = -1,
    val equalizerBands: String = "",
    /** Identifiant du profil d'écoute appliqué (voir EqCurves), vide si réglage manuel. */
    val equalizerCurve: String = "",
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val reverbPreset: Int = 0,
    val loudnessGain: Int = 0,
    
    // Nouvelles options pour les playlists
    val defaultPlaylistSort: String = PlaylistSort.NAME.name,
    val showPlaylistDuration: Boolean = true,
    val allowDuplicateSongs: Boolean = false,
    
    // Statistiques
    val defaultStatsPeriod: String = fr.synxio.player.data.model.StatsPeriod.ALL_TIME.name,
    
    // Accessibilité
    val reduceAnimations: Boolean = false,
    /** « Effets visuels » Onde (clé historique glow_effects) : pochette floutée en fond et verre flouté. */
    val glowEffects: Boolean = true,
    val spectrumEnabled: Boolean = false,

    // Voiture (5.9.0)
    /** Adresses Bluetooth cochées dans « Mes voitures ». */
    val carAddresses: Set<String> = emptySet(),
    val carNotify: Boolean = false,
    val carAutoPlay: Boolean = false,
    val carPlaySource: CarPlaySource = CarPlaySource.RESUME,
    /** Playlist de « Lancer la lecture », −1 si aucune. */
    val carPlaylistId: Long = -1L,
    val carOpenDriveMode: Boolean = false,
    val carExitWithCar: Boolean = false,
    val carPauseOnDisconnect: Boolean = false,

    // Expérimental
    val developerMode: Boolean = false,

    // Widget Liquid Glass
    val widgetShowWave: Boolean = true,
    val widgetGlassOpacity: Float = 0.75f,
    val widgetWaveTint: String = "ACCENT",

    // Audio & Lecture avancée
    val autoRewindSec: Int = 0,
    val keepScreenOnNowPlaying: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val shakeToSkip: Boolean = false,
    val karaokeEnabled: Boolean = false,
    val partyEnabled: Boolean = false,
    val autoDjEnabled: Boolean = false,
    val downloadAudioQuality: DownloadAudioQuality = DownloadAudioQuality.BEST,
)



/** Les réglages Voiture sous la forme que lit `carActions`. */
fun Settings.carSettings() = CarSettings(
    notify = carNotify, autoPlay = carAutoPlay, playSource = carPlaySource, playlistId = carPlaylistId,
    openDriveMode = carOpenDriveMode, exitWithCar = carExitWithCar, pauseOnDisconnect = carPauseOnDisconnect,
)
@Singleton
class SettingsRepository internal constructor(
    private val dataStore: DataStore<Preferences>,
    private val secretStore: SecretStore,
    private val outputFlow: Flow<fr.synxio.player.playback.AudioOutput>,
    private val diagnostics: Diagnostics,
    scope: CoroutineScope,
) {
    @Inject constructor(
        @ApplicationContext context: Context,
        secretStore: SecretStore,
        outputs: fr.synxio.player.playback.AudioOutputMonitor,
        diagnostics: Diagnostics,
        @ApplicationScope scope: CoroutineScope,
    ) : this(context.dataStore, secretStore, outputs.output, diagnostics, scope)

    /** Sérialise la migration et les écritures de secrets : pas de vérifier-puis-écrire entrelacé. */
    private val secretsMutex = Mutex()

    private object Keys {
        // Apparence 7.0. `theme_mode` et `accent_source` gardent leur nom : leurs anciennes
        // valeurs (AMOLED, WALLPAPER, SYNXIO, CUSTOM) sont converties à la lecture.
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_SOURCE = stringPreferencesKey("accent_source")
        val ACCENT_FIXED = intPreferencesKey("accent_fixed")
        val PLAYER_TINT = booleanPreferencesKey("player_tint")

        // Anciennes clés d'apparence : lues par AppearanceMigration seulement, jamais écrites.
        // Les autres (np_skin, show_visualizer, secondary_color, canvas_animated,
        // scene_reactive, shaders_unavailable) restent dans le fichier, ignorées.
        val LEGACY_BLUR_BACKGROUND = booleanPreferencesKey("blur_background")
        val LEGACY_PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val LEGACY_THEME_PRESET = stringPreferencesKey("theme_preset")
        val TEXT_SIZE = stringPreferencesKey("text_size")

        val CROSSFADE_MS = intPreferencesKey("crossfade_ms")
        // L'ancienne clé « gapless » n'est plus lue : à 0 ms le lecteur est gapless natif.
        val CROSSFADE_CURVE = stringPreferencesKey("crossfade_curve")
        val CROSSFADE_ENERGY_ALIGNED = booleanPreferencesKey("crossfade_energy_aligned")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val SPEED = floatPreferencesKey("speed")
        val PITCH = floatPreferencesKey("pitch")
        val AUDIO_FOCUS_PAUSE = booleanPreferencesKey("audio_focus_pause")
        val RESUME_ON_HEADSET = booleanPreferencesKey("resume_on_headset")
        val HEADSET_MULTI_CLICK = booleanPreferencesKey("headset_multi_click")

        // Galaxy Buds
        val BUDS_AUTO_EQ = booleanPreferencesKey("buds_auto_eq")
        val BUDS_DOUBLE_TAP = stringPreferencesKey("buds_double_tap")
        val BUDS_TRIPLE_TAP = stringPreferencesKey("buds_triple_tap")
        val BUDS_CONNECT_SOURCE = stringPreferencesKey("buds_connect_source")
        val BUDS_BATTERY_ALERT = booleanPreferencesKey("buds_battery_alert")
        val SPATIAL_AUDIO = booleanPreferencesKey("spatial_audio")
        val REMEMBER_QUEUE = booleanPreferencesKey("remember_queue")
        
        // Nouvelle option : reprendre après un appel
        val RESUME_AFTER_CALL = booleanPreferencesKey("resume_after_call")
        
        // Nouvelle option : arrêter après inactivité
        val STOP_AFTER_INACTIVITY = intPreferencesKey("stop_after_inactivity_min")
        val STILLNESS_PAUSE_MIN = intPreferencesKey("stillness_pause_min")
        
        // Volume
        val DEFAULT_VOLUME = floatPreferencesKey("default_volume")
        val MAX_VOLUME_LIMIT = booleanPreferencesKey("max_volume_limit")
        val MAX_VOLUME_VALUE = floatPreferencesKey("max_volume_value")

        val MIN_DURATION = intPreferencesKey("min_duration_sec")
        val DEFAULT_TAB = stringPreferencesKey("default_tab")
        val SONG_SORT = stringPreferencesKey("song_sort")
        val SONG_SORT_DESC = booleanPreferencesKey("song_sort_desc")
        val ALBUM_SORT = stringPreferencesKey("album_sort")
        val ALBUM_SORT_DESC = booleanPreferencesKey("album_sort_desc")
        val ARTIST_SORT = stringPreferencesKey("artist_sort")
        val ARTIST_SORT_DESC = booleanPreferencesKey("artist_sort_desc")
        val LAST_PLAYLIST = androidx.datastore.preferences.core.longPreferencesKey("last_playlist")
        val PINNED_PLAYLISTS = androidx.datastore.preferences.core.stringSetPreferencesKey("pinned_playlists")
        val HOME_PINS = androidx.datastore.preferences.core.stringSetPreferencesKey("home_pins")
        val HOME_LAYOUT = stringPreferencesKey("home_layout")
        val COMPACT_ROWS = booleanPreferencesKey("compact_rows")
        val QUICK_PLAYLIST = booleanPreferencesKey("quick_playlist")
        val ALBUM_COLUMNS = intPreferencesKey("album_columns")
        val LIBRARY_LAST_CHIP = stringPreferencesKey("library_last_chip")
        val LIBRARY_GRID = booleanPreferencesKey("library_grid")

        // Nouvelles options pour la bibliothèque
        val SHOW_EMPTY_ALBUMS = booleanPreferencesKey("show_empty_albums")
        val GROUP_ALBUMS_BY_ARTIST = booleanPreferencesKey("group_albums_by_artist")
        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val SCAN_IN_BACKGROUND = booleanPreferencesKey("scan_in_background")
        val HIDE_DUPLICATES = booleanPreferencesKey("hide_duplicates")
        val NORMALIZE_VOLUME = booleanPreferencesKey("normalize_volume")
        val NORMALIZE_TARGET_DBFS = floatPreferencesKey("normalize_target_dbfs")
        val ANALYSE_ONLY_CHARGING = booleanPreferencesKey("analyse_only_charging")
        val SHUFFLE_SKIPS_DISLIKED = booleanPreferencesKey("shuffle_skips_disliked")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val DISCORD_ENABLED = booleanPreferencesKey("discord_enabled")
        val DISCORD_PRESENCE_ENABLED = booleanPreferencesKey("discord_presence_enabled")
        val DISCORD_WEBHOOK_URL = stringPreferencesKey("discord_webhook_url")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")

        val LYRICS_ONLINE = booleanPreferencesKey("lyrics_online")
        val ONLINE_METADATA = booleanPreferencesKey("online_metadata")
        val AUTO_TRANSLATE_LYRICS = booleanPreferencesKey("auto_translate_lyrics")
        val SCROBBLE = booleanPreferencesKey("scrobble")
        val LASTFM_SESSION = stringPreferencesKey("lastfm_session")
        val LASTFM_USER = stringPreferencesKey("lastfm_user")
        val LISTENBRAINZ_ENABLED = booleanPreferencesKey("listenbrainz_enabled")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = intPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val EQ_CURVE = stringPreferencesKey("eq_curve")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val REVERB_PRESET = intPreferencesKey("reverb_preset")
        val LOUDNESS = intPreferencesKey("loudness")
        
        // Nouvelles options pour les playlists
        val DEFAULT_PLAYLIST_SORT = stringPreferencesKey("default_playlist_sort")
        val SHOW_PLAYLIST_DURATION = booleanPreferencesKey("show_playlist_duration")
        val ALLOW_DUPLICATE_SONGS = booleanPreferencesKey("allow_duplicate_songs")
        
        // Statistiques
        val DEFAULT_STATS_PERIOD = stringPreferencesKey("default_stats_period")
        
        // Accessibilité
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        // Clé de la 6.x reprise telle quelle en 7.1 : qui avait coupé les effets les retrouve coupés.
        val SPECTRUM = booleanPreferencesKey("fluid_spectrum")
        val GLOW_EFFECTS = booleanPreferencesKey("glow_effects")

        // Voiture
        val CAR_ADDRESSES = stringSetPreferencesKey("car_addresses")
        val CAR_NOTIFY = booleanPreferencesKey("car_notify")
        val CAR_AUTO_PLAY = booleanPreferencesKey("car_auto_play")
        val CAR_PLAY_SOURCE = stringPreferencesKey("car_play_source")
        val CAR_PLAYLIST_ID = longPreferencesKey("car_playlist_id")
        val CAR_OPEN_DRIVE_MODE = booleanPreferencesKey("car_open_drive_mode")
        val CAR_EXIT_WITH_CAR = booleanPreferencesKey("car_exit_with_car")
        val CAR_PAUSE_ON_DISCONNECT = booleanPreferencesKey("car_pause_on_disconnect")
        
        // Expérimental
        val DEVELOPER_MODE = booleanPreferencesKey("developer_mode")

        // Widget Liquid Glass
        val WIDGET_SHOW_WAVE = booleanPreferencesKey("widget_show_wave")
        val WIDGET_GLASS_OPACITY = floatPreferencesKey("widget_glass_opacity")
        val WIDGET_WAVE_TINT = stringPreferencesKey("widget_wave_tint")

        // Audio & Lecture avancée
        val AUTO_REWIND_SEC = intPreferencesKey("auto_rewind_sec")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on_now_playing")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHAKE_TO_SKIP = booleanPreferencesKey("shake_to_skip")
        val KARAOKE_ENABLED = booleanPreferencesKey("karaoke_enabled")
        val PARTY_ENABLED = booleanPreferencesKey("party_enabled")
        /** Une course au tempo a déjà été lancée (carte « Course » de l'accueil, 6.0). */
        val RUN_DONE = booleanPreferencesKey("run_done")
        val AUTO_DJ_ENABLED = booleanPreferencesKey("auto_dj_enabled")
        val DOWNLOAD_AUDIO_QUALITY = stringPreferencesKey("download_audio_quality")
        // `last_scan` (date du dernier scan) a quitté ce DataStore en 6.0 : voir `library_scan_state` (Room).
    }

    private val preferences: Flow<Preferences> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }

    // Après `preferences` : lancé plus haut, la coroutine pouvait lire le champ encore nul
    // et faire planter l'app au démarrage (course entre le constructeur et Dispatchers.Default).
    init {
        scope.launch { migrateSecrets() }
    }

    /** Le déchiffrement des secrets touche le Keystore : jamais sur le thread principal. */
    val settings: Flow<Settings> = combine(preferences, secretStore.changes, outputFlow) { raw, _, output ->
            val profile = raw.profileFor(output)
            val p = if (profile == null) raw else raw.toMutablePreferences().apply {
                profileKeys.forEach { key -> copyAudioValue(raw, key, profile, null) }
            }
            val appearance = AppearanceMigration.migrate(p.storedAppearance())
            Settings(
                themeMode = appearance.themeMode,
                accentSource = appearance.accentSource,
                accentFixed = appearance.accentFixed,
                playerTint = appearance.playerTint,
                textSize = p[Keys.TEXT_SIZE] ?: TextSize.NORMAL.name,

                outputProfile = profile != null,
                crossfadeMs = p[Keys.CROSSFADE_MS] ?: 0,
                crossfadeCurve = fr.synxio.player.playback.engine.CrossfadeCurve.fromName(p[Keys.CROSSFADE_CURVE]),
                crossfadeEnergyAligned = p[Keys.CROSSFADE_ENERGY_ALIGNED] ?: false,
                skipSilence = p[Keys.SKIP_SILENCE] ?: false,
                playbackSpeed = p[Keys.SPEED] ?: 1f,
                playbackPitch = p[Keys.PITCH] ?: 1f,
                audioFocusPause = p[Keys.AUDIO_FOCUS_PAUSE] ?: true,
                resumeOnHeadsetConnect = p[Keys.RESUME_ON_HEADSET] ?: false,
                headsetMultiClick = p[Keys.HEADSET_MULTI_CLICK] ?: true,
                budsAutoEq = p[Keys.BUDS_AUTO_EQ] ?: true,
                budsDoubleTap = p.enum(Keys.BUDS_DOUBLE_TAP, BudsTapAction.DEFAULT),
                budsTripleTap = p.enum(Keys.BUDS_TRIPLE_TAP, BudsTapAction.DEFAULT),
                budsConnectSource = p.enum(Keys.BUDS_CONNECT_SOURCE, BudsConnectSource.NONE),
                budsBatteryAlert = p[Keys.BUDS_BATTERY_ALERT] ?: true,
                spatialAudio = p[Keys.SPATIAL_AUDIO] ?: true,
                rememberQueue = p[Keys.REMEMBER_QUEUE] ?: true,
                
                // Nouvelle option : reprendre après un appel
                resumeAfterCall = p[Keys.RESUME_AFTER_CALL] ?: true,
                
                // Nouvelle option : arrêter après inactivité
                stopAfterInactivityMin = p[Keys.STOP_AFTER_INACTIVITY] ?: 0,
                stillnessPauseMin = p[Keys.STILLNESS_PAUSE_MIN] ?: 10,
                
                // Volume
                defaultVolume = p[Keys.DEFAULT_VOLUME] ?: 0.8f,
                maxVolumeLimit = p[Keys.MAX_VOLUME_LIMIT] ?: false,
                maxVolumeValue = p[Keys.MAX_VOLUME_VALUE] ?: 1.0f,

                minDurationSec = p[Keys.MIN_DURATION] ?: 30,
                defaultTab = p.enum(Keys.DEFAULT_TAB, LibraryTab.SONGS),
                songSort = p.enum(Keys.SONG_SORT, SongSort.TITLE),
                songSortDescending = p[Keys.SONG_SORT_DESC] ?: false,
                albumSort = p.enum(Keys.ALBUM_SORT, AlbumSort.TITLE),
                albumSortDescending = p[Keys.ALBUM_SORT_DESC] ?: false,
                artistSort = p.enum(Keys.ARTIST_SORT, ArtistSort.NAME),
                artistSortDescending = p[Keys.ARTIST_SORT_DESC] ?: false,
                lastPlaylist = p[Keys.LAST_PLAYLIST],
                pinnedPlaylists = p[Keys.PINNED_PLAYLISTS].orEmpty().mapNotNull { it.toLongOrNull() }.toSet(),
                homePins = p[Keys.HOME_PINS].orEmpty(),
                homeLayout = p[Keys.HOME_LAYOUT].orEmpty(),
                compactRows = p[Keys.COMPACT_ROWS] ?: false,
                quickPlaylist = p[Keys.QUICK_PLAYLIST] ?: true,
                albumGridColumns = p[Keys.ALBUM_COLUMNS] ?: 2,
                libraryLastChip = p[Keys.LIBRARY_LAST_CHIP],
                libraryGrid = p[Keys.LIBRARY_GRID] ?: true,

                // Nouvelles options pour la bibliothèque
                showEmptyAlbums = p[Keys.SHOW_EMPTY_ALBUMS] ?: false,
                groupAlbumsByArtist = p[Keys.GROUP_ALBUMS_BY_ARTIST] ?: false,
                autoScan = p[Keys.AUTO_SCAN] ?: true,
                scanInBackground = p[Keys.SCAN_IN_BACKGROUND] ?: true,
                hideDuplicates = p[Keys.HIDE_DUPLICATES] ?: false,
                normalizeVolume = p[Keys.NORMALIZE_VOLUME] ?: false,
                normalizeTargetDbfs = p[Keys.NORMALIZE_TARGET_DBFS] ?: -14f,
                analyseOnlyWhenCharging = p[Keys.ANALYSE_ONLY_CHARGING] ?: false,
                shuffleSkipsDisliked = p[Keys.SHUFFLE_SKIPS_DISLIKED] ?: false,
                autoCheckUpdates = p[Keys.AUTO_CHECK_UPDATES] ?: true,
                discordEnabled = p[Keys.DISCORD_ENABLED] ?: false,
                discordPresenceEnabled = p[Keys.DISCORD_PRESENCE_ENABLED] ?: false,
                discordWebhookUrl = secretStore.get(SecretStore.Key.DISCORD_WEBHOOK_URL).orEmpty(),
                lastUpdateCheck = p[Keys.LAST_UPDATE_CHECK] ?: 0L,

                lyricsOnlineEnabled = p[Keys.LYRICS_ONLINE] ?: true,
                onlineMetadataEnabled = p[Keys.ONLINE_METADATA] ?: true,
                autoTranslateLyrics = p[Keys.AUTO_TRANSLATE_LYRICS] ?: true,
                scrobbleEnabled = p[Keys.SCROBBLE] ?: false,
                lastFmSessionKey = secretStore.get(SecretStore.Key.LASTFM_SESSION).orEmpty(),
                lastFmUsername = p[Keys.LASTFM_USER].orEmpty(),
                listenBrainzEnabled = p[Keys.LISTENBRAINZ_ENABLED] ?: false,
                listenBrainzToken = secretStore.get(SecretStore.Key.LISTENBRAINZ_TOKEN).orEmpty(),

                equalizerEnabled = p[Keys.EQ_ENABLED] ?: false,
                equalizerPreset = p[Keys.EQ_PRESET] ?: -1,
                equalizerBands = p[Keys.EQ_BANDS].orEmpty(),
                equalizerCurve = p[Keys.EQ_CURVE].orEmpty(),
                bassBoost = p[Keys.BASS_BOOST] ?: 0,
                virtualizer = p[Keys.VIRTUALIZER] ?: 0,
                reverbPreset = p[Keys.REVERB_PRESET] ?: 0,
                loudnessGain = p[Keys.LOUDNESS] ?: 0,
                
                // Nouvelles options pour les playlists
                defaultPlaylistSort = p[Keys.DEFAULT_PLAYLIST_SORT] ?: PlaylistSort.NAME.name,
                showPlaylistDuration = p[Keys.SHOW_PLAYLIST_DURATION] ?: true,
                allowDuplicateSongs = p[Keys.ALLOW_DUPLICATE_SONGS] ?: false,
                
                // Statistiques
                defaultStatsPeriod = p[Keys.DEFAULT_STATS_PERIOD] ?: fr.synxio.player.data.model.StatsPeriod.ALL_TIME.name,
                
                // Accessibilité
                reduceAnimations = p[Keys.REDUCE_ANIMATIONS] ?: false,
                glowEffects = p[Keys.GLOW_EFFECTS] ?: true,
                spectrumEnabled = p[Keys.SPECTRUM] ?: false,

                carAddresses = p[Keys.CAR_ADDRESSES] ?: emptySet(),
                carNotify = p[Keys.CAR_NOTIFY] ?: false,
                carAutoPlay = p[Keys.CAR_AUTO_PLAY] ?: false,
                carPlaySource = p.enum(Keys.CAR_PLAY_SOURCE, CarPlaySource.RESUME),
                carPlaylistId = p[Keys.CAR_PLAYLIST_ID] ?: -1L,
                carOpenDriveMode = p[Keys.CAR_OPEN_DRIVE_MODE] ?: false,
                carExitWithCar = p[Keys.CAR_EXIT_WITH_CAR] ?: false,
                carPauseOnDisconnect = p[Keys.CAR_PAUSE_ON_DISCONNECT] ?: false,

                // Expérimental
                developerMode = p[Keys.DEVELOPER_MODE] ?: false,

                // Widget Liquid Glass
                widgetShowWave = p[Keys.WIDGET_SHOW_WAVE] ?: true,
                widgetGlassOpacity = p[Keys.WIDGET_GLASS_OPACITY] ?: 0.75f,
                widgetWaveTint = p[Keys.WIDGET_WAVE_TINT] ?: "ACCENT",

                // Audio & Lecture avancée
                autoRewindSec = p[Keys.AUTO_REWIND_SEC] ?: 0,
                keepScreenOnNowPlaying = p[Keys.KEEP_SCREEN_ON] ?: false,
                hapticsEnabled = p[Keys.HAPTICS_ENABLED] ?: true,
                shakeToSkip = p[Keys.SHAKE_TO_SKIP] ?: false,
                karaokeEnabled = p[Keys.KARAOKE_ENABLED] ?: false,
                partyEnabled = p[Keys.PARTY_ENABLED] ?: false,
                autoDjEnabled = p[Keys.AUTO_DJ_ENABLED] ?: false,
                downloadAudioQuality = p.enum(Keys.DOWNLOAD_AUDIO_QUALITY, DownloadAudioQuality.BEST),
            )
        }.distinctUntilChanged().flowOn(Dispatchers.IO)

    /**
     * `true` dès qu'une course au tempo a été lancée une fois ; jamais remis à `false`.
     * Hors de [Settings] : ce n'est pas un réglage, seulement un souvenir pour l'accueil.
     */
    val runDone: Flow<Boolean> = preferences.map { it[Keys.RUN_DONE] ?: false }.distinctUntilChanged()

    private inline fun <reified E : Enum<E>> Preferences.enum(
        key: Preferences.Key<String>,
        default: E,
    ): E = this[key]?.let { name -> runCatching { enumValueOf<E>(name) }.getOrNull() } ?: default

    /**
     * Portable preferences are explicitly typed and bounded. No secrets, connection identities,
     * Bluetooth addresses, history, file paths or internal migration flags leave this device.
     */
    private fun archiveRules(): List<PortablePreference<*>> = listOf(
        portableChoice(Keys.THEME_MODE, CalmThemeMode.SYSTEM.name, CalmThemeMode.entries.map { it.name }.toSet()),
        portableChoice(Keys.ACCENT_SOURCE, AccentSource.ARTWORK.name, AccentSource.entries.map { it.name }.toSet()),
        portableInt(Keys.ACCENT_FIXED, 0, 0 until AppearanceMigration.FIXED_COUNT),
        portableBool(Keys.PLAYER_TINT, true),
        portableChoice(Keys.TEXT_SIZE, TextSize.NORMAL.name, TextSize.entries.map { it.name }.toSet()),
        PortablePreference(Keys.HOME_LAYOUT, "") { it.takeIf { value -> value.length <= 512 && value.matches(Regex("[A-Z_,-]*")) } },
        portableBool(Keys.COMPACT_ROWS, false), portableBool(Keys.QUICK_PLAYLIST, true),
        portableInt(Keys.ALBUM_COLUMNS, 2, 2..4),
        portableBool(Keys.GLOW_EFFECTS, true), portableBool(Keys.SPECTRUM, false),
        portableBool(Keys.REDUCE_ANIMATIONS, false), portableBool(Keys.HAPTICS_ENABLED, true),
        portableBool(Keys.KEEP_SCREEN_ON, false), portableBool(Keys.SHAKE_TO_SKIP, false),
        portableInt(Keys.CROSSFADE_MS, 0, 0..12000),
        portableChoice(Keys.CROSSFADE_CURVE, fr.synxio.player.playback.engine.CrossfadeCurve.EQUAL_POWER.name,
            fr.synxio.player.playback.engine.CrossfadeCurve.entries.map { it.name }.toSet()),
        portableBool(Keys.CROSSFADE_ENERGY_ALIGNED, false), portableBool(Keys.SKIP_SILENCE, false),
        portableBool(Keys.AUTO_DJ_ENABLED, false), portableBool(Keys.SHUFFLE_SKIPS_DISLIKED, false),
        portableBool(Keys.REMEMBER_QUEUE, true),
        PortablePreference(Keys.AUTO_REWIND_SEC, 0) { it.toIntOrNull()?.takeIf { n -> n in listOf(0, 3, 5) } },
        portableBool(Keys.RESUME_ON_HEADSET, false), portableBool(Keys.HEADSET_MULTI_CLICK, true),
        PortablePreference(Keys.STOP_AFTER_INACTIVITY, 0) { it.toIntOrNull()?.takeIf { n -> n == 0 || n in 5..120 } },
        PortablePreference(Keys.STILLNESS_PAUSE_MIN, 10) { it.toIntOrNull()?.takeIf { n -> n in listOf(5, 10, 20) } },
        portableBool(Keys.NORMALIZE_VOLUME, false), portableFloat(Keys.NORMALIZE_TARGET_DBFS, -14f, -24f..-6f),
        portableBool(Keys.MAX_VOLUME_LIMIT, false), portableFloat(Keys.MAX_VOLUME_VALUE, 1f, 0.5f..1f),
        portableInt(Keys.MIN_DURATION, 30, 0..120),
        portableChoice(Keys.DEFAULT_TAB, LibraryTab.SONGS.name, LibraryTab.entries.map { it.name }.toSet()),
        portableChoice(Keys.SONG_SORT, SongSort.TITLE.name, SongSort.entries.map { it.name }.toSet()),
        portableBool(Keys.SONG_SORT_DESC, false),
        portableChoice(Keys.ALBUM_SORT, AlbumSort.TITLE.name, AlbumSort.entries.map { it.name }.toSet()),
        portableBool(Keys.ALBUM_SORT_DESC, false),
        portableChoice(Keys.ARTIST_SORT, ArtistSort.NAME.name, ArtistSort.entries.map { it.name }.toSet()),
        portableBool(Keys.ARTIST_SORT_DESC, false),
        portableBool(Keys.LIBRARY_GRID, true), portableBool(Keys.ANALYSE_ONLY_CHARGING, false),
        portableBool(Keys.LYRICS_ONLINE, true), portableBool(Keys.AUTO_TRANSLATE_LYRICS, true),
        portableBool(Keys.ONLINE_METADATA, true), portableBool(Keys.AUTO_CHECK_UPDATES, true),
        portableChoice(Keys.DOWNLOAD_AUDIO_QUALITY, DownloadAudioQuality.BEST.name, DownloadAudioQuality.entries.map { it.name }.toSet()),
        portableBool(Keys.EQ_ENABLED, false), portableInt(Keys.EQ_PRESET, -1, -1..100),
        PortablePreference(Keys.EQ_BANDS, "") { value ->
            value.takeIf { it.length <= 256 && (it.isEmpty() || it.split(',').all { band -> band.trim().toIntOrNull()?.let { n -> n in -2000..2000 } == true }) }
        },
        PortablePreference(Keys.EQ_CURVE, "") { it.takeIf { value -> value.length <= 64 && value.matches(Regex("[A-Za-z0-9_-]*")) } },
        portableInt(Keys.BASS_BOOST, 0, 0..1000), portableInt(Keys.VIRTUALIZER, 0, 0..1000),
        portableInt(Keys.REVERB_PRESET, 0, 0..6), portableInt(Keys.LOUDNESS, 0, 0..2000),
    )

    suspend fun exportPreferences(): String {
        val prefs = preferences.first()
        val values = archiveRules().associate { it.name to it.export(prefs) }.toMutableMap()
        val appearance = AppearanceMigration.migrate(prefs.storedAppearance())
        values[Keys.THEME_MODE.name] = appearance.themeMode.name
        values[Keys.ACCENT_SOURCE.name] = appearance.accentSource.name
        values[Keys.ACCENT_FIXED.name] = appearance.accentFixed.toString()
        values[Keys.PLAYER_TINT.name] = appearance.playerTint.toString()
        return PreferenceArchiveCodec.encode(values)
    }

    suspend fun importPreferences(text: String) {
        val values = PreferenceArchiveCodec.decode(text)
        val rules = archiveRules().associateBy { it.name }
        require(values.keys.all { it in rules })
        dataStore.edit { prefs ->
            values.forEach { (name, value) -> rules.getValue(name).apply(prefs, value) }
            values[Keys.DEFAULT_TAB.name]?.let { applyDefaultTab(prefs, LibraryTab.valueOf(it)) }
        }
    }
    /** Reset only user-facing preferences owned by the selected settings sections. */
    suspend fun resetSections(sections: Set<String>) {
        val output = outputFlow.first()
        dataStore.edit { prefs ->
            if ("theme" in sections || "player" in sections) {
                val defaults = Appearance()
                applyAppearance(prefs) { current ->
                    current.copy(
                        themeMode = if ("theme" in sections) defaults.themeMode else current.themeMode,
                        accentSource = if ("theme" in sections) defaults.accentSource else current.accentSource,
                        accentFixed = if ("theme" in sections) defaults.accentFixed else current.accentFixed,
                        playerTint = if ("player" in sections) defaults.playerTint else current.playerTint,
                    )
                }
            }
            val keysBySection = mapOf(
                "motion" to listOf(Keys.GLOW_EFFECTS),
                "display" to listOf(Keys.HOME_LAYOUT, Keys.HOME_PINS, Keys.PINNED_PLAYLISTS, Keys.LAST_PLAYLIST, Keys.COMPACT_ROWS, Keys.QUICK_PLAYLIST, Keys.ALBUM_COLUMNS),
                "player" to listOf(Keys.SPECTRUM, Keys.KEEP_SCREEN_ON, Keys.SHAKE_TO_SKIP),
                "accessibility" to listOf(Keys.TEXT_SIZE, Keys.REDUCE_ANIMATIONS, Keys.HAPTICS_ENABLED),
                "transitions" to listOf(Keys.CROSSFADE_MS, Keys.CROSSFADE_CURVE, Keys.CROSSFADE_ENERGY_ALIGNED, Keys.SKIP_SILENCE),
                "queue" to listOf(Keys.AUTO_DJ_ENABLED, Keys.SHUFFLE_SKIPS_DISLIKED, Keys.REMEMBER_QUEUE),
                "resume" to listOf(Keys.AUTO_REWIND_SEC, Keys.RESUME_ON_HEADSET, Keys.HEADSET_MULTI_CLICK),
                "sleep" to listOf(Keys.STOP_AFTER_INACTIVITY, Keys.STILLNESS_PAUSE_MIN),
                "eq" to listOf(Keys.EQ_ENABLED, Keys.EQ_PRESET, Keys.EQ_BANDS, Keys.EQ_CURVE, Keys.BASS_BOOST, Keys.VIRTUALIZER, Keys.REVERB_PRESET, Keys.LOUDNESS),
                "normalize" to listOf(Keys.NORMALIZE_VOLUME, Keys.NORMALIZE_TARGET_DBFS),
                "limit" to listOf(Keys.MAX_VOLUME_LIMIT, Keys.MAX_VOLUME_VALUE),
                "index" to listOf(Keys.MIN_DURATION, Keys.DEFAULT_TAB, Keys.LIBRARY_LAST_CHIP),
                "metadata" to listOf(Keys.ONLINE_METADATA),
                "radio" to listOf(Keys.ANALYSE_ONLY_CHARGING),
                "lyrics" to listOf(Keys.LYRICS_ONLINE, Keys.AUTO_TRANSLATE_LYRICS),
                "lastfm" to listOf(Keys.SCROBBLE),
                "listenbrainz" to listOf(Keys.LISTENBRAINZ_ENABLED),
                "discord" to listOf(Keys.DISCORD_ENABLED, Keys.DISCORD_PRESENCE_ENABLED),
                "car-connect" to listOf(Keys.CAR_NOTIFY, Keys.CAR_AUTO_PLAY, Keys.CAR_PLAY_SOURCE, Keys.CAR_PLAYLIST_ID, Keys.CAR_OPEN_DRIVE_MODE),
                "car-disconnect" to listOf(Keys.CAR_EXIT_WITH_CAR, Keys.CAR_PAUSE_ON_DISCONNECT),
                "buds" to listOf(Keys.BUDS_AUTO_EQ, Keys.BUDS_DOUBLE_TAP, Keys.BUDS_TRIPLE_TAP, Keys.BUDS_CONNECT_SOURCE, Keys.BUDS_BATTERY_ALERT, Keys.SPATIAL_AUDIO),
                "updates" to listOf(Keys.AUTO_CHECK_UPDATES),
                "downloads" to listOf(Keys.DOWNLOAD_AUDIO_QUALITY),
            )
            val profile = prefs.profileFor(output)
            sections.flatMap { keysBySection[it].orEmpty() }.forEach { key ->
                prefs.remove(key.scoped(profile.takeIf { key in profileKeys }))
            }
        }
    }
    suspend fun setDownloadAudioQuality(value: DownloadAudioQuality) = put(Keys.DOWNLOAD_AUDIO_QUALITY, value.name)

    suspend fun setThemeMode(value: CalmThemeMode) = editAppearance { it.copy(themeMode = value) }
    suspend fun setAccentSource(value: AccentSource) = editAppearance { it.copy(accentSource = value) }

    /** Choisit une teinte fixe : l'accent passe aussi en « Fixe ». */
    suspend fun setAccentFixed(index: Int) = editAppearance {
        it.copy(accentSource = AccentSource.FIXED, accentFixed = index.coerceIn(0, AppearanceMigration.FIXED_COUNT - 1))
    }

    suspend fun setPlayerTint(value: Boolean) = editAppearance { it.copy(playerTint = value) }

    /** Apparence restaurée d'une sauvegarde (déjà convertie par [AppearanceMigration]). */
    suspend fun setAppearance(value: Appearance) = editAppearance { value }

    /** Une ancienne sauvegarde laisse intacts les réglages absents de sa version. */
    suspend fun restoreAppearance(
        value: Appearance, layout: String?, compact: Boolean?, quickAdd: Boolean?, columns: Int?,
    ) {
        dataStore.edit { prefs ->
            applyAppearance(prefs) { value }
            layout?.takeIf { it.length <= 512 }?.let { prefs[Keys.HOME_LAYOUT] = it }
            compact?.let { prefs[Keys.COMPACT_ROWS] = it }
            quickAdd?.let { prefs[Keys.QUICK_PLAYLIST] = it }
            columns?.let { prefs[Keys.ALBUM_COLUMNS] = it.coerceIn(2, 4) }
        }
    }

    private suspend fun editAppearance(change: (Appearance) -> Appearance) {
        dataStore.edit { applyAppearance(it, change) }
    }

    suspend fun setCrossfadeMs(value: Int) = put(Keys.CROSSFADE_MS, value)
    suspend fun setCrossfadeCurve(value: fr.synxio.player.playback.engine.CrossfadeCurve) = put(Keys.CROSSFADE_CURVE, value.name)
    suspend fun setCrossfadeEnergyAligned(value: Boolean) = put(Keys.CROSSFADE_ENERGY_ALIGNED, value)
    suspend fun setSkipSilence(value: Boolean) = put(Keys.SKIP_SILENCE, value)
    suspend fun setSpeed(value: Float) = put(Keys.SPEED, value)
    suspend fun setPitch(value: Float) = put(Keys.PITCH, value)
    suspend fun setAudioFocusPause(value: Boolean) = put(Keys.AUDIO_FOCUS_PAUSE, value)
    suspend fun setResumeOnHeadsetConnect(value: Boolean) = put(Keys.RESUME_ON_HEADSET, value)
    suspend fun setHeadsetMultiClick(value: Boolean) = put(Keys.HEADSET_MULTI_CLICK, value)
    suspend fun setBudsAutoEq(value: Boolean) = put(Keys.BUDS_AUTO_EQ, value)
    suspend fun setBudsDoubleTap(value: BudsTapAction) = put(Keys.BUDS_DOUBLE_TAP, value.name)
    suspend fun setBudsTripleTap(value: BudsTapAction) = put(Keys.BUDS_TRIPLE_TAP, value.name)
    suspend fun setBudsConnectSource(value: BudsConnectSource) = put(Keys.BUDS_CONNECT_SOURCE, value.name)
    suspend fun setBudsBatteryAlert(value: Boolean) = put(Keys.BUDS_BATTERY_ALERT, value)
    suspend fun setSpatialAudio(value: Boolean) = put(Keys.SPATIAL_AUDIO, value)
    suspend fun setRememberQueue(value: Boolean) = put(Keys.REMEMBER_QUEUE, value)

    suspend fun setMinDurationSec(value: Int) = put(Keys.MIN_DURATION, value)
    suspend fun setDefaultTab(value: LibraryTab) {
        dataStore.edit { applyDefaultTab(it, value) }
    }
    suspend fun setSongSort(sort: SongSort, descending: Boolean) {
        dataStore.edit {
            it[Keys.SONG_SORT] = sort.name
            it[Keys.SONG_SORT_DESC] = descending
        }
    }

    suspend fun setAlbumSort(sort: AlbumSort, descending: Boolean) {
        dataStore.edit {
            it[Keys.ALBUM_SORT] = sort.name
            it[Keys.ALBUM_SORT_DESC] = descending
        }
    }

    suspend fun setArtistSort(sort: ArtistSort, descending: Boolean) {
        dataStore.edit {
            it[Keys.ARTIST_SORT] = sort.name
            it[Keys.ARTIST_SORT_DESC] = descending
        }
    }

    suspend fun rememberPlaylist(id: Long) = put(Keys.LAST_PLAYLIST, id)

    suspend fun togglePlaylistPin(id: Long) {
        dataStore.edit { prefs ->
            val ids = prefs[Keys.PINNED_PLAYLISTS].orEmpty()
            val key = id.toString()
            prefs[Keys.PINNED_PLAYLISTS] = if (key in ids) ids - key else ids + key
        }
    }

    suspend fun saveHome(layout: String, pins: Set<String>) {
        dataStore.edit { prefs ->
            prefs[Keys.HOME_LAYOUT] = layout
            prefs[Keys.HOME_PINS] = pins
        }
    }

    suspend fun setHomeLayout(value: String) = put(Keys.HOME_LAYOUT, value)
    suspend fun setCompactRows(value: Boolean) = put(Keys.COMPACT_ROWS, value)
    suspend fun setQuickPlaylist(value: Boolean) = put(Keys.QUICK_PLAYLIST, value)
    suspend fun setAlbumColumns(value: Int) = put(Keys.ALBUM_COLUMNS, value)
    suspend fun setLibraryLastChip(value: String) = put(Keys.LIBRARY_LAST_CHIP, value)
    suspend fun setLibraryGrid(value: Boolean) = put(Keys.LIBRARY_GRID, value)

    suspend fun setTextSize(value: String) = put(Keys.TEXT_SIZE, value)

    suspend fun setLyricsOnline(value: Boolean) = put(Keys.LYRICS_ONLINE, value)
    suspend fun setOnlineMetadata(value: Boolean) = put(Keys.ONLINE_METADATA, value)
    suspend fun setAutoTranslateLyrics(value: Boolean) = put(Keys.AUTO_TRANSLATE_LYRICS, value)
    suspend fun setScrobbleEnabled(value: Boolean) = put(Keys.SCROBBLE, value)
    /**
     * Enregistre la session Last.fm dans le Keystore et le nom d'utilisateur dans le DataStore.
     * Si le Keystore refuse l'écriture, l'échec est journalisé et rien n'est enregistré :
     * [settings] ne reflète alors pas la nouvelle session, c'est le signal visible de l'échec.
     */
    suspend fun setLastFmSession(sessionKey: String, username: String): Boolean {
        if (!putSecret(SecretStore.Key.LASTFM_SESSION, sessionKey)) return false
        put(Keys.LASTFM_USER, username)
        return true
    }

    suspend fun setListenBrainzEnabled(value: Boolean) = put(Keys.LISTENBRAINZ_ENABLED, value)
    /** Jeton ListenBrainz dans le Keystore ; vide l'efface. `false` si le Keystore refuse. */
    suspend fun setListenBrainzToken(value: String): Boolean =
        putSecret(SecretStore.Key.LISTENBRAINZ_TOKEN, value.trim())

    suspend fun applyListeningShortcut(shortcut: fr.synxio.player.data.model.ListeningShortcut) {
        dataStore.edit {
            it[Keys.EQ_ENABLED] = shortcut.equalizer
            it[Keys.EQ_BANDS] = shortcut.bands
            it[Keys.EQ_PRESET] = -1
            it[Keys.EQ_CURVE] = ""
            if (shortcut.book == null) it[Keys.SPEED] = shortcut.speed
        }
    }

    suspend fun setEqualizerEnabled(value: Boolean) = put(Keys.EQ_ENABLED, value)
    suspend fun setEqualizerPreset(value: Int) = put(Keys.EQ_PRESET, value)
    suspend fun setEqualizerBands(levels: List<Short>) =
        put(Keys.EQ_BANDS, levels.joinToString(","))

    suspend fun setEqualizerCurve(curveId: String) = put(Keys.EQ_CURVE, curveId)

    suspend fun setBassBoost(value: Int) = put(Keys.BASS_BOOST, value)
    suspend fun setVirtualizer(value: Int) = put(Keys.VIRTUALIZER, value)
    suspend fun setReverbPreset(value: Int) = put(Keys.REVERB_PRESET, value)
    suspend fun setLoudnessGain(value: Int) = put(Keys.LOUDNESS, value)

    // Nouvelles options pour la lecture
    suspend fun setResumeAfterCall(value: Boolean) = put(Keys.RESUME_AFTER_CALL, value)
    suspend fun setStopAfterInactivity(value: Int) = put(Keys.STOP_AFTER_INACTIVITY, value)
    suspend fun setStillnessPauseMin(value: Int) = put(Keys.STILLNESS_PAUSE_MIN, value)
    
    // Volume
    suspend fun setDefaultVolume(value: Float) = put(Keys.DEFAULT_VOLUME, value)
    suspend fun setMaxVolumeLimit(value: Boolean) = put(Keys.MAX_VOLUME_LIMIT, value)
    suspend fun setMaxVolumeValue(value: Float) = put(Keys.MAX_VOLUME_VALUE, value)

    // Nouvelles options pour la bibliothèque
    suspend fun setShowEmptyAlbums(value: Boolean) = put(Keys.SHOW_EMPTY_ALBUMS, value)
    suspend fun setGroupAlbumsByArtist(value: Boolean) = put(Keys.GROUP_ALBUMS_BY_ARTIST, value)
    suspend fun setAutoScan(value: Boolean) = put(Keys.AUTO_SCAN, value)
    suspend fun setScanInBackground(value: Boolean) = put(Keys.SCAN_IN_BACKGROUND, value)
    suspend fun setHideDuplicates(value: Boolean) = put(Keys.HIDE_DUPLICATES, value)
    suspend fun setNormalizeVolume(value: Boolean) = put(Keys.NORMALIZE_VOLUME, value)
    suspend fun setNormalizeTargetDbfs(value: Float) = put(Keys.NORMALIZE_TARGET_DBFS, value)
    suspend fun setAnalyseOnlyWhenCharging(value: Boolean) = put(Keys.ANALYSE_ONLY_CHARGING, value)
    suspend fun setShuffleSkipsDisliked(value: Boolean) = put(Keys.SHUFFLE_SKIPS_DISLIKED, value)
    suspend fun setAutoCheckUpdates(value: Boolean) = put(Keys.AUTO_CHECK_UPDATES, value)
    suspend fun setDiscordEnabled(value: Boolean) = put(Keys.DISCORD_ENABLED, value)
    suspend fun setDiscordPresenceEnabled(value: Boolean) =
        put(Keys.DISCORD_PRESENCE_ENABLED, value)
    /**
     * Enregistre le webhook Discord dans le Keystore. Si le Keystore refuse l'écriture,
     * l'échec est journalisé sans être propagé : [settings] ne reflète alors pas la nouvelle
     * URL, c'est le signal visible de l'échec.
     */
    suspend fun setDiscordWebhookUrl(value: String) {
        putSecret(SecretStore.Key.DISCORD_WEBHOOK_URL, value.trim())
    }
    suspend fun setLastUpdateCheck(value: Long) = put(Keys.LAST_UPDATE_CHECK, value)
    
    // Nouvelles options pour les playlists
    suspend fun setDefaultPlaylistSort(value: String) = put(Keys.DEFAULT_PLAYLIST_SORT, value)
    suspend fun setShowPlaylistDuration(value: Boolean) = put(Keys.SHOW_PLAYLIST_DURATION, value)
    suspend fun setAllowDuplicateSongs(value: Boolean) = put(Keys.ALLOW_DUPLICATE_SONGS, value)
    
    // Statistiques
    suspend fun setDefaultStatsPeriod(value: String) = put(Keys.DEFAULT_STATS_PERIOD, value)
    
    // Accessibilité
    suspend fun setReduceAnimations(value: Boolean) = put(Keys.REDUCE_ANIMATIONS, value)
    suspend fun setSpectrum(value: Boolean) = put(Keys.SPECTRUM, value)
    suspend fun setGlowEffects(value: Boolean) = put(Keys.GLOW_EFFECTS, value)

    suspend fun setCarAddresses(value: Set<String>) = put(Keys.CAR_ADDRESSES, value)
    suspend fun setCarNotify(value: Boolean) = put(Keys.CAR_NOTIFY, value)
    suspend fun setCarAutoPlay(value: Boolean) = put(Keys.CAR_AUTO_PLAY, value)
    suspend fun setCarPlaySource(value: CarPlaySource) = put(Keys.CAR_PLAY_SOURCE, value.name)
    suspend fun setCarPlaylistId(value: Long) = put(Keys.CAR_PLAYLIST_ID, value)
    suspend fun setCarOpenDriveMode(value: Boolean) = put(Keys.CAR_OPEN_DRIVE_MODE, value)
    suspend fun setCarExitWithCar(value: Boolean) = put(Keys.CAR_EXIT_WITH_CAR, value)
    suspend fun setCarPauseOnDisconnect(value: Boolean) = put(Keys.CAR_PAUSE_ON_DISCONNECT, value)
    
    // Expérimental
    suspend fun setDeveloperMode(value: Boolean) = put(Keys.DEVELOPER_MODE, value)

    // Widget Liquid Glass
    suspend fun setWidgetShowWave(value: Boolean) = put(Keys.WIDGET_SHOW_WAVE, value)
    suspend fun setWidgetGlassOpacity(value: Float) = put(Keys.WIDGET_GLASS_OPACITY, value)
    suspend fun setWidgetWaveTint(value: String) = put(Keys.WIDGET_WAVE_TINT, value)

    // Audio & Lecture avancée
    suspend fun setAutoRewindSec(value: Int) = put(Keys.AUTO_REWIND_SEC, value)
    suspend fun setKeepScreenOnNowPlaying(value: Boolean) = put(Keys.KEEP_SCREEN_ON, value)
    suspend fun setHapticsEnabled(value: Boolean) = put(Keys.HAPTICS_ENABLED, value)
    suspend fun setShakeToSkip(value: Boolean) = put(Keys.SHAKE_TO_SKIP, value)
    suspend fun setKaraokeEnabled(value: Boolean) = put(Keys.KARAOKE_ENABLED, value)
    suspend fun setPartyEnabled(value: Boolean) = put(Keys.PARTY_ENABLED, value)
    suspend fun markRunDone() = put(Keys.RUN_DONE, true)
    suspend fun setAutoDj(value: Boolean) = put(Keys.AUTO_DJ_ENABLED, value)

    /**
     * Déplace les deux secrets du DataStore (en clair, sauvegardé dans le cloud) vers le
     * Keystore. Idempotent : sans valeur en clair, ne fait rien. Une valeur déjà présente
     * dans le Keystore est conservée, le clair est alors simplement supprimé. Si le Keystore
     * refuse, le clair reste en place et la migration sera retentée au prochain démarrage.
     */
    private suspend fun migrateSecrets() = withContext(Dispatchers.IO) {
        secretsMutex.withLock { migrateSecretsLocked() }
    }

    private suspend fun migrateSecretsLocked() {
        val p = preferences.first()
        val webhook = p[Keys.DISCORD_WEBHOOK_URL]
        val session = p[Keys.LASTFM_SESSION]
        if (webhook.isNullOrBlank() && session.isNullOrBlank()) return
        runCatching {
            // Les setters effacent le clair à chaque écriture réussie : un clair encore présent
            // n'a donc jamais été remplacé par l'utilisateur. Une valeur déjà dans le Keystore
            // est gardée.
            migrateOne(SecretStore.Key.DISCORD_WEBHOOK_URL, webhook)
            migrateOne(SecretStore.Key.LASTFM_SESSION, session)
            dataStore.edit {
                it.remove(Keys.DISCORD_WEBHOOK_URL)
                it.remove(Keys.LASTFM_SESSION)
            }
            diagnostics.log("Settings", Diagnostics.Level.I, "Secrets migrés vers le Keystore")
        }.onFailure {
            if (it is CancellationException) throw it
            diagnostics.log("Settings", Diagnostics.Level.W, "Migration des secrets reportée", it)
        }
    }

    /** Copie [plaintext] dans le Keystore sauf si [key] y a déjà une valeur. */
    private fun migrateOne(key: SecretStore.Key, plaintext: String?) {
        if (plaintext.isNullOrBlank()) return
        if (secretStore.get(key) == null) secretStore.put(key, plaintext)
    }

    /**
     * Écrit (ou efface) un secret hors du thread principal, puis efface l'ancienne copie en
     * clair du DataStore pour que la migration ne la réécrive jamais. Renvoie `false` si le
     * Keystore refuse ; le journal nomme la clé, jamais la valeur.
     */
    private suspend fun putSecret(key: SecretStore.Key, value: String): Boolean =
        withContext(Dispatchers.IO) {
            secretsMutex.withLock {
                try {
                    secretStore.put(key, value)
                } catch (e: IllegalStateException) {
                    if (e is CancellationException) throw e
                    diagnostics.log("Settings", Diagnostics.Level.E, "Écriture du secret ${key.name} impossible", e)
                    return@withLock false
                }
                val legacy = when (key) {
                    SecretStore.Key.DISCORD_WEBHOOK_URL -> Keys.DISCORD_WEBHOOK_URL
                    SecretStore.Key.LASTFM_SESSION -> Keys.LASTFM_SESSION
                    // Né dans le Keystore : aucune ancienne copie en clair à effacer.
                    SecretStore.Key.LISTENBRAINZ_TOKEN -> null
                }
                if (legacy != null) dataStore.edit { it.remove(legacy) }
                true
            }
        }

    private val profileKeys: List<Preferences.Key<*>> = listOf(
        Keys.CROSSFADE_MS, Keys.CROSSFADE_CURVE, Keys.CROSSFADE_ENERGY_ALIGNED,
        Keys.NORMALIZE_VOLUME, Keys.NORMALIZE_TARGET_DBFS, Keys.EQ_ENABLED, Keys.EQ_PRESET,
        Keys.EQ_BANDS, Keys.EQ_CURVE, Keys.BASS_BOOST, Keys.VIRTUALIZER, Keys.REVERB_PRESET, Keys.LOUDNESS,
    )

    private fun profileId(output: fr.synxio.player.playback.AudioOutput): String =
        "output_" + android.util.Base64.encodeToString(
            "${output.kind.name}:${output.profileName}".encodeToByteArray(),
            android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE,
        )

    private fun Preferences.profileFor(output: fr.synxio.player.playback.AudioOutput): String? =
        profileId(output).takeIf { this[booleanPreferencesKey(it)] == true }

    private fun <T> Preferences.Key<T>.scoped(id: String?): Preferences.Key<T> {
        if (id == null) return this
        val field = "${id}_${name}"
        // Les clés d'un profil reprennent exactement les types des préférences audio.
        val key = when (this) {
            Keys.CROSSFADE_CURVE, Keys.EQ_BANDS, Keys.EQ_CURVE -> stringPreferencesKey(field)
            Keys.CROSSFADE_ENERGY_ALIGNED, Keys.NORMALIZE_VOLUME, Keys.EQ_ENABLED -> booleanPreferencesKey(field)
            Keys.NORMALIZE_TARGET_DBFS -> floatPreferencesKey(field)
            else -> intPreferencesKey(field)
        }
        @Suppress("UNCHECKED_CAST")
        return key as Preferences.Key<T>
    }

    private fun <T> androidx.datastore.preferences.core.MutablePreferences.copyAudioValue(
        source: Preferences, key: Preferences.Key<T>, from: String?, to: String?,
    ) {
        val target = key.scoped(to)
        val value = source[key.scoped(from)]
        if (value != null) this[target] = value else remove(target)
    }

    suspend fun setOutputProfile(output: fr.synxio.player.playback.AudioOutput, enabled: Boolean) {
        val id = profileId(output)
        dataStore.edit { prefs ->
            if (enabled == (prefs.profileFor(output) != null)) return@edit
            if (enabled) {
                profileKeys.forEach { prefs.copyAudioValue(prefs, it, null, id) }
                prefs[booleanPreferencesKey(id)] = true
            } else {
                profileKeys.forEach { prefs.remove(it.scoped(id)) }
                prefs.remove(booleanPreferencesKey(id))
            }
        }
    }

    suspend fun applyDeviceCurve(name: String, levels: List<Short>, curve: String) {
        val output = outputFlow.first()
        if (output.name != name) return
        val id = profileId(output)
        dataStore.edit { prefs ->
            if (prefs.profileFor(output) != null) return@edit
            profileKeys.forEach { prefs.copyAudioValue(prefs, it, null, id) }
            prefs[booleanPreferencesKey(id)] = true
            prefs[Keys.EQ_BANDS.scoped(id)] = levels.joinToString(",")
            prefs[Keys.EQ_ENABLED.scoped(id)] = true
            prefs[Keys.EQ_CURVE.scoped(id)] = curve
        }
    }

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        val output = if (key in profileKeys) outputFlow.first() else null
        dataStore.edit { prefs ->
            val profile = output?.let { prefs.profileFor(it) }
            prefs[key.scoped(profile)] = value
        }
    }

    companion object {
        /** Valeurs d'apparence brutes, anciennes clés comprises, pour [AppearanceMigration]. */
        private fun Preferences.storedAppearance() = StoredAppearance(
            themeMode = this[Keys.THEME_MODE],
            accentSource = this[Keys.ACCENT_SOURCE],
            accentFixed = this[Keys.ACCENT_FIXED],
            themePreset = this[Keys.LEGACY_THEME_PRESET],
            primaryColor = this[Keys.LEGACY_PRIMARY_COLOR],
            blurBackground = this[Keys.LEGACY_BLUR_BACKGROUND],
            playerTint = this[Keys.PLAYER_TINT],
        )

        /**
         * Applique [change] à l'apparence migrée de [prefs] et réécrit les quatre clés 7.0. Retire
         * l'ancien `theme_preset` : sinon un « Sombre » choisi après le preset Noir serait relu Noir.
         * Les autres anciennes clés restent, ignorées dès que les clés 7.0 existent.
         */
        internal fun applyAppearance(prefs: MutablePreferences, change: (Appearance) -> Appearance) {
            val next = change(AppearanceMigration.migrate(prefs.storedAppearance()))
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.ACCENT_SOURCE] = next.accentSource.name
            prefs[Keys.ACCENT_FIXED] = next.accentFixed
            prefs[Keys.PLAYER_TINT] = next.playerTint
            prefs.remove(Keys.LEGACY_THEME_PRESET)
        }

        /**
         * Onglet par défaut choisi dans les Réglages : il devient aussi la puce mémorisée de la
         * Bibliothèque, sinon le dernier choix de puce l'emporterait pour toujours.
         */
        internal fun applyDefaultTab(prefs: MutablePreferences, tab: LibraryTab) {
            prefs[Keys.DEFAULT_TAB] = tab.name
            prefs[Keys.LIBRARY_LAST_CHIP] = tab.libraryChipKey
        }
    }
}

/** Décode la chaîne stockée pour l'égaliseur en niveaux de bandes. */
fun String.toBandLevels(): List<Short> =
    if (isBlank()) emptyList()
    else split(',').mapNotNull { it.trim().toShortOrNull() }
