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

/** Le S et son éclat partagent la géométrie des icônes Android et du SVG. */
@Composable
fun SignatureMark(modifier: Modifier, color: Color) {
    val wave = remember { PathParser().parsePathString("M78 29 L71 40 H47 Q42 40 42 44 Q42 47 47 48 L64 50 C83 52 79 79 60 79 H29 L36 68 H60 Q66 68 66 64 Q66 61 61 60 L44 58 C25 56 29 29 48 29 Z").toPath() }
    val spark = remember { PathParser().parsePathString("M74 40 Q75 46 81 47 Q75 48 74 54 Q73 48 67 47 Q73 46 74 40 Z").toPath() }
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
            drawPath(spark, color)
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
