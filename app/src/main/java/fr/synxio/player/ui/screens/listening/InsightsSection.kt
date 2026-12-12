package fr.synxio.player.ui.screens.listening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.MonthOverMonth
import fr.synxio.player.data.model.Streak
import fr.synxio.player.data.model.Tempo
import fr.synxio.player.data.model.TempoBand
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Le volet « Insights » : la série de jours et la semaine, une année en heatmap, l'horloge des
 * heures, le mois face au précédent, le tempo, les premières fois. Tout vient d'un seul
 * [fr.synxio.player.data.model.Insights] calculé hors du thread principal ; chaque graphique porte
 * une description qui le résume en mots pour TalkBack.
 */
internal fun LazyListScope.insightsItems(state: StatsState, actions: StatsActions) {
    // Premier calcul en cours : rien plutôt qu'un squelette qui clignote une demi-seconde.
    val insights = state.insights ?: return
    if (insights.isEmpty) {
        item(key = "ins-empty", contentType = "empty") {
            EmptyState(
                title = stringResource(R.string.stats_insights_empty_title),
                message = stringResource(R.string.stats_insights_empty_subtitle),
                icon = Icons.Rounded.Insights,
            )
        }
        return
    }
    item(key = "ins-streak", contentType = "tiles") { StreakTiles(insights.streak, insights.weekMinutes) }
    item(key = "ins-heatmap", contentType = "chart") {
        Column { SectionHeader(stringResource(R.string.stats_insights_heatmap_title)); HeatmapChart(insights.heatmap) }
    }
    item(key = "ins-clock", contentType = "chart") {
        Column { SectionHeader(stringResource(R.string.stats_insights_clock_title)); ClockChart(insights.clock, insights.peakHour) }
    }
    item(key = "ins-month", contentType = "chart") {
        Column { SectionHeader(stringResource(R.string.stats_insights_month_title)); MonthCompare(insights.monthOverMonth) }
    }
    item(key = "ins-tempo", contentType = "chart") {
        Column { SectionHeader(stringResource(R.string.stats_insights_tempo_title)); TempoBlock(insights.tempo) }
    }
    if (insights.firsts.isNotEmpty()) {
        item(key = "ins-firsts-title", contentType = "header") { SectionHeader(stringResource(R.string.stats_insights_firsts_title)) }
        val songs = insights.firsts.map { it.song }
        itemsIndexed(insights.firsts, key = { _, it -> "first-${it.song.id}" }, contentType = { _, _ -> "song" }) { index, first ->
            TrackRow(
                title = first.song.title,
                subtitle = first.song.displayArtist,
                onClick = { actions.onPlaySong(songs, index) },
                onLongClick = { actions.onSongMenu(first.song) },
                artworkModel = first.song.artworkUri,
                isCurrent = first.song.id == state.currentSongId,
                trailing = {
                    Text(
                        pluralStringResource(R.plurals.stats_insights_listens_count, first.playCount, first.playCount),
                        style = CalmTheme.type.caption.tabular(),
                        color = CalmTheme.colors.inkMuted,
                        maxLines = 1,
                    )
                    IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, first.song.title), { actions.onSongMenu(first.song) })
                },
            )
        }
    }
}

/** Deux chiffres côte à côte : la série de jours (et son record), la semaine en cours. */
@Composable
private fun StreakTiles(streak: Streak, weekMinutes: Int) {
    val streakLabel = if (streak.current > 0) {
        pluralStringResource(R.plurals.stats_insights_streak_label, streak.current)
    } else {
        stringResource(R.string.stats_insights_streak_none)
    }
    val record = when {
        streak.best > streak.current -> stringResource(R.string.stats_insights_streak_record, streak.best)
        streak.current > 0 -> stringResource(R.string.stats_insights_streak_is_record)
        else -> stringResource(R.string.stats_insights_streak_hint)
    }
    val week = formatMinutes(weekMinutes)
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m), horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
        Metric(
            value = if (streak.current > 0) "${streak.current}" else "—",
            label = streakLabel,
            footnote = record,
            description = if (streak.current > 0) {
                pluralStringResource(R.plurals.stats_insights_streak_description, streak.current, streak.current, streak.best)
            } else {
                stringResource(R.string.stats_insights_streak_none_description, record)
            },
            modifier = Modifier.weight(1f),
        )
        Metric(
            value = week,
            label = stringResource(R.string.stats_insights_week_label),
            footnote = stringResource(R.string.stats_insights_week_footnote),
            description = stringResource(R.string.stats_insights_week_description, week),
            modifier = Modifier.weight(1f),
        )
    }
}

