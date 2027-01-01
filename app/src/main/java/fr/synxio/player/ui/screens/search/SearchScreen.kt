package fr.synxio.player.ui.screens.search

import fr.synxio.player.core.util.asDuration
import androidx.compose.foundation.interaction.DragInteraction
import fr.synxio.player.ui.design.ToneTile
import fr.synxio.player.ui.theme.calm.rememberNamedTone
import fr.synxio.player.ui.design.RowGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.material3.Text
import fr.synxio.player.ui.theme.calm.CalmTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.DestinationHeader
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.MediaCard
import fr.synxio.player.ui.design.MediaCardSize
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.albumsCount
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.Space

/** Repère de la liste de résultats (tests, défilement). */
internal const val SEARCH_RESULTS_TAG = "search-results"

/**
 * Recherche Calme : en-tête, champ, puis selon l'état le champ vide (récentes, genres, « Décris
 * ta playlist », filtres avancés), le squelette, les résultats groupés par type ou « Aucun
 * résultat ». Sans état métier : tout vient de [state].
 */
@Composable
fun SearchScreen(
    state: SearchState,
    actions: SearchActions,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var filterName by rememberSaveable(state.query) { mutableStateOf(SearchFilter.ALL.name) }
    // Chaque nouvelle requête repart sur l'aperçu court des titres.
    var songsExpanded by rememberSaveable(state.query) { mutableStateOf(false) }

    // On arrive pour taper : le champ prend le focus, sauf si une requête est déjà là (le clavier
    // recouvrirait les résultats qu'on revient consulter).
    LaunchedEffect(Unit) { if (state.query.isBlank()) focusRequester.requestFocus() }
    // La liste mémorise sa position par clé d'élément : un autre filtre ou une autre requête
    // repart du haut, sinon les titres restent « au-dessus » de l'écran.
    // Première émission ignorée : au retour d'un album, la position restaurée doit survivre.
    var scrollKey by remember { mutableStateOf(filterName to state.query) }
    LaunchedEffect(filterName, state.query) {
        if (scrollKey != filterName to state.query) {
            scrollKey = filterName to state.query
            listState.scrollToItem(0)
        }
    }
    // Faire défiler range le clavier, comme partout sur Android.
    // Seul le geste de l'utilisateur range le clavier, pas le retour en haut pendant la frappe.
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) keyboard?.hide() }
    }

    Column(modifier.fillMaxSize()) {
        DestinationHeader(stringResource(R.string.home_search_title)) {
            // Absent en saveur play : télécharger n'est pas l'usage principal de l'onglet.
            if (state.downloadAvailable) {
                IconAction(Icons.Rounded.Download, stringResource(R.string.home_search_download), actions.onDownload)
            }
        }
        SearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(if (state.passageMode) R.string.aurora_passages else R.string.home_search_placeholder),
            label = stringResource(R.string.home_search_field_description),
            clearLabel = stringResource(R.string.home_search_clear),
            onSearch = {
                // La recherche est déjà en direct : « Rechercher » sert à libérer l'écran.
                actions.onSubmit()
                keyboard?.hide()
                focusManager.clearFocus()
            },
            focusRequester = focusRequester,
            modifier = Modifier.padding(bottom = Space.s),
        )
        actions.onPassageMode?.let { change ->
            ChipRow(Modifier.padding(bottom = Space.s)) {
                CalmChip(stringResource(R.string.aurora_catalogue), !state.passageMode, { change(false) })
                CalmChip(stringResource(R.string.aurora_passages), state.passageMode, { change(true) })
            }
        }
        val body = Modifier.weight(1f).fillMaxWidth()
        if (state.passageMode) {
            PassageResults(state, actions, body)
            return@Column
        }
        when (state.pane) {
            SearchPane.LOADING, SearchPane.SEARCHING -> LoadingList(body)
            SearchPane.NONE -> EmptyState(
                title = stringResource(R.string.home_search_none_title),
                message = stringResource(
                    if (state.downloadAvailable) R.string.home_search_none_subtitle else R.string.home_search_none_subtitle_plain,
                    state.query,
                ),
                icon = Icons.Rounded.SearchOff,
                actionLabel = if (state.downloadAvailable) stringResource(R.string.home_search_download) else null,
                onAction = if (state.downloadAvailable) actions.onDownload else null,
                modifier = body,
            )
            SearchPane.IDLE -> IdlePane(state, actions, listState, body)
            SearchPane.RESULTS -> ResultsPane(
                state = state,
                actions = actions,
                filter = state.effectiveFilter(SearchFilter.valueOf(filterName)),
                onFilter = { filterName = it.name },
                songsExpanded = songsExpanded,
                onExpandSongs = { songsExpanded = true },
                listState = listState,
                modifier = body,
            )
        }
    }
}

