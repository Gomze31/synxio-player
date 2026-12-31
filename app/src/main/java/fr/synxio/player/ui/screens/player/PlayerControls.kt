package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.RepeatMode
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.chapterText
import fr.synxio.player.data.model.nextAfter
import fr.synxio.player.data.model.previousFrom
import fr.synxio.player.data.model.remainingText
import fr.synxio.player.playback.AudioOutputKind
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PlayButton
import fr.synxio.player.ui.design.PlayButtonSize
import fr.synxio.player.ui.design.ProgressSlider
import fr.synxio.player.ui.design.TonalIconAction
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.text.resolveOrEmpty
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Titre `headline` (vers l'album), artiste (vers l'artiste) et cœur. */
@Composable
internal fun TrackInfo(song: Song, isFavorite: Boolean, actions: PlayerActions) {
    val c = CalmTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                style = CalmTheme.type.title,
                color = c.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.player_np_open_album), onClick = actions.onOpenAlbum)
                    .heightIn(min = Space.touchTarget)
                    .wrapContentHeight(Alignment.Bottom).padding(bottom = 2.dp),
            )
            Text(
                song.displayArtist,
                style = CalmTheme.type.body,
                color = c.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.player_np_open_artist), onClick = actions.onOpenArtist)
                    .heightIn(min = Space.touchTarget)
                    .wrapContentHeight(Alignment.Top).padding(top = 2.dp),
            )
        }
        val format = when (song.mimeType.lowercase(java.util.Locale.ROOT)) {
            "audio/flac", "audio/x-flac" -> "FLAC"
            "audio/mpeg" -> "MP3"
            "audio/aac" -> "AAC"
            "audio/opus" -> "Opus"
            "audio/wav", "audio/x-wav" -> "WAV"
            else -> null
        }
        if (format != null && androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.2f &&
            LocalWindowInfo.current.containerDpSize.width.value >= 360) {
            val label = stringResource(R.string.signature_format, format)
            Text(
                text = format, style = CalmTheme.type.overline, color = c.accent,
                modifier = Modifier
                    .semantics { contentDescription = label }
                    .background(c.surfaceRaised, fr.synxio.design.Signature.Control)
                    .padding(horizontal = Space.m, vertical = Space.s),
            )
        }
        val favoriteState = stringResource(if (isFavorite) R.string.favorite_state_on else R.string.favorite_state_off)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconAction(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(if (isFavorite) R.string.favorite_action_remove else R.string.favorite_action_add),
                onClick = actions.onToggleFavorite,
                tint = if (isFavorite) c.accent else c.ink,
                modifier = Modifier.semantics { stateDescription = favoriteState },
            )
            if (!song.isAudiobook && !song.isPodcast && actions.onQuickAdd != null) {
                IconAction(
                    Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.pick_quick_song, song.title),
                    actions.onQuickAdd, tint = c.accent,
                    onLongClick = actions.onChoosePlaylist,
                    onLongClickLabel = stringResource(R.string.aurora_choose_list),
                )
            }
        }
    }
}

/**
 * Curseur de position et temps tabulaires : écoulé à gauche, restant à droite (un toucher
 * bascule sur la durée totale). Pendant le glisser, les temps suivent le doigt ; la lecture ne
 * saute qu'au relâcher. Seul ce bloc se recompose au tic de la position.
 */
@Composable
internal fun SeekSection(fallbackDurationMs: Long, position: () -> PlayerPosition, onSeek: (Long) -> Unit, playing: Boolean = false) {
    val c = CalmTheme.colors
    val current = position()
    val durationMs = effectiveDuration(current.durationMs, fallbackDurationMs)
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var showRemaining by rememberSaveable { mutableStateOf(true) }
    val progress = if (durationMs > 0) current.positionMs.toFloat() / durationMs else 0f
    val value = if (dragging) dragValue else progress.coerceIn(0f, 1f)
    val shownMs = if (dragging) (durationMs * dragValue).toLong() else current.positionMs
    val elapsed = elapsedLabel(shownMs, durationMs)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(elapsed, style = CalmTheme.type.caption.tabular(), color = c.ink,
            modifier = Modifier.testTag(PlayerTags.ELAPSED))
        ProgressSlider(
            value = value,
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = {
                onSeek((durationMs * dragValue).toLong())
                dragging = false
            },
            playing = playing && !dragging,
            contentDescription = stringResource(R.string.player_seek_description),
            valueDescription = stringResource(R.string.player_seek_state, elapsed, durationMs.asDuration()),
            modifier = Modifier.weight(1f).testTag(PlayerTags.SEEK),
        )
        Text(
            if (showRemaining) remainingLabel(shownMs, durationMs) else durationMs.asDuration(),
            style = CalmTheme.type.caption.tabular(),
            color = c.inkMuted,
            modifier = Modifier
                .testTag(PlayerTags.REMAINING)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(
                        if (showRemaining) R.string.player_seek_show_total else R.string.player_seek_show_remaining,
                    ),
                ) { showRemaining = !showRemaining }
                .heightIn(min = Space.touchTarget)
                .wrapContentHeight(Alignment.CenterVertically),
        )
    }
}

