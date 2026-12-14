package fr.synxio.player.ui.theme.calm

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Identité commune. Les éléments interactifs utilisent les couleurs sémantiques de CalmTheme. */
object Fluid {
    val Indigo = Color(0xFF818CFF)
    val Violet = Color(0xFFC09BFF)
    val Cyan = Color(0xFF54E5FF)
    val Graphite = Color(0xFF101118)
    val LightAccent = Color(0xFF4542AC)
    val Signature = Brush.horizontalGradient(listOf(Indigo, Violet, Cyan))
    fun mixVeil(c: CalmColors) = Brush.horizontalGradient(listOf(
        c.surface.copy(alpha = 0.98f), c.surface.copy(alpha = 0.90f),
        if (c.isDark) Violet.copy(alpha = 0.16f) else Indigo.copy(alpha = 0.10f),
    ))
    fun coverRim(c: CalmColors) = Brush.linearGradient(listOf(
        c.accent.copy(alpha = 0.8f), c.surface.copy(alpha = 0.12f), Violet.copy(alpha = 0.62f),
    ))
    val Control = RoundedCornerShape(Radii.small, Radii.large, Radii.small, Radii.large)
    val Sheet = RoundedCornerShape(topStart = Radii.xlarge, topEnd = Radii.xlarge)
    val Dock = RoundedCornerShape(Radii.large)

    object Depth {
        val Rest = 0.dp
        val Card = 6.dp
        val Focus = 18.dp
        val Glass = 24.dp
        val Ambient = 52.dp
    }

    object Motion {
        const val ArtworkMillis = 620
        const val Damping = 0.78f
        const val Stiffness = 360f
        const val ArtTilt = 3f
    }
}
