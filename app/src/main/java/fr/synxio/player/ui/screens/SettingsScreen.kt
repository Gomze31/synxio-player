package fr.synxio.player.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.EarbudsBattery
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.TouchApp
import fr.synxio.player.buds.BudsConnectSource
import fr.synxio.player.buds.BudsState
import fr.synxio.player.buds.BudsTapAction
import fr.synxio.player.buds.SpatialStatus
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.ui.components.overallFraction
import fr.synxio.player.data.model.AccentSource
import fr.synxio.player.data.model.AlbumSort
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.NowPlayingSkin
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.data.model.TextSize
import fr.synxio.player.data.model.ThemeColor
import fr.synxio.player.data.model.ThemeMode
import fr.synxio.player.data.repo.AnalysisProgress
import fr.synxio.player.data.repo.DiscordWebhookUrl
import fr.synxio.player.data.repo.LoudnessProgress
import fr.synxio.player.ui.components.BrandButton
import fr.synxio.player.ui.components.BrandProgressBar
import fr.synxio.player.ui.components.GlassCard
import fr.synxio.player.ui.components.LumenChip
import fr.synxio.player.ui.components.ScreenHeader
import fr.synxio.player.ui.components.SynxioDialog
import fr.synxio.player.ui.components.enterCascade
import fr.synxio.player.ui.components.pressBounce
import fr.synxio.player.ui.screens.settings.SettingEntry
import fr.synxio.player.ui.screens.settings.SettingsCatalog
import fr.synxio.player.ui.screens.settings.SettingsSearch
import fr.synxio.player.ui.theme.EyebrowTextStyle
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.theme.Radius
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.TabularNumbers
import fr.synxio.player.ui.theme.ThemePreset
import fr.synxio.player.ui.theme.contrastingOn
import fr.synxio.player.ui.theme.glass
import fr.synxio.player.ui.theme.glowShadow
import fr.synxio.player.ui.theme.isDarkSurface
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.DiscordViewModel
import fr.synxio.player.ui.viewmodel.SettingsViewModel
import fr.synxio.player.ui.viewmodel.UpdateViewModel
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.text.hintRes
import fr.synxio.player.ui.text.albumsCount
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.songsCount
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Key
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import fr.synxio.player.data.listenbrainz.ListenBrainzTokenCheck

// Fonctions utilitaires pour convertir String en enum
private fun String.toThemeColor(): ThemeColor = ThemeColor.entries.firstOrNull { it.value == this } ?: ThemeColor.DEFAULT
private fun String.toTextSize(): TextSize = TextSize.entries.firstOrNull { it.name == this } ?: TextSize.NORMAL
@Suppress("unused")
private fun String.toAlbumSort(): AlbumSort = AlbumSort.entries.firstOrNull { it.name == this } ?: AlbumSort.TITLE
@Suppress("unused")
private fun String.toSongSort(): SongSort = SongSort.entries.firstOrNull { it.name == this } ?: SongSort.TITLE

/**
 * Catégories de sous-menus des paramètres.
 */
enum class SettingsSubMenu(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
) {
    APPEARANCE(
        R.string.settings_menu_appearance_title,
        R.string.settings_menu_appearance_subtitle,
        Icons.Rounded.Palette,
    ),
    PLAYBACK(
        R.string.settings_menu_playback_title,
        R.string.settings_menu_playback_subtitle,
        Icons.Rounded.PlayCircle,
    ),
    CAR(
        R.string.settings_menu_car_title,
        R.string.settings_menu_car_subtitle,
        Icons.Rounded.DirectionsCar,
    ),
    VOLUME(
        R.string.settings_menu_volume_title,
        R.string.settings_menu_volume_subtitle,
        Icons.AutoMirrored.Rounded.VolumeUp,
    ),
    LIBRARY(
        R.string.settings_menu_library_title,
        R.string.settings_menu_library_subtitle,
        Icons.Rounded.Folder,
    ),
    EQUALIZER(
        R.string.settings_menu_equalizer_title,
        R.string.settings_menu_equalizer_subtitle,
        Icons.Rounded.GraphicEq,
    ),
    LYRICS_AND_SOCIAL(
        R.string.settings_menu_connections_title,
        R.string.settings_menu_connections_subtitle,
        Icons.Rounded.Language,
    ),
    STATS_AND_HISTORY(
        R.string.settings_menu_stats_title,
        R.string.settings_menu_stats_subtitle,
        Icons.Rounded.History,
    ),
    BACKUP_AND_RESTORE(
        R.string.settings_menu_backup_title,
        R.string.settings_menu_backup_subtitle,
        Icons.Rounded.Backup,
    ),
    SYSTEM_AND_ABOUT(
        R.string.settings_menu_system_title,
        R.string.settings_menu_system_subtitle,
        Icons.Rounded.Info,
    ),
}

/**
 * Regroupement des sous-menus sur le hub : neuf entrées d'affilée se lisaient comme une
 * liste de courses. Rangées par intention (voir, écouter, ranger, partager, garder),
 * elles se parcourent d'un coup d'œil.
 */
private val HubGroups: List<Pair<Int, List<SettingsSubMenu>>> = listOf(
    R.string.settings_hub_group_appearance to listOf(SettingsSubMenu.APPEARANCE),
    R.string.settings_hub_group_listening to listOf(SettingsSubMenu.PLAYBACK, SettingsSubMenu.CAR, SettingsSubMenu.VOLUME, SettingsSubMenu.EQUALIZER),
    R.string.settings_hub_group_library to listOf(SettingsSubMenu.LIBRARY, SettingsSubMenu.STATS_AND_HISTORY),
    R.string.settings_hub_group_connections to listOf(SettingsSubMenu.LYRICS_AND_SOCIAL),
    R.string.settings_hub_group_data to listOf(SettingsSubMenu.BACKUP_AND_RESTORE, SettingsSubMenu.SYSTEM_AND_ABOUT),
)

@Composable
private fun SettingsSubMenu.getSummary(
    settings: fr.synxio.player.core.prefs.Settings,
    library: fr.synxio.player.data.repo.Library,
): String = when (this) {
    SettingsSubMenu.APPEARANCE ->
        "${settings.themeMode.label()} • ${stringResource(ThemePreset.fromName(settings.themePreset).labelRes)} • ${settings.nowPlayingSkin.label()}"
    SettingsSubMenu.PLAYBACK -> {
        val transition = if (settings.crossfadeMs > 0) {
            stringResource(
                R.string.settings_summary_crossfade,
                settings.crossfadeMs / 1000,
                stringResource(settings.crossfadeCurve.labelRes),
            )
        } else {
            stringResource(R.string.settings_summary_gapless)
        }
        val rewind = if (settings.autoRewindSec > 0) {
            stringResource(R.string.settings_summary_rewind, settings.autoRewindSec)
        } else {
            stringResource(R.string.settings_summary_rewind_off)
        }
        "$transition • $rewind"
    }
    SettingsSubMenu.CAR -> {
        val cars = if (settings.carAddresses.isEmpty()) {
            stringResource(R.string.settings_summary_cars_none)
        } else {
            pluralStringResource(R.plurals.settings_summary_cars_count, settings.carAddresses.size, settings.carAddresses.size)
        }
        val mode = stringResource(
            if (settings.carOpenDriveMode) R.string.settings_summary_car_mode_auto else R.string.settings_summary_car_mode_manual
        )
        "$cars • $mode"
    }
    SettingsSubMenu.VOLUME -> {
        val normalize = if (settings.normalizeVolume) {
            stringResource(R.string.settings_summary_normalize_on, settings.normalizeTargetDbfs.toInt())
        } else {
            stringResource(R.string.settings_summary_normalize_off)
        }
        val limit = if (settings.maxVolumeLimit) {
            stringResource(R.string.settings_summary_limit_on, (settings.maxVolumeValue * 100).toInt())
        } else {
            stringResource(R.string.settings_summary_limit_off)
        }
        "$normalize • $limit"
    }
    SettingsSubMenu.LIBRARY ->
        stringResource(
            R.string.settings_summary_library,
            settings.minDurationSec,
            settings.defaultTab.label(),
            albumsCount(library.albums.size),
        )
    SettingsSubMenu.EQUALIZER ->
        stringResource(
            if (settings.equalizerEnabled) R.string.settings_summary_equalizer_on else R.string.settings_summary_equalizer_off,
            settings.bassBoost / 10,
        )
    SettingsSubMenu.LYRICS_AND_SOCIAL -> {
        val lyrics = stringResource(
            if (settings.lyricsOnlineEnabled) R.string.settings_summary_lyrics_online else R.string.settings_summary_lyrics_local
        )
        val lastFm = stringResource(
            if (settings.scrobbleEnabled) R.string.settings_summary_lastfm_on else R.string.settings_summary_lastfm_off
        )
        "$lyrics • $lastFm"
    }
    SettingsSubMenu.STATS_AND_HISTORY ->
        stringResource(R.string.settings_summary_stats)
    SettingsSubMenu.BACKUP_AND_RESTORE ->
        stringResource(R.string.settings_summary_backup)
    SettingsSubMenu.SYSTEM_AND_ABOUT ->
        stringResource(R.string.settings_summary_system, BuildConfig.VERSION_NAME)
}

/**
 * Écran des réglages.
 *
 * Un hub (en-tête éditorial, sous-menus rangés en groupes de verre) et des sous-pages
 * thématiques. Entrer dans une sous-page glisse vers la gauche, en sortir revient vers
 * la droite : le même axe que la navigation de l'app, à plus petite échelle. Le retour
 * système ramène au hub avant de quitter l'écran.
 */
