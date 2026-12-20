package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import fr.synxio.player.ui.theme.calm.Ambience
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.DetailHeader
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.MediaCard
import fr.synxio.player.ui.design.MediaCardSize
import fr.synxio.player.ui.design.MenuRow
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Étiquette de test de la liste d'un écran de détail. */
internal const val DETAIL_LIST_TAG = "detail-list"

/**
 * Écran de détail Calme, sans état : barre de retour (le titre n'y apparaît qu'une fois le grand
 * titre de l'en-tête passé dessous), `DetailHeader` (Lecture, Aléatoire, Plus), puis les titres
 * en `TrackRow` (numéro de piste à la place de la pochette pour un album ou un livre). Appui
 * long ou ⋮ : menu du titre. « Plus » ouvre la feuille des [DetailActions.options].
 * [headerExtras] se glisse sous l'en-tête (avancement d'un livre audio).
 */
@Composable
fun DetailScreen(
    state: DetailState,
    actions: DetailActions,
    modifier: Modifier = Modifier,
    headerExtras: @Composable () -> Unit = {},
) {
    var showOptions by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val headerGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    Box(modifier.fillMaxSize()) {
    // Onde : la pochette, floutée, colore le haut de la page et s'efface avant la liste.
    if (state.status == DetailStatus.READY) {
        Ambience(artwork = state.artwork, modifier = Modifier.fillMaxWidth().height(AmbienceHeight), veilTop = 0.2f)
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(
            title = if (state.status != DetailStatus.READY || headerGone) state.title else "",
            onBack = actions.onBack,
        )
        when (state.status) {
            DetailStatus.LOADING -> LoadingList(Modifier.fillMaxWidth())
            DetailStatus.MISSING -> CenteredEmpty(Modifier.weight(1f)) {
                EmptyState(
                    title = state.missingTitle,
                    message = state.missingMessage,
                    actionLabel = stringResource(R.string.library_action_back),
                    onAction = actions.onBack,
                )
            }
            DetailStatus.READY -> LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).testTag(DETAIL_LIST_TAG),
                contentPadding = PaddingValues(bottom = Space.xxl),
            ) {
                item(key = "header", contentType = "header") {
                    DetailHeader(
                        title = state.title,
                        fallbackName = state.songs.firstOrNull()?.takeIf { it.isAudiobook }?.title ?: state.title,
                        subtitle = state.subtitle,
                        artworkModel = state.artwork,
                        onPlay = actions.onPlay,
                        onShuffle = actions.onShuffle,
                        onMore = { showOptions = true },
                        meta = state.meta,
                        onSubtitleClick = actions.onSubtitleClick,
                        subtitleClickLabel = state.subtitleClickLabel,
                        playLabel = state.playLabel ?: stringResource(R.string.design_play),
                        playEnabled = state.canPlay,
                        modifier = Modifier.padding(top = Space.s, bottom = Space.l),
                    )
                }
                item(key = "extras", contentType = "extras") {
                    Column(Modifier.padding(horizontal = Space.screen)) { headerExtras() }
                }
                detailContent(state, actions)
            }
        }
    }
    }

    if (showOptions) {
        CalmSheet(onDismiss = { showOptions = false }, title = state.title) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.m)) {
                actions.options.forEach { option ->
                    MenuRow(option.icon, option.label, destructive = option.destructive, enabled = option.enabled) {
                        showOptions = false
                        option.onClick()
                    }
                }
            }
        }
    }
}

/** Hauteur de l'environnement de pochette : l'en-tête (pochette, titre, boutons). */
private val AmbienceHeight = 480.dp

private fun LazyListScope.detailContent(state: DetailState, actions: DetailActions) {
    if (state.songs.isEmpty() && state.albums.isEmpty() && state.featured.isEmpty()) {
        item(key = "empty", contentType = "empty") {
            EmptyState(
                title = stringResource(R.string.library_detail_empty_title),
                message = state.emptyMessage ?: stringResource(R.string.library_detail_empty_subtitle),
                actionLabel = if (state.emptyMessage == null) stringResource(R.string.library_action_back) else null,
                onAction = actions.onBack,
            )
        }
        return
    }
    songSection("song-", state.songsTitle, state.songs, state.playQueue, state, actions)
    if (state.albums.isNotEmpty()) {
        state.albumsTitle?.let { title -> item(key = "albums-title", contentType = "section") { SectionHeader(title) } }
        item(key = "albums", contentType = "carousel") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Space.screen),
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                items(state.albums, key = { it.id }) { album ->
                    MediaCard(
                        title = album.title,
                        subtitle = album.year.takeIf { it > 0 }?.toString(),
                        artworkModel = album.artworkUri,
                        size = MediaCardSize.S,
                        onClick = { actions.onOpenAlbum(album.id) },
                    )
                }
            }
        }
    }
    songSection("featured-", state.featuredTitle, state.featured, state.featured, state, actions)
}

private fun LazyListScope.songSection(
    prefix: String,
    title: String?,
    songs: List<Song>,
    queue: List<Song>,
    state: DetailState,
    actions: DetailActions,
) {
    if (songs.isEmpty()) return
    if (title != null) item(key = "$prefix-title", contentType = "section") { SectionHeader(title) }
    // Clé « id#occurrence » : un titre présent deux fois dans une playlist donnait deux clés
    // identiques, et Compose plantait à l'ouverture de la liste.
    val keyed = songs.withOccurrenceKeys(prefix)
    items(keyed.size, key = { keyed[it].first }, contentType = { "song" }) { index ->
        val song = keyed[index].second
        DetailTrack(
            song = song,
            // Sans numéro dans les tags (0), on affiche le rang plutôt qu'un « 0 » qui ressemble à une erreur.
            trackNumber = (song.track.takeIf { it > 0 } ?: (index + 1)).takeIf { state.showTrackNumbers },
            isCurrent = song.id == state.currentSongId,
            onClick = { actions.onPlaySong(song, queue) },
            onMenu = { actions.onSongMenu(song) },
        )
    }
}

@Composable
private fun DetailTrack(song: Song, trackNumber: Int?, isCurrent: Boolean, onClick: () -> Unit, onMenu: () -> Unit) {
    val c = CalmTheme.colors
    TrackRow(
        title = song.title,
        subtitle = "${song.displayArtist} · ${song.durationMs.asDuration()}",
        onClick = onClick,
        onLongClick = onMenu,
        artworkModel = song.artworkUri,
        isCurrent = isCurrent,
        leading = trackNumber?.let { n ->
            { Text(n.toString(), style = CalmTheme.type.caption.tabular(), color = if (isCurrent) c.accent else c.inkMuted) }
        },
        trailing = { IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, song.title), onMenu) },
    )
}

@Composable
private fun CenteredEmpty(modifier: Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxWidth().padding(bottom = 56.dp), contentAlignment = Alignment.Center) { content() }
}
