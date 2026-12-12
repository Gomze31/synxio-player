package fr.synxio.player.ui.screens.listening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.Recap
import fr.synxio.player.data.model.RecapPeriod
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import java.time.format.TextStyle

/** Données du récap : `null` tant que le journal n'est pas chargé (pas de faux « pas assez d'écoutes »). */
@Immutable
data class RecapState(val recap: Recap?, val period: RecapPeriod = recap?.period ?: RecapPeriod.MONTH)

class RecapActions(
    val onBack: () -> Unit = {},
    val onPeriod: (RecapPeriod) -> Unit = {},
    val onPlayTop: (List<Song>) -> Unit = {},
    /** Génère et propose l'image de partage ; l'appelant lance le sélecteur. */
    val onShare: () -> Unit = {},
)

private enum class RecapPage { TIME, TOP_SONG, TOP_ARTISTS, MOMENT, DISCOVERIES, SUMMARY }

/** Les cartes sans contenu sont retirées : pas de « top artistes » vide. */
private fun recapPages(recap: Recap): List<RecapPage> = buildList {
    add(RecapPage.TIME)
    if (recap.topSongs.isNotEmpty()) add(RecapPage.TOP_SONG)
    if (recap.topArtists.isNotEmpty()) add(RecapPage.TOP_ARTISTS)
    if (recap.favoriteDay != null) add(RecapPage.MOMENT)
    add(RecapPage.DISCOVERIES)
    add(RecapPage.SUMMARY)
}

/**
 * Récap de la période, en cartes que l'on fait défiler : une idée par carte (un chiffre, un titre,
 * un classement), typographiques sur le fond de l'écran. La dernière propose de partager le bilan
 * en image (l'action principale) ou d'écouter le top. [initialPage] : carte affichée au départ.
 */
@Composable
fun RecapScreen(state: RecapState, actions: RecapActions, modifier: Modifier = Modifier, initialPage: Int = 0) {
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(title = stringResource(R.string.stats_recap_action), onBack = actions.onBack)
        ChipRow(Modifier.padding(vertical = Space.xs)) {
            RecapPeriod.entries.forEach { option ->
                CalmChip(option.label(), selected = option == state.period, onClick = { actions.onPeriod(option) })
            }
        }
        val recap = state.recap
        when {
            recap == null -> LoadingList(rows = 4)
            recap.isTooEarly -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.stats_recap_too_early_title),
                    message = stringResource(R.string.stats_recap_too_early_subtitle, recap.plays),
                    icon = Icons.Rounded.AutoAwesome,
                )
            }
            // Changer de période repart de la première carte.
            else -> key(recap.period) { RecapPager(recap, actions, initialPage, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun RecapPager(recap: Recap, actions: RecapActions, initialPage: Int, modifier: Modifier) {
    val pages = remember(recap) { recapPages(recap) }
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, pages.lastIndex)) { pages.size }
    Column(modifier) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            key = { "${recap.period}-${pages[it]}" },
        ) { page ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Space.screen, vertical = Space.l),
                verticalArrangement = Arrangement.Center,
            ) {
                when (pages[page]) {
                    RecapPage.TIME -> TimeCard(recap)
                    RecapPage.TOP_SONG -> TopSongCard(recap)
                    RecapPage.TOP_ARTISTS -> TopArtistsCard(recap)
                    RecapPage.MOMENT -> MomentCard(recap)
                    RecapPage.DISCOVERIES -> DiscoveriesCard(recap)
                    RecapPage.SUMMARY -> SummaryCard(
                        recap = recap,
                        onPlay = { actions.onPlayTop(recap.topSongs.map { it.item }) },
                        onShare = actions.onShare,
                    )
                }
            }
        }
        PageDots(count = pages.size, current = pagerState.currentPage)
    }
}

@Composable
private fun Overline(text: String) {
    Text(
        text.uppercase(AppLocale.current()),
        style = CalmTheme.type.overline,
        color = CalmTheme.colors.inkMuted,
        modifier = Modifier.padding(bottom = Space.m),
    )
}

@Composable
private fun BigNumber(text: String) {
    Text(text, style = CalmTheme.type.display.tabular(), color = CalmTheme.colors.ink)
}

@Composable
private fun Caption(text: String) {
    Text(text, style = CalmTheme.type.body, color = CalmTheme.colors.inkMuted)
}

@Composable
private fun TimeCard(recap: Recap) {
    Overline(stringResource(R.string.stats_recap_time_eyebrow, recap.period.label()))
    Text(stringResource(R.string.stats_recap_time_lead), style = CalmTheme.type.title, color = CalmTheme.colors.ink)
    BigNumber(longDuration(recap.totalListenedMs))
    Caption(
        stringResource(
            R.string.stats_recap_time_caption,
            pluralStringResource(R.plurals.song_sheet_detail_play_count, recap.plays, recap.plays),
            pluralStringResource(R.plurals.stats_recap_distinct_songs, recap.distinctSongs, recap.distinctSongs),
            pluralStringResource(R.plurals.stats_recap_active_days, recap.activeDays, recap.activeDays),
        ),
    )
}

