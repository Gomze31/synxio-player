package fr.synxio.player.ui.screens.player

import fr.synxio.player.ui.theme.calm.auroraPanel
import androidx.compose.animation.animateColorAsState
import fr.synxio.player.ui.theme.calm.fadeEdges
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.LyricLine
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.LyricsUiState

/**
 * Paroles dans la feuille du lecteur. Synchronisées : la ligne chantée passe à l'accent et reste
 * au tiers haut de la liste ; toucher une ligne y déplace la lecture. Mot à mot : la part chantée
 * de la ligne est en accent, le reste attend en encre pâle. Dessous, le réglage du décalage
 * (paroles horodatées) et la traduction. La position n'est lue qu'ici.
 */
@Composable
internal fun LyricsPanel(
    lyrics: LyricsUiState,
    position: () -> PlayerPosition,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().testTag(PlayerTags.LYRICS)) {
        when {
            lyrics.loading -> LyricsSkeleton()
            lyrics.lyrics.lines.isEmpty() -> Text(
                stringResource(lyrics.emptyMessageRes),
                style = CalmTheme.type.body,
                color = CalmTheme.colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(horizontal = Space.xxl),
            )
            else -> LyricsBody(lyrics, position, actions)
        }
    }
}

/** Squelette statique : quelques lignes creusées, annoncées « Chargement ». */
@Composable
private fun LyricsSkeleton() {
    val c = CalmTheme.colors
    val label = stringResource(R.string.design_loading)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen, vertical = Space.xxxl)
            .clearAndSetSemantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        listOf(0.82f, 0.64f, 0.9f, 0.5f, 0.74f).forEach { width ->
            Box(Modifier.fillMaxWidth(width).height(22.dp).background(c.surfaceSunken, RoundedCornerShape(Radii.small)))
        }
    }
}

@Composable
private fun LyricsBody(lyrics: LyricsUiState, position: () -> PlayerPosition, actions: PlayerActions) {
    val reduceMotion = CalmTheme.reduceMotion
    val text = lyrics.lyrics
    val listState = rememberLazyListState()
    val following = remember(text) { androidx.compose.runtime.mutableStateOf(true) }
    LaunchedEffect(listState, text) {
        listState.interactionSource.interactions.collect { event ->
            if (text.synced && event is androidx.compose.foundation.interaction.DragInteraction.Start) {
                following.value = false
            }
        }
    }
    // Le décalage déplace la lecture des paroles, pas celle de l'audio. La position est lue dans
    // un état dérivé : le panneau ne se recompose que lorsque la ligne active change.
    val latestPosition by rememberUpdatedState(position)
    val offsetMs = lyrics.offsetMs
    val adjusted: () -> Long = remember(offsetMs) { { latestPosition().positionMs + offsetMs } }
    val activeIndex by remember(text, adjusted) { derivedStateOf { text.indexAt(adjusted()) } }
    val lead = with(androidx.compose.ui.platform.LocalDensity.current) { 76.dp.roundToPx() }
    LaunchedEffect(activeIndex, reduceMotion, lead, following.value) {
        if (following.value && activeIndex >= 0) {
            if (reduceMotion) listState.scrollToItem(activeIndex, scrollOffset = -lead)
            else listState.animateScrollToItem(activeIndex, scrollOffset = -lead)
        }
    }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().fadeEdges(),
            contentPadding = PaddingValues(horizontal = Space.screen, vertical = Space.xxxl),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            itemsIndexed(text.lines) { index, line ->
                LyricRow(
                    line = line,
                    active = index == activeIndex,
                    synced = text.synced,
                    adjusted = adjusted,
                    // Symétrique du décalage : on retombe sur l'instant réel du morceau.
                    onClick = { line.timeMs?.let {
                        following.value = true
                        actions.onSeek((it - lyrics.offsetMs).coerceAtLeast(0L))
                    } },
                )
            }
        }
        if (text.synced && !following.value) {
            CalmTextButton(
                stringResource(R.string.signature_follow),
                onClick = { following.value = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        if (text.synced) {
            OffsetBar(
                label = lyrics.offsetLabel ?: stringResource(R.string.player_lyrics_offset_synced),
                aligned = lyrics.offsetMs == 0L,
                onNudge = actions.onNudgeLyrics,
                onReset = actions.onResetLyricsOffset,
            )
        }
        lyrics.translationNoteRes?.let {
            Text(
                stringResource(it),
                style = CalmTheme.type.caption,
                color = CalmTheme.colors.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen),
            )
        }
        Row(Modifier.fillMaxWidth().padding(vertical = Space.xs), horizontalArrangement = Arrangement.Center) {
            when {
                lyrics.isTranslating -> CalmTextButton(stringResource(R.string.player_lyrics_translating), {}, enabled = false)
                lyrics.targetLanguage != null ->
                    CalmTextButton(stringResource(R.string.player_lyrics_original), actions.onRevertTranslation)
                else -> CalmTextButton(stringResource(R.string.player_lyrics_translate), {
                    actions.onTranslateLyrics(AppLocale.mlKitLanguage())
                })
            }
        }
    }
}

