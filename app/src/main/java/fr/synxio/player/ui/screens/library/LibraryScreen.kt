package fr.synxio.player.ui.screens.library

import fr.synxio.player.ui.text.labelRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.DestinationHeader
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.design.NameSheet

/**
 * Bibliothèque Calme : un en-tête (tri et affichage, « + » nouvelle playlist), la rangée de
 * puces, puis la page de la puce choisie. Sans état métier : tout vient de [state] ; la page
 * Radios, qui interroge le réseau, est fournie par [radiosContent].
 */
@Composable
fun LibraryScreen(
    state: LibraryState,
    actions: LibraryActions,
    modifier: Modifier = Modifier,
    radiosContent: @Composable () -> Unit = {},
) {
    var jump by rememberSaveable(state.chip) { mutableStateOf(false) }
    var showSort by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        DestinationHeader(stringResource(R.string.library_header_title)) {
            actions.onFindMoves?.let { open ->
                IconAction(Icons.Rounded.Folder, stringResource(R.string.move_title), open)
            }
            IconAction(Icons.Rounded.Add, stringResource(R.string.playlist_sheet_new_title), { creating = true })
        }
        LibraryChips(state.chip, actions.onChip)
        if (state.chip.sortable || state.chip.hasLayout) androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.xs),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            val order = when (state.chip) {
                LibraryChip.SONGS -> state.songSort.labelRes()
                LibraryChip.ALBUMS -> state.albumSort.labelRes()
                LibraryChip.ARTISTS -> state.artistSort.labelRes()
                else -> null
            }
            if (order != null) androidx.compose.material3.Text(
                stringResource(order), Modifier.weight(1f), style = CalmTheme.type.label, color = CalmTheme.colors.inkMuted)
            else androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            if (state.chip == LibraryChip.SONGS && state.songs.isNotEmpty() && !state.isLoading) {
                IconAction(Icons.Rounded.Search, stringResource(R.string.aurora_jump), { jump = true })
            }
            if (state.chip.hasLayout) {
                IconAction(
                    if (state.grid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    stringResource(if (state.grid) R.string.library_view_list else R.string.library_view_grid),
                    { actions.onGridChange(!state.grid) },
                )
            }
            if (state.chip.sortable) {
                IconAction(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.library_sort_change), { showSort = true })
            }
        }
        if (state.isRefreshing) SyncBar()
        val page = Modifier.weight(1f).fillMaxWidth()
        when (state.chip) {
            LibraryChip.PLAYLISTS -> PlaylistsPage(state, actions, page)
            LibraryChip.ALBUMS -> AlbumsPage(state, actions, page)
            LibraryChip.ARTISTS -> ArtistsPage(state, actions, page)
            LibraryChip.SONGS -> SongsPage(state, actions, page, jump) { jump = false }
            LibraryChip.FOLDERS -> FoldersPage(state, actions, page)
            LibraryChip.GENRES -> GenresPage(state, actions, page)
            LibraryChip.AUDIOBOOKS -> AudiobooksPage(state, actions, page)
            LibraryChip.RADIOS -> Box(page) { radiosContent() }
        }
    }

    if (showSort && state.chip.sortable) {
        LibrarySortSheet(state, actions, onDismiss = { showSort = false })
    }
    if (creating) {
        NameSheet(
            title = stringResource(R.string.playlist_sheet_new_title),
            confirmLabel = stringResource(R.string.common_action_create),
            initialName = "",
            onDismiss = { creating = false },
            onConfirm = { name ->
                actions.onCreatePlaylist(name)
                creating = false
            },
        )
    }
}

/** Puces défilantes ; la puce mémorisée est ramenée à l'écran à l'ouverture. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryChips(selected: LibraryChip, onChip: (LibraryChip) -> Unit) {
    val haptics = fr.synxio.design.haptics.LocalSynxioHaptics.current
    ChipRow(Modifier.padding(vertical = Space.xs).selectableGroup()) {
        LibraryChip.entries.forEach { chip ->
            val requester = remember { BringIntoViewRequester() }
            val isSelected = chip == selected
            var measured by remember { mutableStateOf(false) }
            if (isSelected && measured) LaunchedEffect(chip) { requester.bringIntoView() }
            CalmChip(
                label = stringResource(chip.labelRes),
                selected = isSelected,
                onClick = {
                    if (!isSelected) haptics.tap()
                    onChip(chip)
                },
                modifier = Modifier.onSizeChanged { measured = it.width > 0 }.bringIntoViewRequester(requester),
            )
        }
    }
}

/** Fil discret : la bibliothèque se synchronise mais reste utilisable. */
@Composable
private fun SyncBar() {
    val description = stringResource(R.string.library_sync_description)
    LinearProgressIndicator(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen)
            .height(2.dp)
            .semantics { contentDescription = description },
        color = CalmTheme.colors.accent,
        trackColor = Color.Transparent,
    )
}
