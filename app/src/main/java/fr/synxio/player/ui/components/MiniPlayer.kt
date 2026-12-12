package fr.synxio.player.ui.components

import androidx.compose.ui.draw.clip
import fr.synxio.player.ui.theme.calm.LocalArtworkPalette
import fr.synxio.player.ui.theme.calm.Lumen
import fr.synxio.player.ui.theme.calm.glass
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.playback.PlayerUiState
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PlayButton
import fr.synxio.player.ui.design.PlayButtonSize
import fr.synxio.player.ui.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Étiquettes de test du mini-lecteur. */
object MiniPlayerTags {
    const val ROOT = "mini_player"
    const val PROGRESS = "mini_player_progress"
}

/** Distance de balayage qui déclenche un changement de piste. */
private val SwipeThreshold = 72.dp

/** Part de la hauteur du mini-lecteur à parcourir vers le bas pour l'écarter. */
private const val DISMISS_FRACTION = 0.4f

/** Axe d'un balayage, fixé au premier mouvement. */
private enum class Axis { Vertical, Horizontal }

/**
 * Mini-lecteur Lumen : carte de verre flottante au-dessus de la navigation, teintée par la pochette,
 * filet de progression au dégradé signature en bas, pochette de 44 dp, titre et artiste sur une ligne chacun, lecture
 * et suivant. La pochette est un élément partagé avec le lecteur plein écran.
 *
 * Gestes : toucher ouvre le lecteur ; balayer vers le haut l'ouvre en suivant le doigt
 * ([onExpandDrag] reçoit le déplacement cumulé, négatif, puis [onExpandRelease] la vélocité
 * verticale au relâcher) ; vers le bas appelle [onDismiss] ; vers la gauche passe au titre
 * suivant, vers la droite revient au précédent. La barre suit le doigt et revient en place d'un
 * mouvement court, sans rebond (un fondu avec « Réduire les animations »). Les mêmes commandes
 * existent en boutons et en actions d'accessibilité : aucun geste n'est le seul chemin.
 */
