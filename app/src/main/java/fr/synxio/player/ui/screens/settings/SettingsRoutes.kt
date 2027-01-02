package fr.synxio.player.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.buds.BudsConnectSource
import fr.synxio.player.buds.BudsTapAction
import fr.synxio.player.core.car.CarPlaySource
import fr.synxio.player.core.util.AppLanguageChoice
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.listenbrainz.ListenBrainzTokenCheck
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.TextSize
import fr.synxio.player.playback.engine.CrossfadeCurve
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.store.StoreScreens
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.DiscordViewModel
import fr.synxio.player.ui.viewmodel.SettingsViewModel
import fr.synxio.player.widget.requestPinWidget

/** Écrans atteints depuis les pages des Réglages. */
data class SettingsNavigation(
    val onBack: () -> Unit = {},
    val onOpenEqualizer: () -> Unit = {},
    val onOpenRepair: () -> Unit = {},
    val onOpenDuplicates: () -> Unit = {},
    val onOpenAdvancedSearch: () -> Unit = {},
    val onOpenStats: () -> Unit = {},
    val onOpenHistory: () -> Unit = {},
    val onOpenBackup: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
    val onOpenAlarms: () -> Unit = {},
    val onOpenDownloads: () -> Unit = {},
)

/**
 * Route `settings/{page}` : branche la page [page] sur les ViewModels. Les pages gardent toute
 * la logique des réglages dans [SettingsViewModel] ; elles ne font que l'appeler.
 */
@Composable
fun SettingsPageRoute(page: SettingsPage, viewModel: AppViewModel, nav: SettingsNavigation, destination: SettingsDestination? = null) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val successful = stringResource(R.string.settings_center_reset_success)
    val failed = stringResource(R.string.settings_center_reset_error)
    val resettable = setOf("theme", "motion", "display", "player", "accessibility", "language",
        "transitions", "queue", "resume", "sleep", "eq", "normalize", "limit", "index", "metadata", "radio",
        "lyrics", "lastfm", "listenbrainz", "discord", "car-connect", "car-disconnect", "buds", "updates", "downloads")
    val scope = destination?.let { category ->
        SettingsPageScope(category, if (category.sections.any { it in resettable }) {
            {
                settingsViewModel.resetSections(category.sections) { success ->
                    if (success && "theme" in category.sections) {
                        viewModel.changeCalendar { fr.synxio.player.data.repo.CalendarTheme() }
                    }
                    viewModel.showMessage(if (success) successful else failed)
                }
                Unit
            }
        } else null)
    }
    CompositionLocalProvider(LocalSettingsPageScope provides scope) {
        when (page) {
            SettingsPage.PLAYBACK -> PlaybackRoute(viewModel, settingsViewModel, nav)
            SettingsPage.SOUND -> SoundRoute(viewModel, settingsViewModel, nav)
            SettingsPage.LIBRARY -> LibraryRoute(viewModel, settingsViewModel, nav)
            SettingsPage.APPEARANCE -> AppearanceRoute(viewModel, settingsViewModel, nav)
            SettingsPage.LYRICS -> LyricsRoute(viewModel, settingsViewModel, nav)
            SettingsPage.CONNECTIONS -> ConnectionsRoute(viewModel, settingsViewModel, nav)
            SettingsPage.PRIVACY -> PrivacyRoute(viewModel, settingsViewModel, nav)
        }
    }
}
@Composable
private fun PlaybackRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    PlaybackSettingsScreen(
        PlaybackSettingsState(settings, hasTraits = vm.hasAnalysedTraits()),
        object : PlaybackSettingsActions {
            override fun onBack() = nav.onBack()
            override fun setCrossfade(ms: Int) { vm.setCrossfade(ms) }
            override fun setCrossfadeCurve(value: CrossfadeCurve) { vm.setCrossfadeCurve(value) }
            override fun setCrossfadeEnergyAligned(value: Boolean) { vm.setCrossfadeEnergyAligned(value) }
            override fun setSkipSilence(value: Boolean) { vm.setSkipSilence(value) }
            override fun setAutoDj(value: Boolean) { vm.setAutoDj(value) }
            override fun setShuffleSkipsDisliked(value: Boolean) { vm.setShuffleSkipsDisliked(value) }
            override fun setRememberQueue(value: Boolean) { vm.setRememberQueue(value) }
            override fun setAutoRewindSec(value: Int) { vm.setAutoRewindSec(value) }
            override fun setResumeOnHeadsetConnect(value: Boolean) { vm.setResumeOnHeadsetConnect(value) }
            override fun setHeadsetMultiClick(value: Boolean) { vm.setHeadsetMultiClick(value) }
            override fun setStopAfterInactivity(minutes: Int) { vm.setStopAfterInactivity(minutes) }
            override fun setStillnessPauseMin(minutes: Int) { vm.setStillnessPauseMin(minutes) }
            override fun openAlarms() = nav.onOpenAlarms()
        },
    )
}

