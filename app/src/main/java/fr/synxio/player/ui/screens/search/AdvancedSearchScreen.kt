package fr.synxio.player.ui.screens.search

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Recherche avancée : un filtre plein texte sur toute la bibliothèque, en liste plate. À la
 * différence de l'onglet Recherche, elle ne regroupe pas : on vient ici constituer une file à
 * partir de tout ce qui correspond, d'où « Tout lire » et « Aléatoire » au-dessus des résultats.
 * Le titre et le retour viennent du cadre de navigation.
 */
@Composable
fun AdvancedSearchScreen(
    state: AdvancedSearchState,
    actions: AdvancedSearchActions,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) { if (state.query.isBlank()) focusRequester.requestFocus() }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) keyboard?.hide() }
    }

    Column(modifier.fillMaxSize()) {
        SearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(R.string.home_advanced_placeholder),
            label = stringResource(R.string.home_search_field_description),
            clearLabel = stringResource(R.string.home_search_clear),
            onSearch = {
                keyboard?.hide()
                focusManager.clearFocus()
            },
            focusRequester = focusRequester,
            modifier = Modifier.padding(vertical = Space.s),
        )
        val body = Modifier.weight(1f).fillMaxWidth()
        when {
            state.isLoading -> LoadingList(body)
            state.libraryEmpty -> EmptyState(
                title = stringResource(R.string.home_advanced_empty_title),
                message = stringResource(R.string.home_advanced_empty_subtitle),
                actionLabel = stringResource(R.string.home_action_rescan),
                onAction = actions.onRescan,
                modifier = body,
            )
            state.songs.isEmpty() -> EmptyState(
                title = stringResource(R.string.home_search_none_title),
                message = stringResource(R.string.home_advanced_none_subtitle, state.query),
                icon = Icons.Rounded.SearchOff,
                modifier = body,
            )
            else -> LazyColumn(body, state = listState, contentPadding = PaddingValues(bottom = Space.xxl)) {
                item(key = "summary", contentType = "summary") { ResultSummary(state, actions) }
                itemsIndexed(state.songs, key = { _, song -> song.id }, contentType = { _, _ -> "song" }) { index, song ->
                    TrackRow(
                        title = song.title,
                        subtitle = song.displayArtist,
                        artworkModel = song.artworkUri,
                        isCurrent = state.currentSongId == song.id,
                        onClick = { actions.onPlaySong(index) },
                        onLongClick = { actions.onSongMenu(song) },
                        trailing = {
                            IconAction(
                                Icons.Rounded.MoreVert,
                                stringResource(R.string.lists_options_for, song.title),
                                { actions.onSongMenu(song) },
                            )
                        },
                    )
                }
            }
        }
    }
}

/** Nombre de correspondances, puis les deux façons de tout écouter. */
@Composable
private fun ResultSummary(state: AdvancedSearchState, actions: AdvancedSearchActions) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)) {
        Text(
            stringResource(
                if (state.query.isBlank()) R.string.home_advanced_count_all else R.string.home_advanced_count_matches,
                songsCount(state.songs.size),
            ),
            style = CalmTheme.type.caption.tabular(),
            color = CalmTheme.colors.inkMuted,
        )
        Row(
            Modifier.fillMaxWidth().padding(top = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            PrimaryButton(stringResource(R.string.home_action_play_all), actions.onPlayAll, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow)
            SecondaryButton(stringResource(R.string.design_shuffle), actions.onShuffle, Modifier.weight(1f), icon = Icons.Rounded.Shuffle)
        }
    }
}
