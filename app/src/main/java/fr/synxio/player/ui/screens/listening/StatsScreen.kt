package fr.synxio.player.ui.screens.listening

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.AlbumStats
import fr.synxio.player.data.model.ArtistStats
import fr.synxio.player.data.model.Insights
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.StatsPeriod
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Les deux volets de l'écran : le résumé par période, et les insights de l'année. */
enum class StatsTab(@StringRes val labelRes: Int) {
    SUMMARY(R.string.stats_tab_summary),
    INSIGHTS(R.string.stats_tab_insights),
}

/** Titres montrés par liste sur l'écran (la file lancée par un appui reste la liste entière). */
private const val SONG_PREVIEW = 5

/** Données de l'écran Statistiques. Le volet et la période choisis y sont, le ViewModel les porte. */
@Immutable
data class StatsState(
    val tab: StatsTab = StatsTab.SUMMARY,
    val period: StatsPeriod = StatsPeriod.ALL_TIME,
    /** Écoutes sur toute la vie : zéro avec une période vide = rien n'a jamais été écouté. */
    val allTimePlays: Int = 0,
    val periodPlays: Int = 0,
    val periodListenedMs: Long = 0,
    val librarySize: Int = 0,
    val artists: List<ArtistStats> = emptyList(),
    val albums: List<AlbumStats> = emptyList(),
    val genres: List<Pair<String, Int>> = emptyList(),
    val recentlyPlayed: List<Song> = emptyList(),
    val mostPlayed: List<Song> = emptyList(),
    /** Écoutes par jour de la semaine, clés françaises « Lundi »… « Dimanche ». */
    val weekday: Map<String, Int> = emptyMap(),
    val played: Int = 0,
    val unplayed: Int = 0,
    /** `null` : premier calcul en cours. */
    val insights: Insights? = null,
    val currentSongId: Long? = null,
)

class StatsActions(
    val onBack: () -> Unit = {},
    val onTab: (StatsTab) -> Unit = {},
    val onPeriod: (StatsPeriod) -> Unit = {},
    val onOpenArtist: (String) -> Unit = {},
    val onOpenAlbum: (Long) -> Unit = {},
    val onPlaySong: (List<Song>, Int) -> Unit = { _, _ -> },
    val onSongMenu: (Song) -> Unit = {},
    val onOpenRecap: (() -> Unit)? = null,
)

/**
 * Statistiques d'écoute : barre de retour (le récap à droite), volets Résumé / Insights en puces,
 * puis soit le résumé de la période (temps, lectures, classements, genres, titres, graphiques),
 * soit les insights. Chaque graphique porte une description qui le résume en mots pour TalkBack ;
 * rien ne s'anime à l'apparition.
 */
@Composable
fun StatsScreen(state: StatsState, actions: StatsActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(
            title = stringResource(R.string.stats_title),
            onBack = actions.onBack,
            actions = {
                actions.onOpenRecap?.let {
                    IconAction(Icons.Rounded.AutoAwesome, stringResource(R.string.stats_recap_action), it)
                }
            },
        )
        // Rien n'a jamais été écouté : un graphique de zéros n'apprend rien.
        if (state.allTimePlays == 0 && state.periodPlays == 0) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.stats_empty_title),
                    message = stringResource(R.string.stats_empty_subtitle),
                    icon = Icons.Rounded.BarChart,
                )
            }
            return@Column
        }
        LazyColumn(Modifier.weight(1f).testTag(LISTENING_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
            item(key = "tabs", contentType = "chips") {
                ChipRow(Modifier.padding(top = Space.xs)) {
                    StatsTab.entries.forEach { tab ->
                        CalmChip(stringResource(tab.labelRes), selected = tab == state.tab, onClick = { actions.onTab(tab) })
                    }
                }
            }
            if (state.tab == StatsTab.INSIGHTS) {
                insightsItems(state, actions)
            } else {
                summaryItems(state, actions)
            }
        }
    }
}

