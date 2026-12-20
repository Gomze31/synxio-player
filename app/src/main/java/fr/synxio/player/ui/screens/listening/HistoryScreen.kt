package fr.synxio.player.ui.screens.listening

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import fr.synxio.design.Signature
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.viewmodel.HistoryFilter
import fr.synxio.player.ui.viewmodel.ListeningWindow
import fr.synxio.player.ui.viewmodel.playlistSongs
import fr.synxio.player.ui.viewmodel.replaySongs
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
import fr.synxio.design.auroraLight
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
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
    val filter: HistoryFilter = HistoryFilter(),
    val filtering: Boolean = false,
    val listenedMs: Long = 0,
    val distinctSongs: Int = 0,
)

class HistoryActions(
    val onBack: () -> Unit = {},
    val onPeriod: (StatsPeriod) -> Unit = {},
    val onPlaySong: (Song) -> Unit = {},
    val onSongMenu: (Song) -> Unit = {},
    /** Efface tout l'historique ; l'appelant propose « Annuler ». */
    val onClear: () -> Unit = {},
    val onFilter: (HistoryFilter) -> Unit = {},
    val onReplay: (List<Song>) -> Unit = {},
    val onSave: (List<Song>) -> Unit = {},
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
    var searching by rememberSaveable { mutableStateOf(state.filter.active) }
    val focus = LocalFocusManager.current
    fun closeSearch() {
        focus.clearFocus()
        actions.onFilter(HistoryFilter())
        searching = false
    }
    BackHandler(enabled = searching) { closeSearch() }
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(
            title = stringResource(R.string.stats_history_title),
            onBack = if (searching) ::closeSearch else actions.onBack,
            actions = {
                if (searching) {
                    IconAction(Icons.Rounded.Close, stringResource(R.string.history_close), ::closeSearch)
                } else if (state.totalCount > 0) {
                    IconAction(Icons.Rounded.Search, stringResource(R.string.history_search), { searching = true })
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
        if (searching) {
            SearchField(
                value = state.filter.query,
                onValueChange = { actions.onFilter(state.filter.copy(query = it)) },
                placeholder = stringResource(R.string.history_hint),
                label = stringResource(R.string.history_search),
                onSearch = { focus.clearFocus() },
            )
            ChipRow(Modifier.padding(vertical = Space.xs)) {
                ListeningWindow.entries.forEach { window ->
                    CalmChip(stringResource(window.labelRes()), window == state.filter.window, {
                        focus.clearFocus()
                        actions.onFilter(state.filter.copy(window = window))
                    })
                }
            }
        }
        val list = rememberLazyListState()
        LaunchedEffect(state.filter, state.period) {
            if (state.filter.active) list.scrollToItem(0)
        }
        LazyColumn(
            Modifier.weight(1f).testTag(LISTENING_LIST_TAG),
            state = list,
            contentPadding = PaddingValues(bottom = Space.xxl),
        ) {
            item(key = "periods", contentType = "periods") {
                ChipRow(Modifier.padding(vertical = Space.xs)) {
                    StatsPeriod.entries.forEach { period ->
                        CalmChip(period.label(), selected = period == state.period, onClick = { actions.onPeriod(period) })
                    }
                }
            }
            if (state.filtering) {
                item(key = "pending") {
                    Text(stringResource(R.string.history_filtering), color = c.inkMuted, modifier = Modifier.padding(Space.screen))
                }
                return@LazyColumn
            }
            if (state.days.isNotEmpty()) item(key = "summary", contentType = "summary") {
                HistorySummary(state)
            }
            if (state.days.isEmpty()) {
                item(key = "period-empty", contentType = "note") {
                    Text(
                        stringResource(if (state.filter.active) R.string.history_empty else R.string.stats_history_period_empty),
                        style = CalmTheme.type.body,
                        color = c.inkMuted,
                        modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.l),
                    )
                    if (state.filter.active) CalmTextButton(
                        stringResource(R.string.history_reset), { actions.onFilter(HistoryFilter()) },
                    )
                }
            }
            state.days.forEach { day ->
                stickyHeader(key = "day-${day.key}", contentType = "day") {
                    DayHeader(day, actions)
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
private fun DayHeader(day: HistoryViewModel.HistoryDay, actions: HistoryActions) {
    val c = CalmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.background)
            .padding(start = Space.screen, end = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(day.label, style = CalmTheme.type.label, color = c.ink, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() })
        Text(day.entries.size.toString(), style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
        IconAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.history_save, day.label), {
            actions.onSave(day.playlistSongs())
        })
        IconAction(Icons.Rounded.PlayArrow, stringResource(R.string.history_replay, day.label), {
            actions.onReplay(day.replaySongs())
        })
    }
}

private fun ListeningWindow.labelRes() = when (this) {
    ListeningWindow.ALL -> R.string.history_all
    ListeningWindow.MORNING -> R.string.history_morning
    ListeningWindow.AFTERNOON -> R.string.history_afternoon
    ListeningWindow.EVENING -> R.string.history_evening
    ListeningWindow.NIGHT -> R.string.history_night
}

@Composable
private fun HistorySummary(state: HistoryState) {
    val c = CalmTheme.colors
    val count = state.filteredCount
    val duration = if (state.listenedMs < 60_000L) state.listenedMs.asDuration() else formatListening(state.listenedMs)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s)
            .clip(Signature.Fold).background(c.surface).auroraLight(c.accent).padding(Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
            Text(if (state.filter.active) stringResource(R.string.history_results) else state.period.label(),
                style = CalmTheme.type.label, color = c.accent, modifier = Modifier.weight(1f))
            Text(pluralStringResource(R.plurals.stats_insights_listens_count, count, count),
                style = CalmTheme.type.label.tabular(), color = c.ink)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            HistoryMetric(duration, stringResource(R.string.history_duration), Modifier.weight(1.25f))
            HistoryMetric(state.distinctSongs.toString(), stringResource(R.string.history_unique), Modifier.weight(1f))
        }
        if (!state.filter.active && state.lastSevenDays.any { it.count > 0 }) {
            Text(stringResource(R.string.history_week), style = CalmTheme.type.caption, color = c.inkMuted)
            SevenDayChart(state.lastSevenDays)
        }
    }
}

@Composable
private fun HistoryMetric(value: String, label: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(value, style = CalmTheme.type.headline.tabular(), color = CalmTheme.colors.ink)
        Text(label, style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted)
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
