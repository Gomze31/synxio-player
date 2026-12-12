package fr.synxio.player.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import fr.synxio.player.ui.theme.calm.Lumen
import fr.synxio.player.ui.theme.calm.glow
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/** Lumen : boutons en pilule. */
private val ButtonShape = RoundedCornerShape(percent = 50)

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
    brush: Brush? = null,
) {
    var m = modifier.defaultMinSize(minWidth = Space.touchTarget, minHeight = Space.touchTarget).clip(ButtonShape)
    if (brush != null) m = m.background(brush, ButtonShape)
    else if (container != null) m = m.background(container, ButtonShape)
    if (outline != null) m = m.border(1.dp, outline, ButtonShape)
    Row(
        m.clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = Space.l),
        horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
        Text(text, style = CalmTheme.type.label, color = content, maxLines = 1)
    }
}

/** Action principale de l'écran : le dégradé signature. Un seul par écran. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = CalmTheme.colors
    val signature = Lumen.signature
    CalmButtonBody(
        text, onClick, modifier, enabled, icon,
        container = if (enabled) c.accent else c.surfaceSunken,
        content = if (enabled) signature.onColor else c.inkFaint,
        outline = null,
        brush = if (enabled) signature.brush() else null,
    )
}

/** Action secondaire : contour fin, texte encre. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val c = CalmTheme.colors
    CalmButtonBody(
        text, onClick, modifier, enabled, icon,
        container = null,
        content = if (enabled) c.ink else c.inkFaint,
        outline = c.hairline,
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

/** Tailles du bouton lecture. */
enum class PlayButtonSize(val dp: Dp) { Small(48.dp), Medium(64.dp), Large(72.dp) }

/** Cercle au dégradé signature, lueur de la même couleur, morph lecture/pause. */
@Composable
fun PlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: PlayButtonSize = PlayButtonSize.Medium,
) {
    val signature = Lumen.signature
    val label = stringResource(if (isPlaying) R.string.design_pause else R.string.design_play)
    Box(
        modifier
            .size(size.dp)
            .glow(CircleShape, signature.center, elevation = if (size == PlayButtonSize.Small) 10.dp else 22.dp)
            .clip(CircleShape)
            .background(signature.brush(), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseMorph(isPlaying, signature.onColor, Modifier.size(size.dp * 0.46f))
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
