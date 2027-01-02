package fr.synxio.player.ui.screens.player

import fr.synxio.player.ui.theme.calm.auroraPanel
import fr.synxio.player.ui.theme.calm.AuroraPalette
import androidx.compose.ui.platform.LocalWindowInfo
import fr.synxio.player.ui.theme.calm.LocalGlowEffects
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Text
import fr.synxio.design.auroraLight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.Ambience
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.SeasonalBackdrop
import fr.synxio.player.ui.theme.calm.Space

/**
 * Lecteur plein écran Calme (spec 2.3). Une colonne : en-tête, pochette (ou le panneau Paroles,
 * File ou Chapitres qui la remplace), titre, curseur, commandes, rangée basse. Deux colonnes
 * ([PlayerState.wide]) : pochette et commandes à gauche, volet à onglets à droite.
 *
 * Sans état propre hors détails d'affichage : la position arrive par [position], lue au plus
 * près des seuls blocs qui en dépendent.
 */
@Composable
fun PlayerScreen(
    state: PlayerState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    position: () -> PlayerPosition = { PlayerPosition() },
) {
    Box(modifier.fillMaxSize().testTag(PlayerTags.ROOT)) {
        // Onde : la pochette en cours, floutée, devient la pièce ; elle respire pendant la lecture.
        Ambience(
            artwork = state.song?.artworkUri,
            modifier = Modifier.matchParentSize(),
            drifting = state.isPlaying,
            veilTop = if (state.panel == PlayerPanel.LYRICS) 0.76f else 0.58f,
            veilBottom = 0.94f,
        )
        val colors = CalmTheme.colors
        Box(Modifier.matchParentSize().background(AuroraPalette.player(colors)).auroraLight(state.tint ?: colors.accent, .32f))
        SeasonalBackdrop()
        val song = state.song
        if (song == null) {
            Column(Modifier.fillMaxSize().systemBarsPadding()) {
                PlayerHeader(state, actions, showMenu = false)
                EmptyState(title = stringResource(R.string.player_nothing_playing), modifier = Modifier.weight(1f))
            }
        } else if (state.wide) {
            WideLayout(state, song, actions, position)
        } else {
            NarrowLayout(state, song, actions, position)
        }
    }
}

/**
 * Une colonne. La pochette (ou le panneau) prend la hauteur que laissent l'en-tête et les
 * commandes, mesurés. S'il en reste moins que [MinPanel] (petit écran, grande police, livre
 * audio, raison du Flow), la colonne défile et le panneau garde [MinPanel] : les commandes
 * restent toujours atteignables. Sinon rien ne défile, et le balayage de fermeture reste libre.
 */
@Composable
private fun NarrowLayout(state: PlayerState, song: Song, actions: PlayerActions, position: () -> PlayerPosition) {
    BoxWithConstraints(Modifier.fillMaxSize().systemBarsPadding().padding(bottom = Space.s)) {
        val density = LocalDensity.current
        var headerPx by remember { mutableIntStateOf(0) }
        var controlsPx by remember { mutableIntStateOf(0) }
        val free = maxHeight - with(density) { (headerPx + controlsPx).toDp() }
        val scrolls = free < MinPanel
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = scrolls)) {
            Box(Modifier.onSizeChanged { headerPx = it.height }) { PlayerHeader(state, actions) }
            PanelHost(state, song, actions, position, Modifier.height(free.coerceAtLeast(MinPanel)).fillMaxWidth())
            ControlsBlock(state, song, actions, position, Modifier.onSizeChanged { controlsPx = it.height })
        }
    }
}

