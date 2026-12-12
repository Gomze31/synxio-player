package fr.synxio.player.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import fr.synxio.player.R
import fr.synxio.player.data.model.AlbumSort
import fr.synxio.player.data.model.ArtistSort
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.text.labelRes
import fr.synxio.player.ui.theme.calm.CalmTheme

/** Tri d'une page : ses critères, le critère choisi, le sens, et l'appel qui l'applique. */
private class SortModel(
    @StringRes val options: List<Int>,
    val selected: Int,
    val descending: Boolean,
    val apply: (index: Int, descending: Boolean) -> Unit,
)

private fun sortModel(state: LibraryState, actions: LibraryActions): SortModel? = when (state.chip) {
    LibraryChip.SONGS -> SortModel(
        SongSort.entries.map { it.labelRes() }, state.songSort.ordinal, state.songSortDescending,
    ) { i, d -> actions.onSongSort(SongSort.entries[i], d) }
    LibraryChip.ALBUMS -> SortModel(
        AlbumSort.entries.map { it.labelRes() }, state.albumSort.ordinal, state.albumSortDescending,
    ) { i, d -> actions.onAlbumSort(AlbumSort.entries[i], d) }
    LibraryChip.ARTISTS -> SortModel(
        ArtistSort.entries.map { it.labelRes() }, state.artistSort.ordinal, state.artistSortDescending,
    ) { i, d -> actions.onArtistSort(ArtistSort.entries[i], d) }
    else -> null
}

/**
 * Feuille « Trier et afficher » de la page courante : critère de tri, sens, et pour les albums
 * et artistes l'affichage en liste ou en grille. Chaque choix s'applique tout de suite.
 */
@Composable
internal fun LibrarySortSheet(state: LibraryState, actions: LibraryActions, onDismiss: () -> Unit) {
    val model = sortModel(state, actions) ?: return
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.library_sort_sheet_title)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            // Les bascules courtes d'abord : elles restent visibles sans défiler.
            SectionHeader(stringResource(R.string.library_sort_order_title))
            ChipRow(Modifier.selectableGroup()) {
                CalmChip(stringResource(R.string.library_sort_set_ascending), !model.descending, { model.apply(model.selected, false) })
                CalmChip(stringResource(R.string.library_sort_set_descending), model.descending, { model.apply(model.selected, true) })
            }
            if (state.chip.hasLayout) {
                SectionHeader(stringResource(R.string.library_view_title))
                ChipRow(Modifier.selectableGroup()) {
                    CalmChip(stringResource(R.string.library_view_list), !state.grid, { actions.onGridChange(false) })
                    CalmChip(stringResource(R.string.library_view_grid), state.grid, { actions.onGridChange(true) })
                }
            }
            SectionHeader(stringResource(R.string.library_rule_sort_by))
            Column(Modifier.selectableGroup()) {
                model.options.forEachIndexed { index, label ->
                    val isSelected = index == model.selected
                    SettingRow(
                        title = stringResource(label),
                        modifier = Modifier.semantics { selected = isSelected },
                        onClick = { model.apply(index, model.descending) },
                        trailing = if (isSelected) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = CalmTheme.colors.accent) }
                        } else null,
                    )
                }
            }
        }
    }
}