/** Décalage des paroles par pas de 500 ms ; libellé à largeur fixe pour que les boutons ne bougent pas. */
@Composable
private fun OffsetBar(label: String, aligned: Boolean, onNudge: (Long) -> Unit, onReset: () -> Unit) {
    val c = CalmTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.s),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CalmTextButton(stringResource(R.string.player_lyrics_nudge_back), { onNudge(-500L) })
        Text(
            label,
            style = CalmTheme.type.label.tabular(),
            color = if (aligned) c.inkMuted else c.accent,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(88.dp),
        )
        CalmTextButton(stringResource(R.string.player_lyrics_nudge_forward), { onNudge(500L) })
        if (!aligned) IconAction(Icons.Rounded.Refresh, stringResource(R.string.player_lyrics_offset_reset), onReset)
    }
}

@Composable
private fun LyricRow(line: LyricLine, active: Boolean, synced: Boolean, adjusted: () -> Long, onClick: () -> Unit) {
    val c = CalmTheme.colors
    val reduceMotion = CalmTheme.reduceMotion
    val color by animateColorAsState(
        targetValue = when {
            !synced -> c.ink
            active -> c.accent
            else -> c.inkMuted
        },
        animationSpec = if (reduceMotion) snap() else tween(CalmMotion.STANDARD, easing = CalmMotion.Fade),
        label = "lyricColor",
    )
    // Mot à mot : seule la ligne active suit la position, au caractère près.
    val wordByWord = active && synced && line.words.isNotEmpty() && line.text.isNotBlank()
    val sungChars = if (wordByWord) {
        val sung by remember(line, adjusted) { derivedStateOf { line.sungChars(adjusted()) } }
        sung
    } else -1
    // Onde : la part chantée prend la couleur primaire de la palette, la suite reste effacée.
    val content = remember(line.text, wordByWord, sungChars, c.accent, c.inkMuted) {
        if (!wordByWord) AnnotatedString(line.text.ifBlank { "♪" })
        else buildAnnotatedString {
            val cut = sungChars.coerceIn(0, line.text.length)
            withStyle(SpanStyle(color = c.accent)) { append(line.text, 0, cut) }
            withStyle(SpanStyle(color = c.inkMuted)) { append(line.text, cut, line.text.length) }
        }
    }
    Text(
        content,
        style = if (active || !synced) CalmTheme.type.lyrics else CalmTheme.type.lyrics.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
        color = color,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (active && synced) Modifier.auroraPanel(strength = .24f).padding(horizontal = Space.m) else Modifier)
            .heightIn(min = Space.touchTarget)
            .clickable(enabled = synced, onClickLabel = stringResource(R.string.player_lyrics_play_from_line), onClick = onClick)
            .padding(vertical = Space.xs),
    )
}
