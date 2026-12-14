package fr.synxio.player.watch.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme

val Ink = fr.synxio.design.Signature.Graphite
val Ember = fr.synxio.design.Signature.Cyan

/** Fluid Experience sur montre : encre partout, accent de la pochette, texte clair. */
@Composable
fun WatchTheme(accent: Int, content: @Composable () -> Unit) {
    val primary = if (accent == 0) Ember else Color(accent)
    val onPrimary = if (primary.luminance() > 0.19f) Ink else Color.White
    val scheme = ColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primary.copy(alpha = 0.24f),
        onPrimaryContainer = Color.White,
        secondary = primary,
        onSecondary = onPrimary,
        background = Ink,
        onBackground = Color.White,
        surfaceContainer = Color(0xFF191A2D),
        surfaceContainerLow = Color(0xFF111220),
        surfaceContainerHigh = Color(0xFF24253B),
        onSurface = Color.White,
        onSurfaceVariant = Color.White.copy(alpha = 0.7f),
        outline = Color.White.copy(alpha = 0.3f),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