@Composable
fun SettingsScreen(
    viewModel: AppViewModel,
    onOpenEqualizer: () -> Unit,
    onOpenRepair: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToAdvancedSearch: () -> Unit,
    onOpenAlarms: () -> Unit = {},
    // Écran « Prochainement » supprimé : paramètre conservé le temps de retirer l'appel.
    @Suppress("UNUSED_PARAMETER") onNavigateToComingSoon: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val lastFmAvailable = remember { settingsViewModel.lastFmAvailable }
    val metadataProgress by viewModel.metadataProgress.collectAsStateWithLifecycle()
    val metadataStats by viewModel.metadataStats.collectAsStateWithLifecycle()

    // Android 13+ cache les images aux applications sans l'autorisation « Photos » : sans
    // elle, cover.jpg et folder.jpg sont invisibles pour la cascade de pochettes.
    val context = androidx.compose.ui.platform.LocalContext.current
    fun imagesDenied() = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
        context.checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES) !=
        android.content.pm.PackageManager.PERMISSION_GRANTED
    var needsImagePermission by remember { mutableStateOf(imagesDenied()) }
    // L'autorisation peut être accordée ou retirée depuis les paramètres système.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        needsImagePermission = imagesDenied()
        onPauseOrDispose { }
    }
    val imagePermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            needsImagePermission = false
            viewModel.reanalyseMetadata()
        }
    }
    var currentSubMenu by rememberSaveable { mutableStateOf<SettingsSubMenu?>(null) }
    val reduce = LocalReduceMotion.current

    var showColorSheet by remember { mutableStateOf(false) }
    var showTextSizeSheet by remember { mutableStateOf(false) }

    // Conservé hors de l'animation : revenir au hub retrouve la position de défilement.
    val hubState = rememberLazyListState()

    // Résultat de recherche choisi : la sous-page défile jusqu'à son groupe et le surligne.
    var pendingTarget by remember { mutableStateOf<SettingEntry?>(null) }

    BackHandler(enabled = currentSubMenu != null) {
        currentSubMenu = null
    }

    AnimatedContent(
        targetState = currentSubMenu,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            when {
                reduce -> fadeIn(Motion.enter(Motion.SHORT)) togetherWith fadeOut(Motion.exit(Motion.XS))
                // Vers une sous-page : elle arrive de la droite, le hub recule à gauche.
                targetState != null ->
                    (slideInHorizontally(Motion.enter()) { it / 6 } + fadeIn(Motion.enter())) togetherWith
                        (slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { -it / 12 } + fadeOut(Motion.exit()))
                // Retour au hub : mouvement miroir.
                else ->
                    (slideInHorizontally(Motion.enter()) { -it / 12 } + fadeIn(Motion.enter())) togetherWith
                        (slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { it / 6 } + fadeOut(Motion.exit()))
            }
        },
        label = "settingsSection",
    ) { menu ->
        if (menu == null) {
            SettingsHub(
                settings = settings,
                library = library,
                listState = hubState,
                onOpenEqualizer = onOpenEqualizer,
                onOpen = { currentSubMenu = it },
                onJump = { entry ->
                    pendingTarget = entry
                    currentSubMenu = entry.menu
                },
            )
        } else {
            val subState = rememberLazyListState()
            LaunchedEffect(pendingTarget) {
                val target = pendingTarget?.takeIf { it.menu == menu } ?: return@LaunchedEffect
                subState.animateScrollToItem(SettingsCatalog.indexOfGroup(menu, target.group))
                highlightedGroup.value = target.group
                kotlinx.coroutines.delay(1_800)
                highlightedGroup.value = null
                pendingTarget = null
            }
            LazyColumn(
                state = subState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = Space.xxl + Space.bottomInset),
            ) {
                item(key = "header") {
                    SubPageHeader(menu = menu, onBack = { currentSubMenu = null })
                }
                when (menu) {
                    // ================================================================
                    // SOUS-MENU : APPARENCE
                    // ================================================================
                    SettingsSubMenu.APPEARANCE -> {
                        group(0, "theme", R.string.settings_group_theme_title) {
                            SegmentedSetting(
                                title = stringResource(R.string.settings_theme_mode_title),
                                icon = Icons.Rounded.Brightness6,
                                // Libellé court dans le segment (« AMOLED »), complet pour TalkBack.
                                options = ThemeMode.entries.map { it.label() },
                                descriptions = ThemeMode.entries.map { mode ->
                                    mode.hintRes()?.let { "${mode.label()} (${stringResource(it)})" } ?: mode.label()
                                },
                                selectedIndex = ThemeMode.entries.indexOf(settings.themeMode),
                                onSelect = { settingsViewModel.setThemeMode(ThemeMode.entries[it]) },
                            )
                            GroupDivider()
                            ThemePresetPicker(
                                selected = ThemePreset.fromName(settings.themePreset),
                                amoled = settings.themeMode == ThemeMode.AMOLED,
                                onSelect = settingsViewModel::setThemePreset,
                            )
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_colors_title),
                                subtitle = settings.accentSource.label(),
                                icon = Icons.Rounded.ColorLens,
                                onClick = { showColorSheet = true }
                            )
                        }

                        group(1, "player", R.string.settings_group_player_title) {
                            SegmentedSetting(
                                title = stringResource(R.string.settings_player_skin_title),
                                icon = Icons.Rounded.PlayCircle,
                                options = NowPlayingSkin.entries.map { it.label() },
                                selectedIndex = NowPlayingSkin.entries.indexOf(settings.nowPlayingSkin),
                                onSelect = { settingsViewModel.setSkin(NowPlayingSkin.entries[it]) },
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_blur_title),
                                subtitle = stringResource(R.string.settings_blur_subtitle),
                                icon = Icons.Rounded.BlurOn,
                                checked = settings.blurBackground,
                                onCheckedChange = settingsViewModel::setBlurBackground
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_visualizer_title),
                                subtitle = stringResource(R.string.settings_visualizer_subtitle),
                                icon = Icons.Rounded.GraphicEq,
                                checked = settings.showVisualizer,
                                onCheckedChange = settingsViewModel::setShowVisualizer
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_keep_screen_on_title),
                                subtitle = stringResource(R.string.settings_keep_screen_on_subtitle),
                                icon = Icons.Rounded.SmartDisplay,
                                checked = settings.keepScreenOnNowPlaying,
                                onCheckedChange = settingsViewModel::setKeepScreenOnNowPlaying
                            )
                        }

                        group(2, "display", R.string.settings_group_display_title) {
                            SliderSetting(
                                title = stringResource(R.string.settings_album_columns_title),
                                subtitle = stringResource(R.string.settings_album_columns_subtitle),
                                icon = Icons.Rounded.Album,
                                value = settings.albumGridColumns.toFloat(),
                                valueRange = 2f..4f,
                                steps = 1,
                                display = { pluralStringResource(R.plurals.settings_album_columns_count, it.toInt(), it.toInt()) },
                                onChange = { settingsViewModel.setAlbumColumns(it.toInt()) }
                            )
                            GroupDivider()
                            ChipSetting(
                                title = stringResource(R.string.settings_text_size_title),
                                icon = Icons.Rounded.FormatSize,
                                options = TextSize.entries.map { entry -> entry.label() },
                                selectedIndex = TextSize.entries.indexOf(settings.textSize.toTextSize()),
                                onSelect = { settingsViewModel.setTextSize(TextSize.entries[it]) }
                            )
                        }

                        // Mouvement et lumière vont ensemble : ce sont les deux réglages
                        // de « confort visuel », et les deux coupent des effets ambiants.
                        group(3, "motion", R.string.settings_group_motion_title) {
                            SwitchSetting(
                                title = stringResource(R.string.settings_reduce_animations_title),
                                subtitle = stringResource(R.string.settings_reduce_animations_subtitle),
                                icon = Icons.Rounded.DataSaverOn,
                                checked = settings.reduceAnimations,
                                onCheckedChange = settingsViewModel::setReduceAnimations
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_glow_title),
                                subtitle = stringResource(R.string.settings_glow_subtitle),
                                icon = Icons.Rounded.AutoAwesome,
                                checked = settings.glowEffects,
                                onCheckedChange = { settingsViewModel.setGlowEffects(it) }
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_scene_reactive_title),
                                subtitle = stringResource(R.string.settings_scene_reactive_subtitle),
                                icon = Icons.Rounded.GraphicEq,
                                checked = settings.sceneReactive,
                                onCheckedChange = settingsViewModel::setSceneReactive
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_canvas_title),
                                subtitle = stringResource(R.string.settings_canvas_subtitle),
                                icon = Icons.Rounded.BlurOn,
                                checked = settings.canvasAnimated,
                                onCheckedChange = settingsViewModel::setCanvasAnimated
                            )
                            Reveal(visible = settings.shadersUnavailable) {
                                Column {
                                    GroupDivider()
                                    ClickableSetting(
                                        title = stringResource(R.string.settings_retry_shaders_title),
                                        subtitle = stringResource(R.string.settings_retry_shaders_subtitle),
                                        icon = Icons.Rounded.Refresh,
                                        onClick = settingsViewModel::retryShaders
                                    )
                                }
                            }
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_haptics_title),
                                subtitle = stringResource(R.string.settings_haptics_subtitle),
                                icon = Icons.Rounded.Vibration,
                                checked = settings.hapticsEnabled,
                                onCheckedChange = settingsViewModel::setHapticsEnabled
                            )
                        }

                        // Le lanceur doit accepter l'épinglage : sinon, on explique le
                        // geste manuel plutôt que de proposer un bouton sans effet.
                        group(4, "widgets", R.string.settings_group_widgets_title) {
                            val context = LocalContext.current
                            val pinHint = stringResource(R.string.settings_widget_pin_hint)
                            ClickableSetting(
                                title = stringResource(R.string.settings_widget_compact_title),
                                subtitle = stringResource(R.string.settings_widget_compact_subtitle),
                                icon = Icons.Rounded.Widgets,
                                onClick = {
                                    if (!fr.synxio.player.widget.requestPinWidget(context, large = false)) {
                                        viewModel.showMessage(pinHint)
                                    }
                                },
                            )
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_widget_large_title),
                                subtitle = stringResource(R.string.settings_widget_large_subtitle),
                                icon = Icons.Rounded.Widgets,
                                onClick = {
                                    if (!fr.synxio.player.widget.requestPinWidget(context, large = true)) {
                                        viewModel.showMessage(pinHint)
                                    }
                                },
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : LECTURE & AUDIO
                    // ================================================================
                    SettingsSubMenu.PLAYBACK -> {
                        group(0, "transitions", R.string.settings_group_transitions_title) {
                            SliderSetting(
                                title = stringResource(R.string.settings_crossfade_title),
                                subtitle = stringResource(R.string.settings_crossfade_subtitle),
                                icon = Icons.Rounded.LinearScale,
                                value = settings.crossfadeMs / 1000f,
                                valueRange = 0f..12f,
                                steps = 11,
                                display = { if (it < 0.5f) stringResource(R.string.settings_state_off) else "${it.toInt()} s" },
                                onChange = { settingsViewModel.setCrossfade((it * 1000).toInt()) }
                            )
                            GroupDivider()
                            val curves = fr.synxio.player.playback.engine.CrossfadeCurve.entries
                            SegmentedSetting(
                                title = stringResource(R.string.settings_crossfade_curve_title),
                                icon = Icons.Rounded.LinearScale,
                                options = curves.map { stringResource(it.labelRes) },
                                descriptions = curves.map { stringResource(it.descriptionRes) },
                                selectedIndex = curves.indexOf(settings.crossfadeCurve),
                                onSelect = { settingsViewModel.setCrossfadeCurve(curves[it]) },
                            )
                            GroupDivider()
                            val hasTraits = settingsViewModel.hasAnalysedTraits()
                            SwitchSetting(
                                title = stringResource(R.string.settings_crossfade_energy_title),
                                subtitle = if (hasTraits) stringResource(R.string.settings_crossfade_energy_subtitle)
                                else stringResource(R.string.settings_crossfade_energy_unavailable),
                                icon = Icons.Rounded.AutoAwesome,
                                checked = settings.crossfadeEnergyAligned && hasTraits,
                                onCheckedChange = { if (hasTraits) settingsViewModel.setCrossfadeEnergyAligned(it) }
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_skip_silence_title),
                                subtitle = stringResource(R.string.settings_skip_silence_subtitle),
                                icon = Icons.Rounded.Loop,
                                checked = settings.skipSilence,
                                onCheckedChange = settingsViewModel::setSkipSilence
                            )
                        }

                        group(1, "queue", R.string.settings_group_queue_title) {
                            SwitchSetting(
                                title = "Auto-DJ",
                                subtitle = stringResource(R.string.settings_auto_dj_subtitle),
                                icon = Icons.Rounded.Loop,
                                checked = settings.autoDjEnabled,
                                onCheckedChange = settingsViewModel::setAutoDj
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_shuffle_skips_title),
                                subtitle = stringResource(R.string.settings_shuffle_skips_subtitle),
                                icon = Icons.Rounded.Shuffle,
                                checked = settings.shuffleSkipsDisliked,
                                onCheckedChange = settingsViewModel::setShuffleSkipsDisliked
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_remember_queue_title),
                                subtitle = stringResource(R.string.settings_remember_queue_subtitle),
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                checked = settings.rememberQueue,
                                onCheckedChange = settingsViewModel::setRememberQueue
                            )
                        }

                        group(2, "resume", R.string.settings_group_resume_title) {
                            val rewindOptions = listOf(stringResource(R.string.settings_state_off), "3 s", "5 s")
                            val rewindDescriptions = listOf(stringResource(R.string.settings_state_off), stringResource(R.string.settings_rewind_3s_description), stringResource(R.string.settings_rewind_5s_description))
                            val rewindValues = listOf(0, 3, 5)
                            val selectedIndex = rewindValues.indexOf(settings.autoRewindSec).coerceAtLeast(0)
                            SegmentedSetting(
                                title = stringResource(R.string.settings_rewind_title),
                                icon = Icons.Rounded.Restore,
                                options = rewindOptions,
                                descriptions = rewindDescriptions,
                                selectedIndex = selectedIndex,
                                onSelect = { settingsViewModel.setAutoRewindSec(rewindValues[it]) },
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_resume_headset_title),
                                subtitle = stringResource(R.string.settings_resume_headset_subtitle),
                                icon = Icons.Rounded.PhonelinkSetup,
                                checked = settings.resumeOnHeadsetConnect,
                                onCheckedChange = settingsViewModel::setResumeOnHeadsetConnect
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_headset_gestures_title),
                                subtitle = stringResource(R.string.settings_headset_gestures_subtitle),
                                icon = Icons.Rounded.Headphones,
                                checked = settings.headsetMultiClick,
                                onCheckedChange = settingsViewModel::setHeadsetMultiClick
                            )
                        }

                        group(3, "sleep", R.string.settings_group_sleep_title) {
                            SwitchSetting(
                                title = stringResource(R.string.settings_inactivity_title),
                                subtitle = stringResource(R.string.settings_inactivity_subtitle),
                                icon = Icons.Rounded.Timer,
                                checked = settings.stopAfterInactivityMin > 0,
                                onCheckedChange = {
                                    settingsViewModel.setStopAfterInactivity(if (it) 30 else 0)
                                }
                            )
                            Reveal(visible = settings.stopAfterInactivityMin > 0) {
                                Column {
                                    GroupDivider()
                                    SliderSetting(
                                        title = stringResource(R.string.settings_inactivity_duration_title),
                                        subtitle = stringResource(R.string.settings_inactivity_duration_subtitle),
                                        icon = Icons.Rounded.Timer,
                                        // Pendant la fermeture, la valeur repasse à 0 : on borne
                                        // pour que le curseur ne saute pas hors de sa plage.
                                        value = settings.stopAfterInactivityMin.toFloat().coerceIn(5f, 120f),
                                        valueRange = 5f..120f,
                                        steps = 22,
                                        display = { "${it.toInt()} min" },
                                        onChange = { settingsViewModel.setStopAfterInactivity(it.toInt()) }
                                    )
                                }
                            }
                            GroupDivider()
                            ChipSetting(
                                title = stringResource(R.string.settings_stillness_title),
                                options = listOf("5 min", "10 min", "20 min"),
                                selectedIndex = listOf(5, 10, 20).indexOf(settings.stillnessPauseMin).coerceAtLeast(0),
                                onSelect = { settingsViewModel.setStillnessPauseMin(listOf(5, 10, 20)[it]) },
                                icon = Icons.Rounded.Bedtime,
                            )
                        }

                        group(4, "radio", R.string.settings_group_radio_title) {
                            val fingerprints by settingsViewModel.similarityProgress
                                .collectAsStateWithLifecycle()
                            FingerprintSetting(
                                progress = fingerprints,
                                pendingCount = settingsViewModel.pendingFingerprintCount(),
                                onAnalyse = settingsViewModel::analyseFingerprints,
                                onCancel = settingsViewModel::cancelFingerprints,
                                onReset = settingsViewModel::resetFingerprints,
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_analyse_charging_title),
                                subtitle = stringResource(R.string.settings_analyse_charging_subtitle),
                                checked = settings.analyseOnlyWhenCharging,
                                onCheckedChange = settingsViewModel::setAnalyseOnlyWhenCharging,
                            )
                        }

                        group(5, "buds", R.string.settings_group_buds_title) {
                            BudsSettings(settings = settings, settingsViewModel = settingsViewModel)
                        }

                        group(6, "alarms", R.string.settings_group_alarms_title) {
                            ClickableSetting(
                                title = stringResource(R.string.settings_alarms_title),
                                subtitle = stringResource(R.string.settings_alarms_subtitle),
                                icon = Icons.Rounded.Alarm,
                                onClick = onOpenAlarms,
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : VOITURE
                    // ================================================================
                    SettingsSubMenu.CAR -> {
                        group(0, "cars", R.string.settings_group_cars_title) {
                            CarsSettings(settings = settings, settingsViewModel = settingsViewModel)
                        }

                        group(1, "car-connect", R.string.settings_group_car_connect_title) {
                            SwitchSetting(
                                title = stringResource(R.string.settings_car_notify_title),
                                subtitle = stringResource(R.string.settings_car_notify_subtitle),
                                icon = Icons.Rounded.DirectionsCar,
                                checked = settings.carNotify,
                                onCheckedChange = settingsViewModel::setCarNotify,
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_car_autoplay_title),
                                subtitle = stringResource(R.string.settings_car_autoplay_subtitle),
                                icon = Icons.Rounded.PlayCircle,
                                checked = settings.carAutoPlay,
                                onCheckedChange = settingsViewModel::setCarAutoPlay,
                            )
                            Reveal(visible = settings.carAutoPlay) {
                                Column {
                                    GroupDivider()
                                    ChipSetting(
                                        title = stringResource(R.string.settings_car_source_title),
                                        options = fr.synxio.player.core.car.CarPlaySource.entries.map { stringResource(it.labelRes) },
                                        selectedIndex = settings.carPlaySource.ordinal,
                                        onSelect = { settingsViewModel.setCarPlaySource(fr.synxio.player.core.car.CarPlaySource.entries[it]) },
                                        icon = Icons.Rounded.Shuffle,
                                    )
                                    Reveal(visible = settings.carPlaySource == fr.synxio.player.core.car.CarPlaySource.PLAYLIST) {
                                        val playlists by settingsViewModel.playlists.collectAsStateWithLifecycle()
                                        val choices = playlists.filter { it.songs.isNotEmpty() }.take(12)
                                        Column {
                                            GroupDivider()
                                            if (choices.isEmpty()) {
                                                ClickableSetting(title = stringResource(R.string.settings_car_no_playlist_title), subtitle = stringResource(R.string.settings_car_no_playlist_subtitle), onClick = {})
                                            } else {
                                                ChipSetting(
                                                    title = "Playlist",
                                                    options = choices.map { it.name },
                                                    selectedIndex = choices.indexOfFirst { it.id == settings.carPlaylistId }.coerceAtLeast(0),
                                                    onSelect = { settingsViewModel.setCarPlaylistId(choices[it].id) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_car_open_drive_title),
                                subtitle = stringResource(R.string.settings_car_open_drive_subtitle),
                                icon = Icons.Rounded.DirectionsCar,
                                checked = settings.carOpenDriveMode,
                                onCheckedChange = settingsViewModel::setCarOpenDriveMode,
                            )
                        }

                        group(2, "car-disconnect", R.string.settings_group_car_disconnect_title) {
                            SwitchSetting(
                                title = stringResource(R.string.settings_car_exit_title),
                                subtitle = stringResource(R.string.settings_car_exit_subtitle),
                                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                checked = settings.carExitWithCar,
                                onCheckedChange = settingsViewModel::setCarExitWithCar,
                            )
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_car_pause_title),
                                subtitle = stringResource(R.string.settings_car_pause_subtitle),
                                icon = Icons.Rounded.Pause,
                                checked = settings.carPauseOnDisconnect,
                                onCheckedChange = settingsViewModel::setCarPauseOnDisconnect,
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : VOLUME & NORMALISATION
                    // ================================================================
                    SettingsSubMenu.VOLUME -> {
                        group(0, "normalize", R.string.settings_group_normalize_title) {
                            val progress by settingsViewModel.loudnessProgress.collectAsStateWithLifecycle()
                            NormalizationSetting(
                                enabled = settings.normalizeVolume,
                                targetDbfs = settings.normalizeTargetDbfs,
                                progress = progress,
                                pendingCount = settingsViewModel.pendingLoudnessCount(),
                                onToggle = settingsViewModel::setNormalizeVolume,
                                onTarget = settingsViewModel::setNormalizeTargetDbfs,
                                onAnalyse = settingsViewModel::analyseLoudness,
                                onCancel = settingsViewModel::cancelLoudnessAnalysis,
                                onReset = settingsViewModel::resetLoudness,
                            )
                        }

                        group(1, "limit", R.string.settings_group_limit_title) {
                            SwitchSetting(
                                title = stringResource(R.string.settings_volume_limit_title),
                                subtitle = stringResource(R.string.settings_volume_limit_subtitle),
                                icon = Icons.Rounded.Speaker,
                                checked = settings.maxVolumeLimit,
                                onCheckedChange = settingsViewModel::setMaxVolumeLimit
                            )
                            Reveal(visible = settings.maxVolumeLimit) {
                                Column {
                                    GroupDivider()
                                    SliderSetting(
                                        title = stringResource(R.string.settings_volume_max_title),
                                        subtitle = stringResource(R.string.settings_volume_max_subtitle),
                                        icon = Icons.Rounded.LinearScale,
                                        value = settings.maxVolumeValue,
                                        valueRange = 0.5f..1f,
                                        steps = 5,
                                        display = { "${(it * 100).toInt()}%" },
                                        onChange = { settingsViewModel.setMaxVolumeValue(it) }
                                    )
                                }
                            }
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : BIBLIOTHÈQUE & FICHIERS
                    // ================================================================
                    SettingsSubMenu.LIBRARY -> {
                        group(0, "index", R.string.settings_group_index_title) {
                            SliderSetting(
                                title = stringResource(R.string.settings_min_duration_title),
                                subtitle = stringResource(R.string.settings_min_duration_subtitle),
                                icon = Icons.Rounded.Timer,
                                value = settings.minDurationSec.toFloat(),
                                valueRange = 0f..120f,
                                steps = 11,
                                display = { if (it < 1f) stringResource(R.string.settings_min_duration_none) else "${it.toInt()} s" },
                                onChange = { settingsViewModel.setMinDuration(it.toInt()) }
                            )
                            GroupDivider()
                            ChipSetting(
                                title = stringResource(R.string.settings_default_tab_title),
                                icon = Icons.Rounded.Tab,
                                options = LibraryTab.entries.map { it.label() },
                                selectedIndex = LibraryTab.entries.indexOf(settings.defaultTab),
                                onSelect = { settingsViewModel.setDefaultTab(LibraryTab.entries[it]) }
                            )
                        }

                        group(1, "tools", R.string.settings_group_tools_title) {
                            val scanState by viewModel.scanState.collectAsStateWithLifecycle()
                            val lastSync = scanState?.lastScanAt?.takeIf { it > 0 }?.let {
                                java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
                                    .format(java.util.Date(it))
                            }
                            ClickableSetting(
                                title = stringResource(R.string.settings_rescan_title),
                                subtitle = listOfNotNull(
                                    "${songsCount(library.songs.size)} · ${longDuration(library.totalDurationMs)}",
                                    lastSync?.let { stringResource(R.string.settings_scan_last_sync, it) },
                                ).joinToString("\n"),
                                icon = Icons.Rounded.Sync,
                                onClick = { viewModel.rescan() }
                            )
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_tag_workshop_title),
                                subtitle = stringResource(R.string.settings_tag_workshop_subtitle),
                                icon = Icons.Rounded.AutoFixHigh,
                                onClick = onOpenRepair
                            )
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_duplicates_title),
                                subtitle = stringResource(R.string.settings_duplicates_subtitle),
                                icon = Icons.Rounded.ContentCopy,
                                onClick = onOpenDuplicates
                            )
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_advanced_search_title),
                                subtitle = stringResource(R.string.settings_advanced_search_subtitle),
                                icon = Icons.Rounded.Search,
                                onClick = onNavigateToAdvancedSearch
                            )
                        }

                        group(2, "metadata", R.string.settings_group_metadata_title) {
                            MetadataStatusRow(progress = metadataProgress, stats = metadataStats)
                            GroupDivider()
                            SwitchSetting(
                                title = stringResource(R.string.settings_online_metadata_title),
                                subtitle = stringResource(R.string.settings_online_metadata_subtitle),
                                icon = Icons.Rounded.Language,
                                checked = settings.onlineMetadataEnabled,
                                onCheckedChange = settingsViewModel::setOnlineMetadata
                            )
                            if (needsImagePermission) {
                                GroupDivider()
                                ClickableSetting(
                                    title = stringResource(R.string.settings_folder_images_title),
                                    subtitle = stringResource(R.string.settings_folder_images_subtitle),
                                    icon = Icons.Rounded.Image,
                                    onClick = { imagePermissionLauncher.launch(android.Manifest.permission.READ_MEDIA_IMAGES) }
                                )
                            }
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_reanalyse_title),
                                subtitle = stringResource(R.string.settings_reanalyse_subtitle),
                                icon = Icons.Rounded.Sync,
                                onClick = viewModel::reanalyseMetadata
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : ÉGALISEUR & EFFETS
                    // ================================================================
                    SettingsSubMenu.EQUALIZER -> {
                        group(0, "eq", R.string.settings_group_eq_title) {
                            ClickableSetting(
                                title = stringResource(R.string.settings_eq_open_title),
                                subtitle = if (settings.equalizerEnabled) stringResource(R.string.settings_eq_open_subtitle_on) else stringResource(R.string.settings_eq_open_subtitle_off),
                                icon = Icons.Rounded.Equalizer,
                                onClick = onOpenEqualizer
                            )
                            Text(
                                text = stringResource(R.string.settings_eq_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = RowStartIndent, end = Space.lg, bottom = Space.md),
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : PAROLES & CONNEXIONS
                    // ================================================================
                    SettingsSubMenu.LYRICS_AND_SOCIAL -> {
                        group(0, "lyrics", R.string.settings_group_lyrics_title) {
                            SwitchSetting(
                                title = stringResource(R.string.settings_lyrics_online_title),
                                subtitle = stringResource(R.string.settings_lyrics_online_subtitle),
                                icon = Icons.Rounded.Language,
                                checked = settings.lyricsOnlineEnabled,
                                onCheckedChange = settingsViewModel::setLyricsOnline
                            )
                            SwitchSetting(
                                title = stringResource(R.string.settings_lyrics_translate_title),
                                subtitle = stringResource(R.string.settings_lyrics_translate_subtitle),
                                icon = Icons.Rounded.Translate,
                                checked = settings.autoTranslateLyrics,
                                onCheckedChange = settingsViewModel::setAutoTranslateLyrics
                            )
                        }

                        if (lastFmAvailable) {
                            group(1, "lastfm", R.string.settings_group_lastfm_title) {
                                SwitchSetting(
                                    title = stringResource(R.string.settings_lastfm_scrobble_title),
                                    subtitle = settings.lastFmUsername.takeIf { it.isNotBlank() }
                                        ?.let { stringResource(R.string.settings_lastfm_connected_as, it) }
                                        ?: stringResource(R.string.settings_lastfm_connect_hint),
                                    icon = Icons.Rounded.SurroundSound,
                                    checked = settings.scrobbleEnabled,
                                    onCheckedChange = settingsViewModel::setScrobbleEnabled
                                )
                            }
                        }

                        // Sans clé d'API à compiler : ListenBrainz est toujours proposé.
                        group(2, "listenbrainz", R.string.listenbrainz_group_title) {
                            ListenBrainzSection(
                                enabled = settings.listenBrainzEnabled,
                                token = settings.listenBrainzToken,
                                settingsViewModel = settingsViewModel,
                                onMessage = viewModel::showMessage,
                            )
                        }

                        group(3, "discord", R.string.settings_group_discord_title) { DiscordSection(onMessage = viewModel::showMessage) }
                    }

                    // ================================================================
                    // SOUS-MENU : STATISTIQUES & HISTORIQUE
                    // ================================================================
                    SettingsSubMenu.STATS_AND_HISTORY -> {
                        group(0, "stats", R.string.settings_group_stats_title) {
                            ClickableSetting(
                                title = stringResource(R.string.settings_stats_title),
                                subtitle = stringResource(R.string.settings_stats_subtitle),
                                icon = Icons.Rounded.Star,
                                onClick = onNavigateToStats
                            )
                            GroupDivider()
                            ClickableSetting(
                                title = stringResource(R.string.settings_history_title),
                                subtitle = stringResource(R.string.settings_history_subtitle),
                                icon = Icons.Rounded.History,
                                onClick = onNavigateToHistory
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : SAUVEGARDE & DONNÉES
                    // ================================================================
                    SettingsSubMenu.BACKUP_AND_RESTORE -> {
                        group(0, "backup", R.string.settings_group_backup_title) {
                            ClickableSetting(
                                title = stringResource(R.string.settings_backup_title),
                                subtitle = stringResource(R.string.settings_backup_subtitle),
                                icon = Icons.Rounded.Save,
                                onClick = onNavigateToBackup
                            )
                        }
                    }

                    // ================================================================
                    // SOUS-MENU : SYSTÈME & À PROPOS
                    // ================================================================
                    SettingsSubMenu.SYSTEM_AND_ABOUT -> {
                        // La section se masque d'elle-même sans dépôt de publication configuré.
                        item(key = "updates") {
                            UpdateSection(
                                onMessage = viewModel::showMessage,
                                modifier = Modifier.enterCascade(0, key = "system-updates"),
                            )
                        }

                        group(1, "language", R.string.settings_group_language_title) {
                            var selected by remember { mutableStateOf(fr.synxio.player.core.util.AppLocale.selectedChoice()) }
                            SegmentedSetting(
                                title = stringResource(R.string.settings_language_title),
                                options = listOf(stringResource(R.string.settings_language_system), stringResource(R.string.settings_language_french), "English"),
                                selectedIndex = fr.synxio.player.core.util.AppLanguageChoice.entries.indexOf(selected),
                                onSelect = { index ->
                                    val choice = fr.synxio.player.core.util.AppLanguageChoice.entries[index]
                                    selected = choice
                                    settingsViewModel.setAppLanguage(choice)
                                },
                                icon = Icons.Rounded.Language,
                                descriptions = listOf(
                                    stringResource(R.string.settings_language_system_description),
                                    stringResource(R.string.settings_language_french_description),
                                    "Always in English",
                                ),
                            )
                        }
                        group(2, "maintenance", R.string.settings_group_maintenance_title) {
                            val cachesCleared = stringResource(R.string.settings_caches_cleared)
                            ClickableSetting(
                                title = stringResource(R.string.settings_caches_title),
                                subtitle = stringResource(R.string.settings_caches_subtitle),
                                icon = Icons.Rounded.Restore,
                                onClick = {
                                    settingsViewModel.clearAllCaches {
                                        viewModel.showMessage(cachesCleared)
                                    }
                                }
                            )
                        }

                        group(3, "about", R.string.settings_group_about_title) {
                            ClickableSetting(
                                title = stringResource(R.string.settings_about_title),
                                subtitle = stringResource(R.string.settings_about_subtitle, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                                icon = Icons.Rounded.Info,
                                onClick = onNavigateToAbout
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheets

    if (showColorSheet) {
        ColorSettingsSheet(
            currentAccentSource = settings.accentSource,
            currentPrimary = settings.primaryColor.toThemeColor(),
            currentSecondary = settings.secondaryColor.toThemeColor(),
            onDismiss = { showColorSheet = false },
            onAccentChange = settingsViewModel::setAccentSource,
            onPrimaryChange = settingsViewModel::setPrimaryColor,
            onSecondaryChange = settingsViewModel::setSecondaryColor
        )
    }

    if (showTextSizeSheet) {
        TextSizeSettingsSheet(
            currentSize = settings.textSize.toTextSize(),
            onDismiss = { showTextSizeSheet = false },
            onSizeChange = settingsViewModel::setTextSize
        )
    }
}

// ============================================================================
// HUB
// ============================================================================

@Composable
private fun SettingsHub(
    settings: fr.synxio.player.core.prefs.Settings,
    library: fr.synxio.player.data.repo.Library,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpenEqualizer: () -> Unit,
    onOpen: (SettingsSubMenu) -> Unit,
    onJump: (SettingEntry) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    // Catalogue résolu dans la langue de l'app : la recherche porte sur les libellés affichés.
    val context = LocalContext.current
    val catalog = remember(context) { SettingsCatalog.entries(context) }
    val results = remember(query, catalog) {
        if (query.isBlank()) emptyList() else SettingsSearch.search(query, catalog)
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Space.xxl + Space.bottomInset),
    ) {
        item(key = "hub-header") {
            ScreenHeader(
                title = stringResource(R.string.settings_title),
                eyebrow = "Synxio · v${BuildConfig.VERSION_NAME}",
                subtitle = "${songsCount(library.songs.size)} · ${albumsCount(library.albums.size)}",
                actions = {
                    IconButton(onClick = onOpenEqualizer) {
                        Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.settings_quick_equalizer))
                    }
                },
            )
        }
        item(key = "hub-search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.gutter)
                    .padding(top = Space.sm),
                placeholder = { Text(stringResource(R.string.settings_search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.settings_search_clear))
                        }
                    }
                },
                singleLine = true,
                shape = SynxioShape.pill,
            )
        }
        if (query.isNotBlank()) {
            item(key = "hub-results") {
                SettingsGroup(title = if (results.isEmpty()) stringResource(R.string.settings_search_empty_title) else stringResource(R.string.settings_search_results_title)) {
                    if (results.isEmpty()) {
                        Text(
                            stringResource(R.string.settings_search_empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(Space.md),
                        )
                    }
                    results.forEachIndexed { i, entry ->
                        if (i > 0) GroupDivider()
                        ClickableSetting(
                            title = entry.title,
                            subtitle = "${stringResource(entry.menu.titleRes)} › ${SettingsCatalog.groupTitle(context, entry.menu, entry.group)}",
                            icon = entry.menu.icon,
                            onClick = { onJump(entry) },
                        )
                    }
                }
            }
        } else HubGroups.forEachIndexed { index, (title, menus) ->
            item(key = "hub-$title") {
                SettingsGroup(
                    title = stringResource(title),
                    modifier = Modifier.enterCascade(index, key = "hub-$title"),
                ) {
                    menus.forEachIndexed { i, menu ->
                        if (i > 0) GroupDivider()
                        SubMenuRow(
                            menu = menu,
                            summary = menu.getSummary(settings, library),
                            onClick = { onOpen(menu) },
                        )
                    }
                }
            }
        }
    }
}

/** Entrée du hub : pastille, titre, résumé de l'état courant, chevron. */
@Composable
private fun SubMenuRow(menu: SettingsSubMenu, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(SynxioShape.cardSm)
            .pressBounce(0.98f)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(RowPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingIconTile(menu.icon)
        Column(Modifier.weight(1f)) {
            Text(stringResource(menu.titleRes), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(Space.xxs))
            Text(
                summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(Space.sm))
        // Chevron décoratif : la ligne entière est déjà annoncée comme un bouton.
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** En-tête d'une sous-page : retour, puis titre éditorial et rappel de son contenu. */
@Composable
private fun SubPageHeader(menu: SettingsSubMenu, onBack: () -> Unit) {
    Column {
        IconButton(
            onClick = onBack,
            modifier = Modifier.padding(start = Space.xs, top = Space.xs),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.settings_back))
        }
        ScreenHeader(
            title = stringResource(menu.titleRes),
            eyebrow = stringResource(R.string.settings_title),
            subtitle = stringResource(menu.subtitleRes),
            modifier = Modifier.padding(top = 0.dp),
        )
    }
}

// ============================================================================
// BRIQUES PARTAGÉES
// ============================================================================

/** Hauteur minimale d'une ligne de réglage (liste Material à deux lignes). */
private val RowMinHeight = 56.dp

/** Pastille d'icône des lignes : taille et arrondi identiques sur tout l'écran. */
private val IconTileSize = 40.dp
private val IconTileShape = RoundedCornerShape(Radius.sm)

/** Marges d'une ligne de réglage, à l'intérieur d'un groupe de verre. */
private val RowPadding = PaddingValues(horizontal = Space.md, vertical = Space.md)

/** Retrait des contrôles placés sous un titre précédé d'une icône. */
private val IconIndent = IconTileSize + Space.md

/** Retrait total d'un contenu aligné sur le texte des lignes (marge + pastille). */
private val RowStartIndent = Space.md + IconIndent

/** Groupe à surligner après un saut depuis la recherche ; null sinon. */
private val highlightedGroup = mutableStateOf<String?>(null)

/** Ajoute un groupe de verre comme élément de liste, avec son apparition en cascade. */
private fun LazyListScope.group(
    index: Int,
    key: String,
    @StringRes titleRes: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    item(key = key) {
        SettingsGroup(
            title = stringResource(titleRes),
            modifier = Modifier.enterCascade(index, key = key),
            highlighted = highlightedGroup.value == key,
            content = content,
        )
    }
}

/**
 * Groupe de réglages : surtitre en capitales lumineuses, puis une carte de verre qui
 * porte les lignes. Les lignes gèrent leurs propres marges pour que l'effet d'appui
 * remplisse la carte d'un bord à l'autre.
 */
@Composable
private fun SettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Surlignage après un saut depuis la recherche : liseré accent qui s'estompe.
    val pulse by animateFloatAsState(if (highlighted) 1f else 0f, label = "settingGroupHighlight")
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.gutter)
            .padding(top = Space.lg)
    ) {
        Text(
            title.uppercase(),
            style = EyebrowTextStyle,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(start = Space.xs, bottom = Space.sm)
                .semantics { heading() },
        )
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (pulse > 0.01f) Modifier.border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = pulse), SynxioShape.card)
                    else Modifier
                ),
            contentPadding = Space.xs,
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = RowStartIndent, end = Space.md),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

/** Apparition d'un réglage dépendant (curseur sous son interrupteur) : il se déplie. */
@Composable
private fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    val reduce = LocalReduceMotion.current
    AnimatedVisibility(
        visible = visible,
        enter = if (reduce) fadeIn(Motion.enter(Motion.XS)) else expandVertically(Motion.spatial()) + fadeIn(Motion.enter()),
        exit = if (reduce) fadeOut(Motion.exit(Motion.XS)) else shrinkVertically(Motion.spatial()) + fadeOut(Motion.exit()),
    ) { content() }
}

/** Pastille d'icône teintée par l'accent, en tête de ligne, suivie de son espacement. */
@Composable
private fun SettingIconTile(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = Modifier
            .size(IconTileSize)
            .clip(IconTileShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint
        )
    }
    Spacer(Modifier.width(Space.md))
}

/** Titre et sous-titre d'une ligne de réglage. */
@Composable
private fun SettingTexts(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(Space.xxs))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Interrupteur Material aux couleurs du thème : piste à l'accent, contour discret au repos. */
@Composable
private fun lumenSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = Color.Transparent,
    checkedIconColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
)

@Composable
private fun lumenSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
    inactiveTickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
)