/** Champ vide : récentes, genres à parcourir, puis les deux autres façons de chercher. */
@Composable
private fun IdlePane(
    state: SearchState,
    actions: SearchActions,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
) {
    LazyColumn(modifier, state = listState, contentPadding = PaddingValues(bottom = Space.xxl)) {
        if (state.recent.isEmpty() && state.genres.isEmpty()) {
            item(key = "idle-hint") {
                EmptyState(
                    title = stringResource(R.string.home_search_idle_title),
                    message = stringResource(R.string.home_search_idle_subtitle),
                    icon = Icons.Rounded.Search,
                )
            }
        }
        if (state.recent.isNotEmpty()) {
            item(key = "recent-header") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(stringResource(R.string.home_search_recent_title), Modifier.weight(1f))
                    CalmTextButton(
                        stringResource(R.string.home_search_recent_clear),
                        actions.onClearRecent,
                        Modifier.padding(end = Space.xs),
                    )
                }
            }
            item(key = "recent") {
                ChipRow {
                    state.recent.forEach { query ->
                        CalmChip(query, selected = false, onClick = { actions.onPickRecent(query) }, role = androidx.compose.ui.semantics.Role.Button)
                    }
                }
            }
        }
        if (state.genres.isNotEmpty()) {
            item(key = "genres-header") { SectionHeader(stringResource(R.string.home_search_browse)) }
            item(key = "genres") { GenreTiles(state.genres, actions.onOpenGenre) }
        }
        item(key = "more") {
            RowGroup(Modifier.padding(top = Space.l)) {
                NavRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.home_search_describe_title),
                    subtitle = stringResource(R.string.home_search_describe_example),
                    onClick = actions.onDescribePlaylist,
                )
                NavRow(Icons.Rounded.Tune, stringResource(R.string.home_advanced_title), onClick = actions.onOpenAdvanced)
            }
        }
    }
}

/**
 * Genres à parcourir : tuiles de 72 dp sur deux colonnes, chacune dans une teinte stable tirée du
 * nom ([rememberNamedTone]), texte au contraste garanti. Un toucher ouvre le genre.
 */
@Composable
private fun GenreTiles(genres: List<String>, onOpen: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        val columns = if (fr.synxio.player.ui.layout.LocalSynxioLayout.current.isWide) 3 else 2
        genres.chunked(columns).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                pair.forEach { name ->
                    ToneTile(name, onClick = { onOpen(name) }, modifier = Modifier.weight(1f))
                }
                if (pair.size < columns) Spacer(Modifier.weight((columns - pair.size).toFloat()))
            }
        }
    }
}

