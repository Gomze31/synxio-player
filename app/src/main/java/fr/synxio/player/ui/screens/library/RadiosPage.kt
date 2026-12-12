package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.ErrorState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Page Radios (puce de la Bibliothèque et route `radios`) : recherche dans l'annuaire,
 * catégories (dont Favoris et Ambiances), puis les stations. Sans état : tout vient de [state].
 */
@Composable
fun RadiosPage(state: RadiosState, actions: RadiosActions, modifier: Modifier = Modifier) {
    val local = state.category == RadioCategory.FAVORITES || state.category == RadioCategory.MOODS
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(end = Space.s), verticalAlignment = Alignment.CenterVertically) {
            RadioSearchField(state.query, actions.onQueryChange, Modifier.weight(1f))
            IconAction(
                Icons.Rounded.Refresh,
                stringResource(R.string.stats_radios_refresh),
                actions.onReload,
                enabled = (state.isSearching || !local) && !state.isLoading,
            )
        }
        ChipRow(Modifier.padding(vertical = Space.s).selectableGroup()) {
            RadioCategory.entries.forEach { category ->
                // Pendant une recherche aucune catégorie n'est active : elle porte sur tout l'annuaire.
                CalmChip(
                    label = stringResource(category.labelRes),
                    selected = state.category == category && !state.isSearching,
                    onClick = { actions.onCategory(category) },
                )
            }
        }
        val content = Modifier.weight(1f).fillMaxWidth()
        when {
            state.category == RadioCategory.MOODS && !state.isSearching -> MoodsContent(state.moods, actions, content)
            state.isLoading && state.stations.isEmpty() -> LoadingList(content)
            state.hasError && state.stations.isEmpty() -> ErrorState(
                title = stringResource(R.string.stats_radios_error_title),
                message = stringResource(R.string.stats_radios_error_subtitle),
                onRetry = actions.onReload,
                modifier = content,
            )
            state.stations.isEmpty() && state.category == RadioCategory.FAVORITES && !state.isSearching -> EmptyState(
                title = stringResource(R.string.stats_radios_favorites_empty_title),
                message = stringResource(R.string.stats_radios_favorites_empty_subtitle),
                icon = Icons.Rounded.StarBorder,
                modifier = content,
            )
            state.stations.isEmpty() -> EmptyState(
                title = stringResource(R.string.stats_radios_empty_title),
                message = if (state.isSearching) {
                    stringResource(R.string.stats_radios_empty_search, state.query.trim())
                } else {
                    stringResource(R.string.stats_radios_empty_category)
                },
                icon = Icons.Rounded.SearchOff,
                modifier = content,
            )
            else -> StationList(state, actions, content)
        }
    }
}

@Composable
private fun StationList(state: RadiosState, actions: RadiosActions, modifier: Modifier) {
    val refreshing = stringResource(R.string.stats_radios_refreshing)
    Box(modifier) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxl)) {
            items(state.stations, key = { it.stationUuid }, contentType = { "station" }) { station ->
                StationRow(
                    station = station,
                    isCurrent = state.currentTitle == station.name,
                    isFavorite = station.stationUuid in state.favoriteIds,
                    onPlay = { actions.onPlay(station) },
                    onToggleFavorite = { actions.onToggleFavorite(station) },
                )
            }
        }
        // Rechargement avec une liste déjà affichée : un fil en haut plutôt que d'effacer.
        if (state.isLoading) {
            LinearProgressIndicator(
                color = CalmTheme.colors.accent,
                trackColor = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .padding(horizontal = Space.screen)
                    .align(Alignment.TopCenter)
                    .semantics { contentDescription = refreshing },
            )
        }
    }
}

@Composable
private fun StationRow(
    station: RadioStation,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val details = listOfNotNull(
        station.codec.takeIf { it.isNotBlank() }?.uppercase(),
        station.bitrate.takeIf { it > 0 }?.let { "$it kbps" },
        station.country.takeIf { it.isNotBlank() },
    ).joinToString(" · ").ifBlank { stringResource(R.string.stats_radios_live_stream) }
    TrackRow(
        title = station.name,
        subtitle = details,
        artworkModel = station.favicon.takeIf { it.isNotBlank() },
        isCurrent = isCurrent,
        onClick = onPlay,
        trailing = {
            IconAction(
                if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                stringResource(if (isFavorite) R.string.favorite_action_remove else R.string.favorite_action_add),
                onToggleFavorite,
                tint = if (isFavorite) CalmTheme.colors.accent else CalmTheme.colors.inkMuted,
            )
        },
    )
}

/** Champ de recherche de l'annuaire radio. */
@Composable
private fun RadioSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier) {
    val c = CalmTheme.colors
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.padding(start = Space.screen, end = Space.xs),
        placeholder = {
            Text(stringResource(R.string.stats_radios_search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = c.inkMuted) },
        trailingIcon = if (query.isNotEmpty()) {
            { IconAction(Icons.Rounded.Close, stringResource(R.string.stats_radios_search_clear), { onQueryChange("") }) }
        } else null,
        singleLine = true,
        textStyle = CalmTheme.type.body,
        shape = RoundedCornerShape(Radii.small),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.hairline,
            cursorColor = c.accent,
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedPlaceholderColor = c.inkFaint,
            unfocusedPlaceholderColor = c.inkFaint,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {
            keyboard?.hide()
            focus.clearFocus()
        }),
    )
}
