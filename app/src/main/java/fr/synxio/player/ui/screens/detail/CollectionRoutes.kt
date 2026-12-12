package fr.synxio.player.ui.screens.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.viewmodel.AppViewModel

/**
 * Genre. La bibliothèque est observée : après une restauration de processus ou une édition de
 * tags, l'écran se remplit ou se met à jour au lieu de rester sur un instantané vide.
 */
@Composable
fun GenreDetailRoute(viewModel: AppViewModel, genreName: String, nav: DetailNav) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val genre = remember(library, genreName) { viewModel.genreByName(genreName) }
    val songs = genre?.songs.orEmpty()
    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            status = statusOf(found = genre != null, scanned = library.hasScanned),
            title = genreName,
            subtitle = stringResource(R.string.home_detail_genre),
            meta = songsMeta(songs),
            artwork = genre?.artworkUris,
            songs = songs,
            missingTitle = stringResource(R.string.library_detail_empty_title),
            missingMessage = stringResource(R.string.library_detail_empty_subtitle),
        ),
    )
}

/**
 * Dossier. Un dossier de livre audio est un livre : numéros de chapitre, où en est l'écoute sous
 * l'en-tête, et Lecture devient « Reprendre » (au chapitre en cours) ; « Plus » propose de
 * marquer le livre lu ou non lu.
 */
@Composable
fun FolderDetailRoute(viewModel: AppViewModel, folderPath: String, nav: DetailNav) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val bookProgress by viewModel.bookProgress.collectAsStateWithLifecycle()
    val folder = remember(library, folderPath) { viewModel.folderByPath(folderPath) }
    val songs = folder?.songs.orEmpty()
    val isBook = songs.isNotEmpty() && songs.all { it.isAudiobook }
    val progress = if (isBook) bookProgress[folderPath] else null
    val resumable = progress != null && progress.started && !progress.finished
    val finished = progress?.finished == true
    val name = folder?.name ?: stringResource(R.string.home_detail_folder)
    val bookLabel = folder?.name ?: stringResource(R.string.home_detail_book_fallback)

    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            status = statusOf(found = folder != null, scanned = library.hasScanned),
            title = name,
            subtitle = folderPath,
            meta = songsMeta(songs, if (isBook) stringResource(R.string.home_label_audiobook) else null),
            artwork = songs.firstOrNull()?.artworkUri,
            songs = songs,
            showTrackNumbers = isBook,
            playLabel = if (resumable) stringResource(R.string.home_action_resume) else null,
            missingTitle = stringResource(R.string.library_detail_empty_title),
            missingMessage = stringResource(R.string.library_detail_empty_subtitle),
        ),
        extraOptions = if (!isBook) emptyList() else listOf(
            DetailOption(
                if (finished) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
                stringResource(if (finished) R.string.home_book_mark_unplayed else R.string.home_book_mark_played),
            ) { viewModel.setPlayed(songs, played = !finished, label = bookLabel) },
        ),
        onPlay = if (isBook) ({ viewModel.resumeBook(songs) }) else null,
        headerExtras = { if (isBook) BookHeaderExtras(viewModel, songs, progress) },
    )
}

/**
 * Sélection « Pour toi ». L'identifiant vient de l'URL : une valeur inconnue (raccourci obsolète,
 * lien restauré) affiche « introuvable » au lieu de faire planter la navigation.
 */
@Composable
fun SmartDetailRoute(viewModel: AppViewModel, smartId: String?, nav: DetailNav) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val id = remember(smartId) { SmartPlaylistId.entries.firstOrNull { it.name == smartId } }
    val smart = remember(smartPlaylists, id) { smartPlaylists.firstOrNull { it.id == id } }
    val songs = smart?.songs.orEmpty()
    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            status = statusOf(found = smart != null, scanned = library.hasScanned),
            title = smart?.title?.resolve() ?: stringResource(R.string.home_smart_fallback_title),
            subtitle = smart?.description?.resolve() ?: stringResource(R.string.home_smart_fallback_subtitle),
            meta = songsMeta(songs),
            artwork = smart?.artworkUris,
            songs = songs,
            missingTitle = stringResource(R.string.library_detail_empty_title),
            missingMessage = stringResource(R.string.library_detail_empty_subtitle),
        ),
    )
}

/** Premier scan pas fini : squelette ; ensuite, introuvable ou prêt. */
internal fun statusOf(found: Boolean, scanned: Boolean): DetailStatus = when {
    found -> DetailStatus.READY
    !scanned -> DetailStatus.LOADING
    else -> DetailStatus.MISSING
}
