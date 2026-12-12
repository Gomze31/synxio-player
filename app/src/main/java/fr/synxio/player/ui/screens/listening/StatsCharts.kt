package fr.synxio.player.ui.screens.listening

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import java.time.DayOfWeek
import java.util.Locale

/** Clés de la carte `weekdayStats` du dépôt (identifiants de données, jamais affichés tels quels). */
internal val WEEKDAYS = listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")

/** Nom du jour d'indice [index] (0 = lundi) dans la langue de l'app. */
internal fun weekdayName(index: Int, locale: Locale, short: Boolean = false): String {
    val style = if (short) java.time.format.TextStyle.SHORT else java.time.format.TextStyle.FULL
    val name = DayOfWeek.of(index + 1).getDisplayName(style, locale)
    return if (short) name.trimEnd('.').replaceFirstChar { it.titlecase(locale) } else name
}

/** Barres horizontales, lisibles même avec des noms de genre longs. */
@Composable
internal fun GenreBars(genres: List<Pair<String, Int>>) {
    val c = CalmTheme.colors
    val max = genres.maxOf { it.second }.coerceAtLeast(1)
    val summary = stringResource(R.string.stats_genres_summary, genres.joinToString { (name, count) -> "$name, $count" })
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        genres.forEach { (name, count) ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = CalmTheme.type.body, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("$count", style = CalmTheme.type.label.tabular(), color = c.inkMuted)
                }
                ChartBar(count.toFloat() / max)
            }
        }
    }
}

/** Sept colonnes, du lundi au dimanche ; le jour le plus actif porte le nom en encre. */
@Composable
internal fun WeekdayChart(stats: Map<String, Int>) {
    val c = CalmTheme.colors
    val names = rememberWeekdayNames()
    val max = (stats.values.maxOrNull() ?: 0).coerceAtLeast(1)
    val busiest = stats.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key
    val perDay = WEEKDAYS.withIndex().joinToString { (i, key) -> "${names[i].first} ${stats[key] ?: 0}" }
    val busiestIndex = busiest?.let { WEEKDAYS.indexOf(it) } ?: -1
    val summary = if (busiestIndex >= 0) {
        stringResource(R.string.stats_weekday_summary_busiest, perDay, names[busiestIndex].first)
    } else {
        stringResource(R.string.stats_weekday_summary, perDay)
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = summary },
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalAlignment = Alignment.Bottom,
    ) {
        WEEKDAYS.forEachIndexed { index, day ->
            val count = stats[day] ?: 0
            val isBusiest = day == busiest
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("$count", style = CalmTheme.type.caption.tabular(), color = if (isBusiest) c.ink else c.inkMuted, maxLines = 1)
                VerticalBar(count.toFloat() / max, Modifier.height(140.dp).fillMaxWidth(0.6f))
                Text(names[index].second, style = CalmTheme.type.caption, color = if (isBusiest) c.ink else c.inkMuted, maxLines = 1)
            }
        }
    }
}

/** Part de la bibliothèque déjà écoutée : anneau à l'accent sur piste creusée + légende chiffrée. */
@Composable
internal fun CoverageRing(played: Int, unplayed: Int) {
    val c = CalmTheme.colors
    val total = played + unplayed
    val fraction = if (total > 0) played.toFloat() / total else 0f
    val percent = (fraction * 100).toInt()
    val description = stringResource(R.string.stats_coverage_description, played, total, percent, unplayed)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        Box(Modifier.size(124.dp), contentAlignment = Alignment.Center) {
            val track = c.surfaceSunken
            val ink = c.accent
            Canvas(Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                val inset = stroke.width / 2
                val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
                val topLeft = Offset(inset, inset)
                drawArc(track, 0f, 360f, false, topLeft, arcSize, style = stroke)
                if (fraction > 0f) drawArc(ink, -90f, fraction * 360f, false, topLeft, arcSize, style = stroke)
            }
            Text("$percent %", style = CalmTheme.type.title.tabular(), color = c.ink)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Legend(c.accent, played, stringResource(R.string.stats_coverage_played))
            Legend(c.surfaceSunken, unplayed, stringResource(R.string.stats_coverage_unplayed), outlined = true)
        }
    }
}

@Composable
private fun Legend(color: Color, value: Int, label: String, outlined: Boolean = false) {
    val c = CalmTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
        Box(
            Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(color)
                .then(if (outlined) Modifier.border(1.dp, c.hairline, CircleShape) else Modifier),
        )
        Text("$value", style = CalmTheme.type.label.tabular(), color = c.ink)
        Text(label, style = CalmTheme.type.caption, color = c.inkMuted)
    }
}
