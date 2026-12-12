package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Album
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.MediaTile
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.layout.albumMinCellDp
import fr.synxio.player.ui.theme.calm.Space

/**
 * Page Albums, en grille (colonnes du réglage « colonnes d'albums » ; grand écran : la grille
 * gagne des colonnes au lieu de grossir les pochettes) ou en liste.
 */
@Composable
internal fun AlbumsPage(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    val albums = state.albums
    val onPlay = { actions.onPlay(albums.flatMap { it.songs }) }
    // Albums : on mélange les albums, pas les titres.
    val onShuffle = { actions.onShuffleAlbums(albums) }
    when {
        state.isLoading -> LoadingList(modifier)
        albums.isEmpty() -> EmptyState(
            title = stringResource(R.string.library_albums_empty_title),
            message = stringResource(R.string.library_albums_empty_subtitle),
            icon = Icons.Rounded.Album,
            actionLabel = stringResource(R.string.library_action_rescan),
            onAction = actions.onRescan,
            modifier = modifier,
        )
        state.grid -> {
            val columns = state.albumColumns.coerceIn(2, 4)
            val cells = if (LocalSynxioLayout.current.isWide) GridCells.Adaptive(albumMinCellDp(columns).dp) else GridCells.Fixed(columns)
            LibraryGrid(cells, albums.size, onPlay, onShuffle, modifier) {
                items(albums, key = { it.id }, contentType = { "album" }) { album ->
                    MediaTile(album.title, album.artist, { actions.onOpenAlbum(album.id) }, artworkModel = album.artworkUri)
                }
            }
        }
        else -> LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
            playShuffleItem(albums.size, onPlay, onShuffle)
            items(albums, key = { it.id }, contentType = { "album" }) { album ->
                TrackRow(
                    title = album.title,
                    subtitle = albumSubtitle(album),
                    artworkModel = album.artworkUri,
                    onClick = { actions.onOpenAlbum(album.id) },
                )
            }
        }
    }
}

private fun albumSubtitle(album: Album): String =
    if (album.year > 0) "${album.artist} · ${album.year}" else album.artist
