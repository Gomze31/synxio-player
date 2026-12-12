package fr.synxio.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Réorganisation d'une liste de titres (playlist) par glisser-déposer.
 *
 * Chaque déplacement est enregistré au lâcher du doigt : fermer la feuille n'a rien d'autre à
 * valider, « Terminé » ne fait que la refermer. La ligne saisie se lit par le ton de la surface
 * (`surfaceSunken`) et sa poignée passe en `ink`. Pour TalkBack, qui ne sait pas faire glisser,
 * chaque ligne propose aussi « Monter » et « Descendre ».
 */
@Composable
fun ReorderSongsSheet(
    title: String,
    songs: List<Song>,
    onMove: (from: Int, to: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    // « id#occurrence » : un même titre peut figurer deux fois dans une playlist.
    val keyed = remember(songs) {
        val seen = HashMap<Long, Int>()
        songs.map { song ->
            val n = seen.getOrDefault(song.id, 0)
            seen[song.id] = n + 1
            "${song.id}#$n" to song
        }
    }
    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState, keyed, keyOf = { it.first }, onCommit = onMove)
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.medium)
    val moveUpLabel = stringResource(R.string.reorder_move_up)
    val moveDownLabel = stringResource(R.string.reorder_move_down)

    CalmSheet(onDismiss = onDismiss, title = title) {
        Text(
            stringResource(R.string.reorder_hint),
            style = CalmTheme.type.caption,
            color = c.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.heightIn(max = 520.dp),
            contentPadding = PaddingValues(horizontal = Space.s, vertical = Space.s),
        ) {
            itemsIndexed(reorder.items, key = { _, it -> it.first }) { index, (key, song) ->
                val dragged = reorder.draggingKey == key
                val last = reorder.items.lastIndex
                Row(
                    modifier = Modifier
                        .then(if (dragged) Modifier else Modifier.animateItem())
                        .reorderItem(reorder, key)
                        .fillMaxWidth()
                        .clip(shape)
                        .then(if (dragged) Modifier.background(c.surfaceSunken) else Modifier)
                        .semantics {
                            // Alternative au glisser pour le lecteur d'écran.
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction(moveUpLabel) { onMove(index, index - 1); true })
                                if (index < last) add(CustomAccessibilityAction(moveDownLabel) { onMove(index, index + 1); true })
                            }
                        }
                        .padding(vertical = Space.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    Text(
                        "${index + 1}",
                        style = CalmTheme.type.caption.tabular(),
                        color = c.inkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(Space.xxl),
                    )
                    Artwork(song.artworkUri, 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text(song.title, style = CalmTheme.type.body, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.displayArtist, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier.size(Space.touchTarget).reorderHandle(reorder, key),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = stringResource(R.string.reorder_move_song, song.title),
                            tint = if (dragged) c.ink else c.inkMuted,
                        )
                    }
                }
            }
        }
        SheetButtons { PrimaryButton(stringResource(R.string.common_action_done), onDismiss) }
    }
}
