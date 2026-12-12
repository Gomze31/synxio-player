package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.db.BookmarkEntity
import fr.synxio.player.data.model.BookChapter
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.bookChapters
import fr.synxio.player.data.model.bookPlace
import fr.synxio.player.data.model.chapterText
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.data.model.remainingText
import fr.synxio.player.ui.components.BookmarkRow
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Un signet prêt à afficher : l'endroit est déjà résolu en texte (« Chapitre 3 · 12:04 »). */
class BookmarkItem(val bookmark: BookmarkEntity, val place: String)

/**
 * Sous l'en-tête d'un livre audio : où en est l'écoute, l'accès aux chapitres intégrés quand
 * les fichiers en déclarent, puis les signets posés depuis le lecteur. Branché au ViewModel.
 */
@Composable
internal fun BookHeaderExtras(viewModel: AppViewModel, files: List<Song>, progress: BookProgress?) {
    val embedded by viewModel.embeddedChapters.collectAsStateWithLifecycle()
    val ordered = remember(files) { files.inBookOrder() }
    val chapters = remember(ordered, embedded) { bookChapters(ordered, embedded) }
    val hasEmbedded = ordered.any { !embedded[it.id].isNullOrEmpty() }
    var showChapters by rememberSaveable { mutableStateOf(false) }
    val bookPath = ordered.firstOrNull()?.folderPath.orEmpty()
    val bookmarks by remember(bookPath) { viewModel.bookmarks(bookPath) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val missing = stringResource(R.string.library_book_file_missing)
    val items = remember(bookmarks, ordered, embedded, missing) {
        bookmarks.map { bookmark ->
            val file = ordered.firstOrNull { it.id == bookmark.songId } ?: ordered.firstOrNull { it.path == bookmark.songPath }
            BookmarkItem(bookmark, file?.let { bookPlace(ordered, embedded, it.id, bookmark.positionMs) } ?: missing)
        }
    }

    BookExtrasContent(
        progress = progress,
        chapterCount = chapters.size.takeIf { hasEmbedded },
        bookmarks = items,
        onOpenChapters = { showChapters = true },
        onOpenBookmark = { viewModel.openBookmark(ordered, it) },
        onDeleteBookmark = { viewModel.deleteBookmarkWithUndo(it) },
    )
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

/** Contenu sans état des extras d'un livre. [chapterCount] nul : pas de chapitres intégrés. */
@Composable
internal fun BookExtrasContent(
    progress: BookProgress?,
    chapterCount: Int?,
    bookmarks: List<BookmarkItem>,
    onOpenChapters: () -> Unit,
    onOpenBookmark: (BookmarkEntity) -> Unit,
    onDeleteBookmark: (BookmarkEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        if (progress != null && progress.started) BookProgressCard(progress)
        if (chapterCount != null) {
            SecondaryButton(
                stringResource(R.string.library_book_chapters_button, chapterCount),
                onOpenChapters,
                Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Rounded.List,
            )
        }
        if (bookmarks.isNotEmpty()) {
            Text(
                stringResource(R.string.library_book_bookmarks),
                style = CalmTheme.type.title,
                color = CalmTheme.colors.ink,
                modifier = Modifier.padding(top = Space.s).semantics { heading() },
            )
            bookmarks.forEach { item ->
                BookmarkRow(
                    bookmark = item.bookmark,
                    place = item.place,
                    onOpen = { onOpenBookmark(item.bookmark) },
                    onDelete = { onDeleteBookmark(item.bookmark) },
                )
            }
        }
    }
}

/**
 * Où en est l'écoute : chapitre en cours et sa position, filet d'avancement du livre (accent :
 * c'est une progression), temps écouté et temps restant. Carte `surface` cernée d'un filet.
 */
@Composable
internal fun BookProgressCard(progress: BookProgress, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.medium)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.hairline, shape)
            .padding(Space.m)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (progress.finished) stringResource(R.string.library_book_finished) else progress.chapterText().resolve(),
                style = CalmTheme.type.bodyStrong,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(stringResource(R.string.library_book_percent, progress.percent), style = CalmTheme.type.label.tabular(), color = c.ink)
        }
        if (!progress.finished) {
            Text(
                "${progress.chapterTitle} · ${progress.chapterPositionMs.asDuration()} / ${progress.chapterDurationMs.asDuration()}",
                style = CalmTheme.type.caption.tabular(),
                color = c.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .padding(vertical = Space.s)
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(c.surfaceSunken),
        ) {
            Box(Modifier.fillMaxWidth(progress.fraction.coerceIn(0f, 1f)).fillMaxHeight().background(c.accent))
        }
        Row {
            Text(
                stringResource(R.string.library_book_listened, longDuration(progress.elapsedMs)),
                style = CalmTheme.type.caption.tabular(),
                color = c.inkMuted,
                modifier = Modifier.weight(1f),
            )
            Text(progress.remainingText().resolve(), style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
        }
    }
}

/**
 * Chapitres d'un livre, la liste s'ouvre sur le chapitre en cours. Toucher un chapitre y saute.
 * Début dans le livre et durée en chiffres tabulaires, pour que les colonnes ne dansent pas.
 */
@Composable
internal fun BookChaptersSheet(
    chapters: List<BookChapter>,
    currentIndex: Int,
    onSelect: (BookChapter) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = CalmTheme.colors
    val goLabel = stringResource(R.string.chapters_go_to_chapter)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        if (currentIndex > 0) listState.scrollToItem((currentIndex - 1).coerceAtLeast(0))
    }
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.chapters_title)) {
        LazyColumn(state = listState, modifier = Modifier.heightIn(max = 560.dp), contentPadding = PaddingValues(bottom = Space.l)) {
            itemsIndexed(chapters, key = { i, ch -> "${ch.songId}-${ch.startInFileMs}-$i" }) { index, chapter ->
                val isCurrent = index == currentIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Space.touchTarget)
                        .then(if (isCurrent) Modifier.background(c.surfaceSunken) else Modifier)
                        .clickable(onClickLabel = goLabel, role = Role.Button) { onSelect(chapter) }
                        .padding(horizontal = Space.screen, vertical = Space.s)
                        .semantics { selected = isCurrent },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${index + 1}",
                        style = CalmTheme.type.label.tabular(),
                        color = if (isCurrent) c.accent else c.inkMuted,
                        modifier = Modifier.width(Space.xxl),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            chapter.title,
                            style = if (isCurrent) CalmTheme.type.bodyStrong else CalmTheme.type.body,
                            color = if (isCurrent) c.accent else c.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${chapter.startInBookMs.asDuration()} · ${chapter.durationMs.asDuration()}",
                            style = CalmTheme.type.caption.tabular(),
                            color = c.inkMuted,
                        )
                    }
                }
            }
        }
    }
}
