package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.Space

/** Page Genres : un genre par ligne, qui ouvre son écran. */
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
        else -> LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
            items(state.genres, key = { it.name }) { genre ->
                TrackRow(
                    title = genre.name,
                    subtitle = songsCount(genre.songCount),
                    artworkModel = genre.artworkUris.firstOrNull(),
                    onClick = { actions.onOpenGenre(genre.name) },
                )
            }
        }
    }
}
