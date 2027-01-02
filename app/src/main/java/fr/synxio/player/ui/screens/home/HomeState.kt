package fr.synxio.player.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import fr.synxio.player.R
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.DailyMix
import fr.synxio.player.data.model.Insights
import fr.synxio.player.data.model.Memory
import fr.synxio.player.data.model.Song

/** Livre audio entamé : ses chapitres dans l'ordre de lecture et où il en est. */
@Immutable
data class HomeBook(
    val path: String,
    val name: String,
    val progress: BookProgress,
    val chapters: List<Song>,
    val isPlaying: Boolean,
)

/**
 * Tout ce que l'Accueil affiche, déjà prêt : l'écran ne lit ni ViewModel ni horloge.
 * Une section sans contenu est simplement absente.
 */
@Immutable
data class HomeState(
    val listeningShortcuts: List<fr.synxio.player.data.model.ListeningShortcut> = emptyList(),
    val hasMusic: Boolean = false,
    val homeLayout: String = "",
    val shortcuts: List<HomeShortcut> = emptyList(),
    val homePins: Set<String> = emptySet(),
    val playlists: List<fr.synxio.player.data.model.Playlist> = emptyList(),
    val albums: List<fr.synxio.player.data.model.Album> = emptyList(),
    val artists: List<fr.synxio.player.data.model.Artist> = emptyList(),
    val isLoading: Boolean = false,
    /** Bibliothèque scannée mais vide : l'écran propose de rescanner. */
    val isEmpty: Boolean = false,
    @StringRes val greetingRes: Int = R.string.home_greeting_morning,
    /** Titre en cours, sinon le dernier écouté : la carte « Reprendre ». */
    val resume: Song? = null,
    val currentSongId: Long? = null,
    val isPlaying: Boolean = false,
    val book: HomeBook? = null,
    /** Flow du jour (si assez de titres aimés analysés). */
    val flow: DailyMix? = null,
    /** Carte « Course » : podomètre présent et une course déjà lancée. */
    val showRun: Boolean = false,
    /** Mixs du jour, Flow exclu. */
    val mixes: List<DailyMix> = emptyList(),
    val memories: List<Memory> = emptyList(),
    val recentlyAdded: List<Song> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val insights: Insights? = null,
) {
    /** Pochette de l'environnement de l'en-tête : celle de « Reprendre ». */
    val ambienceArtwork: Any? get() = resume?.artworkUri
}

@Immutable
data class HomeActions(
    val onSessions: (() -> Unit)? = null,
    val onProfiles: (() -> Unit)? = null,
    val onShortcut: (fr.synxio.player.data.model.ListeningShortcut) -> Unit = {},
    val onEditHome: (() -> Unit)? = null,
    val onSaveHome: ((String, Set<String>) -> Unit)? = null,
    val onPlayRadio: (fr.synxio.player.data.model.RadioStation) -> Unit = {},
    val onCreatePlaylist: (String) -> Unit = {},
    val onSearch: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onOpenAlbum: (Long) -> Unit = {},
    val onOpenArtist: (String) -> Unit = {},
    val onOpenPlaylist: (Long) -> Unit = {},
    val onRescan: () -> Unit = {},
    /** Lance [Song] dans la file [List]. */
    val onPlay: (Song, List<Song>) -> Unit = { _, _ -> },
    val onTogglePlayPause: () -> Unit = {},
    val onOpenPlayer: () -> Unit = {},
    val onResumeBook: (HomeBook) -> Unit = {},
    val onOpenBook: (String) -> Unit = {},
    val onPlayMix: (DailyMix) -> Unit = {},
    val onPlayMemory: (Memory) -> Unit = {},
    /** Appui long sur un souvenir : le garder comme playlist. */
    val onSaveMemory: (Memory) -> Unit = {},
    val onSeeRecents: () -> Unit = {},
    val onOpenStats: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onOpenRun: () -> Unit = {},
    val onDescribePlaylist: () -> Unit = {},
)

/** Carte « Course » : seulement si l'appareil a un podomètre et qu'une course a déjà été lancée. */
internal fun showRunCard(hasStepDetector: Boolean, runDone: Boolean): Boolean =
    hasStepDetector && runDone

/** Repère de test du bouton lecture de la carte « livre audio ». */
internal const val HOME_BOOK_PLAY_TAG = "home-book-play"