/** En-tête : réduire, « EN LECTURE · 3 / 12 » et la provenance, menu du titre. */
@Composable
private fun PlayerHeader(state: PlayerState, actions: PlayerActions, showMenu: Boolean = true) {
    val c = CalmTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        IconAction(Icons.Rounded.ExpandMore, stringResource(R.string.player_np_collapse), actions.onCollapse)
        Column(Modifier.weight(1f).padding(horizontal = Space.s), horizontalAlignment = Alignment.CenterHorizontally) {
            val position = state.queuePosition
            Text(
                if (position != null) stringResource(R.string.player_np_eyebrow_position, position)
                else stringResource(R.string.player_np_eyebrow),
                style = CalmTheme.type.overline.copy(fontFeatureSettings = "tnum"),
                color = c.accent,
                maxLines = 1,
            )
            val album = state.song?.displayAlbum.orEmpty()
            if (album.isNotBlank()) {
                Text(
                    stringResource(R.string.player_from, album),
                    style = CalmTheme.type.label,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        state.alternateBook?.let { book ->
            IconAction(
                Icons.Rounded.SwapHoriz,
                stringResource(if (book) R.string.aurora_switch_book else R.string.aurora_switch_music),
                actions.onSwitchQueue,
            )
        }
        if (showMenu) {
            IconAction(Icons.Rounded.MoreVert, stringResource(R.string.player_np_more_options), actions.onSongMenu)
        } else {
            // Même largeur que le bouton de gauche : le titre reste centré.
            Spacer(Modifier.size(Space.touchTarget))
        }
    }
}

/** Pochette ou panneau, en fondu (plafonné quand les animations sont réduites). */
@Composable
private fun PanelHost(
    state: PlayerState,
    song: Song,
    actions: PlayerActions,
    position: () -> PlayerPosition,
    modifier: Modifier,
    showArtwork: Boolean = true,
) {
    val duration = CalmMotion.effective(CalmMotion.STANDARD, CalmTheme.reduceMotion)
    val target = state.shown.takeIf { it != PlayerPanel.NONE || showArtwork } ?: PlayerPanel.LYRICS
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            fadeIn(tween(duration, easing = CalmMotion.Fade)) togetherWith
                fadeOut(tween(CalmMotion.exit(duration), easing = CalmMotion.Fade))
        },
        modifier = modifier,
        contentAlignment = Alignment.Center,
        label = "playerPanel",
    ) { panel ->
        when (panel) {
            PlayerPanel.NONE -> PlayerArtwork(
                song = song,
                queue = state.queue,
                queueIndex = state.queueIndex,
                onSkipTo = actions.onSkipTo,
                playing = state.isPlaying,
                modifier = Modifier.padding(vertical = Space.xs),
            )
            PlayerPanel.LYRICS -> LyricsPanel(state.lyrics, position, actions)
            PlayerPanel.QUEUE -> QueuePanel(state, actions)
            PlayerPanel.CHAPTERS -> state.book?.let { ChaptersPanel(it, song.id, position, actions.onJumpToChapter, actions.onEditChapter, actions.editedFiles) }
        }
    }
}