@Composable
private fun SoundRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val loudness by vm.loudnessProgress.collectAsStateWithLifecycle()
    SoundSettingsScreen(
        SoundSettingsState(settings, loudness, pendingLoudness = vm.pendingLoudnessCount(), nominalSampleRate = remember { vm.nominalOutputSampleRate() }),
        object : SoundSettingsActions {
            override fun onBack() = nav.onBack()
            override fun openEqualizer() = nav.onOpenEqualizer()
            override fun setNormalizeVolume(value: Boolean) { vm.setNormalizeVolume(value) }
            override fun setNormalizeTargetDbfs(value: Float) { vm.setNormalizeTargetDbfs(value) }
            override fun analyseLoudness() { vm.analyseLoudness() }
            override fun cancelLoudness() { vm.cancelLoudnessAnalysis() }
            override fun resetLoudness() { vm.resetLoudness() }
            override fun setMaxVolumeLimit(value: Boolean) { vm.setMaxVolumeLimit(value) }
            override fun setMaxVolumeValue(value: Float) { vm.setMaxVolumeValue(value) }
        },
    )
}

@Composable
private fun LibraryRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val metadata by viewModel.metadataProgress.collectAsStateWithLifecycle()
    val metadataStats by viewModel.metadataStats.collectAsStateWithLifecycle()
    val fingerprints by vm.similarityProgress.collectAsStateWithLifecycle()

    // Android 13+ cache les images aux applications sans l'autorisation « Photos » : sans
    // elle, cover.jpg et folder.jpg sont invisibles pour la cascade de pochettes.
    // Saveur play : pas de READ_MEDIA_IMAGES (politique photos), l'option n'existe pas.
    val context = LocalContext.current
    fun imagesDenied() = StoreFeatures.BROAD_IMAGE_ACCESS &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED
    fun selectedOnly() = imagesDenied() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
    var needsImagePermission by remember { mutableStateOf(imagesDenied()) }
    var selectedImagesOnly by remember { mutableStateOf(selectedOnly()) }
    // L'autorisation peut être accordée ou retirée depuis les paramètres système.
    LifecycleResumeEffect(Unit) {
        needsImagePermission = imagesDenied()
        selectedImagesOnly = selectedOnly()
        onPauseOrDispose { }
    }
    val imagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        needsImagePermission = imagesDenied()
        selectedImagesOnly = selectedOnly()
        if (!needsImagePermission || selectedImagesOnly) viewModel.reanalyseMetadata()
    }

    LibrarySettingsScreen(
        LibrarySettingsState(
            settings = settings,
            needsImagePermission = needsImagePermission,
            selectedImagesOnly = selectedImagesOnly,
            songCount = library.songs.size,
            totalDurationMs = library.totalDurationMs,
            lastScanAt = scanState?.lastScanAt,
            metadata = metadata,
            metadataStats = metadataStats,
            fingerprints = fingerprints,
            pendingFingerprints = vm.pendingFingerprintCount(),
        ),
        object : LibrarySettingsActions {
            override fun onBack() = nav.onBack()
            override fun setMinDuration(seconds: Int) { vm.setMinDuration(seconds) }
            override fun setDefaultTab(tab: LibraryTab) { vm.setDefaultTab(tab) }
            override fun rescan() { viewModel.rescan() }
            override fun openTagWorkshop() = nav.onOpenRepair()
            override fun openDuplicates() = nav.onOpenDuplicates()
            override fun openAdvancedSearch() = nav.onOpenAdvancedSearch()
            override fun setOnlineMetadata(value: Boolean) { vm.setOnlineMetadata(value) }
            override fun requestImages() {
                if (!StoreFeatures.BROAD_IMAGE_ACCESS) return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    imagePermission.launch(arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    imagePermission.launch(arrayOf(Manifest.permission.READ_MEDIA_IMAGES))
                }
            }
            override fun reanalyseMetadata() { viewModel.reanalyseMetadata() }
            override fun analyseFingerprints() { vm.analyseFingerprints() }
            override fun cancelFingerprints() { vm.cancelFingerprints() }
            override fun resetFingerprints() { vm.resetFingerprints() }
            override fun setAnalyseOnlyWhenCharging(value: Boolean) { vm.setAnalyseOnlyWhenCharging(value) }
            override fun openStats() = nav.onOpenStats()
        },
    )
}

