package fr.synxio.player.ui.screens.home

import androidx.compose.foundation.layout.Box
import fr.synxio.player.ui.theme.calm.lightEdge
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import fr.synxio.player.ui.theme.calm.Ambience
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.glass
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.DailyMix
import fr.synxio.player.data.model.Insights
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.chapterText
import fr.synxio.player.data.model.remainingText
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.DestinationHeader
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.MediaCard
import fr.synxio.player.ui.design.MediaCardSize
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.PlayButton
import fr.synxio.player.ui.design.PlayButtonSize
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.screens.listening.formatMinutes
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Repère de test de la carte « Reprendre ». */
internal const val HOME_RESUME_TAG = "home-resume"

/**
 * Accueil Onde : la pochette en cours, floutée, colore le haut de l'écran et se fond dans la
 * scène sous un voile ; un en-tête, puis Reprendre, Flow du jour, Mixs du jour, Ajouts récents,
 * Écoutés récemment et la carte « Ta semaine ». Sans état : tout vient de [state].
 */
@Composable
fun HomeScreen(state: HomeState, actions: HomeActions, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        // L'environnement s'efface dans la scène avant les étagères.
        Ambience(
            artwork = state.ambienceArtwork,
            modifier = Modifier.fillMaxWidth().height(AmbienceHeight),
            drifting = state.isPlaying,
            veilTop = 0.25f,
        )
        HomeContent(state, actions)
    }
}

/** Hauteur de l'environnement de l'Accueil : l'en-tête et la carte « Reprendre ». */
private val AmbienceHeight = 360.dp

@Composable
private fun HomeContent(state: HomeState, actions: HomeActions) {
    Column(Modifier.fillMaxSize()) {
        HomeHeader(state, actions)
        when {
            state.isLoading -> LoadingList()
            state.isEmpty -> EmptyState(
                title = stringResource(R.string.home_empty_title),
                message = stringResource(R.string.home_empty_subtitle),
                icon = Icons.Rounded.LibraryMusic,
                actionLabel = stringResource(R.string.home_action_rescan),
                onAction = actions.onRescan,
                modifier = Modifier.weight(1f),
            )
            else -> HomeSections(state, actions, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HomeHeader(state: HomeState, actions: HomeActions) {
    DestinationHeader(title = stringResource(state.greetingRes)) {
        IconAction(Icons.Rounded.Settings, stringResource(R.string.nav_settings), actions.onOpenSettings)
    }
}

@Composable
private fun HomeSections(state: HomeState, actions: HomeActions, modifier: Modifier) {
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = Space.xxl)) {
        state.resume?.let { song ->
            item(key = "resume") {
                SectionHeader(stringResource(R.string.home_resume_title))
                ResumeCard(song, state, actions)
            }
        }
        state.book?.let { book ->
            item(key = "book") {
                SectionHeader(stringResource(R.string.home_book_title))
                BookCard(book, actions)
            }
        }
        if (state.flow != null || state.showRun) {
            item(key = "flow") {
                // Le bandeau porte déjà son titre : l'en-tête de section ne sert qu'à la course seule.
                val flow = state.flow
                if (flow != null) {
                    Spacer(Modifier.height(Space.l))
                    FlowHero(flow, actions.onPlayMix)
                } else {
                    SectionHeader(stringResource(R.string.home_flow_title))
                }
                if (state.showRun) {
                    NavRow(
                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                        title = stringResource(R.string.home_run_title),
                        subtitle = stringResource(R.string.home_run_subtitle),
                        onClick = actions.onOpenRun,
                    )
                }
            }
        }
        if (state.mixes.isNotEmpty()) {
            item(key = "mixes") {
                SectionHeader(stringResource(R.string.home_mixes_title))
                Shelf(state.mixes, { it.key }) { MixCard(it, MediaCardSize.L, actions.onPlayMix) }
            }
        }
        if (state.memories.isNotEmpty()) {
            item(key = "memories") {
                SectionHeader(stringResource(R.string.home_memories_title))
                val saveLabel = stringResource(R.string.home_save_as_playlist)
                Shelf(state.memories, { it.key }) { memory ->
                    MediaCard(
                        title = memory.title.resolve(),
                        subtitle = memory.subtitle.resolve(),
                        artworkModel = memory.artworkUris.firstOrNull(),
                        onClick = { actions.onPlayMemory(memory) },
                        onLongClick = { actions.onSaveMemory(memory) },
                        onLongClickLabel = saveLabel,
                    )
                }
            }
        }
        if (state.recentlyAdded.isNotEmpty()) {
            item(key = "added") {
                SectionHeader(stringResource(R.string.home_added_title), onSeeAll = actions.onSeeRecents)
                Shelf(state.recentlyAdded, { it.id }) { song ->
                    MediaCard(
                        title = song.title,
                        subtitle = song.displayArtist,
                        artworkModel = song.artworkUri,
                        onClick = { actions.onPlay(song, state.recentlyAdded) },
                    )
                }
            }
        }
        if (state.recentlyPlayed.isNotEmpty()) {
            item(key = "recent-title") { SectionHeader(stringResource(R.string.home_recent_title)) }
            items(state.recentlyPlayed, key = { "recent-${it.id}" }) { song ->
                TrackRow(
                    title = song.title,
                    subtitle = song.displayArtist,
                    artworkModel = song.artworkUri,
                    isCurrent = song.id == state.currentSongId,
                    onClick = { actions.onPlay(song, state.recentlyPlayed) },
                )
            }
        }
        state.insights?.let { insights ->
            item(key = "week") {
                Spacer(Modifier.height(Space.s))
                NavRow(
                    icon = Icons.Rounded.Insights,
                    title = stringResource(R.string.home_week_title),
                    subtitle = weekSummary(insights),
                    onClick = actions.onOpenStats,
                )
            }
        }
        item(key = "describe") {
            NavRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.home_describe_title),
                subtitle = stringResource(R.string.home_describe_subtitle),
                onClick = actions.onDescribePlaylist,
            )
        }
    }
}