/**
 * Galaxy Buds3 Pro, Buds FE et autres Galaxy Buds : état, égaliseur, touchers, connexion,
 * alerte batterie, audio 360, et raccourci vers Galaxy Wearable pour ce qu'Android n'expose
 * pas (réduction de bruit, son ambiant).
 */
@Composable
private fun BudsSettings(settings: fr.synxio.player.core.prefs.Settings, settingsViewModel: SettingsViewModel) {
    val buds by settingsViewModel.buds.collectAsStateWithLifecycle()
    var permitted by remember { mutableStateOf(settingsViewModel.hasBluetoothPermission()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted
        settingsViewModel.onBluetoothPermissionResult()
    }
    val askPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
    }
    // Relu à chaque changement d'écouteurs : la disponibilité dépend de la sortie.
    val spatial = remember(buds) { settingsViewModel.spatialStatus() }
    val wearableInstalled = remember { settingsViewModel.isWearableInstalled() }

    BudsStatusRow(buds = buds, permitted = permitted, onAskPermission = askPermission)
    GroupDivider()
    SwitchSetting(
        title = stringResource(R.string.settings_buds_auto_eq_title),
        subtitle = stringResource(R.string.settings_buds_auto_eq_subtitle),
        icon = Icons.Rounded.GraphicEq,
        checked = settings.budsAutoEq,
        onCheckedChange = settingsViewModel::setBudsAutoEq,
    )
    GroupDivider()
    TapActionSetting(
        title = stringResource(R.string.settings_buds_double_tap_title),
        defaultLabel = stringResource(R.string.settings_buds_double_tap_default),
        selected = settings.budsDoubleTap,
        onSelect = settingsViewModel::setBudsDoubleTap,
    )
    GroupDivider()
    TapActionSetting(
        title = stringResource(R.string.settings_buds_triple_tap_title),
        defaultLabel = stringResource(R.string.settings_buds_triple_tap_default),
        selected = settings.budsTripleTap,
        onSelect = settingsViewModel::setBudsTripleTap,
    )
    GroupDivider()
    ChipSetting(
        title = stringResource(R.string.settings_buds_connect_title),
        options = BudsConnectSource.entries.map { stringResource(it.labelRes) },
        selectedIndex = settings.budsConnectSource.ordinal,
        onSelect = { settingsViewModel.setBudsConnectSource(BudsConnectSource.entries[it]) },
        icon = Icons.Rounded.Earbuds,
    )
    GroupDivider()
    SwitchSetting(
        title = stringResource(R.string.settings_buds_battery_alert_title),
        subtitle = if (permitted) stringResource(R.string.settings_buds_battery_alert_subtitle)
        else stringResource(R.string.settings_buds_battery_alert_permission),
        icon = Icons.Rounded.BatteryAlert,
        checked = settings.budsBatteryAlert && permitted,
        onCheckedChange = { on ->
            if (on && !permitted) askPermission()
            settingsViewModel.setBudsBatteryAlert(on)
        },
    )
    GroupDivider()
    SwitchSetting(
        title = stringResource(R.string.settings_buds_spatial_title),
        subtitle = spatial.describe(),
        icon = Icons.Rounded.SpatialAudio,
        checked = settings.spatialAudio,
        onCheckedChange = settingsViewModel::setSpatialAudio,
    )
    GroupDivider()
    ClickableSetting(
        title = stringResource(R.string.settings_buds_anc_title),
        subtitle = if (wearableInstalled) stringResource(R.string.settings_buds_anc_subtitle)
        else stringResource(R.string.settings_buds_anc_install),
        icon = Icons.Rounded.Tune,
        onClick = { settingsViewModel.openWearable() },
    )
}