@Composable
private fun AppearanceRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var language by remember { mutableStateOf(AppLocale.selectedChoice()) }
    val showCalendar = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (showCalendar.value) CalendarSettings(viewModel) { showCalendar.value = false }
    val pinHint = stringResource(R.string.settings_widget_pin_hint)
    AppearanceSettingsScreen(
        AppearanceSettingsState(
            settings = settings,
            materialYouAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            language = language,
            accelerometerAvailable = remember { vm.hasAccelerometer() },
        ),
        object : AppearanceSettingsActions {
            override fun openCalendar() { showCalendar.value = true }
            override fun onBack() = nav.onBack()
            override fun setThemeMode(value: CalmThemeMode) { vm.setThemeMode(value) }
            override fun setAccentSource(value: AccentSource) { vm.setAccentSource(value) }
            override fun setAccentFixed(index: Int) { vm.setAccentFixed(index) }
            override fun setPlayerTint(value: Boolean) { vm.setPlayerTint(value) }
            override fun setTextSize(value: TextSize) { vm.setTextSize(value) }
            override fun setHomeLayout(value: String) { vm.setHomeLayout(value) }
            override fun setCompactRows(value: Boolean) { vm.setCompactRows(value) }
            override fun setQuickPlaylist(value: Boolean) { vm.setQuickPlaylist(value) }
            override fun setAlbumColumns(value: Int) { vm.setAlbumColumns(value) }
            override fun setKeepScreenOn(value: Boolean) { vm.setKeepScreenOnNowPlaying(value) }
            override fun setShakeToSkip(value: Boolean) { vm.setShakeToSkip(value) }
            override fun setReduceAnimations(value: Boolean) { vm.setReduceAnimations(value) }
            override fun setSpectrum(value: Boolean) { vm.setSpectrum(value) }
            override fun setGlowEffects(value: Boolean) { vm.setGlowEffects(value) }
            override fun setHaptics(value: Boolean) { vm.setHapticsEnabled(value) }
            override fun setLanguage(choice: AppLanguageChoice) {
                language = choice
                vm.setAppLanguage(choice)
            }
            override fun pinWidget(large: Boolean) {
                // Lanceur sans épinglage : on dit comment l'ajouter à la main.
                if (!requestPinWidget(context, large)) viewModel.showMessage(pinHint)
            }
        },
    )
}

@Composable
private fun LyricsRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    LyricsSettingsScreen(
        LyricsSettingsState(settings),
        object : LyricsSettingsActions {
            override fun onBack() = nav.onBack()
            override fun setLyricsOnline(value: Boolean) { vm.setLyricsOnline(value) }
            override fun setAutoTranslate(value: Boolean) { vm.setAutoTranslateLyrics(value) }
        },
    )
}

private const val LISTENBRAINZ_SETTINGS_URL = "https://listenbrainz.org/settings/"

