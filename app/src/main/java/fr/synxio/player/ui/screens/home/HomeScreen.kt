package fr.synxio.player.ui.screens.home

import fr.synxio.player.ui.theme.calm.auroraPanel
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.core.util.asDuration
import fr.synxio.design.Signature
import fr.synxio.design.haptics.LocalSynxioHaptics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import fr.synxio.player.ui.text.songsCount
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import fr.synxio.player.ui.theme.calm.Ambience
import fr.synxio.player.ui.theme.calm.SeasonalBanner
import fr.synxio.player.ui.theme.calm.Radii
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
import fr.synxio.player.ui.design.EmptyState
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
            veilTop = 0.78f,
        )
        HomeContent(state, actions)
    }
}

/** Hauteur de l'environnement de l'Accueil : l'en-tête et la carte « Reprendre ». */
private val AmbienceHeight = 360.dp

@Composable
private fun HomeContent(state: HomeState, actions: HomeActions) {
    val editing = rememberSaveable { mutableStateOf(false) }
    val draft = rememberSaveable { mutableStateOf<String?>(null) }
    val pins = rememberSaveable { mutableStateOf<List<String>?>(null) }
    val preview = state.copy(homeLayout = draft.value ?: state.homeLayout, homePins = pins.value?.toSet() ?: state.homePins)
    fun closeEditor() {
        draft.value = null
        pins.value = null
        editing.value = false
    }
    Column(Modifier.fillMaxSize()) {
        HomeHeader(state, actions.copy(onEditHome = actions.onSaveHome?.let { { editing.value = true } }))
        SeasonalBanner()
        if (state.isEmpty && !state.isLoading) actions.onSessions?.let { open ->
            fr.synxio.player.ui.design.ChipRow {
                fr.synxio.player.ui.design.CalmChip(stringResource(R.string.a95_sessions), false, open)
            }
        }
        when {
            state.isLoading -> LoadingList()
            state.isEmpty && preview.homePins.isEmpty() -> EmptyState(
                title = stringResource(R.string.home_empty_title),
                message = stringResource(R.string.home_empty_subtitle),
                icon = Icons.Rounded.LibraryMusic,
                actionLabel = stringResource(R.string.home_action_rescan),
                onAction = actions.onRescan,
                modifier = Modifier.weight(1f),
            )
            else -> HomeSections(preview, actions, Modifier.weight(1f), editing.value)
        }
        if (editing.value) {
            HomeLayoutSheet(
                initial = state.homeLayout,
                dismiss = ::closeEditor,
                save = { actions.onSaveHome?.invoke(it, preview.homePins) },
                shortcuts = state.shortcuts,
                pins = preview.homePins,
                onPins = { pins.value = it.toList() },
                onPreview = { draft.value = it },
            )
        }
    }
}

@Composable
private fun HomeHeader(state: HomeState, actions: HomeActions) {
    AuroraMasthead(stringResource(state.greetingRes), actions)
}

