package fr.synxio.player.ui.screens

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.data.media.StorageTreePaths
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.Folder
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.bookChapters
import fr.synxio.player.data.model.bookPlace
import fr.synxio.player.data.model.chapterText
import fr.synxio.player.data.model.remainingText
import fr.synxio.player.ui.components.BookmarkRow
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.ui.components.BookChaptersSheet
import fr.synxio.player.ui.components.BrandProgressBar
import fr.synxio.player.ui.components.GlassButton
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.TabularNumbers
import fr.synxio.player.ui.theme.glass
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Hauteur maximale de la liste des dossiers dans la boîte de dialogue. */
private val FolderListMaxHeight = 220.dp

/**
 * Sous les boutons de l'écran d'un livre : où en est l'écoute, l'accès aux chapitres
 * intégrés quand les fichiers en déclarent, puis les signets posés depuis le lecteur.
 */
@Composable
fun BookHeaderExtras(viewModel: AppViewModel, files: List<Song>, progress: BookProgress?) {
    val embedded by viewModel.embeddedChapters.collectAsStateWithLifecycle()
    val ordered = remember(files) { files.inBookOrder() }
    val chapters = remember(ordered, embedded) { bookChapters(ordered, embedded) }
    val hasEmbedded = ordered.any { !embedded[it.id].isNullOrEmpty() }
    var showChapters by rememberSaveable { mutableStateOf(false) }
    val bookPath = ordered.firstOrNull()?.folderPath.orEmpty()
    val bookmarks by remember(bookPath) { viewModel.bookmarks(bookPath) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    if (progress != null && progress.started) {
        BookProgressCard(progress = progress, modifier = Modifier.padding(top = Space.lg))
    }
    if (hasEmbedded) {
        Spacer(Modifier.height(Space.md))
        GlassButton(
            text = stringResource(R.string.library_book_chapters_button, chapters.size),
            onClick = { showChapters = true },
            icon = Icons.AutoMirrored.Rounded.List,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (bookmarks.isNotEmpty()) {
        Spacer(Modifier.height(Space.lg))
        Text(
            stringResource(R.string.library_book_bookmarks),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { heading() },
        )
        Spacer(Modifier.height(Space.xs))
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            bookmarks.forEach { bookmark ->
                val file = ordered.firstOrNull { it.id == bookmark.songId }
                    ?: ordered.firstOrNull { it.path == bookmark.songPath }
                BookmarkRow(
                    bookmark = bookmark,
                    place = file?.let { bookPlace(ordered, embedded, it.id, bookmark.positionMs) }
                        ?: stringResource(R.string.library_book_file_missing),
                    onOpen = { viewModel.openBookmark(ordered, bookmark) },
                    onDelete = { viewModel.deleteBookmark(bookmark.id) },
                )
            }
        }
    }
    if (showChapters) {
        BookChaptersSheet(
            chapters = chapters,
            currentIndex = progress?.chapterIndex ?: -1,
            onSelect = { chapter ->
                showChapters = false
                viewModel.jumpInBook(ordered, chapter.songId, chapter.startInFileMs)
            },
            onDismiss = { showChapters = false },
        )
    }
}

/**
 * Où en est l'écoute, sous les boutons de l'écran d'un livre : chapitre en cours et sa
 * position, barre d'avancement du livre, temps écouté et temps restant.
 */
@Composable
fun BookProgressCard(progress: BookProgress, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .clip(SynxioShape.card)
            .glass(SynxioShape.card, strength = 0.45f)
            .padding(Space.md)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (progress.finished) stringResource(R.string.library_book_finished) else progress.chapterText().resolve(),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.library_book_percent, progress.percent),
                style = MaterialTheme.typography.titleSmall.merge(TabularNumbers),
                color = scheme.primary,
            )
        }
        if (!progress.finished) {
            Spacer(Modifier.height(Space.xxs))
            Text(
                "${progress.chapterTitle} · ${progress.chapterPositionMs.asDuration()} / ${progress.chapterDurationMs.asDuration()}",
                style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(Space.sm))
        BrandProgressBar(progress = progress.fraction, height = 4.dp)
        Spacer(Modifier.height(Space.xs))
        Row {
            Text(
                stringResource(R.string.library_book_listened, longDuration(progress.elapsedMs)),
                style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                progress.remainingText().resolve(),
                style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                color = scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ManageAudiobookFoldersDialog(
    folders: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    // Un choix refusé l'était sans un mot : le dossier n'apparaissait simplement pas.
    var pickError by remember { mutableStateOf<String?>(null) }
    val errorNotLocal = stringResource(R.string.library_audiobooks_error_not_local)
    val errorDuplicate = stringResource(R.string.library_audiobooks_error_duplicate)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val documentId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        val path = StorageTreePaths.pathOf(uri.authority, documentId)
        when {
            path == null -> pickError = errorNotLocal
            path in folders -> pickError = errorDuplicate
            else -> {
                pickError = null
                onAdd(path)
            }
        }
    }
    val scheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = scheme.surfaceContainerHigh,
        icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = scheme.primary) },
        title = { Text(stringResource(R.string.library_audiobooks_folders_title), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Text(
                    stringResource(R.string.library_audiobooks_folders_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Space.lg))

                if (folders.isEmpty()) {
                    Text(
                        stringResource(R.string.library_audiobooks_folders_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = FolderListMaxHeight),
                        verticalArrangement = Arrangement.spacedBy(Space.xs),
                    ) {
                        items(folders, key = { it }) { folder ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .animateItem()
                                    .fillMaxWidth()
                                    .clip(SynxioShape.cardSm)
                                    .glass(SynxioShape.cardSm, strength = 0.5f)
                                    .padding(start = Space.md),
                            ) {
                                Icon(
                                    Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                )
                                Text(
                                    text = folder,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = Space.sm, vertical = Space.sm),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                // Retirer un dossier ne supprime aucun fichier : ils
                                // retournent simplement dans la bibliothèque musicale.
                                TextButton(onClick = { onRemove(folder) }, shape = SynxioShape.pill) {
                                    Text(stringResource(R.string.library_action_remove))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(Space.lg))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlassButton(
                        text = stringResource(R.string.library_audiobooks_add_folder),
                        onClick = { launcher.launch(null) },
                        icon = Icons.Rounded.CreateNewFolder,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                pickError?.let { error ->
                    Spacer(Modifier.height(Space.sm))
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, shape = SynxioShape.pill) { Text(stringResource(R.string.common_action_close)) }
        },
    )
}
