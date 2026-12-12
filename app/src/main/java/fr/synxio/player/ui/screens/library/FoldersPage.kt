package fr.synxio.player.ui.screens.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import fr.synxio.player.R
import fr.synxio.player.data.model.FolderNode
import fr.synxio.player.data.model.FolderTree
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/**
 * Page Dossiers : un arbre parcouru niveau par niveau. Une branche se déplie sur place, une
 * feuille s'ouvre ; « Retour » (bouton ou geste) remonte d'un cran.
 */
@Composable
internal fun FoldersPage(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    val root = state.folders
    when {
        state.isLoading -> LoadingList(modifier)
        root == null || (root.children.isEmpty() && root.songs.isEmpty()) -> EmptyState(
            title = stringResource(R.string.library_folders_empty_title),
            message = stringResource(R.string.library_folders_empty_subtitle),
            icon = Icons.Rounded.Folder,
            actionLabel = stringResource(R.string.library_action_rescan),
            onAction = actions.onRescan,
            modifier = modifier,
        )
        else -> FolderLevel(root, actions, modifier)
    }
}

@Composable
private fun FolderLevel(root: FolderNode, actions: LibraryActions, modifier: Modifier) {
    var currentPath by rememberSaveable { mutableStateOf<String?>(null) }
    val node = remember(root, currentPath) { currentPath?.let { FolderTree.find(root, it) } ?: root }
    val atRoot = node.path == root.path
    val goUp = { currentPath = FolderTree.parentOf(root, node.path)?.path?.takeIf { it != root.path } }
    BackHandler(enabled = !atRoot) { goUp() }

    LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
        if (!atRoot) {
            item(key = "up", contentType = "up") {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconAction(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.folders_up), goUp)
                    Text(
                        node.name,
                        style = CalmTheme.type.title,
                        color = CalmTheme.colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                }
            }
        }
        playShuffleItem(node.totalCount, { actions.onPlay(node.allSongs) }, { actions.onShuffle(node.allSongs) })
        if (node.songs.isNotEmpty()) {
            item(key = "direct", contentType = "folder") {
                NavRow(
                    icon = Icons.Rounded.Folder,
                    title = stringResource(R.string.folders_direct_songs),
                    subtitle = songsCount(node.songs.size),
                    onClick = { actions.onOpenFolder(node.path) },
                )
            }
        }
        items(node.children, key = { it.path }, contentType = { "folder" }) { child ->
            NavRow(
                icon = Icons.Rounded.Folder,
                title = child.name,
                subtitle = songsCount(child.totalCount),
                // Une feuille s'ouvre ; une branche se déplie sur place.
                onClick = { if (child.children.isEmpty()) actions.onOpenFolder(child.path) else currentPath = child.path },
            )
        }
    }
}
