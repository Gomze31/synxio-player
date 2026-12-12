package fr.synxio.player.ui.screens.library

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.media.StorageTreePaths
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.MenuRow
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/**
 * Dossiers de livres audio : liste des dossiers retenus (retirer ne supprime aucun fichier, ils
 * retournent dans la bibliothèque musicale) et ajout par le sélecteur système. Un choix refusé
 * (stockage non local, doublon) est expliqué en ligne.
 */
@Composable
fun ManageAudiobookFoldersSheet(
    folders: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = CalmTheme.colors
    var pickError by remember { mutableStateOf<String?>(null) }
    val errorNotLocal = stringResource(R.string.library_audiobooks_error_not_local)
    val errorDuplicate = stringResource(R.string.library_audiobooks_error_duplicate)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        val path = StorageTreePaths.pathOf(uri.authority, documentId)
        pickError = when {
            path == null -> errorNotLocal
            path in folders -> errorDuplicate
            else -> {
                onAdd(path)
                null
            }
        }
    }

    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.library_audiobooks_folders_title)) {
        Text(
            stringResource(R.string.library_audiobooks_folders_body),
            style = CalmTheme.type.body,
            color = c.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.xs),
        )
        if (folders.isEmpty()) {
            Text(
                stringResource(R.string.library_audiobooks_folders_none),
                style = CalmTheme.type.caption,
                color = c.inkMuted,
                modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
            )
        } else {
            LazyColumn(Modifier.heightIn(max = 240.dp)) {
                items(folders, key = { it }) { folder ->
                    Row(
                        Modifier.animateItem().fillMaxWidth().padding(start = Space.screen, end = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.m),
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = c.inkMuted)
                        Text(
                            folder,
                            style = CalmTheme.type.body,
                            color = c.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        CalmTextButton(stringResource(R.string.library_action_remove), { onRemove(folder) })
                    }
                }
            }
        }
        MenuRow(Icons.Rounded.CreateNewFolder, stringResource(R.string.library_audiobooks_add_folder)) { launcher.launch(null) }
        pickError?.let { error ->
            Text(
                error,
                style = CalmTheme.type.caption,
                color = c.danger,
                modifier = Modifier
                    .padding(horizontal = Space.screen, vertical = Space.xs)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        SheetButtons { CalmTextButton(stringResource(R.string.common_action_close), onDismiss) }
    }
}
