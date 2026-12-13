package fr.synxio.player.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.AccentResolver
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.MorphShape
import fr.synxio.player.ui.theme.calm.PlayMorph
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Onde : boutons en pilule qui se resserrent sous le doigt (coins de 50 % à 30 %, ressort), comme les
 * boutons Material 3 Expressive. « Réduire les animations » : forme fixe.
 */
@Composable
private fun pressShape(pressed: Boolean): RoundedCornerShape {
    val reduce = CalmTheme.reduceMotion
    val percent by animateFloatAsState(
        targetValue = if (pressed && !reduce) 30f else 50f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "buttonPress",
    )
    return RoundedCornerShape(percent = percent.toInt())
}

@Composable
private fun CalmButtonBody(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    icon: ImageVector?,
    container: Color?,
    content: Color,
    outline: Color?,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = pressShape(interaction.collectIsPressedAsState().value)
    var m = modifier.defaultMinSize(minWidth = Space.touchTarget, minHeight = Space.touchTarget).clip(shape)
    if (container != null) m = m.background(container, shape)
    if (outline != null) m = m.border(1.dp, outline, shape)
    Row(
        m.clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.xl),
        horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Text(text, style = CalmTheme.type.label, color = content, maxLines = 1)
    }
}

/** Action principale de l'écran : bouton plein, couleur primaire de la palette. Un seul par écran. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = CalmTheme.colors
    CalmButtonBody(
        text, onClick, modifier, enabled, icon,
        container = if (enabled) c.accent else c.surfaceSunken,
        content = if (enabled) c.onAccent else c.inkFaint,
        outline = null,
    )
}

/** Action secondaire : bouton tonal (conteneur secondaire de la palette), lisible sur le verre. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = CalmTheme.colors
    val scheme = MaterialTheme.colorScheme
    CalmButtonBody(
        text, onClick, modifier, enabled, icon,
        container = if (enabled) scheme.secondaryContainer else c.surfaceSunken,
        content = if (enabled) scheme.onSecondaryContainer else c.inkFaint,
        outline = null,
    )
}

/**
 * Confirmation d'une action destructive (supprimer une playlist, un fichier) : fond danger,
 * texte au meilleur contraste sur ce fond.
 */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = CalmTheme.colors
    CalmButtonBody(
        text, onClick, modifier, enabled, icon,
        container = if (enabled) c.danger else c.surfaceSunken,
        content = if (enabled) AccentResolver.onAccent(c.danger) else c.inkFaint,
        outline = null,
    )
}

/** Action tertiaire : texte seul. */
@Composable
fun CalmTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = CalmTheme.colors
    CalmButtonBody(
        text, onClick, modifier, enabled, icon = null,
        container = null,
        content = if (enabled) c.ink else c.inkFaint,
        outline = null,
    )
}

/** Bouton icône, cible de 48 dp, icône de 24 dp. [contentDescription] est obligatoire. */
@Composable
fun IconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = CalmTheme.colors.ink,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(Space.touchTarget)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else CalmTheme.colors.inkFaint, modifier = Modifier.size(24.dp))
    }
}

/**
 * Bouton icône tonal des commandes de transport (précédent, suivant) : pilule au conteneur secondaire
 * de 64 × 56 dp qui se resserre sous le doigt, encadrant le bouton lecture comme un groupe de boutons
 * Material 3 Expressive. [contentDescription] est obligatoire.
 */
@Composable
fun TonalIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = CalmTheme.colors
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val shape = pressShape(interaction.collectIsPressedAsState().value)
    Box(
        modifier
            .size(width = 64.dp, height = 56.dp)
            .clip(shape)
            .background(if (enabled) scheme.secondaryContainer else c.surfaceSunken, shape)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) scheme.onSecondaryContainer else c.inkFaint, modifier = Modifier.size(28.dp))
    }
}

/** Tailles du bouton lecture. */
enum class PlayButtonSize(val dp: Dp) { Small(48.dp), Medium(64.dp), Large(84.dp) }

/**
 * Bouton lecture Onde : couleur primaire de la palette, forme Material 3 Expressive qui passe du
 * « cookie » à neuf lobes (à l'arrêt) au cercle (en lecture), icône lecture/pause qui se transforme,
 * léger enfoncement sous le doigt. « Réduire les animations » : changements nets.
 */
@Composable
fun PlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: PlayButtonSize = PlayButtonSize.Medium,
) {
    val c = CalmTheme.colors
    val reduce = CalmTheme.reduceMotion
    val label = stringResource(if (isPlaying) R.string.design_pause else R.string.design_play)
    val morph by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (reduce) snap() else spring(dampingRatio = 0.55f, stiffness = 300f),
        label = "playShape",
    )
    val interaction = remember { MutableInteractionSource() }
    val pressed = interaction.collectIsPressedAsState().value
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 700f),
        label = "playPress",
    )
    val shape = MorphShape(PlayMorph, morph, rotation = 20f * (1f - morph))
    Box(
        modifier
            .size(size.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(c.accent, shape)
            .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseMorph(isPlaying, c.onAccent, Modifier.size(size.dp * 0.42f))
    }
}

@Composable
private fun PlayPauseMorph(isPlaying: Boolean, color: Color, modifier: Modifier) {
    val reduce = CalmTheme.reduceMotion
    val p by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = if (reduce) snap() else tween(CalmMotion.STANDARD, easing = CalmMotion.Spatial),
        label = "playPauseMorph",
    )
    val path = remember { Path() }
    Canvas(modifier) {
        val s = size.minDimension
        val ox = (size.width - s) / 2f
        val oy = (size.height - s) / 2f
        fun quad(play: FloatArray, pause: FloatArray) {
            path.reset()
            for (i in 0 until 4) {
                val x = ox + s * (play[i * 2] + (pause[i * 2] - play[i * 2]) * p)
                val y = oy + s * (play[i * 2 + 1] + (pause[i * 2 + 1] - play[i * 2 + 1]) * p)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
        quad(PLAY_LEFT, PAUSE_LEFT)
        quad(PLAY_RIGHT, PAUSE_RIGHT)
    }
}

// Quatre sommets par moitié, (lecture) -> (pause). Triangle décalé à droite : centré optiquement.
private val PLAY_LEFT = floatArrayOf(0.32f, 0.20f, 0.58f, 0.35f, 0.58f, 0.65f, 0.32f, 0.80f)
private val PLAY_RIGHT = floatArrayOf(0.58f, 0.35f, 0.84f, 0.50f, 0.84f, 0.50f, 0.58f, 0.65f)
private val PAUSE_LEFT = floatArrayOf(0.26f, 0.22f, 0.43f, 0.22f, 0.43f, 0.78f, 0.26f, 0.78f)
private val PAUSE_RIGHT = floatArrayOf(0.57f, 0.22f, 0.74f, 0.22f, 0.74f, 0.78f, 0.57f, 0.78f)
