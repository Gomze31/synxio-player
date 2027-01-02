package fr.synxio.player.ui.theme.calm

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import fr.synxio.player.R
import fr.synxio.player.data.repo.Occasion
import fr.synxio.player.ui.design.SecondaryButton
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val LOOP = 12_000

@Composable
internal fun seasonalPhase(animate: Boolean): State<Float>? {
    if (!animate) return null
    return rememberInfiniteTransition(label = "season").animateFloat(
        0f, 1f, infiniteRepeatable(tween(LOOP, easing = LinearEasing)), label = "seasonPhase",
    )
}

/** Le décor reste sous le contenu, sans intercepter les gestes ni masquer les commandes. */
@Composable
internal fun BoxScope.SeasonalBackdrop() {
    val season = LocalSeason.current ?: return
    if (!season.style.background || !LocalGlowEffects.current) return
    val colors = CalmTheme.colors
    val black = colors.background == Color.Black
    if (black) return
    val skin = season.occasion.skin
    val phase = seasonalPhase(season.style.illustration && season.style.animation && !CalmTheme.reduceMotion)
    season.style.image?.let { uri ->
        AsyncImage(uri, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, alpha = .10f)
    }
    val glow = remember(skin, colors.isDark) {
        Brush.linearGradient(listOf(
            skin.first.copy(if (colors.isDark) .21f else .05f),
            Color.Transparent, skin.light.copy(if (colors.isDark) .08f else .05f),
        ))
    }
    Box(Modifier.matchParentSize().background(glow))
    if (season.style.illustration) {
        Canvas(Modifier.matchParentSize()) {
            drawSeason(season, phase?.value ?: .36f, if (colors.isDark) .22f else .15f, false)
        }
    }
}

@Composable
internal fun Celebration(season: Season, close: () -> Unit) {
    val time = seasonalPhase(true)
    LaunchedEffect(season) {
        delay(LOOP.toLong())
        close()
    }
    val label = stringResource(R.string.common_action_close)
    Dialog(close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(season.occasion.skin.night)
            .clickable(role = Role.Button, onClickLabel = label, onClick = close).systemBarsPadding()) {
            Canvas(Modifier.matchParentSize()) {
                drawSeason(season, time?.value ?: 0f, 1f, true)
            }
            Text(season.title, style = CalmTheme.type.headline, color = Color.White,
                modifier = Modifier.align(Alignment.Center).background(season.occasion.skin.night.copy(.88f),
                    season.occasion.skin.shapes.large).padding(Space.l))
            SecondaryButton(label, close, Modifier.align(Alignment.BottomCenter).padding(Space.xl))
        }
    }
}

private val rays = List(32) { ray ->
    val angle = 2 * PI * ray / 32
    Offset(cos(angle).toFloat(), sin(angle).toFloat())
}

internal fun DrawScope.firework(origin: Offset, radius: Float, progress: Float, tint: Color, alpha: Float) {
    if (progress < .23f) {
        val travel = 1f - progress / .23f
        val head = origin + Offset(-radius * .23f * travel, radius * 2.2f * travel)
        val trail = Offset(-radius * .06f, radius * .44f)
        drawLine(tint.copy(alpha * .3f), head, head + trail, 4.dp.toPx(), StrokeCap.Round)
        drawLine(tint.copy(alpha * .8f), head, head + trail * .72f, 1.4.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White.copy(alpha), 2.dp.toPx(), head)
        return
    }
    val age = (progress - .23f) / .77f
    val reach = 1f - (1f - age) * (1f - age)
    val weight = alpha * (1f - age * age)
    val gravity = Offset(0f, radius * age * age * .44f)
    val sparks = radius > 56.dp.toPx()
    if (sparks) drawCircle(tint.copy(weight * .08f), radius * (.14f + reach * .48f), origin)
    rays.forEachIndexed { index, vector ->
        val distance = radius * (.62f + (index % 5) * .095f)
        val head = origin + vector * (reach * distance) + gravity
        val tail = head - vector * (distance * (.24f + .13f * age) * reach)
        val color = if (index % 4 == 0) Color.White else tint
        if (sparks) {
            drawLine(tint.copy(weight * .24f), tail, head, 3.5.dp.toPx(), StrokeCap.Round)
            val ember = origin + vector * (distance * reach * .53f) + gravity * .62f
            drawCircle(color.copy(weight * .82f), 1.dp.toPx(), ember)
            val glint = .5f + .5f * cos(age * 19f + index * 3f)
            drawCircle(Color.White.copy(weight * glint), 1.3.dp.toPx(), head - vector * (radius * .12f))
        }
        drawLine(color.copy(weight * .85f), tail, head, 1.3.dp.toPx(), StrokeCap.Round)
        drawCircle(color.copy(weight), 1.6.dp.toPx(), head)
    }
}

