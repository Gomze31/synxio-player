package fr.synxio.player.ui.screens.listening

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.components.AddToPlaylistHost
import fr.synxio.player.ui.components.SongMenuHost
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.HistoryViewModel
import fr.synxio.player.ui.viewmodel.RecapViewModel
import fr.synxio.player.ui.viewmodel.StatsViewModel
import kotlinx.coroutines.launch

/**
 * Les ajouts récents, regroupés par ancienneté. Identifiant + lecture/pause seulement : l'état du
 * lecteur bouge 4×/s avec la position, l'écran n'a pas à le suivre.
 */
@Composable
fun RecentsRoute(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onEditTags: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val sections = remember(library.songs) { recentSections(library.songs, System.currentTimeMillis() / 1000) }
    val state = RecentsState(loading = library.isLoading && library.songs.isEmpty(), sections = sections, currentSongId = currentSongId)
    val ordered = state.songs
    RecentsScreen(
        state = state,
        actions = RecentsActions(
            onBack = onBack,
            onShuffle = { viewModel.shufflePlay(ordered) },
            onPlayAll = { viewModel.play(ordered) },
            onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
            onSongMenu = { menuSong = it },
        ),
        modifier = modifier,
    )
    SongMenuHost(viewModel = viewModel, song = menuSong, onDismiss = { menuSong = null }, onEditTags = onEditTags)
}

/** Historique de lecture : « Effacer » vide tout et propose « Annuler » dans la barre de messages. */
@Composable
fun HistoryRoute(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onEditTags: (Long) -> Unit,
    onPlaySong: (List<Song>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val history: HistoryViewModel = hiltViewModel()
    val result by history.selection.collectAsStateWithLifecycle()
    val filter by history.filter.collectAsStateWithLifecycle()
    var toSave by remember { mutableStateOf<List<Song>?>(null) }
    val period by history.periodFilter.collectAsStateWithLifecycle()
    val totalCount by history.historyCount.collectAsStateWithLifecycle()
    val lastSevenDays by history.lastSevenDays.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val clearedMessage = stringResource(R.string.stats_history_cleared)
    HistoryScreen(
        state = HistoryState(
            days = result.days, period = period, filteredCount = result.count,
            totalCount = totalCount, lastSevenDays = lastSevenDays, currentSongId = currentSongId,
            filter = filter, filtering = result.filter != filter,
            listenedMs = result.listenedMs, distinctSongs = result.distinctSongs,
        ),
        actions = HistoryActions(
            onBack = onBack,
            onPeriod = history::setPeriodFilter,
            onFilter = history::setFilter,
            onReplay = viewModel::replayHistory,
            onSave = { toSave = it },
            onPlaySong = { onPlaySong(listOf(it), 0) },
            onSongMenu = { menuSong = it },
            onClear = { history.clearWithUndo { restore -> viewModel.showUndo(clearedMessage, restore) } },
        ),
        modifier = modifier,
    )
    AddToPlaylistHost(viewModel, toSave) { toSave = null }
    SongMenuHost(
        viewModel = viewModel,
        song = menuSong,
        onDismiss = { menuSong = null },
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onEditTags = onEditTags,
    )
}

/** Récap de la période ; le partage fabrique l'image puis lance le sélecteur du système. */
@Composable
fun RecapRoute(onBack: () -> Unit, onPlay: (List<Song>) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: RecapViewModel = hiltViewModel()
    val recap by viewModel.recap.collectAsStateWithLifecycle()
    val period by viewModel.period.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.stats_recap_share_chooser)
    RecapScreen(
        state = RecapState(recap, period),
        actions = RecapActions(
            onBack = onBack,
            onPeriod = viewModel::setPeriod,
            onPlayTop = onPlay,
            onShare = {
                recap?.let { current ->
                    scope.launch { viewModel.shareIntent(current)?.let { context.startActivity(Intent.createChooser(it, chooserTitle)) } }
                }
            },
        ),
        modifier = modifier,
    )
}

/**
 * Statistiques : tous les flux viennent de propriétés du [StatsViewModel] (aucun appel ne crée de
 * Flow pendant la composition). Le volet choisi survit à la rotation ; l'accueil ouvre « Insights ».
 */
@Composable
fun StatsRoute(
    viewModel: AppViewModel,
    initialTab: StatsTab,
    onBack: () -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenRecap: () -> Unit,
    onEditTags: (Long) -> Unit,
    onPlaySong: (List<Song>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats: StatsViewModel = hiltViewModel()
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val summary by stats.statsSummary.collectAsStateWithLifecycle()
    val periodStats by stats.periodStats.collectAsStateWithLifecycle()
    val period by stats.selectedPeriod.collectAsStateWithLifecycle()
    val artists by stats.topArtists.collectAsStateWithLifecycle()
    val albums by stats.topAlbums.collectAsStateWithLifecycle()
    val genres by stats.topGenres.collectAsStateWithLifecycle()
    val played by stats.playedSongsCount.collectAsStateWithLifecycle()
    val unplayed by stats.unplayedSongsCount.collectAsStateWithLifecycle()
    val mostPlayed by stats.mostPlayedSongs.collectAsStateWithLifecycle()
    val recentlyPlayed by stats.recentlyPlayedSongs.collectAsStateWithLifecycle()
    val weekday by stats.weekdayStats.collectAsStateWithLifecycle()
    val insights by stats.insights.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    StatsScreen(
        state = StatsState(
            tab = tab,
            period = period,
            allTimePlays = summary.totalPlayCount,
            periodPlays = periodStats.totalPlayCount,
            periodListenedMs = periodStats.totalPlayTimeMs,
            librarySize = periodStats.totalSongs,
            artists = artists,
            albums = albums,
            genres = genres,
            recentlyPlayed = recentlyPlayed,
            mostPlayed = mostPlayed,
            weekday = weekday,
            played = played,
            unplayed = unplayed,
            insights = insights,
            currentSongId = currentSongId,
        ),
        actions = StatsActions(
            onBack = onBack,
            onTab = { tab = it },
            onPeriod = stats::setSelectedPeriod,
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            onPlaySong = onPlaySong,
            onSongMenu = { menuSong = it },
            onOpenRecap = onOpenRecap,
        ),
        modifier = modifier,
    )
    SongMenuHost(
        viewModel = viewModel,
        song = menuSong,
        onDismiss = { menuSong = null },
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onEditTags = onEditTags,
    )
}
