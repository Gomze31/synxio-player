package fr.synxio.player.ui.theme.calm

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal fun auroraAction() = Brush.horizontalGradient(listOf(Color(0xFF9920D6), Color(0xFF5931D7)))

@Composable
internal fun Modifier.auroraPanel(radius: Dp = 16.dp, strength: Float = .11f): Modifier {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(radius)
    val hue = Color(0xFF9858FF)
    return clip(shape).background(Brush.linearGradient(listOf(
        lerp(c.surface, hue, strength), c.surface, lerp(c.surface, c.accent, strength * .48f)
    ))).border(1.dp, Brush.linearGradient(listOf(
        hue.copy(.32f), c.ink.copy(.07f), c.accent.copy(.22f)
    )), shape)
}

internal object AuroraPalette {
    val Night = Color(0xFF08091A)
    val StageEdge = Color(0x556F6FC3)
    val Lilac = Color(0xFFD8CCFF)
    val Ice = Color(0xFF49F5FF)
    val Spotlight = Brush.horizontalGradient(0f to Night.copy(.96f), .45f to Night.copy(.77f), .86f to Night.copy(.06f))
    val Action = auroraAction()
    val Disc = Brush.radialGradient(listOf(Color(0xFF113553), Color(0xFF070B19)))
    val Favorites = Brush.linearGradient(listOf(Color(0xFF481487), Color(0xFF2D2064), Color(0xFF094765)))
    fun discRim(accent: Color) = Brush.linearGradient(listOf(Color(0xFFA76AFF), Color(0xFF28F2FC), accent))
    fun scale(active: Color) = Brush.horizontalGradient(listOf(Color(0xFFB338F6), active))
    fun handle(c: CalmColors) = Brush.horizontalGradient(listOf(Fluid.Violet, c.accent))
    fun player(c: CalmColors) = Brush.linearGradient(listOf(Color(0xFF9939ED).copy(.27f), Color.Transparent, c.background.copy(.9f)))
    fun rail(c: CalmColors) = Brush.verticalGradient(listOf(c.surface, c.background, c.surfaceRaised))
    fun dock(c: CalmColors, art: Color?) = Brush.horizontalGradient(listOf(
        lerp(c.surfaceRaised, art ?: Fluid.Violet, .34f), c.surfaceRaised, lerp(c.surfaceRaised, c.accent, .16f)))
}
