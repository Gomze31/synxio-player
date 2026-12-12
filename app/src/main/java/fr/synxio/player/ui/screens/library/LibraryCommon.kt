package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.PaddingValues
import fr.synxio.player.R
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** « Lecture » (accent) et « Aléatoire » côte à côte, puis le nombre d'éléments. */
@Composable
internal fun PlayShuffleBar(
    count: Int,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.screen,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = Space.s)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            PrimaryButton(stringResource(R.string.library_action_play), onPlay, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow)
            SecondaryButton(stringResource(R.string.folders_shuffle), onShuffle, Modifier.weight(1f), icon = Icons.Rounded.Shuffle)
        }
        Text(
            pluralStringResource(R.plurals.library_items_count, count, count),
            style = CalmTheme.type.caption.tabular(),
            color = CalmTheme.colors.inkMuted,
            modifier = Modifier.padding(top = Space.s),
        )
    }
}

/** Bouton « Options de … » au bout d'une ligne. */
@Composable
internal fun OptionsButton(name: String, onClick: () -> Unit) {
    IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, name), onClick)
}

/** Barre lecture / aléatoire en tête d'une liste paresseuse. */
internal fun LazyListScope.playShuffleItem(count: Int, onPlay: () -> Unit, onShuffle: () -> Unit) {
    item(key = "play-shuffle", contentType = "toolbar") { PlayShuffleBar(count, onPlay, onShuffle) }
}

/**
 * Grille de la Bibliothèque (albums, artistes) : barre lecture / aléatoire sur toute la
 * largeur, puis les tuiles.
 */
@Composable
internal fun LibraryGrid(
    columns: GridCells,
    count: Int,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = columns,
        modifier = modifier.testTag(LIBRARY_GRID_TAG),
        contentPadding = PaddingValues(start = Space.screen, end = Space.screen, bottom = Space.xxl),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        item(key = "play-shuffle", span = { GridItemSpan(maxLineSpan) }, contentType = "toolbar") {
            PlayShuffleBar(count, onPlay, onShuffle, horizontalPadding = 0.dp)
        }
        content()
    }
}