@Composable
private fun HomeSections(state: HomeState, actions: HomeActions, modifier: Modifier, editing: Boolean) {
    val list = rememberLazyListState()
    LaunchedEffect(editing, state.homeLayout, state.homePins) {
        if (editing) list.scrollToItem(0)
    }
    val create = rememberSaveable { mutableStateOf(false) }
    if (create.value) {
        fr.synxio.player.ui.design.NameSheet(
            title = stringResource(R.string.playlist_sheet_new_title),
            confirmLabel = stringResource(R.string.common_action_create),
            initialName = "",
            onDismiss = { create.value = false },
            onConfirm = { actions.onCreatePlaylist(it); create.value = false },
        )
    }
    val window = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize
    val paired = state.homeLayout.isEmpty() && state.book != null && state.resume != null &&
        window.width >= 1200.dp && window.height >= 540.dp &&
        androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.1f
    LazyColumn(modifier.fillMaxWidth(), state = list, contentPadding = PaddingValues(bottom = Space.xxl)) {
        val pinned = state.shortcuts.filter { it.key in state.homePins }
        if (pinned.isNotEmpty()) item(key = "shortcuts") {
            SectionHeader(stringResource(R.string.aurora_shortcuts))
            Shelf(pinned, { it.key }) { shortcut ->
                MediaCard(shortcut.title, stringResource(shortcut.label), { shortcut.open(actions) },
                    artworkModel = shortcut.artwork, size = MediaCardSize.S)
            }
        }
        val openProfiles = actions.onProfiles
        if (openProfiles != null && !state.isEmpty) item(key = "listening-profiles") {
            fr.synxio.player.ui.design.ChipRow {
                actions.onSessions?.let { open ->
                    fr.synxio.player.ui.design.CalmChip(stringResource(R.string.a95_sessions), false, open)
                }
                state.listeningShortcuts.forEach { shortcut ->
                    fr.synxio.player.ui.design.CalmChip(shortcut.name, false, { actions.onShortcut(shortcut) })
                }
                fr.synxio.player.ui.design.CalmChip(stringResource(R.string.profile_title), false, openProfiles)
            }
        }
        homeSections(state.homeLayout).filter { it.visible }.forEach { section ->
            when (section.kind) {
                HomeSection.RESUME -> state.resume?.let { song ->
                    item(key = "resume") {
                        if (paired && state.book != null) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    SectionHeader(stringResource(R.string.home_resume_title))
                                    ResumeCard(song, state, actions)
                                }
                                Column(Modifier.weight(1f)) {
                                    SectionHeader(stringResource(R.string.home_book_title))
                                    BookCard(state.book, actions)
                                }
                            }
                        } else {
                            SectionHeader(stringResource(R.string.home_resume_title))
                            ResumeCard(song, state, actions)
                        }
                    }
                }
                HomeSection.BOOK -> if (!paired) state.book?.let { book ->
                    item(key = "book") {
                        SectionHeader(stringResource(R.string.home_book_title))
                        BookCard(book, actions)
                    }
                }
                HomeSection.FLOW -> if (state.flow != null || state.showRun || state.hasMusic) {
                    item(key = "flow") {
                        // Le bandeau porte déjà son titre : l'en-tête de section ne sert qu'à la course seule.
                        val flow = state.flow
                        if (flow != null) {
                            Spacer(Modifier.height(Space.xs))
                            FlowHero(flow, actions)
                        } else if (state.hasMusic) {
                            StageBanner(actions.onShuffle)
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
                HomeSection.MIXES -> if (state.mixes.isNotEmpty()) {
                    item(key = "mixes") {
                        SectionHeader(stringResource(R.string.home_mixes_title))
                        Shelf(state.mixes, { it.key }) { MixCard(it, MediaCardSize.M, actions.onPlayMix) }
                    }
                }
                HomeSection.PLAYLISTS -> if (state.hasMusic || state.playlists.isNotEmpty()) item(key = "playlists") {
                    SectionHeader(stringResource(section.kind.title))
                    LazyRow(contentPadding = PaddingValues(horizontal = Space.screen),
                        horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                        item(key = "create") {
                            Column(Modifier.width(112.dp).heightIn(min = 166.dp).auroraPanel()
                                .clickable(role = Role.Button) { create.value = true }.padding(9.dp),
                                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Add, null, Modifier.size(42.dp).background(
                                    CalmTheme.colors.ink.copy(.10f), CircleShape).padding(7.dp), tint = CalmTheme.colors.ink)
                                Spacer(Modifier.height(10.dp))
                                Text(stringResource(R.string.playlist_sheet_new_title), style = CalmTheme.type.label,
                                    color = CalmTheme.colors.ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                        items(state.playlists, key = { it.id }) { playlist ->
                            MediaCard(playlist.name, songsCount(playlist.songCount), { actions.onOpenPlaylist(playlist.id) },
                                artworkModel = playlist.artworkUris.firstOrNull(), size = MediaCardSize.S)
                        }
                    }
                }
                HomeSection.ALBUMS -> if (state.albums.isNotEmpty()) item(key = "albums") {
                    SectionHeader(stringResource(section.kind.title))
                    Shelf(state.albums, { it.id }) { album ->
                        MediaCard(album.title, album.artist, { actions.onOpenAlbum(album.id) }, artworkModel = album.artworkUri)
                    }
                }
                HomeSection.ARTISTS -> if (state.artists.isNotEmpty()) item(key = "artists") {
                    SectionHeader(stringResource(section.kind.title))
                    Shelf(state.artists, { it.name }) { artist ->
                        MediaCard(artist.name, songsCount(artist.songCount), { actions.onOpenArtist(artist.name) },
                            artworkModel = artist.artworkUri, size = MediaCardSize.S, round = true)
                    }
                }
                HomeSection.MEMORIES -> if (state.memories.isNotEmpty()) {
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
                HomeSection.ADDED -> if (state.recentlyAdded.isNotEmpty()) {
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
                HomeSection.RECENT -> if (state.recentlyPlayed.isNotEmpty()) {
                    recentTracks(state, actions)
                }
                HomeSection.WEEK -> state.insights?.let { insights ->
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

private fun androidx.compose.foundation.lazy.LazyListScope.recentTracks(state: HomeState, actions: HomeActions) {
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

/** Flow personnalisé. La courbe détaillée reste accessible avec la sélection. */
@Composable
private fun FlowHero(mix: DailyMix, actions: HomeActions) {
    val haptics = LocalSynxioHaptics.current
    val details = rememberSaveable(mix.key) { mutableStateOf(false) }
    val start = { haptics.tap(); actions.onPlayMix(mix) }
    val c = CalmTheme.colors
    val title = mix.title.resolve()
    val subtitle = mix.subtitle.resolve()
    if (details.value) {
        CalmSheet(onDismiss = { details.value = false }, title = title) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp)) {
                item {
                    Text(subtitle, Modifier.padding(horizontal = Space.screen), style = CalmTheme.type.caption, color = c.inkMuted)
                    TempoArc(mix, Modifier.fillMaxWidth().padding(horizontal = Space.screen).height(44.dp))
                }
                items(mix.songs) { song ->
                    TrackRow(
                        title = song.title, subtitle = song.displayArtist, artworkModel = song.artworkUri,
                        duration = song.durationMs.takeIf { it > 0L }?.asDuration(),
                        onClick = {
                            details.value = false
                            haptics.tap()
                            actions.onPlay(song, mix.songs)
                        },
                    )
                }
            }
        }
    }
    StageBanner(start, title, subtitle) { haptics.tap(); details.value = true }
}

@Composable
private fun TempoArc(mix: DailyMix, modifier: Modifier) {
    val accent = CalmTheme.colors.accent
    val known = minOf(mix.bpmStart, mix.bpmPeak, mix.bpmEnd) > 0
    Canvas(modifier) {
        val pad = 6.dp.toPx()
        val width = size.width - 2 * pad
        if (width <= 0f) return@Canvas
        val low = minOf(mix.bpmStart, mix.bpmEnd)
        val high = maxOf(mix.bpmPeak, mix.bpmStart, mix.bpmEnd)
        fun y(bpm: Int) = if (!known || high == low) size.height / 2f
            else size.height * (0.78f - 0.56f * (bpm - low) / (high - low))
        val start = y(mix.bpmStart)
        val peak = y(mix.bpmPeak)
        val end = y(mix.bpmEnd)
        val pivot = pad + width * 0.6f
        val line = Path().apply {
            moveTo(pad, start)
            cubicTo(pad + width * 0.3f, start, pivot - width * 0.3f, peak, pivot, peak)
            cubicTo(pivot + width * 0.2f, peak, pad + width * 0.8f, end, pad + width, end)
        }
        if (known) {
            val ribbon = Path().apply {
                addPath(line)
                lineTo(pad + width, size.height)
                lineTo(pad, size.height)
                close()
            }
            drawPath(ribbon, Signature.gradient, alpha = 0.14f)
        }
        drawPath(line, accent, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        if (known) {
            drawCircle(accent, 3.dp.toPx(), Offset(pad, start))
            drawCircle(accent, 5.dp.toPx(), Offset(pivot, peak))
            drawCircle(accent, 3.dp.toPx(), Offset(pad + width, end))
        }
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
    val shape = Signature.Control
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen, vertical = Space.xs)
            .clip(shape)
            .testTag(HOME_RESUME_TAG)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(if (isCurrent) R.string.mini_player_open else R.string.home_action_resume),
                onClick = if (isCurrent) actions.onOpenPlayer else onPlay,
            )
            .semantics { if (isCurrent) stateDescription = nowPlaying },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Artwork(song.artworkUri, 58.dp, seed = song.title, radius = Radii.medium, contentDescription = stringResource(R.string.home_artwork_of, song.title))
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
        Artwork(book.chapters.firstOrNull()?.artworkUri, 64.dp, seed = book.chapters.firstOrNull()?.title.orEmpty())
        Column(Modifier.weight(1f)) {
            Text(book.name, style = CalmTheme.type.bodyStrong, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                bookProgressText(book.progress),
                style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        PlayButton(book.isPlaying, { actions.onResumeBook(book) }, Modifier.testTag(HOME_BOOK_PLAY_TAG), PlayButtonSize.Small)
    }
}

@Composable
private fun bookProgressText(progress: BookProgress): String =
    UiText.Join(listOf(progress.chapterText(), progress.remainingText())).resolve()