/** Titre, livre audio, curseur, commandes, raison du Flow et rangée basse. */
@Composable
private fun ControlsBlock(
    state: PlayerState,
    song: Song,
    actions: PlayerActions,
    position: () -> PlayerPosition,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = Space.s)
        .auroraPanel(radius = 24.dp, strength = .16f).padding(horizontal = Space.m, vertical = 6.dp)) {
        TrackInfo(song, state.isFavorite, actions)
        if (LocalSpectrum.current != null && !CalmTheme.reduceMotion && LocalGlowEffects.current) {
            Box(Modifier.fillMaxWidth().height(22.dp)) {
                FluidSpectrum(state.isPlaying, Modifier.matchParentSize())
            }
        }
        if (state.sleepRange != null && !state.isPlaying) {
            fr.synxio.player.ui.design.CalmTextButton(
                stringResource(R.string.aurora_sleep_resume), actions.onResumeSleep, Modifier.fillMaxWidth(),
            )
        }
        state.book?.let { BookControls(it, song, position, actions) }
        SeekSection(song.durationMs, position, actions.onSeek, playing = state.isPlaying)
        TransportRow(state, actions)
        FlowReason(state)
        Spacer(Modifier.height(Space.s))
        PlayerActionRow(state, actions)
        if (!state.wide && state.shown == PlayerPanel.NONE && !state.shuffle && state.hasNext &&
            state.repeatMode != fr.synxio.player.data.model.RepeatMode.ONE && state.queueIndex >= 0 &&
            state.book == null && LocalDensity.current.fontScale <= 1.25f &&
            LocalWindowInfo.current.containerDpSize.height.value >= 800) {
            state.queue.getOrNull(state.queueIndex + 1)?.let { next ->
                fr.synxio.player.ui.design.CalmTextButton(
                    stringResource(R.string.signature_up_next, next.title),
                    onClick = { actions.onPanel(PlayerPanel.QUEUE) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * Deux colonnes : pochette et commandes | volet. Trop peu de hauteur (téléphone couché) :
 * la colonne de gauche défile et la pochette prend une hauteur fixe plutôt que d'écraser les
 * commandes.
 */
@Composable
private fun WideLayout(state: PlayerState, song: Song, actions: PlayerActions, position: () -> PlayerPosition) {
    val width = LocalWindowInfo.current.containerDpSize.width.value
    val lead = fr.synxio.design.AdaptiveLayout.leadFraction(width)
    Row(Modifier.fillMaxSize().systemBarsPadding().displayCutoutPadding().padding(bottom = Space.s)) {
        BoxWithConstraints(Modifier.weight(lead).fillMaxHeight()) {
            val short = maxHeight < ScrollBelow
            val artworkHeight: Dp? = if (short) (maxHeight * 0.42f).coerceIn(120.dp, 320.dp) else null
            Column(if (short) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()) {
                PlayerHeader(state, actions)
                PlayerArtwork(
                    song = song,
                    queue = state.queue,
                    queueIndex = state.queueIndex,
                    onSkipTo = actions.onSkipTo,
                    playing = state.isPlaying,
                    modifier = (if (artworkHeight != null) Modifier.height(artworkHeight) else Modifier.weight(1f))
                        .fillMaxWidth()
                        .padding(vertical = Space.l),
                )
                ControlsBlock(state, song, actions, position)
            }
        }
        SidePane(state, song, actions, position, Modifier.weight(1f - lead).fillMaxHeight())
    }
}

/** Volet de droite : onglets Paroles, File (et Chapitres pour un livre), puis le panneau choisi. */
@Composable
private fun SidePane(
    state: PlayerState,
    song: Song,
    actions: PlayerActions,
    position: () -> PlayerPosition,
    modifier: Modifier,
) {
    val shown = state.shown
    Column(
        modifier.testTag(PlayerTags.SIDE_PANE)
            .padding(end = Space.s, top = Space.s)
            .background(CalmTheme.colors.surface.copy(alpha = 0.94f), fr.synxio.design.Signature.Fold)
            .padding(vertical = Space.s),
    ) {
        ChipRow {
            SideTab(stringResource(R.string.player_split_tab_lyrics), shown == PlayerPanel.LYRICS) { actions.onPanel(PlayerPanel.LYRICS) }
            SideTab(stringResource(R.string.player_split_tab_queue), shown == PlayerPanel.QUEUE) { actions.onPanel(PlayerPanel.QUEUE) }
            if (state.book != null) {
                SideTab(stringResource(R.string.player_split_tab_chapters), shown == PlayerPanel.CHAPTERS) {
                    actions.onPanel(PlayerPanel.CHAPTERS)
                }
            }
        }
        PanelHost(state, song, actions, position, Modifier.weight(1f).fillMaxWidth().padding(top = Space.s), showArtwork = false)
    }
}

@Composable
private fun SideTab(label: String, selected: Boolean, onClick: () -> Unit) {
    CalmChip(label = label, selected = selected, onClick = onClick, role = Role.Tab)
}

/** Hauteur sous laquelle la colonne de gauche défile au lieu de tasser ses commandes. */
private val ScrollBelow = 620.dp

/** Hauteur minimale de la pochette ou du panneau en une colonne. */
internal val MinPanel = 200.dp
