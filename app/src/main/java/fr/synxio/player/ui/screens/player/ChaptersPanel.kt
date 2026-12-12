package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Chapitres du livre audio dans la feuille du lecteur. La liste reste ouverte : elle suit le
 * chapitre en cours, repéré d'après la position (lue ici seulement).
 */
@Composable
internal fun ChaptersPanel(
    book: PlayerBook,
    songId: Long,
    position: () -> PlayerPosition,
    onSelect: (fr.synxio.player.data.model.BookChapter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CalmTheme.colors
    val reduceMotion = CalmTheme.reduceMotion
    val positionMs = position().positionMs
    val currentIndex = remember(book, songId, positionMs) {
        BookProgress.live(book.files, songId, positionMs, book.embeddedChapters)?.chapterIndex ?: -1
    }
    val goLabel = stringResource(R.string.chapters_go_to_chapter)
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex, reduceMotion) {
        if (currentIndex in book.chapters.indices) {
            val target = (currentIndex - 1).coerceAtLeast(0)
            if (reduceMotion) listState.scrollToItem(target) else listState.animateScrollToItem(target)
        }
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(PlayerTags.CHAPTERS),
        contentPadding = PaddingValues(vertical = Space.s),
    ) {
        itemsIndexed(book.chapters, key = { i, ch -> "${ch.songId}-${ch.startInFileMs}-$i" }) { index, chapter ->
            val isCurrent = index == currentIndex
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Space.touchTarget)
                    .then(if (isCurrent) Modifier.background(c.surfaceSunken) else Modifier)
                    .clickable(onClickLabel = goLabel, role = Role.Button) { onSelect(chapter) }
                    .semantics { selected = isCurrent }
                    .padding(horizontal = Space.screen, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${index + 1}",
                    style = CalmTheme.type.label.tabular(),
                    color = if (isCurrent) c.accent else c.inkMuted,
                    modifier = Modifier.width(36.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        chapter.title,
                        style = CalmTheme.type.body,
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
