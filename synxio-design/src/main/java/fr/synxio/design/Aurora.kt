package fr.synxio.design

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/** A cached nocturnal landscape. The skyline changes with the selection, never with recomposition. */
fun Modifier.auroraHorizon(seed: Int, tint: Color = Signature.Cyan): Modifier = drawWithCache {
    val w = size.width
    val h = size.height
    val sun = Offset(.758f * w, .49f * h)
    val radius = minOf(.176f * w, .345f * h).coerceAtLeast(1f)
    val night = Color(0xFF100D24)
    val sky = Brush.verticalGradient(listOf(night, Color(0xFF392473), Color(0xFFB05BAB), night))
    val glow = Brush.radialGradient(listOf(tint.copy(.94f), Signature.Indigo.copy(.45f), Color.Transparent),
        Offset(w * .92f, h * .54f), radius * 2.3f)
    val rim = Brush.linearGradient(listOf(Color(0xFFFF98EB), Color.White, Signature.Cyan),
        sun - Offset(radius, 0f), sun + Offset(radius, 0f))
    val eclipse = Brush.verticalGradient(listOf(Color(0xFF18173F), Color(0x663B427C)), sun.y-radius, sun.y+radius)
    val rng = Random(seed)
    val stars = List(80) { Offset(w * rng.nextFloat(), h * rng.nextFloat() * .55f) }
    val mountains = listOf(
        floatArrayOf(.64f,.52f,.61f,.48f,.57f,.44f,.56f,.59f,.48f,.60f,.49f),
        floatArrayOf(.58f,.64f,.56f,.66f,.58f,.65f,.58f,.42f,.61f,.57f,.48f),
        floatArrayOf(.62f,.72f,.60f,.68f,.53f,.61f,.69f,.72f,.66f,.63f,.54f),
        floatArrayOf(.76f,.65f,.69f,.75f,.63f,.70f,.76f,.81f,.78f,.72f,.67f),
        floatArrayOf(.86f,.91f,.86f,.78f,.82f,.91f,.92f,.96f,.86f,.81f,.74f),
    ).mapIndexed { i, peaks ->
        val path = Path().apply {
            moveTo(0f,h)
            for (j in 0 until 240) {
                val k = j / 24
                val y = peaks[k] + (peaks[k+1]-peaks[k]) * (j % 24) / 24f
                lineTo(w * j / 240f, h * (y + rng.nextFloat() * .018f))
            }
            lineTo(w, peaks.last()*h)
            lineTo(w,h)
            close()
        }
        val color = listOf(0xFF7957B2,0xFF423589,0xFF2C245E,0xFF191735,0xFF0B0B1C)[i]
        path to Brush.verticalGradient(listOf(Color(color), night), h*(.42f+i*.08f), h)
    }
    val fade = Brush.horizontalGradient(0f to night, .36f to night.copy(.88f), .73f to night.copy(.06f))
    onDrawBehind {
        drawRect(sky)
        drawRect(glow)
        drawCircle(eclipse, radius, sun)
        stars.forEachIndexed { i, star ->
            drawCircle(Color.White.copy(if (i % 7 == 0) .9f else .5f), (if (i % 7 == 0) .85f else .46f).dp.toPx(), star)
        }
        for (i in 1..4) drawCircle(rim, radius, sun, .075f, Stroke((i * 3).dp.toPx()))
        drawCircle(rim, radius, sun, style = Stroke(1.6.dp.toPx()))
        mountains.forEach { (path, fill) ->
            drawPath(path, fill)
            drawPath(path, rim, .32f, Stroke(.45.dp.toPx()))
        }
        drawRect(fade)
    }
}

/** Soft light behind a heading or a player. No offscreen layer or live blur. */
fun Modifier.auroraLight(color: Color, strength: Float = .12f): Modifier = drawWithCache {
    val light = Brush.radialGradient(listOf(color.copy(strength), Color.Transparent),
        Offset(size.width * .78f, 0f), (size.width * .78f).coerceAtLeast(1f))
    onDrawBehind { drawRect(light) }
}
