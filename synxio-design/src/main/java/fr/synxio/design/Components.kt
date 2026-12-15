package fr.synxio.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Le S et ses deux échos partagent la géométrie des icônes Android et du SVG. */
@Composable
fun SignatureMark(modifier: Modifier, color: Color) {
    val wave = remember { PathParser().parsePathString("M72 30 C69 38 63 40 56 40 H51 C44 40 44 45 50 47 L65 52 C81 58 74 78 57 78 H36 C39 70 45 68 52 68 H57 C64 68 64 63 58 61 L43 56 C27 50 34 30 51 30 Z").toPath() }
    val echoes = remember { PathParser().parsePathString("M27 50 Q26 57 34 62 L39 65 L34 71 Q21 64 27 50 Z M81 58 Q82 51 74 46 L69 43 L74 37 Q87 44 81 58 Z").toPath() }
    val gradient = remember {
        Brush.linearGradient(
            0f to Signature.Indigo, .46f to Signature.Violet, 1f to Signature.Cyan,
            start = Offset(34f, 78f), end = Offset(62f, 30f),
        )
    }
    Canvas(modifier) {
        val factor = size.minDimension / 60f
        if (factor <= 0f) return@Canvas
        withTransform({
            translate(center.x - 54f * factor, center.y - 54f * factor)
            scale(factor, factor, Offset.Zero)
        }) {
            drawPath(wave, gradient)
            drawPath(echoes, color)
        }
    }
}

@Composable
fun FoldSurface(color: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.clip(Signature.Fold).background(color).padding(16.dp), content = content)
}

/** The lambda is read only during draw. Suitable for levels, progress or telemetry. */
@Composable
fun SignalStrip(modifier: Modifier, samples: () -> FloatArray) {
    Canvas(modifier) {
        val data = samples()
        if (data.isEmpty() || size.minDimension <= 0f) return@Canvas
        val count = minOf(data.size, (size.width / 6.dp.toPx()).toInt().coerceAtLeast(1))
        val step = size.width / count
        val stroke = minOf(step * 0.42f, size.height * 0.14f)
        for (i in 0 until count) {
            val level = Pulse.peak(data, i, count)
            if (level <= 0.01f) continue
            val x = (i + 0.5f) * step
            val half = (size.height - stroke) * level * 0.5f
            drawLine(Signature.gradient, Offset(x, center.y - half), Offset(x, center.y + half),
                strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