/**
 * Voiture connectée et appareils appairés à cocher. Sans BLUETOOTH_CONNECT, la première
 * ligne demande la permission, comme la carte des Galaxy Buds.
 */
@Composable
private fun CarsSettings(settings: fr.synxio.player.core.prefs.Settings, settingsViewModel: SettingsViewModel) {
    val car by settingsViewModel.car.collectAsStateWithLifecycle()
    var permitted by remember { mutableStateOf(settingsViewModel.hasBluetoothPermission()) }
    var bonded by remember { mutableStateOf(settingsViewModel.bondedDevices()) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted
        settingsViewModel.onBluetoothPermissionResult()
        bonded = settingsViewModel.bondedDevices()
    }
    val askPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
    }

    val status = car?.let { stringResource(R.string.settings_car_connected, it.name) } ?: stringResource(R.string.settings_car_none)
    if (!permitted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ClickableSetting(
            title = status,
            subtitle = stringResource(R.string.settings_car_permission_hint),
            icon = Icons.Rounded.DirectionsCar,
            onClick = askPermission,
        )
        return
    }
    ClickableSetting(
        title = status,
        subtitle = stringResource(R.string.settings_car_devices_hint),
        icon = Icons.Rounded.DirectionsCar,
        onClick = { bonded = settingsViewModel.bondedDevices() },
    )
    for (device in bonded) {
        GroupDivider()
        SwitchSetting(
            title = device.name,
            subtitle = device.address,
            icon = Icons.Rounded.BluetoothAudio,
            checked = device.address in settings.carAddresses,
            onCheckedChange = { settingsViewModel.setCarChosen(device.address, it) },
        )
    }
    if (bonded.isEmpty()) {
        GroupDivider()
        ClickableSetting(title = stringResource(R.string.settings_car_no_bonded_title), subtitle = stringResource(R.string.settings_car_no_bonded_subtitle), onClick = {})
    }
}