@Composable
private fun TopSongCard(recap: Recap) {
    val c = CalmTheme.colors
    val top = recap.topSongs.first()
    Overline(stringResource(R.string.stats_recap_top_song_eyebrow))
    Artwork(
        model = top.item.artworkUri,
        size = 220.dp,
        radius = Radii.large,
        contentDescription = stringResource(R.string.stats_recap_artwork_description, top.item.title),
    )
    Text(
        top.item.title,
        style = CalmTheme.type.headline,
        color = c.ink,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = Space.xl),
    )
    Caption(top.item.displayArtist)
    Text(
        pluralStringResource(R.plurals.stats_recap_played_times, top.plays, top.plays),
        style = CalmTheme.type.label.tabular(),
        color = c.ink,
        modifier = Modifier.padding(top = Space.s),
    )
}

@Composable
private fun TopArtistsCard(recap: Recap) {
    val c = CalmTheme.colors
    Overline(stringResource(R.string.stats_recap_artists_eyebrow))
    recap.topArtists.forEachIndexed { index, rank ->
        Row(Modifier.fillMaxWidth().padding(vertical = Space.s), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1}", style = CalmTheme.type.headline.tabular(), color = c.inkMuted, modifier = Modifier.width(48.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    rank.item,
                    style = if (index == 0) CalmTheme.type.headline else CalmTheme.type.title,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    pluralStringResource(R.plurals.song_sheet_detail_play_count, rank.plays, rank.plays) + " · " + longDuration(rank.listenedMs),
                    style = CalmTheme.type.caption,
                    color = c.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun MomentCard(recap: Recap) {
    val day = recap.favoriteDay?.getDisplayName(TextStyle.FULL, AppLocale.current()).orEmpty()
    val part = recap.favoriteDayPart?.label().orEmpty()
    Overline(stringResource(R.string.stats_recap_moment_eyebrow))
    Text(stringResource(R.string.stats_recap_moment_lead), style = CalmTheme.type.title, color = CalmTheme.colors.ink)
    BigNumber(stringResource(R.string.stats_recap_moment_day, day))
    if (part.isNotEmpty()) Text(part, style = CalmTheme.type.headline, color = CalmTheme.colors.inkMuted)
}

@Composable
private fun DiscoveriesCard(recap: Recap) {
    Overline(stringResource(R.string.stats_recap_discoveries_eyebrow))
    BigNumber("${recap.discoveries}")
    Text(
        pluralStringResource(R.plurals.stats_recap_discoveries_label, recap.discoveries),
        style = CalmTheme.type.title,
        color = CalmTheme.colors.ink,
        modifier = Modifier.padding(bottom = Space.m),
    )
    Caption(stringResource(R.string.stats_recap_discoveries_caption))
}

@Composable
private fun SummaryCard(recap: Recap, onPlay: () -> Unit, onShare: () -> Unit) {
    Overline(stringResource(R.string.stats_recap_summary_eyebrow))
    Text(stringResource(R.string.stats_recap_summary_title, recap.period.label()), style = CalmTheme.type.headline, color = CalmTheme.colors.ink)
    Column(Modifier.padding(vertical = Space.l)) {
        SummaryLine(stringResource(R.string.stats_recap_summary_time), longDuration(recap.totalListenedMs))
        recap.topSongs.firstOrNull()?.let { SummaryLine(stringResource(R.string.stats_recap_summary_top_song), it.item.title) }
        recap.topArtists.firstOrNull()?.let { SummaryLine(stringResource(R.string.stats_recap_summary_top_artist), it.item) }
        SummaryLine(stringResource(R.string.stats_recap_summary_discoveries), songsCount(recap.discoveries))
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        PrimaryButton(stringResource(R.string.stats_recap_share), onShare, icon = Icons.Rounded.Share)
        if (recap.topSongs.isNotEmpty()) {
            SecondaryButton(stringResource(R.string.stats_recap_play_top), onPlay, icon = Icons.Rounded.PlayArrow)
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    val c = CalmTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
        Text(label, style = CalmTheme.type.body, color = c.inkMuted, modifier = Modifier.weight(1f))
        Text(
            value,
            style = CalmTheme.type.bodyStrong,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1.4f),
        )
    }
}

/** Points de position : la carte courante en encre, les autres en filet. */
@Composable
private fun PageDots(count: Int, current: Int) {
    val c = CalmTheme.colors
    val position = stringResource(R.string.stats_recap_page_position, current + 1, count)
    Row(
        Modifier.fillMaxWidth().padding(vertical = Space.l).semantics { contentDescription = position },
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .padding(horizontal = Space.xs)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (index == current) c.ink else c.hairline),
            )
        }
    }
}
