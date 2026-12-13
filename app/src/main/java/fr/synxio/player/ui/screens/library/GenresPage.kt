package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.ToneTile
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.Space

/** Largeur minimale d'une tuile de genre (deux colonnes sur téléphone). */
private val GenreMinCell = 156.dp

/** Page Genres : tuiles de couleur nommée en grille, chacune ouvre son genre. */
@Composable
internal fun GenresPage(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    when {
        state.isLoading -> LoadingList(modifier)
        state.genres.isEmpty() -> EmptyState(
            title = stringResource(R.string.library_genres_empty_title),
            message = stringResource(R.string.library_genres_empty_subtitle),
            icon = Icons.Rounded.Category,
            actionLabel = stringResource(R.string.library_action_rescan),
            onAction = actions.onRescan,
            modifier = modifier,
        )
        else -> LazyVerticalGrid(
            columns = GridCells.Adaptive(GenreMinCell),
            modifier = modifier.testTag(LIBRARY_GRID_TAG),
            contentPadding = PaddingValues(start = Space.screen, end = Space.screen, top = Space.s, bottom = Space.xxl),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            items(state.genres, key = { it.name }, contentType = { "genre" }) { genre ->
                ToneTile(
                    genre.name,
                    onClick = { actions.onOpenGenre(genre.name) },
                    subtitle = songsCount(genre.songCount),
                    height = 96.dp,
                )
            }
        }
    }
}