/** Écouteurs connectés, batterie et codec ; sans permission, la ligne la demande. */
@Composable
private fun BudsStatusRow(buds: BudsState?, permitted: Boolean, onAskPermission: () -> Unit) {
    val title = buds?.model?.displayName ?: stringResource(R.string.settings_buds_none)
    val details = buds?.let { b ->
        listOfNotNull(
            b.batteryPercent?.let { stringResource(R.string.settings_buds_battery, it) },
            b.codec?.let { "Codec $it" },
        ).joinToString(" · ").ifEmpty {
            if (permitted) stringResource(R.string.settings_buds_details_pending) else null
        }
    }
    val subtitle = if (permitted) details ?: stringResource(R.string.settings_buds_connect_hint)
    else listOfNotNull(details, stringResource(R.string.settings_buds_permission_hint)).joinToString(" · ")
    val icon = if (buds?.batteryPercent != null) Icons.Rounded.EarbudsBattery else Icons.Rounded.Earbuds
    if (!permitted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ClickableSetting(title = title, subtitle = subtitle, icon = icon, onClick = onAskPermission)
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = RowMinHeight)
                .semantics(mergeDescendants = true) { }
                .padding(RowPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingIconTile(icon)
            SettingTexts(title, subtitle, Modifier.weight(1f))
        }
    }
}