/** Rangée horizontale de cartes sous une section. */
@Composable
private fun <T> Shelf(items: List<T>, key: (T) -> Any, card: @Composable (T) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        items(items, key = key) { card(it) }
    }
}

@Composable
private fun MixCard(mix: DailyMix, size: MediaCardSize, onPlay: (DailyMix) -> Unit) {
    MediaCard(
        title = mix.title.resolve(),
        subtitle = mix.subtitle.resolve(),
        artworkModel = mix.artworkUris.firstOrNull(),
        size = size,
        onClick = { onPlay(mix) },
    )
}

/**
 * Flow du jour, en grand : sa pochette floutée en fond, trois pochettes superposées, et l'arc de
 * tempo (départ, pic, fin) dessiné comme l'onde du lecteur. Toute la carte lance le Flow ; le
 * bouton lecture en est le repère visuel. Sans tempo analysé, l'onde est une houle régulière.
 */
@Composable
private fun FlowHero(mix: DailyMix, onPlay: (DailyMix) -> Unit) {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.xlarge)
    val title = mix.title.resolve()
    val subtitle = mix.subtitle.resolve()
    val covers = mix.artworkUris
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen - Space.xs, vertical = Space.xs)
            .height(FlowHeroHeight)
            .clip(shape)
            .lightEdge(shape)
            .clickable(role = Role.Button, onClickLabel = title) { onPlay(mix) },
    ) {
        Ambience(artwork = covers.firstOrNull(), modifier = Modifier.matchParentSize(), veilTop = 0.10f, veilBottom = 0.70f)
        Column(Modifier.matchParentSize().padding(Space.l)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(end = Space.s)) {
                    Text(title, style = CalmTheme.type.headline, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                CoverStack(covers.take(3))
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TempoArc(mix, Modifier.weight(1f).height(48.dp))
                Spacer(Modifier.width(Space.m))
                PlayButton(isPlaying = false, onClick = { onPlay(mix) }, size = PlayButtonSize.Medium)
            }
        }
    }
}

private val FlowHeroHeight = 208.dp

/** Pochettes en éventail : chacune recouvre la précédente de moitié, la première au-dessus. */
@Composable
private fun CoverStack(covers: List<Any?>) {
    Box {
        covers.reversed().forEachIndexed { i, model ->
            val rank = covers.size - 1 - i
            Artwork(
                model,
                56.dp,
                radius = Radii.small,
                modifier = Modifier
                    .padding(start = (rank * 28).dp)
                    .shadow(6.dp, RoundedCornerShape(Radii.small), clip = false),
            )
        }
    }
}

/**
 * Arc de tempo du Flow : une onde dont la hauteur suit le BPM du départ, du pic et de la fin
 * (lissée), et dont l'amplitude grandit avec lui. Décoratif : le sous-titre donne les chiffres.
 */
