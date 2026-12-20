package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.AuroraPalette
import androidx.compose.runtime.remember
import androidx.compose.material3.SliderState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import fr.synxio.player.R
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import fr.synxio.player.ui.theme.calm.drawWave
import fr.synxio.player.ui.theme.calm.rememberWaveMotion
import fr.synxio.player.ui.theme.calm.Space

/**
 * Curseur de progression Onde : la part écoulée est l'onde (elle ondule pendant la lecture,
 * [playing], et retombe à plat en pause), dans la couleur primaire ; le reste est une piste plate
 * tonale, séparée du pouce par un jour de 6 dp ; le pouce est une barre verticale de 4 × 28 dp
 * (Material 3 Expressive). [valueDescription] : position lisible (ex. « 1:23 sur 3:45 »). La zone
 * tactile (48 dp) déborde la piste. [value] est dans 0..1.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    playing: Boolean = false,
    contentDescription: String = stringResource(R.string.design_progress),
    valueDescription: String? = null,
) {
    val c = CalmTheme.colors
    val scheme = MaterialTheme.colorScheme
    val active = if (enabled) c.accent else c.inkFaint
    val rest = scheme.secondaryContainer
    val wave = rememberWaveMotion(playing && enabled)
    val slider = remember { SliderState() }
    slider.value = value.coerceIn(0f, 1f)
    Slider(
        state = slider,
        onValueChange = onValueChange,
        modifier = modifier.semantics {
            this.contentDescription = contentDescription
            if (valueDescription != null) stateDescription = valueDescription
        },
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(thumbColor = active, activeTrackColor = active, inactiveTrackColor = rest),
        thumb = {
            // Zone tactile de 48 dp ; le pouce visible est une barre de 4 × 28 dp.
            Box(Modifier.size(Space.touchTarget), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 14.dp, height = 14.dp).background(active, CircleShape))
            }
        },
        track = { state ->
            val fraction = state.value.coerceIn(0f, 1f)
            // Graduations fixes, sans simuler une analyse audio. Le spectre réel
            // reste un calque distinct activé dans les réglages.
            val ink = c.ink
            val gradient = AuroraPalette.scale(active)
            Canvas(Modifier.fillMaxWidth().height(36.dp)) {
                val count = (size.width / 4.dp.toPx()).toInt().coerceIn(1, 120)
                for (i in 0 until count) {
                    val dx = (i + .5f) * size.width / count
                    val h = if (i % 5 == 0) 10.dp.toPx() else 5.dp.toPx()
                    val mid = size.height / 2f
                    drawLine(gradient, Offset(dx, mid-h), Offset(dx, mid+h),
                        strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
                        alpha = if (i < fraction * count) .9f else .24f)
                }
                val stroke = 4.dp.toPx()
                val gap = 7.dp.toPx()
                val cy = size.height / 2f
                val x = size.width * fraction
                drawWave(
                    from = stroke / 2f,
                    to = (x - gap).coerceAtLeast(stroke / 2f),
                    centerY = cy,
                    amplitude = 2.dp.toPx() * wave.amplitude.value,
                    wavelength = 30.dp.toPx(),
                    phase = wave.phase.value,
                    color = active,
                    strokeWidth = stroke,
                )
                val restFrom = x + gap
                val restTo = size.width - stroke / 2f
                if (restFrom < restTo) drawLine(ink.copy(.25f), Offset(restFrom, cy), Offset(restTo, cy), stroke, StrokeCap.Round)
            }
        },
    )
}

/**
 * Filet de progression du mini-lecteur : l'onde, fine (2 dp, amplitude 2 dp), sur une piste tonale.
 * [progress] est lu au dessin seulement : le rythme de la position ne recompose rien.
 */
@Composable
fun WaveLine(progress: () -> Float, playing: Boolean, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val rest = c.ink.copy(alpha = 0.12f)
    val wave = rememberWaveMotion(playing)
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val stroke = 2.dp.toPx()
        val cy = size.height / 2f
        val x = size.width * progress().coerceIn(0f, 1f)
        drawLine(rest, Offset(x, cy), Offset(size.width, cy), stroke)
        drawWave(0f, x, cy, 2.dp.toPx() * wave.amplitude.value, 22.dp.toPx(), wave.phase.value, c.accent, stroke)
    }
}
