package fr.synxio.player.ui.screens.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.bookChapters
import fr.synxio.player.data.model.bookPlace
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.data.model.msToChapterEnd
import fr.synxio.player.playback.AudioOutput
import fr.synxio.player.playback.openSystemOutputSwitcher
import fr.synxio.player.ui.components.AddBookmarkDialog
import fr.synxio.player.ui.components.AddToPlaylistHost
import fr.synxio.design.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.LyricsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import fr.synxio.player.ui.design.NameSheet

/**
 * Point d'entrée du lecteur plein écran : collecte le ViewModel existant (et celui des paroles),
 * tient le panneau ouvert et les feuilles, et branche la navigation. Chaque sortie vers un autre
 * écran referme d'abord le lecteur (fait par l'hôte).
 */
@Composable
fun PlayerRoute(
    viewModel: AppViewModel,
    onCollapse: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onEditTags: (Long) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDriveMode: () -> Unit,
    onOpenPartyMode: () -> Unit,
    onTrim: (Song) -> Unit,
    modifier: Modifier = Modifier,
) {
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val rating by viewModel.currentRating.collectAsStateWithLifecycle()
    val listening by viewModel.listeningState.collectAsStateWithLifecycle()
    val sleepTimer by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val audioOutput by viewModel.audioOutput.collectAsStateWithLifecycle()
    val buds by viewModel.buds.collectAsStateWithLifecycle()
    val audiobooks by viewModel.audiobooks.collectAsStateWithLifecycle()
    val edited by viewModel.chapterEdits.collectAsStateWithLifecycle()
    val embeddedChapters by viewModel.embeddedChapters.collectAsStateWithLifecycle()
    // Lue seulement par les blocs qui en dépendent (curseur, paroles, chapitres) : la route ne
    // se recompose pas au tic.
    val positionState = viewModel.position.collectAsStateWithLifecycle()
    val lyricsViewModel: LyricsViewModel = hiltViewModel()
    val lyrics by lyricsViewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptics = LocalSynxioHaptics.current
    val wide = LocalSynxioLayout.current.playerSplit
    val song = player.currentSong

    val bookPath = song?.takeIf { it.isAudiobook }?.folderPath
    val book = remember(bookPath, audiobooks, embeddedChapters) {
        val files = if (bookPath == null) emptyList() else audiobooks.filter { it.folderPath == bookPath }.inBookOrder()
        if (files.isEmpty()) null else PlayerBook(files, embeddedChapters, bookChapters(files, embeddedChapters))
    }

    var panel by rememberSaveable { mutableStateOf(PlayerPanel.NONE) }
    var showSongMenu by remember { mutableStateOf(false) }
    var showProfile by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showResume by remember(bookPath) { mutableStateOf(false) }
    var chapterRequest by remember { mutableStateOf<ChapterRequest?>(null) }
    var showSleepTimer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var namingQueue by remember { mutableStateOf(false) }
    // Figés à l'ouverture : si la piste change pendant le choix, c'est celle qu'on écoutait qui compte.
    var playlistSong by remember { mutableStateOf<Song?>(null) }
    var bookmark by remember { mutableStateOf<Pair<Song, Long>?>(null) }

    val artwork = fr.synxio.player.ui.theme.calm.LocalArtworkPalette.current
    val state = PlayerState(
        song = song,
        isPlaying = player.isPlaying,
        isBuffering = player.isBuffering,
        isFavorite = song != null && song.id in favorites,
        shuffle = player.shuffleEnabled,
        repeatMode = player.repeatMode,
        hasNext = player.hasNext,
        queue = player.queue,
        queueIndex = player.queueIndex,
        priorityCount = player.priorityCount,
        panel = panel,
        wide = wide,
        lyrics = lyrics,
        sleepRange = listening.sleep?.takeIf { range ->
            bookPath == range.end.book && book?.files?.any { it.id == range.end.songId } == true
        },
        alternateBook = listening.parked?.book?.takeIf { song != null && !song.isPodcast && it != song.isAudiobook },
        sleepRemainingMs = sleepTimer.remainingMs.takeIf { sleepTimer.active },
        output = outputOf(audioOutput, buds),
        flowActive = player.flowActive,
        flowArc = player.flowArc,
        flowReason = player.flowReason,
        book = book,
        tint = artwork.dominant ?: artwork.seed,
    ).let { if (settings.playerTint) it else it.copy(tint = null) }
    val shown = state.shown

    // Les paroles ne sont cherchées que lorsqu'elles sont à l'écran.
    LaunchedEffect(song?.id, shown == PlayerPanel.LYRICS) {
        if (shown == PlayerPanel.LYRICS) lyricsViewModel.load(song)
    }
    // Deux colonnes, rien de choisi : une fois les paroles cherchées, le volet garde les paroles
    // ou passe à la file s'il n'y en a pas, et ce choix est retenu (pas de saut à chaque titre).
    LaunchedEffect(wide, panel, book != null, song?.id, lyrics.songId, lyrics.loading) {
        if (wide && panel == PlayerPanel.NONE && book == null && song != null &&
            lyrics.songId == song.id && !lyrics.loading
        ) {
            panel = if (lyrics.lyrics.lines.isEmpty()) PlayerPanel.QUEUE else PlayerPanel.LYRICS
        }
    }
    // « Garder l'écran allumé » pendant que le lecteur est ouvert.
    val view = LocalView.current
    DisposableEffect(settings.keepScreenOnNowPlaying) {
        view.keepScreenOn = settings.keepScreenOnNowPlaying
        onDispose { view.keepScreenOn = false }
    }

    val current by rememberUpdatedState(state)
    val latestCollapse by rememberUpdatedState(onCollapse)
    val latestAlbum by rememberUpdatedState(onOpenAlbum)
    val latestArtist by rememberUpdatedState(onOpenArtist)
    val actions = remember(viewModel, lyricsViewModel, haptics, context, settings.quickPlaylist, bookPath, edited) {
        PlayerActions(
            onCollapse = { latestCollapse() },
            onSongMenu = { showSongMenu = true },
            onMore = { showMore = true },
            onOpenAlbum = { current.song?.let { latestAlbum(it.albumId) } },
            onOpenArtist = { current.song?.let { latestArtist(it.displayArtist) } },
            onChoosePlaylist = { playlistSong = current.song },
            onQuickAdd = if (settings.quickPlaylist) ({
                current.song?.let { song -> viewModel.quickAdd(song) { playlistSong = song } }
            }) else null,
            onToggleFavorite = { current.song?.let { haptics.confirm(); viewModel.toggleFavorite(it) } },
            onPlayPause = {
                haptics.tap()
                if (!current.isPlaying && current.sleepRange != null) showResume = true
                else viewModel.togglePlayPause()
            },
            onPrevious = { haptics.tick(); viewModel.previous() },
            onNext = { haptics.tick(); viewModel.next() },
            onShuffle = viewModel::toggleShuffle,
            onRepeat = viewModel::cycleRepeat,
            onSeek = { haptics.release(); viewModel.seekTo(it) },
            onSkipTo = viewModel::skipToQueueIndex,
            onPanel = { haptics.tap(); panel = togglePanel(current.shown, it, current.wide) },
            onOutput = { openSystemOutputSwitcher(context) },
            onResumeSleep = { showResume = true },
            onSwitchQueue = viewModel::switchQueue,
            onSleepTimer = { showSleepTimer = true },
            onRemoveFromQueue = viewModel::removeFromQueueWithUndo,
            onChangePriority = viewModel::changePriority,
            onMoveInQueue = viewModel::moveInQueue,
            onClearQueue = viewModel::clearQueueWithUndo,
            onSaveQueue = { namingQueue = true },
            onToggleFlow = viewModel::toggleFlow,
            onFlowArc = viewModel::setFlowArc,
            onTranslateLyrics = { lyricsViewModel.translateTo(it) },
            onRevertTranslation = lyricsViewModel::revertTranslation,
            onNudgeLyrics = lyricsViewModel::nudgeOffset,
            onResetLyricsOffset = lyricsViewModel::resetOffset,
            editedFiles = edited.keys,
            onEditChapter = { chapterRequest = it },
            onJumpToChapter = { chapter ->
                current.book?.let { viewModel.jumpInBook(it.files, chapter.songId, chapter.startInFileMs) }
            },
            onAddBookmark = { at -> current.song?.let { haptics.confirm(); bookmark = it to at } },
        )
    }

    val spectrum = if (settings.spectrumEnabled && song?.isAudiobook == false) viewModel.spectrum else null
    androidx.compose.runtime.CompositionLocalProvider(LocalSpectrum provides spectrum) {
        PlayerScreen(state, actions, modifier, position = { positionState.value })
    }

    if (showSongMenu && song != null) {
        PlayerSongMenuSheet(
            song = song,
            rating = rating,
            onRate = viewModel::rateCurrent,
            actions = PlayerSongMenuActions(
                onAddToPlaylist = { playlistSong = song },
                onOpenAlbum = { onOpenAlbum(song.albumId) },
                onOpenArtist = { onOpenArtist(song.displayArtist) },
                onEditTags = { onEditTags(song.id) },
                onShare = { viewModel.shareSong(song) },
                onTrim = { onTrim(song) },
                onDelete = { viewModel.deleteSong(song) },
            ),
            onDismiss = { showSongMenu = false },
        )
    }
    if (showMore) {
        PlayerMoreSheet(
            speed = player.speed,
            karaoke = settings.karaokeEnabled,
            abLoop = player.loopState,
            onSpeed = { showSpeed = true },
            onProfile = { showProfile = true },
            onEqualizer = onOpenEqualizer,
            onKaraoke = { viewModel.toggleKaraoke() },
            onAbLoop = viewModel::cycleAbLoop,
            onDriveMode = onOpenDriveMode,
            onPartyMode = onOpenPartyMode,
            onDismiss = { showMore = false },
        )
    }
    val range = state.sleepRange
    if (showResume && range != null && book != null) {
        SleepResumeSheet(range, book.files, viewModel::rewindSleep) { showResume = false }
    }
    chapterRequest?.let { request ->
        if (book != null) ChapterEditor(viewModel, book, request) { chapterRequest = null }
    }
    if (showSleepTimer) {
        BookAwareSleepTimer(viewModel, sleepTimer, song?.id, book, player.speed, positionState::value) { showSleepTimer = false }
    }
    if (showProfile) {
        OutputProfileSheet(viewModel, settings, audioOutput, onEqualizer = {
            showProfile = false
            onOpenEqualizer()
        }) { showProfile = false }
    }
    if (showSpeed) {
        SpeedSheet(
            speed = player.speed,
            pitch = settings.playbackPitch,
            onApply = viewModel::setSpeedAndPitch,
            onDismiss = { showSpeed = false },
            showName = song?.let { s ->
                when {
                    s.isAudiobook -> s.folderName
                    s.isPodcast -> s.album.ifBlank { s.folderName }
                    else -> null
                }
            },
        )
    }
    if (namingQueue) {
        val today = remember { SimpleDateFormat("dd/MM", Locale.getDefault()).format(Date()) }
        NameSheet(
            title = stringResource(R.string.player_queue_save_title),
            confirmLabel = stringResource(R.string.common_action_create),
            initialName = stringResource(R.string.player_queue_default_name, today),
            onDismiss = { namingQueue = false },
            onConfirm = { name -> viewModel.saveQueueAsPlaylist(name); namingQueue = false },
        )
    }
    bookmark?.let { (bookmarked, at) ->
        AddBookmarkDialog(
            place = book?.let { bookPlace(it.files, it.embeddedChapters, bookmarked.id, at) } ?: at.asDuration(),
            onConfirm = { note -> viewModel.addBookmark(bookmarked, at, note); bookmark = null },
            onDismiss = { bookmark = null },
        )
    }
    AddToPlaylistHost(viewModel, playlistSong?.let(::listOf)) { playlistSong = null }
}

