package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.playback.pulse.AudioPulse
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Fluid
import fr.synxio.player.ui.theme.calm.LocalGlowEffects
import kotlinx.coroutines.flow.StateFlow

internal val LocalSpectrum = staticCompositionLocalOf<StateFlow<AudioPulse>?> { null }

internal fun spectrumEnabled(optedIn: Boolean, playing: Boolean, effects: Boolean, reduced: Boolean) =
    optedIn && playing && effects && !reduced

/** Aucun abonnement à l'arrêt. La lecture du flux reste dans la phase de dessin. */
@Composable
internal fun FluidSpectrum(playing: Boolean, modifier: Modifier) {
    val source = LocalSpectrum.current
    if (!spectrumEnabled(source != null, playing, LocalGlowEffects.current, CalmTheme.reduceMotion)) return
    val pulse = source?.collectAsStateWithLifecycle() ?: return
    Canvas(modifier) {
        val bands = pulse.value.bands
        if (bands.isEmpty() || size.minDimension <= 0f) return@Canvas
        val step = size.width / bands.size
        val stroke = minOf(step * 0.46f, size.height * 0.16f)
        for (i in bands.indices) {
            val value = bands[i].coerceIn(0f, 1f)
            if (value <= 0.01f) continue
            val x = (i + 0.5f) * step
            val half = (size.height - stroke) * value * 0.5f
            drawLine(Fluid.Signature, Offset(x, center.y - half), Offset(x, center.y + half),
                strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