private fun DrawScope.drawSeason(season: Season, phase: Float, alpha: Float, full: Boolean) {
    val skin = season.occasion.skin
    val count = if (full) 56 else 22
    if (season.occasion == Occasion.NEW_YEAR || season.occasion == Occasion.BIRTHDAY) {
        val radius = size.minDimension * if (full) .28f else .16f
        repeat(if (full) 5 else 3) { i ->
            val t = (phase * 3f + i * .37f) % 1f
            val x = if (i % 2 == 0) .24f + i * .09f else .76f - i * .06f
            val y = .16f + (i % 3) * .29f
            val color = when (i % 3) {
                0 -> skin.light
                1 -> season.seed
                else -> Color(0xff47dfea)
            }
            firework(Offset(size.width * x, size.height * y), radius * (.8f + .1f * (i % 3)), t, color, alpha)
        }
        if (season.occasion == Occasion.NEW_YEAR) return
    }
    val path = Path()
    repeat(count) { i ->
        val start = (i * 13 % count) / count.toFloat()
        val travel = (start + phase * (1 + i % 2)) % 1f
        val sway = sin(phase * 2 * PI + i).toFloat()
        val x = size.width * ((i * 17 % (count + 1)) / (count + 1f)) + sway * 13.dp.toPx()
        val rising = season.occasion == Occasion.VALENTINE || season.occasion == Occasion.HALLOWEEN
        val y = size.height * if (rising) 1f - travel else travel
        val center = Offset(x, y)
        val r = (3 + i % 4).dp.toPx() * if (full) 1.8f else 1f
        val tint = when (i % 3) {
            0 -> skin.light
            1 -> season.seed
            else -> if (full) Color.White else skin.light
        }.copy(alpha * (.55f + .4f * sway * sway))
        when (season.occasion) {
            Occasion.CHRISTMAS, Occasion.WINTER -> {
                if (i % 4 == 0) repeat(3) { j ->
                    rotate(j * 60f, center) {
                        drawLine(tint, center - Offset(r, 0f), center + Offset(r, 0f), 1.dp.toPx())
                    }
                } else drawCircle(tint, r * .46f, center)
            }
            Occasion.VALENTINE -> drawHeart(path, center, r, tint)
            Occasion.HALLOWEEN -> {
                val flap = .2f + .5f * sin((phase * 24 * PI + i)).toFloat()
                path.reset()
                path.moveTo(x, y + r)
                path.lineTo(x - r * 2, y - r * flap)
                path.lineTo(x - r * .5f, y - r * .1f)
                path.lineTo(x, y - r * .6f)
                path.lineTo(x + r * .5f, y - r * .1f)
                path.lineTo(x + r * 2, y - r * flap)
                path.close()
                drawPath(path, tint)
            }
            Occasion.SPRING, Occasion.AUTUMN -> rotate(phase * 360f + i * 31, center) {
                path.reset()
                path.moveTo(x, y - r)
                path.quadraticTo(x + r * 1.6f, y, x, y + r)
                path.quadraticTo(x - r * 1.6f, y, x, y - r)
                drawPath(path, tint)
                if (season.occasion == Occasion.AUTUMN) drawLine(tint, center, center + Offset(0f, r * 1.4f), 1.dp.toPx())
            }
            Occasion.SUMMER -> {
                drawCircle(tint, r * .65f, center)
                if (i % 4 == 0) drawCircle(tint.copy(tint.alpha * .4f), r * 1.6f, center)
            }
            else -> rotate(phase * 720f + i * 37, center) {
                drawLine(tint, center - Offset(0f, r), center + Offset(0f, r), r * .78f)
            }
        }
    }
}

internal fun DrawScope.drawHeart(path: Path, center: Offset, r: Float, color: Color) {
    val x = center.x
    val y = center.y
    path.reset()
    path.moveTo(x, y + .9f * r)
    path.cubicTo(x - 2f * r, y - .4f * r, x - .5f * r, y - 1.5f * r, x, y - .42f * r)
    path.cubicTo(x + .5f * r, y - 1.5f * r, x + 2f * r, y - .4f * r, x, y + .9f * r)
    drawPath(path, color)
}