/**
 * Minuterie avec « Fin du chapitre » pour un livre audio : le temps jusqu'à la fin du chapitre
 * suit la position, lue seulement tant que la feuille est ouverte.
 */
@Composable
private fun BookAwareSleepTimer(
    viewModel: AppViewModel,
    sleepTimer: fr.synxio.player.playback.SleepTimerState,
    songId: Long?,
    book: PlayerBook?,
    speed: Float,
    positionMs: () -> fr.synxio.player.playback.PlayerPosition,
    onDismiss: () -> Unit,
) {
    val at = positionMs().positionMs
    val live = remember(book, songId, at) {
        if (book == null || songId == null) null else BookProgress.live(book.files, songId, at, book.embeddedChapters)
    }
    // Chapitre = fichier entier : arrêt exact en fin de piste, sans compte à rebours.
    val endMs = live?.let { it.filePositionMs - it.chapterPositionMs + it.chapterDurationMs }
    val exactEnd = endMs == book?.files?.firstOrNull { it.id == songId }?.durationMs
    SleepTimerSheet(
        state = sleepTimer,
        onStart = { minutes, finishTrack, adaptive -> viewModel.startSleepTimer(minutes, finishTrack, adaptive) },
        onCancel = viewModel::cancelSleepTimer,
        onDismiss = onDismiss,
        chapterEndLabel = live?.takeIf { !exactEnd }?.let {
            stringResource(R.string.player_sleep_chapter_in, it.msToChapterEnd(speed).asDuration())
        },
        onChapterEnd = live?.let { { viewModel.sleepAtChapterEnd(if (exactEnd) null else endMs) } },
    )
}

/** Sortie externe à montrer, nulle pour le haut-parleur. Des Galaxy Buds s'affichent par modèle et batterie. */
@Composable
private fun outputOf(output: AudioOutput, buds: fr.synxio.player.buds.BudsState?): PlayerOutput? {
    if (!output.isExternal) return null
    val known = buds?.takeIf { it.name == output.name }
    val label = known?.let { b -> b.model.displayName + (b.batteryPercent?.let { " · $it %" } ?: "") } ?: output.name
    val spoken = known?.let { b ->
        b.model.displayName + (b.batteryPercent?.let { stringResource(R.string.player_output_battery_spoken, it) } ?: "")
    } ?: output.name
    return PlayerOutput(label, output.kind, stringResource(R.string.player_output_playing_on, spoken))
}