/** Aléatoire · précédent · lecture (72 dp) · suivant · répétition. */
@Composable
internal fun TransportRow(state: PlayerState, actions: PlayerActions) {
    val c = CalmTheme.colors
    val shuffleState = stringResource(if (state.shuffle) R.string.player_state_on_f else R.string.player_state_off_f)
    val repeatState = when (state.repeatMode) {
        RepeatMode.OFF -> stringResource(R.string.player_state_off_f)
        RepeatMode.ALL -> stringResource(R.string.player_repeat_state_all)
        RepeatMode.ONE -> stringResource(R.string.player_repeat_state_one)
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(
            Icons.Rounded.Shuffle,
            stringResource(R.string.player_shuffle_label),
            actions.onShuffle,
            tint = if (state.shuffle) c.accent else c.inkMuted,
            modifier = Modifier.semantics { stateDescription = shuffleState },
        )
        TonalIconAction(Icons.Rounded.SkipPrevious, stringResource(R.string.mini_player_previous), actions.onPrevious)
        Box(contentAlignment = Alignment.Center) {
            // Mise en mémoire tampon : un anneau fin autour du bouton, rien d'autre ne bouge.
            if (state.isBuffering) {
                CircularProgressIndicator(Modifier.size(PlayButtonSize.Large.dp + 8.dp), color = c.accent, strokeWidth = 2.dp)
            }
            PlayButton(state.isPlaying, actions.onPlayPause, size = PlayButtonSize.Large)
        }
        TonalIconAction(Icons.Rounded.SkipNext, stringResource(R.string.mini_player_next), actions.onNext, enabled = state.hasNext)
        IconAction(
            if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            stringResource(R.string.player_repeat_label),
            actions.onRepeat,
            tint = if (state.repeatMode != RepeatMode.OFF) c.accent else c.inkMuted,
            modifier = Modifier.semantics { stateDescription = repeatState },
        )
    }
}

/**
 * Rangée basse : Paroles, File, Sortie, Minuterie, Plus. En deux colonnes, Paroles et File
 * sont les onglets du volet : la rangée ne garde que les trois autres.
 */
@Composable
internal fun PlayerActionRow(state: PlayerState, actions: PlayerActions) {
    val shown = state.shown
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val split = !state.wide && (LocalWindowInfo.current.containerDpSize.width < 380.dp || scale > 1.1f)
    val bar = Modifier.fillMaxWidth().background(CalmTheme.colors.background.copy(.66f),
        androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).padding(vertical = Space.xs)
    val panels: @Composable RowScope.() -> Unit = {
        BottomAction(
            Icons.Rounded.Lyrics,
            stringResource(R.string.player_np_chip_lyrics),
            selected = shown == PlayerPanel.LYRICS,
            onClick = { actions.onPanel(PlayerPanel.LYRICS) },
        )
        val upNext = state.upNextCount
        BottomAction(
            Icons.AutoMirrored.Rounded.QueueMusic,
            if (upNext > 0) stringResource(R.string.player_np_chip_queue_count, upNext) else stringResource(R.string.player_np_chip_queue),
            selected = shown == PlayerPanel.QUEUE,
            onClick = { actions.onPanel(PlayerPanel.QUEUE) },
        )
    }
    val tools: @Composable RowScope.() -> Unit = {
        val output = state.output
        BottomAction(
            icon = output?.kind.icon(),
            label = output?.label ?: stringResource(R.string.player_action_output),
            selected = null,
            onClick = actions.onOutput,
            description = output?.description,
            clickLabel = stringResource(R.string.player_output_switch),
        )
        BottomAction(
            Icons.Rounded.Bedtime,
            state.sleepRemainingMs?.asDuration() ?: stringResource(R.string.player_np_chip_timer),
            selected = null,
            active = state.sleepRemainingMs != null,
            onClick = actions.onSleepTimer,
            description = state.sleepRemainingMs?.let {
                stringResource(R.string.player_np_chip_timer) + ", " + it.asDuration()
            },
        )
        BottomAction(Icons.Rounded.MoreHoriz, stringResource(R.string.player_action_more), selected = null, onClick = actions.onMore)
    }
    if (split) {
        Column(bar) {
            Row(Modifier.fillMaxWidth(), content = panels)
            Row(Modifier.fillMaxWidth(), content = tools)
        }
    } else {
        Row(bar, horizontalArrangement = Arrangement.SpaceEvenly) {
            if (!state.wide) panels()
            tools()
        }
    }
}

