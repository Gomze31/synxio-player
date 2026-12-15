package fr.synxio.player.ui.theme.calm

import fr.synxio.design.Signature as SignatureTokens
import fr.synxio.design.SynxioMotion
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Identité commune. Les éléments interactifs utilisent les couleurs sémantiques de CalmTheme. */
object Fluid {
    val Indigo = SignatureTokens.Indigo
    val Violet = SignatureTokens.Violet
    val Cyan = SignatureTokens.Cyan
    val Graphite = SignatureTokens.Graphite
    val LightAccent = SignatureTokens.LightAccent
    val Signature = SignatureTokens.gradient
    // Cadran sur graphite fixe, y compris dans le thème clair.
    val OnGraphite = Color.White
    val OrbitLight = Brush.radialGradient(listOf(Indigo.copy(alpha = .24f), Color.Transparent))
    val OrbitTrack = OnGraphite.copy(alpha = .12f)
    val OrbitTick = OnGraphite.copy(alpha = .36f)
    val OrbitDetail = OnGraphite.copy(alpha = .82f)
    fun mixVeil(c: CalmColors) = Brush.horizontalGradient(listOf(
        c.surface.copy(alpha = 0.98f), c.surface.copy(alpha = 0.90f),
        if (c.isDark) Violet.copy(alpha = 0.16f) else Indigo.copy(alpha = 0.10f),
    ))
    fun coverRim(c: CalmColors) = Brush.linearGradient(listOf(
        c.accent.copy(alpha = 0.8f), c.surface.copy(alpha = 0.12f), Violet.copy(alpha = 0.62f),
    ))
    val Control = SignatureTokens.Control
    val Sheet = SignatureTokens.Sheet
    val Dock = SignatureTokens.Dock

    object Depth {
        val Rest = 0.dp
        val Card = 6.dp
        val Focus = 18.dp
        val Glass = 24.dp
        val Ambient = 52.dp
    }

    object Motion {
        const val ArtworkMillis = SynxioMotion.artworkMillis
        const val Damping = SynxioMotion.damping
        const val Stiffness = SynxioMotion.stiffness
        const val ArtTilt = SynxioMotion.tilt
    }
}
