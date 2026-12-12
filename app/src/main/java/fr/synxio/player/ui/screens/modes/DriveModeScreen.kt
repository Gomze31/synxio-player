package fr.synxio.player.ui.screens.modes

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.car.DriveQueue
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.PlayButton
import fr.synxio.player.ui.design.PlayButtonSize
import fr.synxio.player.ui.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmSystemBars
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.ui.theme.calm.rememberAccentSeed
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Commandes principales : bien au-delà des 64 dp, pour viser sans regarder. */
private val DriveButton = 88.dp

/** Commandes secondaires et sortie. */
private val DriveSmallButton = 72.dp

/** Changement de titre demandé par un glissement horizontal sur l'écran. */
enum class DriveSwipe { PREVIOUS, NEXT }

internal fun driveSwipe(total: Float, threshold: Float): DriveSwipe? = when {
    total > threshold -> DriveSwipe.PREVIOUS
    total < -threshold -> DriveSwipe.NEXT
    else -> null
}

data class DriveState(
    val song: Song?,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isFavorite: Boolean = false,
    val shuffle: Boolean = false,
    /** Titres suivants, avec leur position dans la file. */
    val upNext: List<IndexedValue<Song>> = emptyList(),
)

class DriveActions(
    val onExit: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onTogglePlay: () -> Unit = {},
    val onFavorite: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onAssistant: () -> Unit = {},
    val onSkipTo: (Int) -> Unit = {},
)

/**
 * Mode voiture : très gros boutons, texte très contrasté, glissement horizontal sur toute la
 * surface pour changer de titre. [progress] n'est lu qu'au dessin de la barre.
 */
@Composable
fun DriveModeContent(state: DriveState, actions: DriveActions, modifier: Modifier = Modifier, progress: () -> Float = { 0f }) {
    val c = CalmTheme.colors
    val threshold = with(LocalDensity.current) { 80.dp.toPx() }
    Column(modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        CalmTopBar(
            title = stringResource(R.string.player_drive_title),
            onBack = null,
            actions = { DriveRoundButton(Icons.Rounded.Close, stringResource(R.string.player_drive_exit), actions.onExit, size = DriveSmallButton) },
        )
        val song = state.song
        if (song == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.player_drive_empty_title),
                    message = stringResource(R.string.player_drive_empty_subtitle),
                    icon = Icons.Rounded.DirectionsCar,
                )
            }
            return@Column
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(threshold) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            when (driveSwipe(total, threshold)) {
                                DriveSwipe.PREVIOUS -> actions.onPrevious()
                                DriveSwipe.NEXT -> actions.onNext()
                                null -> Unit
                            }
                        },
                        onHorizontalDrag = { _, amount -> total += amount },
                    )
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.xl, vertical = Space.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Artwork(song.artworkUri, 240.dp, radius = Radii.large)
            Spacer(Modifier.height(Space.xl))
            Text(song.title, style = CalmTheme.type.display, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(song.displayArtist, style = CalmTheme.type.headline, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Space.l))
            DriveProgress(progress)
            Spacer(Modifier.height(Space.xl))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                DriveRoundButton(Icons.Rounded.SkipPrevious, stringResource(R.string.mini_player_previous), actions.onPrevious)
                Box(contentAlignment = Alignment.Center) {
                    PlayButton(state.isPlaying, actions.onTogglePlay, size = PlayButtonSize.Large)
                    if (state.isBuffering) CircularProgressIndicator(Modifier.size(84.dp), color = c.accent, strokeWidth = 3.dp)
                }
                DriveRoundButton(Icons.Rounded.SkipNext, stringResource(R.string.mini_player_next), actions.onNext)
            }
            Spacer(Modifier.height(Space.l))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DriveRoundButton(
                    if (state.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    stringResource(if (state.isFavorite) R.string.favorite_action_remove else R.string.favorite_action_add),
                    actions.onFavorite,
                    size = DriveSmallButton,
                    tint = if (state.isFavorite) c.accent else c.ink,
                )
                DriveRoundButton(
                    Icons.Rounded.Shuffle,
                    stringResource(if (state.shuffle) R.string.player_shuffle_disable else R.string.player_shuffle_enable),
                    actions.onShuffle,
                    size = DriveSmallButton,
                    tint = if (state.shuffle) c.accent else c.ink,
                )
                DriveRoundButton(Icons.Rounded.Mic, stringResource(R.string.player_drive_assistant), actions.onAssistant, size = DriveSmallButton)
            }
            if (state.upNext.isNotEmpty()) {
                Spacer(Modifier.height(Space.xl))
                Text(stringResource(R.string.player_up_next), style = CalmTheme.type.title, color = c.ink, modifier = Modifier.fillMaxWidth())
                state.upNext.forEach { (index, next) -> UpNextRow(next) { actions.onSkipTo(index) } }
            }
            Spacer(Modifier.height(Space.l))
            Text(stringResource(R.string.player_drive_swipe_hint), style = CalmTheme.type.body, color = c.inkMuted, textAlign = TextAlign.Center)
        }
    }
}