/** Deux colonnes : ce mois, le mois dernier ; puis l'écart d'écoute en une phrase. */
@Composable
private fun MonthCompare(m: MonthOverMonth) {
    val c = CalmTheme.colors
    val locale = AppLocale.current()
    val thisMonth = monthName(m.month, locale)
    val lastMonth = monthName(m.month.minusMonths(1), locale)
    val delta = when {
        m.minutes == 0 && m.previousMinutes == 0 -> stringResource(R.string.stats_insights_month_nothing)
        m.previousMinutes == 0 -> stringResource(R.string.stats_insights_month_all_new, lastMonth)
        m.deltaMinutes > 0 -> stringResource(R.string.stats_insights_month_more, formatMinutes(m.deltaMinutes), lastMonth)
        m.deltaMinutes < 0 -> stringResource(R.string.stats_insights_month_less, formatMinutes(-m.deltaMinutes), lastMonth)
        else -> stringResource(R.string.stats_insights_month_same, lastMonth)
    }
    val description = monthSummary(thisMonth, m.minutes, m.distinctSongs, m.topArtist) + ". " +
        monthSummary(lastMonth, m.previousMinutes, m.previousDistinctSongs, m.previousTopArtist) + ". " + delta
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            MonthColumn(thisMonth.replaceFirstChar { it.titlecase(locale) }, m.minutes, m.distinctSongs, m.topArtist, true, Modifier.weight(1f))
            MonthColumn(lastMonth.replaceFirstChar { it.titlecase(locale) }, m.previousMinutes, m.previousDistinctSongs, m.previousTopArtist, false, Modifier.weight(1f))
        }
        Text(delta, style = CalmTheme.type.body.tabular(), color = c.inkMuted)
    }
}

/** Résumé parlé d'un mois : durée, nombre de titres, artiste en tête s'il y en a un. */
@Composable
private fun monthSummary(month: String, minutes: Int, songs: Int, artist: String?): String =
    if (artist != null) {
        stringResource(R.string.stats_insights_month_summary_artist, month, formatMinutes(minutes), songsCount(songs), artist)
    } else {
        stringResource(R.string.stats_insights_month_summary, month, formatMinutes(minutes), songsCount(songs))
    }

@Composable
private fun MonthColumn(title: String, minutes: Int, songs: Int, artist: String?, current: Boolean, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = CalmTheme.type.label, color = if (current) c.ink else c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(formatMinutes(minutes), style = CalmTheme.type.headline.tabular(), color = c.ink, maxLines = 1)
        Text(songsCount(songs), style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 1)
        Text(artist ?: "—", style = CalmTheme.type.caption, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * « Tu écoutes à 118 BPM en moyenne, plus rapide que le mois dernier », l'énergie moyenne et la
 * part du temps passée en lent / moyen / rapide.
 */
@Composable
private fun TempoBlock(tempo: Tempo?) {
    val c = CalmTheme.colors
    if (tempo == null) {
        Text(
            stringResource(R.string.stats_insights_tempo_no_analysis),
            style = CalmTheme.type.body,
            color = c.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen),
        )
        return
    }
    val bpm = tempo.averageBpm.roundToInt()
    val comparison = tempo.previousAverageBpm?.let { previous ->
        val diff = tempo.averageBpm - previous
        when {
            abs(diff) < 2f -> stringResource(R.string.stats_insights_tempo_same)
            diff > 0 -> stringResource(R.string.stats_insights_tempo_faster, diff.roundToInt())
            else -> stringResource(R.string.stats_insights_tempo_slower, (-diff).roundToInt())
        }
    }
    val headline = if (comparison != null) {
        stringResource(R.string.stats_insights_tempo_headline_compared, bpm, comparison)
    } else {
        stringResource(R.string.stats_insights_tempo_headline, bpm)
    }
    val energyPercent = (tempo.averageEnergy * 100).roundToInt()
    val shares = TempoBand.entries.map { it to ((tempo.distribution[it] ?: 0f) * 100).roundToInt() }
    val bandLabels = TempoBand.entries.associateWith { it.label() }
    val description = stringResource(
        R.string.stats_insights_tempo_description,
        headline,
        energyPercent,
        shares.joinToString(", ") { (band, pct) -> "${bandLabels[band]} $pct %" },
    )
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Text(headline, style = CalmTheme.type.bodyStrong.tabular(), color = c.ink)
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row {
                Text(stringResource(R.string.stats_insights_tempo_energy), style = CalmTheme.type.label, color = c.inkMuted, modifier = Modifier.weight(1f))
                Text("$energyPercent %", style = CalmTheme.type.label.tabular(), color = c.ink)
            }
            ChartBar(tempo.averageEnergy)
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(Radii.small))) {
                shares.forEach { (band, pct) ->
                    if (pct > 0) Box(Modifier.weight(pct.toFloat()).fillMaxSize().background(bandColor(band)))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                shares.forEach { (band, pct) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(bandColor(band)))
                        Text("${band.label()} $pct %", style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
                    }
                }
            }
        }
    }
}

/** Lent en encre atténuée, moyen en encre, rapide à l'accent : le libellé porte le sens, pas la teinte. */
@Composable
private fun bandColor(band: TempoBand): Color {
    val c = CalmTheme.colors
    return when (band) {
        TempoBand.SLOW -> c.inkMuted
        TempoBand.MEDIUM -> c.ink
        TempoBand.FAST -> c.accent
    }
}

private fun monthName(month: YearMonth, locale: Locale): String = month.month.getDisplayName(DateTextStyle.FULL, locale)
