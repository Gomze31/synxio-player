package fr.synxio.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Stable roles shared by touch, wearable and web adapters. No application or data model. */
object Signature {
    val Indigo = Color(0xFF6366F1)
    val Violet = Color(0xFF8B5CF6)
    val Cyan = Color(0xFF22D3EE)
    val Night = Color(0xFF090B12)
    val Pearl = Color(0xFFF4F4FA)
    val Graphite = Color(0xFF171923)
    val LightAccent = Color(0xFF4542AC)
    val gradient = Brush.horizontalGradient(listOf(Indigo, Violet, Cyan))
    val Control = RoundedCornerShape(16.dp)
    val Dock = RoundedCornerShape(24.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Fold = RoundedCornerShape(24.dp)
    val Target = 48.dp
    val Inset = 18.dp
    val WideInset = 32.dp
}

object SynxioMotion {
    const val quick = 120
    const val standard = 220
    const val emphasis = 320
    const val damping = 0.78f
    const val stiffness = 360f
    const val tilt = 3f
    const val artworkMillis = 620
    fun offset(fraction: Float, reduced: Boolean): Float =
        if (reduced || !fraction.isFinite()) 0f else fraction.coerceIn(-1f, 1f)
}

object AdaptiveLayout {
    const val rail = 600
    const val split = 840
    const val short = 480
    fun columns(width: Float, minCell: Float, gap: Float): Int {
        if (width <= 0f || minCell <= 0f || !width.isFinite()) return 1
        val spacing = gap.coerceAtLeast(0f)
        return ((width + spacing) / (minCell + spacing)).toInt().coerceAtLeast(1)
    }
    fun leadFraction(width: Float): Float = when {
        width >= 1200f -> 0.43f
        width >= split -> 0.47f
        else -> 0.5f
    }
    fun compact(width: Float, font: Float) = width < 336f || font > 1.3f
}

/** Independent of the blur backend. All alpha values refer to the opaque fallback color. */
object FluidGlass {
    fun opacity(dark: Boolean, strength: Float, largeText: Boolean, blur: Boolean): Float {
        if (!blur || largeText) return 1f
        val depth = if (strength.isFinite()) strength.coerceIn(0f, 1f) else 0f
        return (if (dark) 0.91f else 0.93f) - 0.12f * depth
    }
}

object AmbientEngine {
    fun exposure(dark: Boolean, luminance: Float, amoled: Boolean): Float {
        val light = if (luminance.isFinite()) luminance.coerceIn(0f, 1f) else 0.5f
        return when {
            amoled -> 0.24f - 0.12f * light
            dark -> 0.48f - 0.26f * light
            else -> 0.18f + 0.15f * light
        }
    }
}

/** Maps a normalized signal to a legible display without clipping or creating data. */
object Pulse {
    fun peak(values: FloatArray, cell: Int, cells: Int): Float {
        if (cells <= 0 || cell !in 0 until cells || values.isEmpty()) return 0f
        val start = cell * values.size / cells
        val stop = maxOf(start + 1, (cell + 1) * values.size / cells)
        var peak = 0f
        for (i in start until stop) {
            val value = values[i]
            if (value.isFinite()) peak = maxOf(peak, value)
        }
        return peak.coerceAtMost(1f)
    }
}
