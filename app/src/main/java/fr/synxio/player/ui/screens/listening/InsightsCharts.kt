package fr.synxio.player.ui.screens.listening

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.DayMinutes
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val HEATMAP_COLUMNS = 53
private const val HEATMAP_ROWS = 7

/** Teinte d'un palier : vide sur la piste creusée, puis quatre paliers d'opacité de l'accent. */
private fun heatColor(level: Int, empty: Color, accent: Color): Color =
    if (level == 0) empty else accent.copy(alpha = 0.25f + 0.25f * level)

/**
 * 53 semaines × 7 jours, du lundi en haut au dimanche en bas, la dernière colonne se terminant
 * aujourd'hui. Cinq paliers de l'accent : vide, puis quarts du jour le plus écouté. Toucher une
 * case affiche « 12 mars · 48 min » sous la grille ; au départ, la case du jour.
 */
@Composable
internal fun HeatmapChart(heatmap: List<DayMinutes>) {
    val c = CalmTheme.colors
    val max = remember(heatmap) { heatmap.maxOfOrNull { it.minutes } ?: 0 }
    val best = remember(heatmap) { heatmap.maxByOrNull { it.minutes } }
    val total = remember(heatmap) { heatmap.sumOf { it.minutes } }
    // Décalage de la première case pour que chaque colonne commence un lundi.
    val offset = remember(heatmap) { heatmap.firstOrNull()?.date?.dayOfWeek?.value?.minus(1) ?: 0 }
    var selected by remember(heatmap) { mutableStateOf(heatmap.lastOrNull()) }
    val measurer = rememberTextMeasurer()
    val labelStyle = CalmTheme.type.caption.copy(color = c.inkMuted, fontSize = 11.sp)
    val locale = AppLocale.current()
    val description = if (best != null && best.minutes > 0) {
        stringResource(R.string.stats_insights_heatmap_description_best, formatMinutes(total), formatDay(best.date, locale), formatMinutes(best.minutes))
    } else {
        stringResource(R.string.stats_insights_heatmap_description, formatMinutes(total))
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = description }) {
        val gap = 2.dp
        val labelHeight = 16.dp
        Canvas(
            Modifier
                .fillMaxWidth()
                // Hauteur dérivée de la largeur : 7 lignes de cases carrées + les repères de mois.
                .heatmapHeight(gap, labelHeight)
                .pointerInput(heatmap, offset) {
                    detectTapGestures { tap ->
                        val gapPx = gap.toPx()
                        val cell = (size.width - gapPx * (HEATMAP_COLUMNS - 1)) / HEATMAP_COLUMNS
                        val column = (tap.x / (cell + gapPx)).toInt()
                        val row = ((tap.y - labelHeight.toPx()) / (cell + gapPx)).toInt()
                        if (column !in 0 until HEATMAP_COLUMNS || row !in 0 until HEATMAP_ROWS) return@detectTapGestures
                        heatmap.getOrNull(column * HEATMAP_ROWS + row - offset)?.let { selected = it }
                    }
                },
        ) {
            val gapPx = gap.toPx()
            val cell = (size.width - gapPx * (HEATMAP_COLUMNS - 1)) / HEATMAP_COLUMNS
            val top = labelHeight.toPx()
            val radius = CornerRadius(cell * 0.25f)
            var lastMonth: Month? = null
            heatmap.forEachIndexed { i, day ->
                val gridIndex = i + offset
                val column = gridIndex / HEATMAP_ROWS
                val x = column * (cell + gapPx)
                val y = top + (gridIndex % HEATMAP_ROWS) * (cell + gapPx)
                drawRoundRect(heatColor(heatLevel(day.minutes, max), c.surfaceSunken, c.accent), Offset(x, y), Size(cell, cell), radius)
                if (day == selected) {
                    drawRoundRect(c.ink, Offset(x, y), Size(cell, cell), radius, style = Stroke(width = 1.5.dp.toPx()))
                }
                // Repère du mois au-dessus de la colonne où il commence (sauf tout à gauche, tronqué).
                if (day.date.month != lastMonth) {
                    if (lastMonth != null && column > 0) drawText(measurer.measure(shortMonth(day.date.month, locale), labelStyle), topLeft = Offset(x, 0f))
                    lastMonth = day.date.month
                }
            }
        }
        Spacer(Modifier.height(Space.m))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                selected?.let { "${formatDay(it.date, locale)} · ${formatMinutes(it.minutes)}" } ?: "",
                style = CalmTheme.type.label.tabular(),
                color = c.ink,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HeatLegend()
        }
    }
}

/** Les cinq paliers, du vide au plein, avec « moins » et « plus » aux extrémités. */
@Composable
private fun HeatLegend() {
    val c = CalmTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(stringResource(R.string.stats_insights_heatmap_less), style = CalmTheme.type.caption, color = c.inkMuted)
        (0..4).forEach { level ->
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(heatColor(level, c.surfaceSunken, c.accent)))
        }
        Text(stringResource(R.string.stats_insights_heatmap_more), style = CalmTheme.type.caption, color = c.inkMuted)
    }
}

