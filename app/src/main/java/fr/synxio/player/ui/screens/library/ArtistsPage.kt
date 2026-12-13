package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.MediaTile
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.text.albumsCount
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.Space

/** Colonnes de la grille d'artistes sur téléphone. */
private const val ARTIST_COLUMNS = 3

/** Largeur minimale d'une tuile d'artiste sur grand écran. */
private val ArtistMinCell = 132.dp

/** Page Artistes, en grille ou en liste. */
@Composable
internal fun ArtistsPage(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    val artists = state.artists
    val onPlay = { actions.onPlay(artists.flatMap { it.songs }) }
    val onShuffle = { actions.onShuffle(artists.flatMap { it.songs }) }
    when {
        state.isLoading -> LoadingList(modifier)
        artists.isEmpty() -> EmptyState(
            title = stringResource(R.string.library_artists_empty_title),
            message = stringResource(R.string.library_artists_empty_subtitle),
            icon = Icons.Rounded.Person,
            actionLabel = stringResource(R.string.library_action_rescan),
            onAction = actions.onRescan,
            modifier = modifier,
        )
        state.grid -> {
            val cells = if (LocalSynxioLayout.current.isWide) GridCells.Adaptive(ArtistMinCell) else GridCells.Fixed(ARTIST_COLUMNS)
            LibraryGrid(cells, artists.size, onPlay, onShuffle, modifier) {
                items(artists, key = { it.name }, contentType = { "artist" }) { artist ->
                    MediaTile(
                        artist.name,
                        albumsCount(artist.albumCount),
                        { actions.onOpenArtist(artist.name) },
                        artworkModel = artist.artworkUri,
                        circle = true,
                    )
                }
            }
        }
        else -> LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
            playShuffleItem(artists.size, onPlay, onShuffle)
            items(artists, key = { it.name }, contentType = { "artist" }) { artist ->
                TrackRow(
                    title = artist.name,
                    subtitle = "${albumsCount(artist.albumCount)} · ${songsCount(artist.songCount)}",
                    artworkModel = artist.artworkUri,
                    onClick = { actions.onOpenArtist(artist.name) },
                )
            }
        }
    }
}
