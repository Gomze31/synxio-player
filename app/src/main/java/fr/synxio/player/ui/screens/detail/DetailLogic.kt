package fr.synxio.player.ui.screens.detail

import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.Song

/*
 * Décisions des routes de détail, sans Compose : testables à part.
 */

/**
 * Premier scan pas fini : squelette ; ensuite, introuvable ou prêt. [resolvable] faux (aucun
 * identifiant à chercher) : introuvable tout de suite, le scan n'y changera rien.
 */
internal fun statusOf(found: Boolean, scanned: Boolean, resolvable: Boolean = true): DetailStatus =
    when {
        found -> DetailStatus.READY
        !scanned && resolvable -> DetailStatus.LOADING
        else -> DetailStatus.MISSING
    }

/** Les [count] titres les plus récemment ajoutés d'un artiste, du plus récent au plus ancien. */
internal fun artistRecent(songs: List<Song>, count: Int = 5): List<Song> = songs.sortedByDescending { it.dateAddedSec }.take(count)

/** Un dossier est un livre audio quand il a des titres et qu'ils en sont tous. */
internal fun isBookFolder(songs: List<Song>): Boolean = songs.isNotEmpty() && songs.all { it.isAudiobook }

/** Lecture devient « Reprendre » : écoute commencée et pas finie. */
internal fun isResumable(progress: BookProgress?): Boolean = progress != null && progress.started && !progress.finished
