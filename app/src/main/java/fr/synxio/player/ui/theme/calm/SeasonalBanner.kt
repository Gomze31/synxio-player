package fr.synxio.player.ui.theme.calm

import androidx.compose.foundation.clickable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import fr.synxio.player.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import fr.synxio.player.data.repo.Occasion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SeasonalBanner() {
    val season = LocalSeason.current ?: return
    val style = season.style
    if (!style.illustration) return
    val colors = CalmTheme.colors
    val animate = style.animation && !CalmTheme.reduceMotion
    val phase = seasonalPhase(animate)
    var show by remember(season) { mutableStateOf(false) }
    if (show && animate) Celebration(season) { show = false }
    val play = if (animate) {
        Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.season_play)) { show = true }
    } else Modifier
    Box(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)
            .clip(season.occasion.skin.shapes.large).background(colors.surface).heightIn(min = 84.dp).then(play),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (style.background) {
            style.image?.let { uri ->
                AsyncImage(uri, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                listOf(colors.surface, colors.surface.copy(.92f), season.seed.copy(.35f)),
            )))
        }
        Canvas(Modifier.matchParentSize()) {
            val t = phase?.value ?: 0f
            val radius = minOf(size.width * .15f, size.height * .38f)
            val center = Offset(size.width - radius * 1.65f, size.height / 2)
            val tint = colors.accent
            repeat(22) { i ->
                val x = size.width * (.58f + .41f * ((i * 17 % 23) / 23f))
                val y = size.height * ((i / 22f + t) % 1f)
                val snow = season.occasion == Occasion.CHRISTMAS || season.occasion == Occasion.WINTER
                val particle = if (snow) colors.ink else tint
                drawCircle(particle.copy(.55f), (1 + i % 3).dp.toPx(), Offset(x, y))
            }
            if (animate && season.occasion == Occasion.NEW_YEAR) {
                firework(center, radius, (t * 4f + .46f) % 1f, season.occasion.skin.light, 1f)
                firework(center - Offset(radius * 1.5f, radius * .15f), radius * .66f, (t * 4f + .1f) % 1f, tint, .9f)
            } else {
                drawMotif(season.occasion, center, radius, tint, colors.ink)
            }
        }
        Column(Modifier.fillMaxWidth(.62f).padding(Space.m)) {
            Text(season.title, style = CalmTheme.type.title, color = colors.ink)
            if (animate) Text(stringResource(R.string.season_play), style = CalmTheme.type.caption, color = colors.inkMuted)
        }
    }
}

private fun DrawScope.drawMotif(occasion: Occasion, center: Offset, r: Float, color: Color, ink: Color) {
    fun point(x: Float, y: Float) = center + Offset(x * r, y * r)
    when (occasion) {
        Occasion.CHRISTMAS -> {
            repeat(3) { i ->
                val y = i * .48f - 1f
                val w = .47f + i * .24f
                val tree = Path().apply {
                    moveTo(center.x, point(0f, y).y)
                    lineTo(point(-w, y + .85f).x, point(0f, y + .85f).y)
                    lineTo(point(w, y + .85f).x, point(0f, y + .85f).y)
                    close()
                }
                drawPath(tree, Color(0xff137766 + i * 0x00080b05))
                drawCircle(color, r * .1f, point(if (i % 2 == 0) .24f else -.28f, y + .58f))
            }
            drawCircle(color, r * .14f, point(0f, -1f))
        }
        Occasion.NEW_YEAR, Occasion.BIRTHDAY, Occasion.CUSTOM -> {
            repeat(16) { i ->
                rotate(i * 22.5f, center) {
                    val stroke = if (i % 2 == 0) color else ink
                    drawLine(stroke, point(.26f, 0f), point(.82f, 0f), r * .055f)
                    drawCircle(stroke, r * .06f, point(1f, 0f))
                }
            }
        }
        Occasion.VALENTINE -> {
            drawHeart(Path(), center, r, color)
        }
        Occasion.HALLOWEEN -> {
            drawCircle(color, r * .86f, center)
            drawLine(ink, point(0f, -.74f), point(.12f, -1f), r * .14f)
            drawCircle(Color(0xff241630), r * .15f, point(-.35f, -.15f))
            drawCircle(Color(0xff241630), r * .15f, point(.35f, -.15f))
            drawArc(Color(0xff241630), 15f, 150f, false, point(-.54f, -.38f), androidx.compose.ui.geometry.Size(r * 1.08f, r * .9f), style = Stroke(r * .12f))
        }
        Occasion.WINTER -> repeat(6) { i ->
            rotate(i * 60f, center) {
                drawLine(color, center, point(0f, -1f), r * .07f)
                drawLine(color, point(0f, -.55f), point(-.25f, -.8f), r * .07f)
                drawLine(color, point(0f, -.55f), point(.25f, -.8f), r * .07f)
            }
        }
        Occasion.SPRING, Occasion.SUMMER, Occasion.AUTUMN -> {
            val petals = if (occasion == Occasion.SUMMER) 12 else 6
            repeat(petals) { i ->
                val angle = 2 * PI * i / petals
                val offset = point(.65f * cos(angle).toFloat(), .65f * sin(angle).toFloat())
                drawCircle(color.copy(.75f), r * if (petals == 6) .37f else .15f, offset)
            }
            drawCircle(if (occasion == Occasion.SPRING) Color(0xffefb360) else color, r * .44f, center)
        }
    }
}