@Composable
private fun ConnectionsRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val discordViewModel: DiscordViewModel = hiltViewModel()
    val discord by discordViewModel.state.collectAsStateWithLifecycle()
    val rejected by vm.listenBrainzTokenRejected.collectAsStateWithLifecycle()
    val buds by vm.buds.collectAsStateWithLifecycle()
    val car by vm.car.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    var permitted by remember { mutableStateOf(vm.hasBluetoothPermission()) }
    var bonded by remember { mutableStateOf(vm.bondedDevices()) }
    var checking by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted
        vm.onBluetoothPermissionResult()
        bonded = vm.bondedDevices()
    }
    // Relu à chaque changement d'écouteurs : la disponibilité dépend de la sortie.
    val spatial = remember(buds) { vm.spatialStatus() }
    val wearableInstalled = remember { vm.isWearableInstalled() }

    LaunchedEffect(discord.message) {
        discord.message?.let {
            viewModel.showMessage(it)
            discordViewModel.consumeMessage()
        }
    }

    // Résolus ici : le verdict arrive hors composition.
    val validMessage = stringResource(R.string.listenbrainz_check_valid)
    val validNamedMessage = stringResource(R.string.listenbrainz_check_valid_named)
    val invalidMessage = stringResource(R.string.listenbrainz_check_invalid)
    val unreachableMessage = stringResource(R.string.listenbrainz_check_unreachable)

    ConnectionsSettingsScreen(
        ConnectionsSettingsState(
            settings = settings,
            lastFmAvailable = remember { vm.lastFmAvailable },
            listenBrainzRejected = rejected,
            listenBrainzChecking = checking,
            discord = discord,
            bluetoothPermitted = permitted,
            car = car,
            bonded = bonded,
            playlists = playlists,
            buds = buds,
            spatial = spatial,
            wearableInstalled = wearableInstalled,
        ),
        object : ConnectionsSettingsActions {
            override fun onBack() = nav.onBack()
            override fun setScrobbleEnabled(value: Boolean) { vm.setScrobbleEnabled(value) }
            override fun setListenBrainzEnabled(value: Boolean) { vm.setListenBrainzEnabled(value) }
            override fun setListenBrainzToken(value: String) { vm.setListenBrainzToken(value) }
            override fun checkListenBrainzToken() {
                checking = true
                vm.checkListenBrainzToken(settings.listenBrainzToken) { verdict ->
                    checking = false
                    viewModel.showMessage(
                        when (verdict) {
                            is ListenBrainzTokenCheck.Valid ->
                                if (verdict.userName.isBlank()) validMessage else String.format(validNamedMessage, verdict.userName)
                            ListenBrainzTokenCheck.Invalid -> invalidMessage
                            ListenBrainzTokenCheck.Unreachable -> unreachableMessage
                        },
                    )
                }
            }
            // Sans navigateur installé, openUri lève : le lien reste alors sans effet.
            override fun openListenBrainzHelp() { runCatching { uriHandler.openUri(LISTENBRAINZ_SETTINGS_URL) } }
            override fun setDiscordPresence(value: Boolean) { discordViewModel.setPresenceEnabled(value) }
            override fun setDiscordEnabled(value: Boolean) { discordViewModel.setEnabled(value) }
            override fun setDiscordUrl(value: String) { discordViewModel.setUrl(value) }
            override fun sendDiscordTest() { discordViewModel.sendTest() }
            override fun requestBluetooth() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
            override fun refreshBonded() { bonded = vm.bondedDevices() }
            override fun setCarChosen(address: String, chosen: Boolean) { vm.setCarChosen(address, chosen) }
            override fun setCarNotify(value: Boolean) { vm.setCarNotify(value) }
            override fun setCarAutoPlay(value: Boolean) { vm.setCarAutoPlay(value) }
            override fun setCarPlaySource(value: CarPlaySource) { vm.setCarPlaySource(value) }
            override fun setCarPlaylistId(id: Long) { vm.setCarPlaylistId(id) }
            override fun setCarOpenDriveMode(value: Boolean) { vm.setCarOpenDriveMode(value) }
            override fun setCarExitWithCar(value: Boolean) { vm.setCarExitWithCar(value) }
            override fun setCarPauseOnDisconnect(value: Boolean) { vm.setCarPauseOnDisconnect(value) }
            override fun setBudsAutoEq(value: Boolean) { vm.setBudsAutoEq(value) }
            override fun setBudsDoubleTap(value: BudsTapAction) { vm.setBudsDoubleTap(value) }
            override fun setBudsTripleTap(value: BudsTapAction) { vm.setBudsTripleTap(value) }
            override fun setBudsConnectSource(value: BudsConnectSource) { vm.setBudsConnectSource(value) }
            override fun setBudsBatteryAlert(value: Boolean) { vm.setBudsBatteryAlert(value) }
            override fun setSpatialAudio(value: Boolean) { vm.setSpatialAudio(value) }
            override fun openWearable() { vm.openWearable() }
        },
    )
}