/** Action d'un toucher ; « par défaut » porte le nom de ce que fait le firmware. */
@Composable
private fun TapActionSetting(
    title: String,
    defaultLabel: String,
    selected: BudsTapAction,
    onSelect: (BudsTapAction) -> Unit,
) {
    ChipSetting(
        title = title,
        options = BudsTapAction.entries.map { if (it == BudsTapAction.DEFAULT) defaultLabel else stringResource(it.labelRes) },
        selectedIndex = selected.ordinal,
        onSelect = { onSelect(BudsTapAction.entries[it]) },
        icon = Icons.Rounded.TouchApp,
    )
}

@Composable
private fun SpatialStatus.describe(): String = when {
    !supported -> stringResource(R.string.settings_spatial_unsupported)
    !available -> stringResource(R.string.settings_spatial_unavailable)
    !enabled -> stringResource(R.string.settings_spatial_disabled)
    headTracking -> stringResource(R.string.settings_spatial_head_tracking)
    else -> stringResource(R.string.settings_spatial_active)
}

/**
 * Paramètre avec interrupteur.
 *
 * Toute la ligne porte l'état (`toggleable`, rôle Switch) et l'interrupteur n'a pas de
 * gestionnaire propre : un seul arrêt de focus, annoncé « interrupteur, activé ». L'icône
 * de validation dans le pouce redit l'état sans la couleur.
 */
@Composable
private fun SwitchSetting(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clip(SynxioShape.cardSm)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(RowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) SettingIconTile(icon)

        SettingTexts(title, subtitle, Modifier.weight(1f))

        Spacer(Modifier.width(Space.md))

        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = lumenSwitchColors(),
            thumbContent = if (checked) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
            } else null,
        )
    }
}

/**
 * Paramètre cliquable : la ligne entière est un bouton, le chevron dit « ça mène plus
 * loin ».
 */
@Composable
private fun ClickableSetting(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clip(SynxioShape.cardSm)
            .pressBounce(0.98f)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(RowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) SettingIconTile(icon)

        SettingTexts(title, subtitle, Modifier.weight(1f))

        Spacer(Modifier.width(Space.sm))
        // Décoratif : le titre de la ligne dit déjà ce que fait l'appui.
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Paramètre avec curseur.
 */
@Composable
private fun SliderSetting(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    display: @Composable (Float) -> String,
    onChange: (Float) -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null
) {
    // Calculé ici : `semantics` n'est pas un contexte composable.
    val shown = display(value)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.md, end = Space.md, top = Space.md, bottom = Space.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) SettingIconTile(icon)

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Le titre cède la place : sans weight, un libellé long comprimait
                    // la valeur jusqu'à la couper en « 2 / colo / nnes ».
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(Space.md))
                    // La valeur dans une pilule teintée : elle se lit comme un résultat.
                    Text(
                        text = shown,
                        style = MaterialTheme.typography.labelLarge.merge(TabularNumbers),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(SynxioShape.pill)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = Space.sm, vertical = Space.xxs),
                    )
                }
                if (subtitle != null) {
                    Spacer(Modifier.height(Space.xxs))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = valueRange,
            steps = steps,
            colors = lumenSliderColors(),
            modifier = Modifier
                .padding(start = if (icon != null) IconIndent else 0.dp)
                // TalkBack lit la valeur formatée (« 30 min ») plutôt qu'un pourcentage brut.
                .semantics { stateDescription = shown }
        )
    }
}

/** Titre d'un réglage à choix (puces, segments), précédé de sa pastille. */
@Composable
private fun ChoiceTitle(title: String, icon: ImageVector?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) SettingIconTile(icon)
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Paramètre avec puces de sélection (listes longues : onglets, tailles de texte).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipSetting(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    icon: ImageVector? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(RowPadding)
    ) {
        ChoiceTitle(title, icon)

        Spacer(Modifier.height(Space.md))

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (icon != null) IconIndent else 0.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            options.forEachIndexed { index, label ->
                LumenChip(
                    label = label,
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

/**
 * Paramètre à segments (deux à quatre choix courts) : une piste de verre, et un curseur
 * à la signature qui glisse sous le choix actif avec un petit rebond.
 */
@Composable
private fun SegmentedSetting(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    icon: ImageVector? = null,
    descriptions: List<String> = options,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(RowPadding)
    ) {
        ChoiceTitle(title, icon)
        Spacer(Modifier.height(Space.md))
        SegmentedControl(
            options = options,
            descriptions = descriptions,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun SegmentedControl(
    options: List<String>,
    descriptions: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    val colors = SynxioTheme.colors
    val scheme = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(Space.touchTarget + 4.dp)
            .clip(SynxioShape.pill)
            .glass(SynxioShape.pill, strength = 0.35f)
            .padding(2.dp)
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(
            targetValue = segment * selectedIndex.coerceAtLeast(0),
            animationSpec = if (reduce) snap() else Motion.spatialBouncy(),
            label = "segmentOffset",
        )
        if (selectedIndex >= 0) {
            Box(
                Modifier
                    .offset(x = offset)
                    .width(segment)
                    .fillMaxHeight()
                    .glowShadow(SynxioShape.pill, colors.brandEnd, elevation = 8.dp)
                    .clip(SynxioShape.pill)
                    .background(colors.brandBrushHorizontal)
            )
        }
        Row(
            Modifier
                .fillMaxSize()
                .selectableGroup()
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val content by animateColorAsState(
                    if (selected) colors.onBrand else scheme.onSurface,
                    Motion.standardOrSnap(reduce, Motion.SHORT),
                    label = "segmentContent",
                )
                val description = descriptions.getOrElse(index) { label }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(SynxioShape.pill)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(index) })
                        .semantics { if (description != label) contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        color = content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = Space.xs),
                    )
                }
            }
        }
    }
}

/**
 * Choix du thème visuel : une pastille par preset, coupée en diagonale entre son fond et
 * son accent (dans le mode clair ou sombre courant), pour juger d'un coup d'œil. Le
 * preset choisi grandit légèrement et s'entoure d'un anneau à la signature ; sa
 * description apparaît en fondu dessous.
 */
@Composable
private fun ThemePresetPicker(
    selected: ThemePreset,
    amoled: Boolean,
    onSelect: (ThemePreset) -> Unit,
) {
    val presets = ThemePreset.entries
    val selectedIndex = presets.indexOf(selected)
    val reduce = LocalReduceMotion.current
    // Ouvre la rangée sur le preset actif plutôt que toujours sur le premier.
    val rowState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = Space.md)
    ) {
        Box(Modifier.padding(horizontal = Space.md)) {
            ChoiceTitle(stringResource(R.string.settings_theme_preset_title), Icons.Rounded.Palette)
        }
        Spacer(Modifier.height(Space.sm))
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = Space.sm),
            horizontalArrangement = Arrangement.spacedBy(Space.xxs),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            itemsIndexed(presets, key = { _, p -> p.name }) { _, preset ->
                PresetSwatch(
                    preset = preset,
                    selected = preset == selected,
                    amoled = amoled,
                    onClick = { onSelect(preset) },
                )
            }
        }
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                fadeIn(Motion.enter(if (reduce) Motion.XS else Motion.SHORT)) togetherWith fadeOut(Motion.exit(Motion.XS))
            },
            label = "presetDescription",
        ) { preset ->
            Text(
                text = stringResource(preset.descriptionRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = RowStartIndent, end = Space.md, top = Space.xs),
            )
        }
    }
}