private fun LazyListScope.summaryItems(state: StatsState, actions: StatsActions) {
    item(key = "periods", contentType = "chips") {
        ChipRow {
            StatsPeriod.entries.forEach { period ->
                CalmChip(period.label(), selected = period == state.period, onClick = { actions.onPeriod(period) })
            }
        }
    }
    item(key = "summary", contentType = "summary") {
        SummaryBlock(state.period, state.periodPlays, state.periodListenedMs, state.librarySize)
    }
    if (state.periodPlays == 0) {
        item(key = "period-empty", contentType = "note") {
            Text(
                stringResource(R.string.stats_period_empty),
                style = CalmTheme.type.body,
                color = CalmTheme.colors.inkMuted,
                modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.l),
            )
        }
    }
    if (state.artists.isNotEmpty()) {
        item(key = "artists-title", contentType = "header") { SectionHeader(stringResource(R.string.stats_top_artists_title)) }
        itemsIndexed(state.artists.take(3), key = { _, it -> "artist-${it.artist.name}" }, contentType = { _, _ -> "rank" }) { i, entry ->
            RankRow(
                rank = i + 1,
                title = entry.artist.name,
                plays = entry.playCount,
                artwork = entry.artist.artworkUri,
                onClick = { actions.onOpenArtist(entry.artist.name) },
            )
        }
    }
    if (state.albums.isNotEmpty()) {
        item(key = "albums-title", contentType = "header") { SectionHeader(stringResource(R.string.stats_top_albums_title)) }
        itemsIndexed(state.albums.take(3), key = { _, it -> "album-${it.album.id}" }, contentType = { _, _ -> "rank" }) { i, entry ->
            RankRow(
                rank = i + 1,
                title = entry.album.title,
                plays = entry.playCount,
                artwork = entry.album.artworkUri,
                onClick = { actions.onOpenAlbum(entry.album.id) },
                artist = entry.album.artist,
            )
        }
    }
    val genres = state.genres.sortedByDescending { it.second }.take(5)
    if (genres.isNotEmpty()) {
        item(key = "genres", contentType = "chart") {
            Column { SectionHeader(stringResource(R.string.stats_genres_title)); GenreBars(genres) }
        }
    }
    if (state.recentlyPlayed.isNotEmpty()) {
        item(key = "recent-title", contentType = "header") { SectionHeader(stringResource(R.string.stats_recent_title)) }
        // Clé par position : un même titre peut revenir plusieurs fois dans l'historique.
        itemsIndexed(state.recentlyPlayed.take(SONG_PREVIEW), key = { i, _ -> "recent-$i" }, contentType = { _, _ -> "song" }) { i, song ->
            StatsTrack(song, state.currentSongId, rank = null, onClick = { actions.onPlaySong(state.recentlyPlayed, i) }, onMenu = { actions.onSongMenu(song) })
        }
    }
    if (state.mostPlayed.isNotEmpty()) {
        item(key = "most-title", contentType = "header") { SectionHeader(stringResource(R.string.stats_most_played_title)) }
        itemsIndexed(state.mostPlayed.take(SONG_PREVIEW), key = { i, _ -> "most-$i" }, contentType = { _, _ -> "song" }) { i, song ->
            StatsTrack(song, state.currentSongId, rank = i + 1, onClick = { actions.onPlaySong(state.mostPlayed, i) }, onMenu = { actions.onSongMenu(song) })
        }
    }
    if (state.weekday.values.any { it > 0 }) {
        item(key = "weekday", contentType = "chart") {
            Column { SectionHeader(stringResource(R.string.stats_weekday_title)); WeekdayChart(state.weekday) }
        }
    }
    if (state.played + state.unplayed > 0) {
        item(key = "coverage", contentType = "chart") {
            Column { SectionHeader(stringResource(R.string.stats_coverage_title)); CoverageRing(state.played, state.unplayed) }
        }
    }
}

/** Chiffres clés de la période : le temps d'écoute en grand, puis lectures et taille de la bibliothèque. */
@Composable
private fun SummaryBlock(period: StatsPeriod, plays: Int, listenedMs: Long, librarySize: Int) {
    val c = CalmTheme.colors
    val time = formatListening(listenedMs)
    val periodLower = period.label().lowercase(AppLocale.current())
    val timeDescription = stringResource(R.string.stats_listening_time_description, time, periodLower)
    fr.synxio.design.FoldSurface(c.surfaceRaised, Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m)) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
            Column(Modifier.clearAndSetSemantics { contentDescription = timeDescription }) {
                Text(stringResource(R.string.stats_listening_time_eyebrow, period.label()), style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1)
                Text(time, style = CalmTheme.type.display.tabular(), color = c.ink, maxLines = 1)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                Metric("$plays", pluralStringResource(R.plurals.stats_plays_label, plays), Modifier.weight(1f))
                Metric("$librarySize", pluralStringResource(R.plurals.stats_songs_label, librarySize), Modifier.weight(1f))
            }
        }
    }
}

/** Ligne de classement : pochette, nom, lectures ; le rang se lit à l'ordre, pas à voix haute. */
@Composable
private fun RankRow(rank: Int, title: String, plays: Int, artwork: Any?, onClick: () -> Unit, artist: String? = null) {
    val playsText = pluralStringResource(R.plurals.song_sheet_detail_play_count, plays, plays)
    TrackRow(
        title = title,
        subtitle = if (artist != null) "$artist · $playsText" else playsText,
        onClick = onClick,
        artworkModel = artwork,
        trailing = { RankNumber(rank) },
    )
}

@Composable
private fun RankNumber(rank: Int) {
    Text(
        "$rank",
        style = CalmTheme.type.label.tabular(),
        color = CalmTheme.colors.inkMuted,
        modifier = Modifier.clearAndSetSemantics { },
    )
}

@Composable
private fun StatsTrack(song: Song, currentSongId: Long?, rank: Int?, onClick: () -> Unit, onMenu: () -> Unit) {
    TrackRow(
        title = song.title,
        subtitle = song.displayArtist,
        onClick = onClick,
        onLongClick = onMenu,
        artworkModel = song.artworkUri,
        isCurrent = song.id == currentSongId,
        trailing = {
            if (rank != null) RankNumber(rank)
            IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, song.title), onMenu)
        },
    )
}

/** Libellés remémorés pour les graphiques : évite de les recréer à chaque recomposition. */
@Composable
internal fun rememberWeekdayNames(): List<Pair<String, String>> {
    val locale = AppLocale.current()
    return remember(locale) { WEEKDAYS.indices.map { weekdayName(it, locale, short = false) to weekdayName(it, locale, short = true) } }
}