/**
 * Une action de la rangée basse : icône et libellé court, cible de 48 dp au moins. [selected]
 * non nul : bascule de panneau, état annoncé. [active] : en cours (minuterie), en accent.
 */
@Composable
private fun RowScope.BottomAction(
    icon: ImageVector,
    label: String,
    selected: Boolean?,
    onClick: () -> Unit,
    active: Boolean = selected == true,
    description: String? = null,
    clickLabel: String? = null,
) {
    val c = CalmTheme.colors
    val tint = if (active) c.accent else c.inkMuted
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (selected != null) this.selected = selected
                if (description != null) contentDescription = description
            }
            .padding(vertical = Space.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(Space.xs))
        Text(
            label,
            style = CalmTheme.type.caption.tabular(),
            color = if (active) c.accent else c.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Space.xs),
        )
    }
}

private fun AudioOutputKind?.icon(): ImageVector = when (this) {
    AudioOutputKind.BLUETOOTH -> Icons.Rounded.BluetoothAudio
    AudioOutputKind.CAR -> Icons.Rounded.DirectionsCar
    AudioOutputKind.WIRED, AudioOutputKind.USB -> Icons.Rounded.Headphones
    AudioOutputKind.HEARING_AID -> Icons.Rounded.Hearing
    AudioOutputKind.HDMI -> Icons.Rounded.Tv
    AudioOutputKind.SPEAKER, AudioOutputKind.OTHER, null -> Icons.Rounded.Speaker
}

/** Flow : pourquoi le titre suivant vient là. */
@Composable
internal fun FlowReason(state: PlayerState) {
    val reason = state.flowReason
    if (!state.flowActive || reason == null) return
    Text(
        stringResource(R.string.player_np_flow_reason, reason.resolveOrEmpty()),
        style = CalmTheme.type.caption,
        color = CalmTheme.colors.inkMuted,
        textAlign = TextAlign.Center,
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Livre audio : chapitre, avancement et temps restant dans le livre (toucher : liste des
 * chapitres), puis chapitre précédent, liste, chapitre suivant et signet. La position n'est lue
 * qu'ici. Rien si le titre n'appartient pas au livre.
 */
@Composable
internal fun BookControls(book: PlayerBook, song: Song, position: () -> PlayerPosition, actions: PlayerActions) {
    val c = CalmTheme.colors
    val positionMs = position().positionMs
    val progress = remember(book, song.id, positionMs) {
        BookProgress.live(book.files, song.id, positionMs, book.embeddedChapters)
    } ?: return
    val showChapters = { actions.onPanel(PlayerPanel.CHAPTERS) }
    Text(
        "${progress.chapterText().resolve()} · ${progress.percent} % · ${progress.remainingText().resolve()}",
        style = CalmTheme.type.caption.tabular(),
        color = c.inkMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.player_book_show_chapters), onClick = showChapters)
            .padding(vertical = Space.xs),
    )
    Row(Modifier.fillMaxWidth().background(CalmTheme.colors.surface.copy(.72f), fr.synxio.design.Signature.Dock).padding(vertical = Space.xs), horizontalArrangement = Arrangement.SpaceEvenly) {
        val previous = book.chapters.previousFrom(progress)
        IconAction(
            Icons.Rounded.SkipPrevious,
            stringResource(R.string.player_book_previous_chapter),
            { previous?.let(actions.onJumpToChapter) },
            tint = c.inkMuted,
            enabled = previous != null,
        )
        IconAction(Icons.AutoMirrored.Rounded.List, stringResource(R.string.player_book_chapter_list), showChapters, tint = c.inkMuted)
        val next = book.chapters.nextAfter(progress)
        IconAction(
            Icons.Rounded.SkipNext,
            stringResource(R.string.player_book_next_chapter),
            { next?.let(actions.onJumpToChapter) },
            tint = c.inkMuted,
            enabled = next != null,
        )
        IconAction(
            Icons.Rounded.BookmarkAdd,
            stringResource(R.string.player_book_add_bookmark),
            { actions.onAddBookmark(position().positionMs) },
            tint = c.inkMuted,
        )
    }
}
