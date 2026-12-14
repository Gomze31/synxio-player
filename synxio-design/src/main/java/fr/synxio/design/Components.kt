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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Two offset strokes. Decorative, always paired with a label or an explicit role. */
@Composable
fun SignatureMark(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = minOf(w * 0.31f, h * 0.22f)
        if (stroke <= 0f) return@Canvas
        drawLine(color, Offset(w * 0.20f, h * 0.85f), Offset(w * 0.47f, h * 0.19f), stroke, StrokeCap.Round)
        drawLine(Signature.gradient, Offset(w * 0.56f, h * 0.80f), Offset(w * 0.83f, h * 0.14f),
            strokeWidth = stroke, cap = StrokeCap.Round)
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