@Composable
private fun PresetSwatch(
    preset: ThemePreset,
    selected: Boolean,
    amoled: Boolean,
    onClick: () -> Unit,
) {
    val reduce = LocalReduceMotion.current
    val dark = isDarkSurface
    val colors = SynxioTheme.colors
    val scheme = MaterialTheme.colorScheme
    // Couleurs réelles du preset dans le mode courant : ce qu'on verrait en le choisissant.
    val preview = remember(preset, dark, amoled) { preset.scheme(dark, amoled) }
    val split = remember(preview) {
        Brush.linearGradient(
            0f to preview.background,
            0.5f to preview.background,
            0.5f to preview.primary,
            1f to preview.primary,
        )
    }
    val ring by animateFloatAsState(
        if (selected) 1f else 0f,
        if (reduce) snap() else Motion.spatialBouncy(),
        label = "presetRing",
    )
    val labelColor by animateColorAsState(
        if (selected) scheme.primary else scheme.onSurfaceVariant,
        Motion.standardOrSnap(reduce, Motion.SHORT),
        label = "presetLabel",
    )
    val brand = colors.brandBrush
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(SynxioShape.cardSm)
            .pressBounce(0.92f)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = Space.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(60.dp)
                .drawBehind {
                    if (ring > 0f) {
                        val w = 2.5.dp.toPx()
                        drawCircle(
                            brush = brand,
                            radius = size.minDimension / 2f - w / 2f,
                            style = Stroke(width = w),
                            alpha = ring.coerceIn(0f, 1f),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        // Le preset choisi s'avance un peu : l'anneau ne porte pas seul l'état.
                        val s = 0.9f + 0.1f * ring
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(split)
                    .border(1.dp, scheme.onSurface.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = preview.primary.contrastingOn(),
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(preview.primary)
                            .padding(2.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(Space.xs))
        Text(
            stringResource(preset.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Bloc d'avancement d'une analyse : libellé, barre à la signature, action d'arrêt.
 */
@Composable
private fun ProgressBlock(label: String, fraction: Float, actionLabel: String, onAction: () -> Unit) {
    val reduce = LocalReduceMotion.current
    val shown by animateFloatAsState(
        fraction.coerceIn(0f, 1f),
        Motion.standardOrSnap(reduce, Motion.MEDIUM),
        label = "analysisProgress",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = RowStartIndent, end = Space.md, top = Space.md, bottom = Space.xs)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Space.sm))
        BrandProgressBar(progress = shown, height = 6.dp)
        Spacer(Modifier.height(Space.xs))
        TextButton(onClick = onAction, modifier = Modifier.heightIn(min = Space.touchTarget)) { Text(actionLabel) }
    }
}

/**
 * Sheet de paramètres de couleurs.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun ColorSettingsSheet(
    currentAccentSource: AccentSource,
    currentPrimary: ThemeColor,
    currentSecondary: ThemeColor,
    onDismiss: () -> Unit,
    onAccentChange: (AccentSource) -> Unit,
    onPrimaryChange: (ThemeColor) -> Unit,
    onSecondaryChange: (ThemeColor) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = SynxioShape.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.gutter)
                .padding(bottom = Space.xl)
        ) {
            Text(stringResource(R.string.settings_colors_eyebrow), style = EyebrowTextStyle, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Space.xxs))
            Text(
                text = stringResource(R.string.settings_colors_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(Modifier.height(Space.lg))

            SheetSubtitle(stringResource(R.string.settings_colors_accent_source))

            GlassCard(Modifier.fillMaxWidth(), contentPadding = Space.xs) {
                Column(Modifier.selectableGroup()) {
                    AccentSource.entries.forEach { source ->
                        RadioRow(
                            selected = source == currentAccentSource,
                            onClick = { onAccentChange(source) },
                        ) {
                            Column {
                                Text(
                                    text = source.label(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (source == AccentSource.CUSTOM) {
                                    Text(
                                        text = stringResource(R.string.settings_colors_custom_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Reveal(visible = currentAccentSource == AccentSource.CUSTOM) {
                Column {
                    Spacer(Modifier.height(Space.xl))
                    SheetSubtitle(stringResource(R.string.settings_colors_primary))
                    ColorGrid(
                        selected = currentPrimary,
                        onSelect = {
                            onPrimaryChange(it)
                            onAccentChange(AccentSource.CUSTOM)
                        },
                    )
                    Spacer(Modifier.height(Space.lg))
                    SheetSubtitle(stringResource(R.string.settings_colors_secondary))
                    ColorGrid(
                        selected = currentSecondary,
                        onSelect = {
                            onSecondaryChange(it)
                            onAccentChange(AccentSource.CUSTOM)
                        },
                    )
                }
            }

            Spacer(Modifier.height(Space.xl))

            BrandButton(
                text = stringResource(R.string.common_action_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SheetSubtitle(text: String) {
    Text(
        text = text.uppercase(),
        style = EyebrowTextStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = Space.xs, bottom = Space.sm)
            .semantics { heading() },
    )
}

/** Ligne de bouton radio : la ligne entière est sélectionnable, un seul arrêt de focus. */
@Composable
private fun RadioRow(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clip(SynxioShape.cardSm)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = Space.sm, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Spacer(Modifier.width(Space.md))
        content()
    }
}

@Composable
private fun ColorGrid(selected: ThemeColor, onSelect: (ThemeColor) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        ThemeColor.entries.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                row.forEach { color ->
                    ColorOption(
                        color = color,
                        isSelected = color == selected,
                        onSelect = { onSelect(color) }
                    )
                }
            }
        }
    }
}

/**
 * Option de couleur : un disque plein ; choisi, il s'entoure d'un anneau à la signature
 * et porte une coche lisible sur sa propre couleur.
 */
@Composable
private fun ColorOption(
    color: ThemeColor,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    val reduce = LocalReduceMotion.current
    val colorLabel = color.label()
    val fill = remember(color) { color.toColor() }
    val brand = SynxioTheme.colors.brandBrush
    val ring by animateFloatAsState(
        if (isSelected) 1f else 0f,
        if (reduce) snap() else Motion.spatialBouncy(),
        label = "colorRing",
    )
    Box(
        modifier = Modifier
            .size(Space.touchTarget + 8.dp)
            .clip(CircleShape)
            .pressBounce(0.9f)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .semantics { contentDescription = colorLabel }
            .drawBehind {
                if (ring > 0f) {
                    val w = 2.5.dp.toPx()
                    drawCircle(brand, radius = size.minDimension / 2f - w / 2f, style = Stroke(w), alpha = ring.coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(Space.touchTarget - 6.dp)
                .graphicsLayer {
                    val s = 0.9f + 0.1f * ring
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = fill.contrastingOn(),
                )
            }
        }
    }
}

/**
 * Sheet de paramètres de taille de texte.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TextSizeSettingsSheet(
    currentSize: TextSize,
    onDismiss: () -> Unit,
    onSizeChange: (TextSize) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = SynxioShape.sheet,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.gutter)
                .padding(bottom = Space.xl)
        ) {
            Text(stringResource(R.string.settings_text_size_eyebrow), style = EyebrowTextStyle, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(Space.xxs))
            Text(
                text = stringResource(R.string.settings_text_size_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(Modifier.height(Space.sm))

            Text(
                text = stringResource(R.string.settings_text_size_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(Space.lg))

            GlassCard(Modifier.fillMaxWidth(), contentPadding = Space.xs) {
                Column(Modifier.selectableGroup()) {
                    TextSize.entries.forEach { size ->
                        RadioRow(
                            selected = size == currentSize,
                            onClick = { onSizeChange(size) },
                        ) {
                            Text(
                                text = size.label(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(end = Space.sm)
                            )
                            // Aperçu de la taille
                            Text(
                                text = stringResource(R.string.settings_text_size_preview, size.label()),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * size.scale
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(Space.xl))

            BrandButton(
                text = stringResource(R.string.common_action_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** État de l'analyse d'un lot de titres, pour animer le passage d'un bloc à l'autre. */
private enum class AnalysisStage { RUNNING, PENDING, DONE }

/**
 * Normalisation du volume : interrupteur, niveau cible et avancement de l'analyse.
 *
 * Regroupés dans un seul bloc plutôt qu'en trois réglages distincts : ils n'ont aucun
 * sens séparément, et l'analyse n'est pas une option mais la condition pour que
 * l'interrupteur produise un effet.
 */
@Composable
private fun NormalizationSetting(
    enabled: Boolean,
    targetDbfs: Float,
    progress: LoudnessProgress,
    pendingCount: Int,
    onToggle: (Boolean) -> Unit,
    onTarget: (Float) -> Unit,
    onAnalyse: () -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
) {
    Column {
        SwitchSetting(
            title = stringResource(R.string.settings_normalize_title),
            subtitle = stringResource(R.string.settings_normalize_subtitle),
            icon = Icons.Rounded.GraphicEq,
            checked = enabled,
            onCheckedChange = onToggle,
        )

        Reveal(visible = enabled) {
            Column {
                GroupDivider()
                val stage = when {
                    progress.running -> AnalysisStage.RUNNING
                    pendingCount > 0 -> AnalysisStage.PENDING
                    else -> AnalysisStage.DONE
                }
                AnalysisCrossfade(stage) { s ->
                    when (s) {
                        AnalysisStage.RUNNING -> ProgressBlock(
                            label = stringResource(R.string.settings_normalize_progress, progress.done, progress.total),
                            fraction = progress.fraction,
                            actionLabel = stringResource(R.string.settings_normalize_stop),
                            onAction = onCancel,
                        )
                        AnalysisStage.PENDING -> ClickableSetting(
                            title = pluralStringResource(R.plurals.settings_normalize_analyse_count, pendingCount, pendingCount),
                            subtitle = stringResource(R.string.settings_normalize_pending_subtitle),
                            icon = Icons.Rounded.Equalizer,
                            onClick = onAnalyse,
                        )
                        AnalysisStage.DONE -> ClickableSetting(
                            title = stringResource(R.string.settings_normalize_done_title),
                            subtitle = stringResource(R.string.settings_normalize_done_subtitle),
                            icon = Icons.Rounded.Equalizer,
                            onClick = onReset,
                        )
                    }
                }
                GroupDivider()
                SliderSetting(
                    title = stringResource(R.string.settings_normalize_target_title),
                    subtitle = stringResource(R.string.settings_normalize_target_subtitle),
                    value = targetDbfs,
                    valueRange = -24f..-6f,
                    steps = 17,
                    display = { "${it.toInt()} dB" },
                    onChange = onTarget,
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                )
            }
        }
    }
}

/** Fondu enchaîné entre les états d'une analyse (en cours, à faire, faite). */
@Composable
private fun AnalysisCrossfade(stage: AnalysisStage, content: @Composable (AnalysisStage) -> Unit) {
    val reduce = LocalReduceMotion.current
    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            fadeIn(Motion.enter(if (reduce) Motion.XS else Motion.SHORT)) togetherWith fadeOut(Motion.exit(Motion.XS))
        },
        label = "analysisStage",
    ) { content(it) }
}

/**
 * Mises à jour depuis les releases GitHub.
 *
 * La section ne s'affiche que si un dépôt de publication est configuré à la compilation :
 * sans lui, proposer « Rechercher une mise à jour » serait un bouton qui ne peut pas
 * aboutir. Elle porte donc elle-même son groupe, pour ne pas laisser une carte vide.
 */
@Composable
private fun UpdateSection(onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: UpdateViewModel = hiltViewModel()
    if (!viewModel.isConfigured) return

    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Installation et autorisation système passent toutes deux par un intent : c'est
    // Android qui affiche la confirmation finale, jamais l'application.
    LaunchedEffect(state.pendingIntent) {
        state.pendingIntent?.let {
            runCatching { context.startActivity(it) }
            viewModel.consumeIntent()
        }
    }

    // Le message remonte au bandeau global : cet écran n'a pas de `Scaffold`, donc pas
    // d'emplacement correct pour un `SnackbarHost` local.
    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.consumeMessage()
        }
    }

    SettingsGroup(title = stringResource(R.string.settings_updates_title), modifier = modifier) {
        val release = state.available
        when {
            state.downloading -> {
                ProgressBlock(
                    label = stringResource(R.string.settings_update_downloading, (state.progress * 100).toInt()),
                    fraction = state.progress,
                    actionLabel = stringResource(R.string.common_action_cancel),
                    onAction = viewModel::cancel,
                )
            }

            release != null -> {
                ClickableSetting(
                    title = stringResource(R.string.settings_update_available_title, release.versionName),
                    subtitle = buildString {
                        append(stringResource(R.string.settings_update_published, release.publishedAt))
                        if (release.sizeBytes > 0) {
                            append(" · ${fileSize(release.sizeBytes)}")
                        }
                        if (release.notes.isNotBlank()) {
                            append("\n${release.notes.lineSequence().first()}")
                        }
                    },
                    icon = Icons.Rounded.Backup,
                    onClick = viewModel::downloadAndInstall,
                )
            }

            else -> {
                ClickableSetting(
                    title = stringResource(R.string.settings_update_check_title),
                    subtitle = if (state.checking) stringResource(R.string.settings_update_checking)
                    else stringResource(R.string.settings_update_installed, state.currentVersion),
                    icon = Icons.Rounded.Sync,
                    onClick = viewModel::checkNow,
                )
            }
        }
    }
}