@Composable
private fun TempoArc(mix: DailyMix, modifier: Modifier) {
    val accent = CalmTheme.colors.accent
    val known = mix.bpmStart > 0 && mix.bpmPeak > 0 && mix.bpmEnd > 0
    Canvas(modifier) {
        val stroke = 3.dp.toPx()
        val w = size.width
        val mid = size.height / 2f
        val lo = if (known) minOf(mix.bpmStart, mix.bpmEnd, mix.bpmPeak) - 8f else 0f
        val hi = if (known) mix.bpmPeak + 8f else 1f
        fun energy(x: Float): Float {
            if (!known) return 0.5f
            // Départ, pic aux 3/5, fin : interpolation en cosinus entre les trois points.
            val (a, b, t) = if (x < 0.6f) Triple(mix.bpmStart, mix.bpmPeak, x / 0.6f) else Triple(mix.bpmPeak, mix.bpmEnd, (x - 0.6f) / 0.4f)
            val k = (1f - kotlin.math.cos(t * Math.PI.toFloat())) / 2f
            return ((a + (b - a) * k) - lo) / (hi - lo)
        }
        val path = androidx.compose.ui.graphics.Path()
        val wavelength = 22.dp.toPx()
        var x = 0f
        while (x <= w) {
            val e = energy(x / w)
            val y = mid - (e - 0.5f) * size.height * 0.5f + kotlin.math.sin(x / wavelength * 2f * Math.PI.toFloat()) * (2.dp.toPx() + 5.dp.toPx() * e)
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += 2f
        }
        drawPath(path, accent, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

/** « 4 jours d'affilée · 3 h 20 cette semaine », réduit à ce qui existe. */
@Composable
private fun weekSummary(insights: Insights): String {
    val streak = insights.streak.current
    val streakPart = if (streak > 0) pluralStringResource(R.plurals.home_insights_streak, streak, streak) else null
    val weekPart = if (insights.weekMinutes > 0) {
        stringResource(R.string.home_insights_week, formatMinutes(insights.weekMinutes))
    } else null
    return listOfNotNull(streakPart, weekPart).joinToString(" · ").ifEmpty { stringResource(R.string.home_week_empty) }
}

/**
 * Carte « Reprendre » : le titre en cours (le bouton bascule lecture/pause, la carte ouvre le
 * lecteur) ou le dernier écouté (le bouton « Reprendre » le relance).
 */
@Composable
private fun ResumeCard(song: Song, state: HomeState, actions: HomeActions) {
    val c = CalmTheme.colors
    val isCurrent = song.id == state.currentSongId
    val playing = isCurrent && state.isPlaying
    val nowPlaying = stringResource(R.string.design_now_playing)
    val queue = remember(song, state.recentlyPlayed) { listOf(song) + state.recentlyPlayed }
    val onPlay = { actions.onPlay(song, queue) }
    val shape = RoundedCornerShape(Radii.large)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen - Space.xs, vertical = Space.xs)
            .clip(shape)
            .glass(shape)
            .testTag(HOME_RESUME_TAG)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(if (isCurrent) R.string.mini_player_open else R.string.home_action_resume),
                onClick = if (isCurrent) actions.onOpenPlayer else onPlay,
            )
            .semantics { if (isCurrent) stateDescription = nowPlaying }
            .padding(Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Artwork(song.artworkUri, 72.dp, radius = Radii.medium, contentDescription = stringResource(R.string.home_artwork_of, song.title))
        Column(Modifier.weight(1f)) {
            if (isCurrent) {
                Text(
                    stringResource(if (state.isPlaying) R.string.home_now_playing else R.string.common_state_paused),
                    style = CalmTheme.type.caption, color = c.accent, maxLines = 1,
                )
            }
            Text(song.title, style = CalmTheme.type.bodyStrong, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(song.displayArtist, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isCurrent) {
            PlayButton(playing, actions.onTogglePlayPause, size = PlayButtonSize.Small)
        } else {
            PrimaryButton(stringResource(R.string.home_action_resume), onPlay, icon = Icons.Rounded.PlayArrow)
        }
    }
}

/** Livre audio entamé : couverture, titre, chapitre et temps restant. Le bouton reprend, la carte ouvre le livre. */
@Composable
private fun BookCard(book: HomeBook, actions: HomeActions) {
    val c = CalmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.home_book_open)) { actions.onOpenBook(book.path) }
            .heightIn(min = 64.dp)
            .padding(horizontal = Space.screen, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Artwork(book.chapters.firstOrNull()?.artworkUri, 64.dp)
        Column(Modifier.weight(1f)) {
            Text(book.name, style = CalmTheme.type.bodyStrong, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                bookProgressText(book.progress),
                style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        PlayButton(book.isPlaying, { actions.onResumeBook(book) }, Modifier.testTag(HOME_BOOK_PLAY_TAG), PlayButtonSize.Small)
    }
}

@Composable
private fun bookProgressText(progress: BookProgress): String =
    UiText.Join(listOf(progress.chapterText(), progress.remainingText())).resolve()
