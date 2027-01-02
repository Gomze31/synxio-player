package fr.synxio.player.ui.screens.home

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import fr.synxio.player.ui.text.resolve
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.model.DailyMixKind
import fr.synxio.player.data.model.bookToResume
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.ui.viewmodel.AppViewModel
import java.util.Calendar

/** Nombre de titres montrés dans « Écoutés récemment ». */
private const val RECENT_ROWS = 8

/** Point d'entrée de l'Accueil : collecte le ViewModel existant et branche la navigation. */
@Composable
fun HomeRoute(
    viewModel: AppViewModel,
    onSearch: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenPlayer: () -> Unit,
    onSeeRecents: () -> Unit,
    onOpenBook: (String) -> Unit,
    onOpenStats: () -> Unit,
    onOpenRun: () -> Unit,
    onDescribePlaylist: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val bookProgress by viewModel.bookProgress.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val dailyMixes by viewModel.dailyMixes.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val runDone by viewModel.runDone.collectAsStateWithLifecycle()
    // Identifiant et état lecture/pause seulement : playerState change 4×/s avec la position.
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val hasStepDetector = remember(context) {
        (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
            ?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
    }
    // Relue à chaque retour au premier plan : la salutation suit l'heure, pas l'ouverture de l'écran.
    var hour by remember { mutableIntStateOf(currentHour()) }
    LifecycleResumeEffect(Unit) {
        hour = currentHour()
        onPauseOrDispose {}
    }
    val greetingRes = greetingFor(hour)

    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val radios by viewModel.favoriteRadios.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val albums = remember(library.albums, favorites) {
        val ids = favorites.mapTo(hashSetOf()) { it.albumId }
        library.albums.asSequence().filter { it.id in ids }.take(12).toList()
    }
    val artists = remember(library.artists, favorites) {
        val names = favorites.mapTo(hashSetOf()) { it.displayArtist }
        library.artists.asSequence().filter { it.name in names }.take(12).toList()
    }
    val state = remember(
        profiles, playlists, albums, artists,
        settings.homeLayout, settings.homePins, radios, library, bookProgress, recentlyAdded, recentlyPlayed,
        dailyMixes, memories, insights, runDone,
        currentSongId, isPlaying, hasStepDetector, greetingRes,
    ) {
        // Le titre en cours est cherché par identifiant : lire playerState recomposerait l'écran.
        val current = currentSongId?.let { id -> library.songs.firstOrNull { it.id == id } }
        val resume = current ?: recentlyPlayed.firstOrNull()
        val book = bookProgress.bookToResume()?.let { (path, progress) ->
            val chapters = library.audiobooks.filter { it.folderPath == path }.inBookOrder()
            if (chapters.isEmpty()) null else HomeBook(
                path = path,
                name = path.substringAfterLast('/', path),
                progress = progress,
                chapters = chapters,
                isPlaying = isPlaying && chapters.any { it.id == currentSongId },
            )
        }
        HomeState(
            listeningShortcuts = profiles.shortcuts,
            hasMusic = library.songs.isNotEmpty(),
            playlists = playlists.take(12), albums = albums, artists = artists,
            homeLayout = settings.homeLayout,
            homePins = settings.homePins,
            shortcuts = homeShortcuts(playlists, library.audiobooks, radios),
            isLoading = library.isLoading && library.songs.isEmpty(),
            isEmpty = library.isEmpty,
            greetingRes = greetingRes,
            resume = resume,
            currentSongId = currentSongId,
            isPlaying = isPlaying,
            book = book,
            flow = dailyMixes.firstOrNull { it.kind == DailyMixKind.FLOW },
            showRun = showRunCard(hasStepDetector, runDone),
            mixes = dailyMixes.filter { it.kind != DailyMixKind.FLOW },
            memories = memories,
            recentlyAdded = recentlyAdded,
            // Le titre à reprendre a déjà sa carte : il ne reparaît pas dans la liste.
            recentlyPlayed = recentlyPlayed.filter { it.id != resume?.id }.take(RECENT_ROWS),
            insights = insights,
        )
    }

    val showSessions = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val actions = remember(viewModel) {
        HomeActions(
            onSessions = { showSessions.value = true },
            onProfiles = { viewModel.profilePanel.value = "shortcuts" },
            onShortcut = viewModel::playShortcut,
            onSaveHome = { layout, pins -> viewModel.saveHome(layout, pins) },
            onPlayRadio = viewModel::playRadio,
            onCreatePlaylist = { viewModel.createPlaylist(it) },
            onSearch = onSearch,
            onShuffle = { viewModel.shufflePlay(viewModel.library.value.songs) },
            onOpenAlbum = onOpenAlbum, onOpenArtist = onOpenArtist, onOpenPlaylist = onOpenPlaylist,
            onRescan = { viewModel.rescan() },
            onPlay = { song, queue -> viewModel.playSong(song, queue) },
            onTogglePlayPause = { viewModel.togglePlayPause() },
            onOpenPlayer = onOpenPlayer,
            onResumeBook = { book ->
                if (book.chapters.any { it.id == viewModel.currentSongId.value }) viewModel.togglePlayPause()
                else viewModel.resumeBook(book.chapters)
            },
            onOpenBook = onOpenBook,
            onPlayMix = { viewModel.play(it.songs) },
            onPlayMemory = { viewModel.play(it.songs) },
            onSaveMemory = { viewModel.createPlaylist(it.title.resolve(context), it.songs) },
            onSeeRecents = onSeeRecents,
            onOpenStats = onOpenStats,
            onOpenSettings = onOpenSettings,
            onOpenRun = onOpenRun,
            onDescribePlaylist = onDescribePlaylist,
        )
    }
    HomeScreen(state, actions, modifier)
    if (showSessions.value) SavedSessions(viewModel) { showSessions.value = false }
}

private fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

/** Salutation selon l'heure du jour. */
internal fun greetingFor(hour: Int): Int = when (hour) {
    in 5..11 -> R.string.home_greeting_morning
    in 12..17 -> R.string.home_greeting_afternoon
    in 18..22 -> R.string.home_greeting_evening
    else -> R.string.home_greeting_night
}
