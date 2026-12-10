package fr.synxio.player.ui.screens.nowplaying

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.BookChapter
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.theme.Radius
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.TabularNumbers
import fr.synxio.player.ui.theme.glass

/** Onglets du volet de droite du lecteur en deux colonnes. */
internal enum class PlayerSideTab { LYRICS, QUEUE, CHAPTERS }

/**
 * Volet de droite du lecteur en deux colonnes : ce qui, sur un téléphone, vit dans des feuilles
 * (file, chapitres) ou remplace la pochette (paroles) reste ici visible à côté des commandes.
 *
 * Les contenus arrivent par emplacements : le volet ne connaît ni le lecteur ni ses réglages.
 * [immersive] : le fond flouté passe derrière, le volet devient du verre ; sinon une surface pleine.
 */
@Composable
internal fun PlayerSidePane(
    tabs: List<PlayerSideTab>,
    selected: PlayerSideTab,
    onSelect: (PlayerSideTab) -> Unit,
    immersive: Boolean,
    lyrics: @Composable () -> Unit,
    queue: @Composable () -> Unit,
    chapters: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val shape = RoundedCornerShape(Radius.lg)
    Column(
        modifier
            .clip(shape)
            .then(
                if (immersive) Modifier.glass(shape, strength = 0.8f)
                else Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.sm, vertical = Space.xs)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                SideTab(
                    label = stringResource(
                        when (tab) {
                            PlayerSideTab.LYRICS -> R.string.player_split_tab_lyrics
                            PlayerSideTab.QUEUE -> R.string.player_split_tab_queue
                            PlayerSideTab.CHAPTERS -> R.string.player_split_tab_chapters
                        }
                    ),
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                )
            }
        }

        // Simple fondu : les trois contenus défilent déjà, un glissement en plus fatiguerait.
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                else fadeIn(Motion.enter(Motion.SHORT)) togetherWith fadeOut(Motion.exit())
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            label = "sidePane",
        ) { tab ->
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    PlayerSideTab.LYRICS -> lyrics()
                    PlayerSideTab.QUEUE -> queue()
                    PlayerSideTab.CHAPTERS -> chapters()
                }
            }
        }
    }
}

/** Un onglet : cible de 48 dp, état « sélectionné » annoncé par le rôle Tab. */
@Composable
private fun RowScope.SideTab(label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val fill by animateColorAsState(
        targetValue = if (selected) scheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = Motion.standardOrSnap(reduceMotion, Motion.SHORT),
        label = "sideTabFill",
    )
    val ink by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.onSurfaceVariant,
        animationSpec = Motion.standardOrSnap(reduceMotion, Motion.SHORT),
        label = "sideTabInk",
    )
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = Space.touchTarget)
            .clip(SynxioShape.pill)
            .background(fill)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = Space.sm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val ChapterNumberWidth = 36.dp

/**
 * Chapitres du livre, en volet. Même ligne que la feuille des chapitres, mais la liste reste
 * ouverte : elle suit donc le chapitre en cours au lieu de ne se caler qu'à l'ouverture.
 */
@Composable
internal fun PlayerChaptersPane(
    chapters: List<BookChapter>,
    currentIndex: Int,
    onSelect: (BookChapter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val goLabel = stringResource(R.string.chapters_go_to_chapter)
    val listState = rememberLazyListState()
    LaunchedEffect(currentIndex, reduceMotion) {
        if (currentIndex in chapters.indices) {
            val target = (currentIndex - 1).coerceAtLeast(0)
            if (reduceMotion) listState.scrollToItem(target) else listState.animateScrollToItem(target)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(start = Space.sm, end = Space.sm, top = Space.xs, bottom = Space.lg),
        verticalArrangement = Arrangement.spacedBy(Space.xxs),
    ) {
        itemsIndexed(chapters, key = { i, c -> "${c.songId}-${c.startInFileMs}-$i" }) { index, chapter ->
            val isCurrent = index == currentIndex
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Space.touchTarget)
                    .clip(SynxioShape.cardSm)
                    .then(if (isCurrent) Modifier.background(scheme.primary.copy(alpha = 0.12f)) else Modifier)
                    .clickable(onClickLabel = goLabel, role = Role.Button) { onSelect(chapter) }
                    .padding(horizontal = Space.md, vertical = Space.sm)
                    .semantics { selected = isCurrent },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelLarge.merge(TabularNumbers),
                    color = if (isCurrent) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.width(ChapterNumberWidth),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isCurrent) scheme.primary else scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${chapter.startInBookMs.asDuration()} · ${chapter.durationMs.asDuration()}",
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