/** Résultats : puces de catégorie (si plusieurs), puis titres, artistes, albums, genres. */
@Composable
private fun ResultsPane(
    state: SearchState,
    actions: SearchActions,
    filter: SearchFilter,
    onFilter: (SearchFilter) -> Unit,
    songsExpanded: Boolean,
    onExpandSongs: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier,
) {
    val results = state.results
    val filters = state.availableFilters
    val show = { f: SearchFilter -> filter == SearchFilter.ALL || filter == f }
    val canExpand = results.songs.size > SONG_PREVIEW_COUNT && filter == SearchFilter.ALL && !songsExpanded
    val visibleSongs = if (songsExpanded || filter == SearchFilter.SONGS) results.songs else results.songs.take(SONG_PREVIEW_COUNT)

    Column(modifier) {
        if (filters.size > 2) {
            ChipRow(Modifier.padding(bottom = Space.xs).selectableGroup()) {
                filters.forEach { f -> CalmChip(stringResource(f.labelRes), selected = f == filter, onClick = { onFilter(f) }) }
            }
        }
        LazyColumn(
            Modifier.fillMaxSize().testTag(SEARCH_RESULTS_TAG),
            state = listState,
            contentPadding = PaddingValues(bottom = Space.xxl),
        ) {
            if (show(SearchFilter.SONGS) && results.songs.isNotEmpty()) {
                item(key = "h-songs", contentType = "header") {
                    SectionHeader(
                        stringResource(R.string.enum_librarytab_songs),
                        onSeeAll = if (canExpand) onExpandSongs else null,
                    )
                }
                items(visibleSongs, key = { "song-${it.id}" }, contentType = { "song" }) { song ->
                    SongResult(song, state.currentSongId == song.id, results.songs, actions)
                }
            }
            if (show(SearchFilter.ARTISTS) && results.artists.isNotEmpty()) {
                item(key = "artists", contentType = "cards") {
                    Column {
                        SectionHeader(stringResource(R.string.enum_librarytab_artists))
                        CardRow {
                            items(results.artists, key = { it.name }) { artist ->
                                MediaCard(
                                    title = artist.name,
                                    subtitle = albumsCount(artist.albumCount),
                                    onClick = { actions.onOpenArtist(artist.name) },
                                    artworkModel = artist.artworkUri,
                                    size = MediaCardSize.S,
                                    modifier = Modifier.testTag(searchArtistTag(artist.name)),
                                )
                            }
                        }
                    }
                }
            }
            if (show(SearchFilter.ALBUMS) && results.albums.isNotEmpty()) {
                item(key = "albums", contentType = "cards") {
                    Column {
                        SectionHeader(stringResource(R.string.enum_librarytab_albums))
                        CardRow {
                            items(results.albums, key = { it.id }) { album ->
                                MediaCard(
                                    title = album.title,
                                    subtitle = album.artist,
                                    onClick = { actions.onOpenAlbum(album.id) },
                                    artworkModel = album.artworkUri,
                                )
                            }
                        }
                    }
                }
            }
            if (show(SearchFilter.GENRES) && results.genres.isNotEmpty()) {
                item(key = "h-genres", contentType = "header") { SectionHeader(stringResource(R.string.enum_librarytab_genres)) }
                items(results.genres, key = { "genre-${it.name}" }, contentType = { "genre" }) { genre ->
                    TrackRow(
                        title = genre.name,
                        subtitle = songsCount(genre.songCount),
                        artworkModel = genre.artworkUris.firstOrNull(),
                        onClick = { actions.onOpenGenre(genre.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SongResult(song: Song, isCurrent: Boolean, queue: List<Song>, actions: SearchActions) {
    TrackRow(
        title = song.title,
        subtitle = song.displayArtist,
        artworkModel = song.artworkUri,
        isCurrent = isCurrent,
        onClick = { actions.onPlaySong(song, queue) },
        onLongClick = { actions.onBulkEdit?.invoke(song) ?: actions.onSongMenu(song) },
        trailing = {
            IconAction(
                Icons.Rounded.MoreVert,
                stringResource(R.string.lists_options_for, song.title),
                { actions.onSongMenu(song) },
            )
        },
    )
}

/** Rangée de cartes défilante, marge d'écran de chaque côté. */
@Composable
private fun CardRow(content: LazyListScope.() -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(Space.m),
        modifier = Modifier.padding(bottom = Space.s),
        content = content,
    )
}

@Composable
private fun PassageResults(state: SearchState, actions: SearchActions, modifier: Modifier) {
    val hits = state.passages
    when {
        state.query.trim().length < 2 -> Text(
            stringResource(R.string.aurora_passage_hint), modifier.padding(Space.screen),
            color = CalmTheme.colors.inkMuted,
        )
        hits == null -> LoadingList(modifier)
        hits.isEmpty() -> Text(
            stringResource(R.string.aurora_passage_empty), modifier.padding(Space.screen),
            color = CalmTheme.colors.inkMuted,
        )
        else -> LazyColumn(modifier, contentPadding = PaddingValues(bottom = Space.xxl)) {
            items(hits) { hit ->
                val type = stringResource(if (hit.note) R.string.aurora_note else R.string.aurora_lyrics)
                fr.synxio.player.ui.design.TrackRow(
                    title = hit.text,
                    subtitle = "$type · ${hit.song.title} · ${hit.song.fileName}",
                    duration = hit.timeMs?.asDuration(),
                    artworkModel = hit.song.artworkUri,
                    onClick = { actions.onPassage(hit) },
                )
            }
        }
    }
}