@Composable
private fun PrivacyRoute(viewModel: AppViewModel, vm: SettingsViewModel, nav: SettingsNavigation) {
    val cachesCleared = stringResource(R.string.settings_caches_cleared)
    val cacheError = stringResource(R.string.settings_center_cache_error)
    val context = LocalContext.current
    val cacheBytes by vm.usedStorage.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val showDownloads = showsSettingsSection(SettingsPage.PRIVACY, "downloads")
    val downloadBytes = remember(library.songs, showDownloads) {
        if (StoreFeatures.YTDLP_DOWNLOAD && showDownloads) library.songs.filter { it.folderPath.endsWith("/Music/Synxio", ignoreCase = true) }.sumOf { it.sizeBytes.coerceAtLeast(0L) } else null
    }
    if (showsSettingsSection(SettingsPage.PRIVACY, "maintenance")) { LifecycleResumeEffect(Unit) { vm.refreshCacheSize(); onPauseOrDispose { } } }
    val exportSuccess = stringResource(R.string.settings_center_export_success)
    val importSuccess = stringResource(R.string.settings_center_import_success)
    val archiveError = stringResource(R.string.settings_center_archive_error)
    val permissionError = stringResource(R.string.settings_center_permission_error)
    var pendingImport by rememberSaveable { mutableStateOf<android.net.Uri?>(null) }
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportPreferences(uri) { viewModel.showMessage(if (it) exportSuccess else archiveError) }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingImport = uri
    }
    pendingImport?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.settings_center_import_prefs)) },
            text = { Text(stringResource(R.string.settings_center_import_confirm)) },
            confirmButton = { TextButton(onClick = {
                pendingImport = null
                vm.importPreferences(uri) { viewModel.showMessage(if (it) importSuccess else archiveError) }
            }) { Text(stringResource(R.string.settings_center_import_apply)) } },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.settings_center_cancel)) } },
        )
    }
    PrivacySettingsScreen(
        PrivacySettingsState(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, cacheBytes, downloadBytes, settings.downloadAudioQuality),
        object : PrivacySettingsActions {
            override fun onBack() = nav.onBack()
            override fun openBackup() = nav.onOpenBackup()
            override fun openHistory() = nav.onOpenHistory()
            override fun clearCaches() { vm.clearAllCaches { viewModel.showMessage(if (it) cachesCleared else cacheError) } }
            override fun exportPreferences() { exportPicker.launch("synxio-preferences.json") }
            override fun importPreferences() { importPicker.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            override fun openDownloads() = nav.onOpenDownloads()
            override fun setDownloadAudioQuality(value: fr.synxio.player.core.prefs.DownloadAudioQuality) { vm.setDownloadAudioQuality(value) }
            override fun openPermissions() {
                runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", context.packageName, null))) }.onFailure { viewModel.showMessage(permissionError) }
            }
            override fun openAbout() = nav.onOpenAbout()
        },
        // Saveur github : section des mises à jour, masquée d'elle-même sans dépôt de
        // publication configuré. Saveur play : rien.
        updates = { StoreScreens.UpdateSettingsSection() },
    )
}
