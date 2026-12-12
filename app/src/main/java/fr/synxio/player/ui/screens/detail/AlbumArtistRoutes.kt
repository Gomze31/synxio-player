package fr.synxio.player.ui.screens.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.ui.text.albumsCount
import fr.synxio.player.ui.viewmodel.AppViewModel

/**
 * Album : numéros de piste, artiste touchable sous le titre, et dans « Plus » la récupération
 * d'infos (désactivée pendant une récupération manuelle) et l'accès à l'artiste.
 */
@Composable
fun AlbumDetailRoute(viewModel: AppViewModel, albumId: Long?, nav: DetailNav) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val metadataProgress by viewModel.metadataProgress.collectAsStateWithLifecycle()
    // Une récupération d'infos peut renommer l'album, donc changer son identifiant : on le
    // retrouve alors par ses titres, pour ne pas afficher « Album introuvable » à l'écran même
    // où l'on vient de le corriger.
    var knownSongIds by remember(albumId) { mutableStateOf<Set<Long>>(emptySet()) }
    val album = remember(albumId, library) {
        albumId?.let { viewModel.albumById(it) }
            ?: knownSongIds.takeIf { it.isNotEmpty() }?.let { ids ->
                library.albums.maxByOrNull { candidate -> candidate.songs.count { it.id in ids } }
                    ?.takeIf { candidate -> candidate.songs.any { it.id in ids } }
            }
    }
    LaunchedEffect(album) { album?.let { knownSongIds = it.songs.mapTo(HashSet()) { song -> song.id } } }

    if (album == null) {
        DetailHost(
            viewModel, nav,
            DetailState(
                status = if (!library.hasScanned && albumId != null) DetailStatus.LOADING else DetailStatus.MISSING,
                title = stringResource(R.string.song_sheet_detail_album),
                missingTitle = stringResource(R.string.library_album_missing_title),
                missingMessage = stringResource(R.string.library_detail_missing_subtitle),
            ),
        )
        return
    }

    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            title = album.title,
            subtitle = album.artist,
            subtitleClickLabel = stringResource(R.string.library_album_see_artist),
            meta = songsMeta(album.songs, album.year.takeIf { it > 0 }?.toString()),
            artwork = album.artworkUri,
            songs = album.songs,
            showTrackNumbers = true,
        ),
        extraOptions = listOf(
            DetailOption(Icons.Rounded.ImageSearch, stringResource(R.string.library_album_fetch_info), enabled = !metadataProgress.manual) {
                viewModel.refetchMetadata(album.songs, album.title)
            },
            DetailOption(Icons.Rounded.Person, stringResource(R.string.song_sheet_go_to_artist)) { nav.onOpenArtist(album.artist) },
        ),
        onSubtitleClick = { nav.onOpenArtist(album.artist) },
        songMenuAlbum = false,
    )
}

/**
 * Artiste : les cinq derniers titres ajoutés (Lecture et la file prennent tous ses titres),
 * ses albums en cartes, puis les titres d'autres artistes où il est invité.
 */
@Composable
fun ArtistDetailRoute(viewModel: AppViewModel, artistName: String, nav: DetailNav) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val artist = remember(artistName, library) { viewModel.artistByName(artistName) }

    if (artist == null) {
        DetailHost(
            viewModel, nav,
            DetailState(
                status = if (!library.hasScanned) DetailStatus.LOADING else DetailStatus.MISSING,
                title = artistName.ifBlank { stringResource(R.string.song_sheet_detail_artist) },
                missingTitle = stringResource(R.string.library_artist_missing_title),
                missingMessage = stringResource(R.string.library_detail_missing_subtitle),
            ),
        )
        return
    }

    val recent = remember(artist) { artist.songs.sortedByDescending { it.dateAddedSec }.take(5) }
    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            title = artist.name,
            meta = songsMeta(artist.songs, albumsCount(artist.albumCount)),
            artwork = artist.artworkUri,
            songs = recent,
            songsTitle = stringResource(R.string.library_artist_recent_title),
            albums = artist.albums,
            albumsTitle = stringResource(R.string.enum_librarytab_albums),
            featured = artist.featured,
            featuredTitle = stringResource(R.string.artist_featured_on),
        ),
        playSongs = artist.songs,
        // Un titre récent lance tout l'artiste à partir de lui ; une apparition, les apparitions.
        onPlaySong = { song, queue -> viewModel.playSong(song, if (queue === recent) artist.songs else queue) },
        songMenuArtist = false,
    )
}
