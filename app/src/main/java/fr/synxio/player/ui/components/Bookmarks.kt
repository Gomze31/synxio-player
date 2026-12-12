package fr.synxio.player.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import fr.synxio.player.R
import fr.synxio.player.data.db.BookmarkEntity
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.CalmTextField
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Longueur maximale d'une note de signet : une phrase, pas un résumé de chapitre. */
private const val NOTE_MAX_LENGTH = 200

/**
 * Pose d'un signet : l'endroit est déjà fixé ([place]) au moment du toucher, la note est
 * facultative. Valider sans rien écrire pose un signet sans note.
 */
@Composable
fun AddBookmarkDialog(place: String, onConfirm: (note: String) -> Unit, onDismiss: () -> Unit) {
    var note by rememberSaveable { mutableStateOf("") }
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.bookmarks_add_title)) {
        Text(
            place,
            style = CalmTheme.type.body.tabular(),
            color = CalmTheme.colors.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.xs),
        )
        CalmTextField(
            value = note,
            onValueChange = { note = it.take(NOTE_MAX_LENGTH) },
            label = stringResource(R.string.bookmarks_note_label),
            singleLine = false,
            maxLines = 3,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
            PrimaryButton(stringResource(R.string.bookmarks_add_confirm), { onConfirm(note) })
        }
    }
}

/** Un signet de la liste d'un livre : l'endroit, la note ; toucher y saute. Sans marge propre. */
@Composable
fun BookmarkRow(
    bookmark: BookmarkEntity,
    place: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CalmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Space.touchTarget)
            .clickable(onClickLabel = stringResource(R.string.bookmarks_open), role = Role.Button, onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = c.inkMuted)
        Column(Modifier.weight(1f).padding(vertical = Space.s)) {
            Text(place, style = CalmTheme.type.body.tabular(), color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (bookmark.note.isNotBlank()) {
                Text(bookmark.note, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        IconAction(Icons.Rounded.Close, stringResource(R.string.bookmarks_delete), onDelete, tint = c.inkMuted)
    }
}
