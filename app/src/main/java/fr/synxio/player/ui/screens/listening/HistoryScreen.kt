package fr.synxio.player.ui.screens.listening

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.StatsPeriod
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.HistoryViewModel

/** Données de l'écran Historique (le regroupement par jour et les heures viennent du ViewModel). */
@Immutable
data class HistoryState(
    val days: List<HistoryViewModel.HistoryDay> = emptyList(),
    val period: StatsPeriod = StatsPeriod.ALL_TIME,
    /** Écoutes de la période choisie. */
    val filteredCount: Int = 0,
    /** Écoutes de tout l'historique : zéro = rien n'a jamais été écouté. */
    val totalCount: Int = 0,
    val lastSevenDays: List<HistoryViewModel.DayCount> = emptyList(),
    val currentSongId: Long? = null,
)

class HistoryActions(
    val onBack: () -> Unit = {},
    val onPeriod: (StatsPeriod) -> Unit = {},
    val onPlaySong: (Song) -> Unit = {},
    val onSongMenu: (Song) -> Unit = {},
    /** Efface tout l'historique ; l'appelant propose « Annuler ». */
    val onClear: () -> Unit = {},
)

/**
 * Historique de lecture, groupé par jour, filtrable par période : puces, résumé (nombre d'écoutes
 * et sept derniers jours en barres), puis les écoutes sous un en-tête de jour collant. Un appui
 * lit le titre ; appui long ou ⋮ : menu du titre. Effacer vide tout, avec « Annuler ».
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(state: HistoryState, actions: HistoryActions, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(
            title = stringResource(R.string.stats_history_title),
            onBack = actions.onBack,
            actions = {
                if (state.totalCount > 0) {
                    IconAction(Icons.Rounded.DeleteSweep, stringResource(R.string.stats_history_clear_action), actions.onClear)
                }
            },
        )
        if (state.totalCount == 0) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.stats_history_empty_title),
                    message = stringResource(R.string.stats_history_empty_subtitle),
                    icon = Icons.Rounded.History,
                )
            }
            return@Column
        }
        LazyColumn(
            Modifier.weight(1f).testTag(LISTENING_LIST_TAG),
            contentPadding = PaddingValues(bottom = Space.xxl),
        ) {
            item(key = "periods", contentType = "periods") {
                ChipRow(Modifier.padding(vertical = Space.xs)) {
                    StatsPeriod.entries.forEach { period ->
                        CalmChip(period.label(), selected = period == state.period, onClick = { actions.onPeriod(period) })
                    }
                }
            }
            item(key = "summary", contentType = "summary") {
                HistorySummary(state.filteredCount, state.period, state.lastSevenDays)
            }
            if (state.days.isEmpty()) {
                item(key = "period-empty", contentType = "note") {
                    Text(
                        stringResource(R.string.stats_history_period_empty),
                        style = CalmTheme.type.body,
                        color = c.inkMuted,
                        modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.l),
                    )
                }
            }
            state.days.forEach { day ->
                stickyHeader(key = "day-${day.key}", contentType = "day") {
                    DayHeader(day.label, day.entries.size)
                }
                items(day.entries, key = { it.key }, contentType = { "entry" }) { entry ->
                    val song = entry.item.song
                    TrackRow(
                        title = song.title,
                        subtitle = song.displayArtist,
                        onClick = { actions.onPlaySong(song) },
                        onLongClick = { actions.onSongMenu(song) },
                        artworkModel = song.artworkUri,
                        isCurrent = song.id == state.currentSongId,
                        trailing = {
                            Text(entry.time, style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 1)
                            IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, song.title), { actions.onSongMenu(song) })
                        },
                    )
                }
            }
        }
    }
}

/** En-tête de jour collant : libellé et nombre d'écoutes, sur le fond de l'écran. */
@Composable
private fun DayHeader(label: String, count: Int) {
    val c = CalmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.background)
            .padding(horizontal = Space.screen, vertical = Space.s)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = CalmTheme.type.label, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Text("$count", style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
    }
}

/** Nombre d'écoutes de la période et activité des sept derniers jours. */
@Composable
private fun HistorySummary(count: Int, period: StatsPeriod, lastSevenDays: List<HistoryViewModel.DayCount>) {
    val c = CalmTheme.colors
    val countDescription = pluralStringResource(R.plurals.stats_insights_listens_count, count, count)
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        Text(period.label(), style = CalmTheme.type.caption, color = c.inkMuted)
        Row(
            Modifier.clearAndSetSemantics { contentDescription = countDescription },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            Text("$count", style = CalmTheme.type.display.tabular(), color = c.ink)
            Text(
                pluralStringResource(R.plurals.stats_history_listens_label, count),
                style = CalmTheme.type.body,
                color = c.inkMuted,
                modifier = Modifier.padding(bottom = Space.s),
            )
        }
        if (lastSevenDays.any { it.count > 0 }) {
            SevenDayChart(lastSevenDays, Modifier.padding(top = Space.m))
        }
    }
}

@Composable
private fun SevenDayChart(days: List<HistoryViewModel.DayCount>, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val busiest = days.maxOf { it.count }
    val summary = stringResource(R.string.stats_history_week_summary, days.joinToString { "${it.fullLabel} ${it.count}" })
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = summary },
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.Bottom,
    ) {
        days.forEach { day ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(
                    "${day.count}",
                    style = CalmTheme.type.caption.tabular(),
                    color = if (day.count == busiest) c.ink else c.inkMuted,
                    maxLines = 1,
                )
                VerticalBar(day.count.toFloat() / busiest.coerceAtLeast(1), Modifier.height(72.dp).fillMaxWidth(0.5f))
                Text(day.shortLabel, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1)
            }
        }
    }
}