/** Un titre suivant, en grand : un toucher y saute. */
@Composable
private fun UpNextRow(song: Song, onClick: () -> Unit) {
    val c = CalmTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(Radii.medium))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Space.s),
    ) {
        Text(song.title, style = CalmTheme.type.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(song.displayArtist, style = CalmTheme.type.body, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Progression épaisse, lue d'un coup d'œil ; la position n'est lue qu'au dessin. */
@Composable
private fun DriveProgress(progress: () -> Float) {
    val c = CalmTheme.colors
    val description = stringResource(R.string.player_drive_progress)
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .semantics { contentDescription = description }
            .drawBehind {
                val r = CornerRadius(size.height / 2f)
                drawRoundRect(c.surfaceSunken, cornerRadius = r)
                val f = progress().coerceIn(0f, 1f)
                if (f > 0f) drawRoundRect(c.accent, size = Size(size.width * f, size.height), cornerRadius = r)
            },
    )
}

@Composable
private fun DriveRoundButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    size: Dp = DriveButton,
    tint: Color = CalmTheme.colors.ink,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(CalmTheme.colors.surfaceRaised)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Route du mode voiture : écran allumé et luminosité au maximum le temps du mode, thème
 * sombre forcé. Le titre en cours ne recompose l'écran qu'à son changement.
 */
@Composable
fun DriveModeRoute(viewModel: AppViewModel, onExit: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val previousBrightness = window?.attributes?.screenBrightness
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = 1f } }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let { w ->
                w.attributes = w.attributes.apply {
                    screenBrightness = previousBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }
    // Sombre imposé (lisible au volant / en plein effort), même accent que l'app.
    CalmTheme(
        mode = CalmThemeMode.DARK,
        accentSeed = rememberAccentSeed(settings.accentSource, settings.accentFixed, dark = true),
        reduceMotion = CalmTheme.reduceMotion,
    ) {
        CalmSystemBars(dark = true)
        val haptics = LocalSynxioHaptics.current
        val context = LocalContext.current
        val player by viewModel.playerState.collectAsStateWithLifecycle()
        val position = viewModel.position.collectAsStateWithLifecycle()
        val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
        val favorites by viewModel.favoriteIds.collectAsStateWithLifecycle()
        val song = player.currentSong
        val upNext = remember(player.queue, player.queueIndex, player.repeatMode) {
            DriveQueue.upcoming(player.queue.size, player.queueIndex, player.repeatMode)
                .mapNotNull { i -> player.queue.getOrNull(i)?.let { IndexedValue(i, it) } }
        }
        DriveModeContent(
            state = DriveState(
                song = song,
                isPlaying = isPlaying,
                isBuffering = player.isBuffering,
                isFavorite = song != null && song.id in favorites,
                shuffle = player.shuffleEnabled,
                upNext = upNext,
            ),
            actions = DriveActions(
                onExit = onExit,
                onPrevious = { haptics.tap(); viewModel.previous() },
                onNext = { haptics.tap(); viewModel.next() },
                onTogglePlay = { haptics.tap(); viewModel.togglePlayPause() },
                onFavorite = { song?.let { haptics.tap(); viewModel.toggleFavorite(it) } },
                onShuffle = { haptics.tap(); viewModel.toggleShuffle() },
                onAssistant = {
                    haptics.tap()
                    runCatching { context.startActivity(Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                },
                onSkipTo = { haptics.tap(); viewModel.skipToQueueIndex(it) },
            ),
            progress = { position.value.progress },
        )
    }
}
