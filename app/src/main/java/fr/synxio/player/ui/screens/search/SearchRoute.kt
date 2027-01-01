package fr.synxio.player.ui.screens.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.data.model.Song
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.ui.components.SongMenuHost
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay

/**
 * Au-delà de ce délai sans nouveaux résultats, la requête est considérée comme traitée
 * (le ViewModel attend 180 ms avant de chercher, puis classe hors du thread principal).
 */
private const val SETTLE_MS = 450L

/** Délai sans frappe avant de relancer le filtre de la recherche avancée. */
private const val FILTER_DEBOUNCE_MS = 150L

/** Sauvegarde des recherches récentes à travers les changements de configuration. */
private val recentSaver = listSaver<MutableState<List<String>>, String>(
    save = { it.value },
    restore = { mutableStateOf(it) },
)

/**
 * Point d'entrée de la Recherche : collecte le ViewModel existant, tient les récentes de la
 * session (rien n'est écrit sur le disque) et porte le menu de titre.
 */
@Composable
fun SearchRoute(
    viewModel: AppViewModel,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onNavigateToDownload: () -> Unit,
    onDescribePlaylist: () -> Unit,
    onOpenAdvanced: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    var passageMode by rememberSaveable { mutableStateOf(false) }
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    // Identifiant seulement : playerState bouge 4×/s avec la position.
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val recent = rememberSaveable(saver = recentSaver) { mutableStateOf(emptyList<String>()) }
    var menuSong by remember { mutableStateOf<Song?>(null) }

    // Requête pour laquelle les résultats affichés font foi. Sans elle, la première lettre
    // tapée affichait « Aucun résultat » le temps que la recherche parte.
    var settledQuery by remember { mutableStateOf(query) }
    LaunchedEffect(results) { settledQuery = query }
    LaunchedEffect(query) {
        delay(SETTLE_MS)
        settledQuery = query
    }

    val genres = remember(library.genres) { library.genres.sortedByDescending { it.songCount }.take(GENRE_SUGGESTIONS).map { it.name } }
    val hits by produceState<List<fr.synxio.player.data.repo.Passage>?>(null, passageMode, query, library) {
        value = null
        if (passageMode && query.trim().length >= 2) {
            delay(300)
            value = viewModel.searchPassages(query)
        }
    }
    val state = SearchState(
        passageMode = passageMode,
        passages = hits,
        query = query,
        isLoading = library.isLoading && library.songs.isEmpty(),
        isSearching = query != settledQuery,
        results = results,
        recent = recent.value,
        genres = genres,
        currentSongId = currentSongId,
        downloadAvailable = StoreFeatures.YTDLP_DOWNLOAD,
    )

    val queryNow by rememberUpdatedState(query)
    val onOpenAlbumNow by rememberUpdatedState(onOpenAlbum)
    val onOpenArtistNow by rememberUpdatedState(onOpenArtist)
    val onOpenGenreNow by rememberUpdatedState(onOpenGenre)
    val onDownloadNow by rememberUpdatedState(onNavigateToDownload)
    val onDescribeNow by rememberUpdatedState(onDescribePlaylist)
    val onAdvancedNow by rememberUpdatedState(onOpenAdvanced)
    val actions = remember(viewModel) {
        fun keepQuery() {
            recent.value = recent.value.withRecent(queryNow)
        }
        SearchActions(
            onPassageMode = { passageMode = it },
            onPassage = { keepQuery(); viewModel.playPassage(it) },
            onQueryChange = viewModel::onQueryChange,
            onSubmit = ::keepQuery,
            onPickRecent = viewModel::onQueryChange,
            onClearRecent = { recent.value = emptyList() },
            onPlaySong = { song, queue ->
                keepQuery()
                viewModel.playSong(song, queue)
            },
            onSongMenu = { menuSong = it },
            onBulkEdit = { viewModel.bulkSelection.value = listOf(it) },
            onOpenAlbum = {
                keepQuery()
                onOpenAlbumNow(it)
            },
            onOpenArtist = {
                keepQuery()
                onOpenArtistNow(it)
            },
            onOpenGenre = {
                keepQuery()
                onOpenGenreNow(it)
            },
            onDescribePlaylist = { onDescribeNow() },
            onOpenAdvanced = { onAdvancedNow() },
            onDownload = { onDownloadNow() },
        )
    }

    SearchScreen(state, actions, modifier)

    SongMenuHost(
        viewModel = viewModel,
        song = menuSong,
        onDismiss = { menuSong = null },
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
    )
}

/** Entrée de la recherche avancée : le filtre plein texte tourne hors du thread principal. */
@Composable
fun AdvancedSearchRoute(
    viewModel: AppViewModel,
    onPlaySong: (List<Song>, Int) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var menuSong by remember { mutableStateOf<Song?>(null) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()

    // produceState annule le calcul précédent à chaque nouvelle requête.
    val filtered by produceState(initialValue = library.songs, query, library) {
        if (query.isNotBlank()) delay(FILTER_DEBOUNCE_MS)
        value = viewModel.filterSongs(query, library)
    }

    val state = AdvancedSearchState(
        query = query,
        isLoading = library.isLoading && library.songs.isEmpty(),
        libraryEmpty = library.songs.isEmpty(),
        songs = filtered,
        currentSongId = currentSongId,
    )
    val filteredNow by rememberUpdatedState(filtered)
    val onPlayNow by rememberUpdatedState(onPlaySong)
    val actions = remember(viewModel) {
        AdvancedSearchActions(
            onQueryChange = { query = it },
            onPlayAll = { onPlayNow(filteredNow, 0) },
            onShuffle = { viewModel.shufflePlay(filteredNow) },
            onPlaySong = { onPlayNow(filteredNow, it) },
            onSongMenu = { menuSong = it },
            onRescan = { viewModel.rescan() },
        )
    }

    AdvancedSearchScreen(state, actions, modifier)

    SongMenuHost(
        viewModel = viewModel,
        song = menuSong,
        onDismiss = { menuSong = null },
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
    )
}