/** 0 pour un jour vide, puis 1 à 4 par quarts du maximum. */
internal fun heatLevel(minutes: Int, max: Int): Int {
    if (minutes <= 0 || max <= 0) return 0
    return ((minutes * 4 + max - 1) / max).coerceIn(1, 4)
}

/** Hauteur = largeur / 53 × 7 (cases carrées) + repères : calculée en mesure, pas en composition. */
private fun Modifier.heatmapHeight(gap: Dp, labelHeight: Dp): Modifier = layout { measurable, constraints ->
    val gapPx = gap.roundToPx()
    val cell = (constraints.maxWidth - gapPx * (HEATMAP_COLUMNS - 1)) / HEATMAP_COLUMNS.toFloat()
    val height = (labelHeight.roundToPx() + cell * HEATMAP_ROWS + gapPx * (HEATMAP_ROWS - 1)).roundToInt()
    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
    layout(placeable.width, height) { placeable.place(0, 0) }
}

/** « Janv. » → « Janv » : court, sans point, pour tenir au-dessus d'une colonne. */
private fun shortMonth(month: Month, locale: Locale): String =
    month.getDisplayName(DateTextStyle.SHORT, locale).trimEnd('.').replaceFirstChar { it.titlecase(locale) }

/**
 * Horloge de 24 h : minuit en haut, midi en bas, un rayon par heure dont la longueur suit les
 * minutes écoutées. L'heure de pointe est à l'accent, les autres en encre atténuée.
 */
@Composable
internal fun ClockChart(clock: IntArray, peakHour: Int?) {
    val c = CalmTheme.colors
    val max = remember(clock) { clock.maxOrNull() ?: 0 }
    val measurer = rememberTextMeasurer()
    val labelStyle = CalmTheme.type.caption.copy(color = c.inkMuted, fontSize = 11.sp)
    val moment = if (peakHour != null) stringResource(dayPartRes(peakHour)) else ""
    val description = if (peakHour != null) {
        stringResource(R.string.stats_insights_clock_description, peakHour, formatMinutes(clock[peakHour]), moment)
    } else {
        stringResource(R.string.stats_insights_clock_none_description)
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(172.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val outer = size.minDimension / 2 - 14.dp.toPx()
            val inner = outer * 0.3f
            // Le cadran : deux cercles fins.
            drawCircle(c.hairline, radius = outer, center = center, style = Stroke(width = 1.dp.toPx()))
            drawCircle(c.hairline, radius = inner, center = center, style = Stroke(width = 1.dp.toPx()))
            val sweep = 360f / 24
            for (hour in 0 until 24) {
                val minutes = clock[hour]
                if (minutes <= 0 || max <= 0) continue
                val length = (outer - inner) * (minutes.toFloat() / max)
                val radius = inner + length / 2
                val color = if (hour == peakHour) c.accent else c.inkMuted.copy(alpha = 0.55f)
                drawArc(
                    color, -90f + hour * sweep + 1.5f, sweep - 3f, false,
                    Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2), style = Stroke(width = length),
                )
            }
            // Repères : 0 h en haut, 6 h à droite, 12 h en bas, 18 h à gauche.
            listOf(0, 6, 12, 18).forEach { hour ->
                val angle = Math.toRadians((-90f + hour * sweep).toDouble())
                val r = outer + 8.dp.toPx()
                val text = measurer.measure("$hour h", labelStyle)
                drawText(text, topLeft = Offset(center.x + r * cos(angle).toFloat() - text.size.width / 2, center.y + r * sin(angle).toFloat() - text.size.height / 2))
            }
        }
        Spacer(Modifier.width(Space.l))
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            if (peakHour != null) {
                Text(stringResource(R.string.stats_insights_clock_peak, peakHour), style = CalmTheme.type.bodyStrong.tabular(), color = c.ink)
                Text(stringResource(R.string.stats_insights_clock_mostly, moment), style = CalmTheme.type.caption, color = c.inkMuted)
                Text(stringResource(R.string.stats_insights_clock_peak_total, formatMinutes(clock[peakHour])), style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
            } else {
                Text(stringResource(R.string.stats_insights_clock_empty), style = CalmTheme.type.body, color = c.inkMuted)
            }
        }
    }
}

@StringRes
private fun dayPartRes(hour: Int): Int = when (hour) {
    in 5..11 -> R.string.stats_insights_daypart_morning
    in 12..17 -> R.string.stats_insights_daypart_afternoon
    in 18..22 -> R.string.stats_insights_daypart_evening
    else -> R.string.stats_insights_daypart_night
}

/** « 12 mars », « 1er avril » en français ; « March 12 » sinon. */
private fun formatDay(date: LocalDate, locale: Locale): String {
    if (locale.language != Locale.FRENCH.language) return DateTimeFormatter.ofPattern("MMMM d", locale).format(date)
    val day = if (date.dayOfMonth == 1) "1er" else "${date.dayOfMonth}"
    return "$day ${date.month.getDisplayName(DateTextStyle.FULL, locale)}"
}