@Composable
fun MiniPlayer(
    state: PlayerUiState,
    position: StateFlow<PlayerPosition>,
    onExpand: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    onPrevious: (() -> Unit)? = null,
    onExpandDrag: (Float) -> Unit = {},
    onExpandRelease: (Float) -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    val song = state.currentSong ?: return
    val haptics = LocalSynxioHaptics.current
    val reduceMotion = CalmTheme.reduceMotion
    val c = CalmTheme.colors

    val density = LocalDensity.current
    val threshold = with(density) { SwipeThreshold.toPx() }
    val dragX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val latestNext by rememberUpdatedState(onNext)
    val latestPrevious by rememberUpdatedState(onPrevious)
    val latestExpand by rememberUpdatedState(onExpand)
    val hasNext by rememberUpdatedState(state.hasNext)
    val latestExpandDrag by rememberUpdatedState(onExpandDrag)
    val latestExpandRelease by rememberUpdatedState(onExpandRelease)
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestHaptics by rememberUpdatedState(haptics)
    val nextLabel = stringResource(R.string.mini_player_next)
    val stopLabel = stringResource(R.string.mini_player_stop)
    val previousLabel = stringResource(R.string.mini_player_previous)
    val returnSpec = tween<Float>(CalmMotion.effective(CalmMotion.QUICK, reduceMotion), easing = CalmMotion.Spatial)

    val art = LocalArtworkPalette.current
    val cardShape = RoundedCornerShape(Radii.large)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.s, vertical = Space.xs)
            .testTag(MiniPlayerTags.ROOT)
            .graphicsLayer { translationX = dragX.value }
            .clip(cardShape)
            .glass(cardShape, tint = art.dominant, strength = 1f)
            .pointerInput(threshold, reduceMotion) {
                val tracker = VelocityTracker()
                // L'axe est fixé au premier mouvement après le seuil tactile : un balayage
                // vertical ouvre (ou écarte), un balayage horizontal change de piste.
                var axis: Axis? = null
                var totalY = 0f
                detectDragGestures(
                    onDragStart = { axis = null; totalY = 0f; tracker.resetTracking() },
                    onDragEnd = {
                        when (axis) {
                            Axis.Vertical -> {
                                val velocity = tracker.calculateVelocity().y
                                if (totalY < 0f) {
                                    // Vers le haut : ouvrir ; la racine décide d'après la vélocité.
                                    if (reduceMotion) {
                                        if (totalY < -threshold * 0.7f) latestExpand()
                                    } else {
                                        latestExpandRelease(velocity)
                                    }
                                } else {
                                    // Revenu sous le point de départ : l'expansion est déjà à 0,
                                    // la racine la confirme.
                                    if (!reduceMotion) latestExpandRelease(velocity.coerceAtLeast(0f))
                                    if (totalY > size.height * DISMISS_FRACTION || velocity >= PlayerSheetState.FLING_VELOCITY) {
                                        latestHaptics.tick()
                                        latestDismiss()
                                    }
                                }
                            }
                            Axis.Horizontal -> {
                                val x = dragX.value
                                when {
                                    x < -threshold && hasNext -> { latestHaptics.tick(); latestNext() }
                                    x > threshold && latestPrevious != null -> { latestHaptics.tick(); latestPrevious?.invoke() }
                                }
                            }
                            null -> Unit
                        }
                        scope.launch { dragX.animateTo(0f, returnSpec) }
                    },
                    onDragCancel = {
                        if (axis == Axis.Vertical && !reduceMotion) latestExpandRelease(0f)
                        scope.launch { dragX.animateTo(0f, returnSpec) }
                    },
                ) { change, amount ->
                    change.consume()
                    if (axis == null) axis = if (abs(amount.y) >= abs(amount.x)) Axis.Vertical else Axis.Horizontal
                    tracker.addPosition(change.uptimeMillis, change.position)
                    when (axis) {
                        Axis.Vertical -> {
                            totalY += amount.y
                            // Borné à 0 : redescendre sous le point de départ referme sans
                            // laisser le lecteur entrouvert.
                            if (!reduceMotion) latestExpandDrag(totalY.coerceAtMost(0f))
                        }
                        Axis.Horizontal -> {
                            // Résistance : au-delà du seuil, la barre suit de moins en moins.
                            val next = dragX.value + amount.x
                            val resisted = if (abs(next) > threshold) dragX.value + amount.x * 0.35f else next
                            scope.launch { dragX.snapTo(resisted) }
                        }
                        null -> Unit
                    }
                }
            }
            .semantics {
                customActions = buildList {
                    add(CustomAccessibilityAction(nextLabel) { latestNext(); true })
                    add(CustomAccessibilityAction(stopLabel) { latestDismiss(); true })
                    latestPrevious?.let { prev -> add(CustomAccessibilityAction(previousLabel) { prev(); true }) }
                }
            },
    ) {
        Row(
            modifier = Modifier.padding(start = Space.s, end = Space.xs, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Changement de piste : fondu court. La clé partagée porte l'id du morceau :
            // l'ancienne et la nouvelle pochette, présentes ensemble le temps du fondu, ne se
            // confondent pas.
            AnimatedContent(
                targetState = song,
                contentKey = { it.id },
                transitionSpec = {
                    val enter = CalmMotion.effective(CalmMotion.QUICK, reduceMotion)
                    fadeIn(tween(enter, easing = CalmMotion.Fade)) togetherWith
                        fadeOut(tween(CalmMotion.exit(enter), easing = CalmMotion.Fade))
                },
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClickLabel = stringResource(R.string.mini_player_open),
                        role = Role.Button,
                        onClick = onExpand,
                    ),
                label = "miniTrack",
            ) { current ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(
                        model = current.artworkUri,
                        size = 44.dp,
                        modifier = Modifier.sharedPlayerElement(SharedKeys.playerArt(current.id), RoundedCornerShape(Radii.medium)),
                    )
                    Spacer(Modifier.width(Space.m))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = current.title,
                            style = CalmTheme.type.bodyStrong,
                            color = c.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = current.displayArtist,
                            style = CalmTheme.type.caption,
                            color = c.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(Space.s))
            PlayButton(
                isPlaying = state.isPlaying,
                onClick = { haptics.tap(); onPlayPause() },
                size = PlayButtonSize.Small,
            )
            IconAction(
                icon = Icons.Rounded.SkipNext,
                contentDescription = nextLabel,
                onClick = onNext,
                enabled = state.hasNext,
            )
        }
        MiniProgress(position)
    }
}

/**
 * Filet de progression au dégradé signature, 2 dp, au pied de la carte : seul à se recomposer au rythme de la
 * position. Décoratif pour TalkBack (le lecteur plein écran porte le curseur), mais sa valeur est
 * exposée pour les tests.
 */
@Composable
private fun MiniProgress(position: StateFlow<PlayerPosition>) {
    val current by position.collectAsStateWithLifecycle()
    val c = CalmTheme.colors
    val signature = Lumen.signature
    val progress = current.progress
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(c.ink.copy(alpha = 0.10f))
            .testTag(MiniPlayerTags.PROGRESS)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
    ) {
        Box(Modifier.fillMaxWidth(progress).height(2.dp).background(signature.horizontal()))
    }
}
