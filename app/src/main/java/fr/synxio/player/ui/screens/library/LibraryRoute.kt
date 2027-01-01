package fr.synxio.player.ui.screens.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.db.PodcastProgressEntity
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.FolderTree
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.episodeState
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.components.AddToPlaylistHost
import fr.synxio.player.ui.components.SongMenuHost
import fr.synxio.player.ui.viewmodel.AppViewModel

/**
 * Point d'entrée de la Bibliothèque : collecte le ViewModel existant, mémorise la puce
 * (`library_last_chip`) et l'affichage (`library_grid`), et porte ce qui touche au système :
 * menu de titre, sélecteurs de fichiers M3U, dossiers de livres audio.
 */
@Composable
fun LibraryRoute(
    viewModel: AppViewModel,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onEditTags: (Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenSmartPlaylist: (SmartPlaylistId) -> Unit,
    onOpenRulePlaylist: (Long) -> Unit,
    onCreateRulePlaylist: () -> Unit,
    onEditRulePlaylist: (Long) -> Unit,
    onOpenRun: () -> Unit,
    onDescribePlaylist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val library by viewModel.library.collectAsStateWithLifecycle()
    val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val albums by viewModel.sortedAlbums.collectAsStateWithLifecycle()
    val artists by viewModel.sortedArtists.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val rulePlaylists by viewModel.rulePlaylists.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val audiobooks by viewModel.audiobooks.collectAsStateWithLifecycle()
    val audiobookFolders by viewModel.audiobookFolders.collectAsStateWithLifecycle()
    val bookProgress by viewModel.bookProgress.collectAsStateWithLifecycle()
    val podcasts by viewModel.podcasts.collectAsStateWithLifecycle()
    val positions by viewModel.listeningPositions.collectAsStateWithLifecycle()

    // La valeur persistée gagne (Réglages compris) ; le choix en cours s'affiche sans attendre DataStore.
    val chipChoice = rememberLibraryChipChoice(settings.libraryLastChip, settings.defaultTab)
    val chipChoiceNow by rememberUpdatedState(chipChoice)
    val chip = chipChoice.chip

    var menuSong by remember { mutableStateOf<Song?>(null) }
    var pickerSongs by remember { mutableStateOf<List<Song>?>(null) }
    var manageFolders by rememberSaveable { mutableStateOf(false) }

    // Import / export M3U : le sélecteur système évite de demander l'accès complet au stockage.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importPlaylist)
    }
    var exportTarget by remember { mutableStateOf<Playlist?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val target = exportTarget
        if (uri != null && target != null) viewModel.exportPlaylist(target, uri)
        exportTarget = null
    }

    val folderRoot = remember(library.folders) { library.folders.takeIf { it.isNotEmpty() }?.let(FolderTree::build) }
    val books = remember(audiobooks, bookProgress) { booksOf(audiobooks, bookProgress) }
    val episodes = remember(podcasts, positions) { episodesOf(podcasts, positions) }

    val state = LibraryState(
        chip = chip,
        isLoading = !library.hasScanned,
        isRefreshing = library.isRefreshing,
        grid = settings.libraryGrid,
        quickPlaylist = settings.quickPlaylist,
        albumColumns = settings.albumGridColumns,
        currentSongId = currentSongId,
        isPlaying = isPlaying,
        favoriteIds = favoriteIds,
        songs = songs,
        songSort = settings.songSort,
        songSortDescending = settings.songSortDescending,
        albums = albums,
        albumSort = settings.albumSort,
        albumSortDescending = settings.albumSortDescending,
        artists = artists,
        artistSort = settings.artistSort,
        artistSortDescending = settings.artistSortDescending,
        genres = library.genres,
        folders = folderRoot,
        playlists = playlists,
        favorites = favorites,
        rulePlaylists = rulePlaylists,
        smartPlaylists = smartPlaylists,
        books = books,
        hasAudiobookFolders = audiobookFolders.isNotEmpty(),
        podcasts = episodes,
    )

    val noFavorites = stringResource(R.string.library_favorites_empty_message)
    val renamed = stringResource(R.string.library_playlist_renamed)
    // Les actions sont mémorisées une fois : elles lisent la navigation la plus récente.
    val onOpenAlbumNow by rememberUpdatedState(onOpenAlbum)
    val onOpenArtistNow by rememberUpdatedState(onOpenArtist)
    val onOpenGenreNow by rememberUpdatedState(onOpenGenre)
    val onOpenFolderNow by rememberUpdatedState(onOpenFolder)
    val onOpenPlaylistNow by rememberUpdatedState(onOpenPlaylist)
    val onOpenSmartPlaylistNow by rememberUpdatedState(onOpenSmartPlaylist)
    val onOpenRulePlaylistNow by rememberUpdatedState(onOpenRulePlaylist)
    val onCreateRulePlaylistNow by rememberUpdatedState(onCreateRulePlaylist)
    val onEditRulePlaylistNow by rememberUpdatedState(onEditRulePlaylist)
    val onDescribePlaylistNow by rememberUpdatedState(onDescribePlaylist)
    val actions = remember(viewModel, noFavorites, renamed) {
        LibraryActions(
            onChip = {
                chipChoiceNow.pick(it)
                viewModel.setLibraryLastChip(it.name)
            },
            onSongSort = { s, d -> viewModel.setSongSort(s, d) },
            onAlbumSort = { s, d -> viewModel.setAlbumSort(s, d) },
            onArtistSort = { s, d -> viewModel.setArtistSort(s, d) },
            onGridChange = { viewModel.setLibraryGrid(it) },
            onRescan = { viewModel.rescan() },
            onPlay = { viewModel.play(it) },
            onPlaySong = { song, queue -> viewModel.playSong(song, queue) },
            onShuffle = { viewModel.shufflePlay(it) },
            onShuffleAlbums = { viewModel.shuffleAlbums(it) },
            onSongMenu = { menuSong = it },
            onPlayNext = { viewModel.playNext(it) },
            onAddToQueue = { viewModel.addToQueue(it) },
            onQuickAdd = { song -> viewModel.quickAdd(song) { pickerSongs = listOf(song) } },
            onBulkEdit = { viewModel.bulkSelection.value = it },
            onAddToPlaylist = { pickerSongs = it },
            onToggleFavorites = { it.forEach(viewModel::toggleFavorite) },
            onDeleteSongs = { viewModel.deleteSongs(it) },
            onOpenAlbum = { onOpenAlbumNow(it) },
            onOpenArtist = { onOpenArtistNow(it) },
            onOpenGenre = { onOpenGenreNow(it) },
            onPlayBook = { book ->
                if (book.chapters.any { it.id == viewModel.currentSongId.value }) viewModel.togglePlayPause()
                else viewModel.resumeBook(book.chapters)
            },
            onOpenFolder = { onOpenFolderNow(it) },
            onOpenPlaylist = { onOpenPlaylistNow(it) },
            onOpenSmartPlaylist = { onOpenSmartPlaylistNow(it) },
            onOpenRulePlaylist = { onOpenRulePlaylistNow(it) },
            onCreateRulePlaylist = { onCreateRulePlaylistNow() },
            onEditRulePlaylist = { onEditRulePlaylistNow(it) },
            onDescribePlaylist = { onDescribePlaylistNow() },
            onPlayFavorites = {
                val current = viewModel.favoriteSongs.value
                if (current.isEmpty()) viewModel.showMessage(noFavorites) else viewModel.play(current)
            },
            // La confirmation (snackbar) vient du ViewModel.
            onCreatePlaylist = { viewModel.createPlaylist(it) },
            onRenamePlaylist = { playlist, name ->
                viewModel.renamePlaylist(playlist.id, name)
                viewModel.showMessage(renamed)
            },
            onDeletePlaylist = { viewModel.deletePlaylist(it) },
            onDeleteRulePlaylist = { viewModel.deleteRulePlaylist(it) },
            onImportPlaylist = { importLauncher.launch(arrayOf("*/*")) },
            onExportPlaylist = { playlist ->
                exportTarget = playlist
                exportLauncher.launch("${playlist.name}.m3u8")
            },
            onFindMoves = { viewModel.movesOpen.value = true },
            onSeries = { viewModel.profilePanel.value = "series" },
            onManageAudiobookFolders = { manageFolders = true },
        )
    }

    LibraryScreen(state, actions, modifier, radiosContent = { RadiosRoute(viewModel, onOpenRun) })

    SongMenuHost(
        viewModel = viewModel,
        song = menuSong,
        onDismiss = { menuSong = null },
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onEditTags = onEditTags,
    )
    AddToPlaylistHost(viewModel, pickerSongs) { pickerSongs = null }
    if (manageFolders) {
        ManageAudiobookFoldersSheet(
            folders = audiobookFolders,
            onAdd = viewModel::addAudiobookFolder,
            onRemove = viewModel::removeAudiobookFolder,
            onDismiss = { manageFolders = false },
        )
    }
}

/** Un livre par dossier, chapitres dans l'ordre des pistes, livres par nom. */
internal fun booksOf(audiobooks: List<Song>, progress: Map<String, BookProgress>): List<LibraryBook> =
    audiobooks.groupBy { it.folderPath }
        .map { (path, chapters) ->
            val ordered = chapters.inBookOrder()
            LibraryBook(
                path = path,
                name = path.substringAfterLast('/', path),
                chapters = ordered,
                durationMs = ordered.sumOf { it.durationMs },
                progress = progress[path],
            )
        }
        .sortedBy { it.name }

internal fun episodesOf(podcasts: List<Song>, positions: Map<Long, PodcastProgressEntity>): List<PodcastEpisode> =
    podcasts.map { song ->
        val saved = positions[song.id]
        PodcastEpisode(
            song = song,
            state = episodeState(saved, song.durationMs),
            remainingMs = (song.durationMs - (saved?.positionMs ?: 0L)).coerceAtLeast(0L),
        )
    }
