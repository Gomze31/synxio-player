package fr.synxio.player.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import fr.synxio.player.R
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.AlbumSort
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.ArtistSort
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.EpisodeState
import fr.synxio.player.data.model.FolderNode
import fr.synxio.player.data.model.Genre
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.libraryChipKey
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.data.repo.RulePlaylist
import fr.synxio.player.data.repo.SmartPlaylist
import fr.synxio.player.data.repo.SmartPlaylistId

/** Les puces de la Bibliothèque, dans l'ordre de la spec 7.0 (§2.1). */
enum class LibraryChip(@StringRes val labelRes: Int) {
    PLAYLISTS(R.string.enum_librarytab_playlists),
    ALBUMS(R.string.enum_librarytab_albums),
    ARTISTS(R.string.enum_librarytab_artists),
    SONGS(R.string.enum_librarytab_songs),
    FOLDERS(R.string.enum_librarytab_folders),
    GENRES(R.string.enum_librarytab_genres),
    AUDIOBOOKS(R.string.library_audiobooks),
    RADIOS(R.string.nav_radios);

    /** La page a un tri réglable dans la feuille. */
    val sortable: Boolean get() = this == SONGS || this == ALBUMS || this == ARTISTS

    /** La page s'affiche en liste ou en grille. */
    val hasLayout: Boolean get() = this == ALBUMS || this == ARTISTS

    companion object {
        /**
         * Puce mémorisée ([key], clé `library_last_chip`) ; avant tout choix, l'onglet par défaut
         * des Réglages. Choisir cet onglet dans les Réglages réécrit la clé (voir
         * `SettingsRepository.applyDefaultTab`).
         */
        fun restore(key: String?, defaultTab: LibraryTab): LibraryChip =
            entries.firstOrNull { it.name == key } ?: fromTab(defaultTab)

        fun fromTab(tab: LibraryTab): LibraryChip = valueOf(tab.libraryChipKey)
    }
}

/** Un livre audio : un dossier déclaré, ses chapitres dans l'ordre des pistes. */
@Immutable
data class LibraryBook(
    val path: String,
    val name: String,
    val chapters: List<Song>,
    val durationMs: Long,
    val progress: BookProgress? = null,
)

/** Un épisode de podcast et où l'on en est. */
@Immutable
data class PodcastEpisode(
    val song: Song,
    val state: EpisodeState = EpisodeState.NEW,
    val remainingMs: Long = 0L,
)

/**
 * Tout ce que la Bibliothèque affiche, déjà prêt et trié : l'écran ne lit ni ViewModel ni
 * réglages. La page des Radios garde son propre état (voir `RadiosRoute`).
 */
@Immutable
data class LibraryState(
    val chip: LibraryChip = LibraryChip.SONGS,
    /** Premier scan pas encore terminé : squelettes plutôt qu'un faux « vide ». */
    val isLoading: Boolean = false,
    /** Synchronisation MediaStore pendant que le cache est affiché. */
    val isRefreshing: Boolean = false,
    val grid: Boolean = true,
    val quickPlaylist: Boolean = true,
    val albumColumns: Int = 2,
    val currentSongId: Long? = null,
    val isPlaying: Boolean = false,
    val favoriteIds: Set<Long> = emptySet(),
    val songs: List<Song> = emptyList(),
    val songSort: SongSort = SongSort.TITLE,
    val songSortDescending: Boolean = false,
    val albums: List<Album> = emptyList(),
    val albumSort: AlbumSort = AlbumSort.TITLE,
    val albumSortDescending: Boolean = false,
    val artists: List<Artist> = emptyList(),
    val artistSort: ArtistSort = ArtistSort.NAME,
    val artistSortDescending: Boolean = false,
    val genres: List<Genre> = emptyList(),
    /** Racine de l'arbre des dossiers, `null` sans dossier. */
    val folders: FolderNode? = null,
    val playlists: List<Playlist> = emptyList(),
    val favorites: List<Song> = emptyList(),
    val rulePlaylists: List<RulePlaylist> = emptyList(),
    val smartPlaylists: List<SmartPlaylist> = emptyList(),
    val books: List<LibraryBook> = emptyList(),
    val hasAudiobookFolders: Boolean = false,
    val podcasts: List<PodcastEpisode> = emptyList(),
)

@Immutable
data class LibraryActions(
    val onChip: (LibraryChip) -> Unit = {},
    val onSongSort: (SongSort, Boolean) -> Unit = { _, _ -> },
    val onAlbumSort: (AlbumSort, Boolean) -> Unit = { _, _ -> },
    val onArtistSort: (ArtistSort, Boolean) -> Unit = { _, _ -> },
    val onGridChange: (Boolean) -> Unit = {},
    val onRescan: () -> Unit = {},
    // Lecture
    val onPlay: (List<Song>) -> Unit = {},
    /** Lance [Song] dans la file [List]. */
    val onPlaySong: (Song, List<Song>) -> Unit = { _, _ -> },
    val onShuffle: (List<Song>) -> Unit = {},
    val onShuffleAlbums: (List<Album>) -> Unit = {},
    val onSongMenu: (Song) -> Unit = {},
    // Sélection multiple
    val onPlayNext: (List<Song>) -> Unit = {},
    val onAddToQueue: (List<Song>) -> Unit = {},
    val onAddToPlaylist: (List<Song>) -> Unit = {},
    val onBulkEdit: (List<Song>) -> Unit = {},
    val onQuickAdd: (Song) -> Unit = { onAddToPlaylist(listOf(it)) },
    val onToggleFavorites: (List<Song>) -> Unit = {},
    val onDeleteSongs: (List<Song>) -> Unit = {},
    // Navigation
    val onOpenAlbum: (Long) -> Unit = {},
    val onOpenArtist: (String) -> Unit = {},
    val onOpenGenre: (String) -> Unit = {},
    val onPlayBook: (LibraryBook) -> Unit = {},
    val onOpenFolder: (String) -> Unit = {},
    val onOpenPlaylist: (Long) -> Unit = {},
    val onOpenSmartPlaylist: (SmartPlaylistId) -> Unit = {},
    val onOpenRulePlaylist: (Long) -> Unit = {},
    val onCreateRulePlaylist: () -> Unit = {},
    val onEditRulePlaylist: (Long) -> Unit = {},
    val onDescribePlaylist: () -> Unit = {},
    // Playlists
    val onPlayFavorites: () -> Unit = {},
    val onCreatePlaylist: (String) -> Unit = {},
    val onRenamePlaylist: (Playlist, String) -> Unit = { _, _ -> },
    val onDeletePlaylist: (Playlist) -> Unit = {},
    val onDeleteRulePlaylist: (RulePlaylist) -> Unit = {},
    val onImportPlaylist: () -> Unit = {},
    val onExportPlaylist: (Playlist) -> Unit = {},
    // Livres audio
    val onFindMoves: (() -> Unit)? = null,
    val onSeries: (() -> Unit)? = null,
    val onManageAudiobookFolders: () -> Unit = {},
)

/** Repères de test. */
internal const val LIBRARY_GRID_TAG = "library-grid"
internal const val LIBRARY_LIST_TAG = "library-list"