/**
 * Publication du morceau en cours dans un salon Discord.
 *
 * Le « Écoute… » du profil Discord n'est pas atteignable depuis Android sans automatiser
 * le compte de l'utilisateur, ce que Discord interdit sous peine de suppression. Un
 * webhook est le seul canal officiel accessible à une application tierce.
 */
@Composable
private fun DiscordSection(onMessage: (String) -> Unit) {
    val viewModel: DiscordViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.consumeMessage()
        }
    }

    Column {
        SwitchSetting(
            title = stringResource(R.string.settings_discord_presence_title),
            subtitle = state.presenceSubtitle,
            icon = Icons.Rounded.Person,
            checked = state.presenceEnabled,
            onCheckedChange = viewModel::setPresenceEnabled,
        )
        GroupDivider()
        SwitchSetting(
            title = stringResource(R.string.settings_discord_announce_title),
            subtitle = stringResource(R.string.settings_discord_announce_subtitle),
            icon = Icons.Rounded.Forum,
            checked = state.enabled,
            onCheckedChange = viewModel::setEnabled,
        )
        GroupDivider()
        ClickableSetting(
            title = if (state.webhookUrl.isBlank()) stringResource(R.string.settings_discord_webhook_setup)
            else stringResource(R.string.settings_discord_webhook_ready),
            subtitle = if (state.webhookUrl.isBlank())
                stringResource(R.string.settings_discord_webhook_path)
            else state.maskedUrl,
            icon = Icons.Rounded.Link,
            onClick = { editing = true },
        )

        Reveal(visible = state.webhookUrl.isNotBlank()) {
            Column {
                GroupDivider()
                ClickableSetting(
                    title = if (state.testing) stringResource(R.string.settings_discord_test_sending) else stringResource(R.string.settings_discord_test_title),
                    subtitle = stringResource(R.string.settings_discord_test_subtitle),
                    icon = Icons.AutoMirrored.Rounded.Send,
                    onClick = viewModel::sendTest,
                )
            }
        }
    }

    if (editing) {
        var draft by remember { mutableStateOf(state.webhookUrl) }
        SynxioDialog(onDismiss = { editing = false }) {
            Text(
                stringResource(R.string.settings_discord_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Space.md))
            Text(
                text = stringResource(R.string.settings_discord_dialog_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Space.lg))
            // Champ vide = suppression du webhook, donc accepté ; sinon l'URL doit être un
            // vrai webhook Discord, sans quoi on n'enregistre rien.
            val invalid = draft.isNotBlank() && !DiscordWebhookUrl.isValid(draft)
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text(stringResource(R.string.settings_discord_url_label)) },
                singleLine = true,
                isError = invalid,
                shape = SynxioShape.cardSm,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                supportingText = if (invalid) {
                    { Text(stringResource(R.string.settings_discord_url_error)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Space.sm))
            Text(
                text = stringResource(R.string.settings_discord_url_warning),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Space.lg))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { editing = false }) { Text(stringResource(R.string.common_action_cancel)) }
                BrandButton(
                    text = stringResource(R.string.common_action_save),
                    enabled = !invalid,
                    onClick = {
                        viewModel.setUrl(draft.trim())
                        editing = false
                    },
                )
            }
        }
    }
}

private const val LISTENBRAINZ_SETTINGS_URL = "https://listenbrainz.org/settings/"

/**
 * Scrobbling ListenBrainz : pas de connexion par mot de passe, l'utilisateur colle le jeton
 * personnel de sa page de réglages. Le jeton n'est jamais affiché en clair.
 */
@Composable
private fun ListenBrainzSection(
    enabled: Boolean,
    token: String,
    settingsViewModel: SettingsViewModel,
    onMessage: (String) -> Unit,
) {
    val rejected by settingsViewModel.listenBrainzTokenRejected.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    var editing by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }

    // Résolus ici : le verdict arrive hors composition.
    val validMessage = stringResource(R.string.listenbrainz_check_valid)
    val validNamedMessage = stringResource(R.string.listenbrainz_check_valid_named)
    val invalidMessage = stringResource(R.string.listenbrainz_check_invalid)
    val unreachableMessage = stringResource(R.string.listenbrainz_check_unreachable)

    Column {
        SwitchSetting(
            title = stringResource(R.string.listenbrainz_scrobble_title),
            subtitle = when {
                token.isBlank() -> stringResource(R.string.listenbrainz_scrobble_hint)
                rejected -> stringResource(R.string.listenbrainz_scrobble_rejected)
                else -> stringResource(R.string.listenbrainz_scrobble_ready)
            },
            icon = Icons.Rounded.Headphones,
            checked = enabled,
            onCheckedChange = settingsViewModel::setListenBrainzEnabled,
        )
        GroupDivider()
        ClickableSetting(
            title = stringResource(R.string.listenbrainz_token_title),
            subtitle = if (token.isBlank()) stringResource(R.string.listenbrainz_token_missing)
            else stringResource(R.string.listenbrainz_token_saved),
            icon = Icons.Rounded.Key,
            onClick = { editing = true },
        )

        Reveal(visible = token.isNotBlank()) {
            Column {
                GroupDivider()
                ClickableSetting(
                    title = if (checking) stringResource(R.string.listenbrainz_check_running) else stringResource(R.string.listenbrainz_check_title),
                    subtitle = stringResource(R.string.listenbrainz_check_subtitle),
                    icon = Icons.Rounded.Check,
                    onClick = {
                        if (!checking) {
                            checking = true
                            settingsViewModel.checkListenBrainzToken(token) { verdict ->
                                checking = false
                                onMessage(
                                    when (verdict) {
                                        is ListenBrainzTokenCheck.Valid ->
                                            if (verdict.userName.isBlank()) validMessage
                                            else String.format(validNamedMessage, verdict.userName)
                                        ListenBrainzTokenCheck.Invalid -> invalidMessage
                                        ListenBrainzTokenCheck.Unreachable -> unreachableMessage
                                    }
                                )
                            }
                        }
                    },
                )
            }
        }

        Text(
            text = stringResource(R.string.listenbrainz_token_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                // Sans navigateur installé, openUri lève : le lien reste alors sans effet.
                .clickable(role = Role.Button) { runCatching { uriHandler.openUri(LISTENBRAINZ_SETTINGS_URL) } }
                .padding(start = RowStartIndent, end = Space.lg, top = Space.md, bottom = Space.md),
        )
    }

    if (editing) {
        var draft by remember { mutableStateOf(token) }
        SynxioDialog(onDismiss = { editing = false }) {
            Text(
                stringResource(R.string.listenbrainz_token_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Space.md))
            Text(
                text = stringResource(R.string.listenbrainz_token_dialog_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Space.lg))
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text(stringResource(R.string.listenbrainz_token_label)) },
                singleLine = true,
                // Masqué comme un mot de passe : le jeton donne accès en écriture au compte.
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = SynxioShape.cardSm,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                trailingIcon = {
                    IconButton(onClick = {
                        val clip = runCatching {
                            (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager)
                                ?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                        }.getOrNull()
                        if (!clip.isNullOrBlank()) draft = clip
                    }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.listenbrainz_token_paste))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Space.sm))
            Text(
                text = stringResource(R.string.listenbrainz_token_warning),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Space.lg))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { editing = false }) { Text(stringResource(R.string.common_action_cancel)) }
                BrandButton(
                    text = stringResource(R.string.common_action_save),
                    onClick = {
                        settingsViewModel.setListenBrainzToken(draft.trim())
                        editing = false
                    },
                )
            }
        }
    }
}

/**
 * Analyse du son pour la fonction « radio ».
 *
 * Présentée comme une action et non comme un interrupteur : il n'y a rien à activer, il
 * y a un travail à faire une fois. Tant qu'il n'est pas fait, « Lancer une radio » ne
 * peut rien proposer.
 */
@Composable
private fun FingerprintSetting(
    progress: AnalysisProgress,
    pendingCount: Int,
    onAnalyse: () -> Unit,
    onCancel: () -> Unit,
    onReset: () -> Unit,
) {
    val stage = when {
        progress.running -> AnalysisStage.RUNNING
        pendingCount > 0 -> AnalysisStage.PENDING
        else -> AnalysisStage.DONE
    }
    AnalysisCrossfade(stage) { s ->
        when (s) {
            AnalysisStage.RUNNING -> ProgressBlock(
                label = stringResource(R.string.settings_fingerprint_progress, progress.done, progress.total),
                fraction = progress.fraction,
                actionLabel = stringResource(R.string.settings_action_stop),
                onAction = onCancel,
            )
            AnalysisStage.PENDING -> ClickableSetting(
                title = pluralStringResource(R.plurals.settings_fingerprint_analyse_count, pendingCount, pendingCount),
                subtitle = stringResource(R.string.settings_fingerprint_pending_subtitle),
                icon = Icons.Rounded.Radio,
                onClick = onAnalyse,
            )
            AnalysisStage.DONE -> ClickableSetting(
                title = stringResource(R.string.settings_fingerprint_done_title),
                subtitle = stringResource(R.string.settings_fingerprint_done_subtitle),
                icon = Icons.Rounded.Radio,
                onClick = onReset,
            )
        }
    }
}

/** État de la cascade de métadonnées : bilan de la bibliothèque, ou avancement en cours. */
@Composable
private fun MetadataStatusRow(
    progress: fr.synxio.player.data.meta.EnrichProgress,
    stats: fr.synxio.player.data.meta.MetadataStats?,
) {
    val title = if (progress.running) {
        buildString {
            append(progress.phase.labelRes?.let { stringResource(it) }.orEmpty())
            if (progress.total > 0) append(" · ${progress.done}/${progress.total}")
        }
    } else {
        stringResource(R.string.settings_metadata_done_title)
    }
    val subtitle = when {
        stats == null && progress.running -> stringResource(R.string.settings_metadata_running_hint)
        stats == null -> stringResource(R.string.settings_metadata_waiting_hint)
        else -> buildList {
            add(songsCount(stats.total))
            add(if (stats.unknownArtist == 0) stringResource(R.string.settings_metadata_all_artists) else stringResource(R.string.settings_metadata_unknown_artists, stats.unknownArtist))
            add(if (stats.noArtwork == 0) stringResource(R.string.settings_metadata_all_artwork) else stringResource(R.string.settings_metadata_no_artwork, stats.noArtwork))
            if (stats.fromOnline > 0) add(pluralStringResource(R.plurals.settings_metadata_online_count, stats.fromOnline, stats.fromOnline))
        }.joinToString(" · ")
    }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(RowPadding)
            .semantics(mergeDescendants = true) {}
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingIconTile(Icons.Rounded.ImageSearch)
            SettingTexts(title, subtitle, Modifier.weight(1f))
        }
        if (progress.running) {
            Spacer(Modifier.height(Space.sm))
            fr.synxio.player.ui.components.BrandProgressBar(
                progress = progress.overallFraction(),
                modifier = Modifier.padding(start = IconIndent),
            )
        }
    }
}
