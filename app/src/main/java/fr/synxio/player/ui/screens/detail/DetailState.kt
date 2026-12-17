package fr.synxio.player.ui.screens.detail

import androidx.compose.ui.graphics.vector.ImageVector
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.Song

/** Où en est l'écran : premier scan en cours, élément introuvable, ou contenu prêt. */
enum class DetailStatus { LOADING, MISSING, READY }

/**
 * Données d'un écran de détail (album, artiste, genre, dossier, playlist, sélection, playlist à
 * règles), toutes déjà résolues en texte par la route. [artwork] : une pochette, ou une liste
 * pour une mosaïque. [songsTitle] titre la liste principale quand d'autres sections suivent
 * (artiste : récents, albums, apparitions) ; [queue] remplace alors [songs] pour la lecture.
 */
data class DetailState(
    val status: DetailStatus = DetailStatus.READY,
    val title: String = "",
    val subtitle: String? = null,
    val meta: String? = null,
    val artwork: Any? = null,
    val songs: List<Song> = emptyList(),
    val currentSongId: Long? = null,
    val showTrackNumbers: Boolean = false,
    val playLabel: String? = null,
    val subtitleClickLabel: String? = null,
    val missingTitle: String = "",
    val missingMessage: String = "",
    val songsTitle: String? = null,
    val albums: List<Album> = emptyList(),
    val albumsTitle: String? = null,
    val featured: List<Song> = emptyList(),
    val featuredTitle: String? = null,
    val queue: List<Song>? = null,
    val emptyMessage: String? = null,
) {
    /**
     * Ce que Lecture, Aléatoire, la file et un toucher dans la liste principale jouent : [queue]
     * quand l'écran n'en montre qu'une partie (artiste : les récents), sinon [songs].
     */
    val playQueue: List<Song> get() = queue ?: songs

    /** Lecture et Aléatoire n'ont de sens qu'avec au moins un titre à jouer. */
    val canPlay: Boolean get() = playQueue.isNotEmpty()
}

/** Une action de la feuille « Plus » (file, playlist, renommer, supprimer…). */
class DetailOption(
    val icon: ImageVector,
    val label: String,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Gestes de l'écran. [onPlaySong] reçoit le titre et la liste dont il fait partie (la file à
 * jouer). [options] alimente la feuille « Plus » de l'en-tête.
 */
data class DetailActions(
    val onBack: () -> Unit = {},
    val onPlay: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlaySong: (Song, List<Song>) -> Unit = { _, _ -> },
    val onSongMenu: (Song) -> Unit = {},
    val onSubtitleClick: (() -> Unit)? = null,
    val onOpenAlbum: (Long) -> Unit = {},
    val options: List<DetailOption> = emptyList(),
)

/** Associe à chaque titre une clé unique, même quand il apparaît plusieurs fois (playlist). */
internal fun List<Song>.withOccurrenceKeys(prefix: String): List<Pair<String, Song>> {
    val seen = HashMap<Long, Int>()
    return map { song ->
        val n = seen.merge(song.id, 1, Int::plus) ?: 1
        "$prefix${song.id}#$n" to song
    }
}
