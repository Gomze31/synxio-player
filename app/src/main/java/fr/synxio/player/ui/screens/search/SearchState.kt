package fr.synxio.player.ui.screens.search

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.repo.SearchResults

/** Titres montrés avant « Tout voir » : de quoi trouver le bon d'un coup d'œil sans repousser le reste. */
internal const val SONG_PREVIEW_COUNT = 6

/** Recherches récentes gardées : au-delà, la liste ne se lit plus. */
internal const val MAX_RECENT_QUERIES = 8

/** Genres proposés quand le champ est vide. */
internal const val GENRE_SUGGESTIONS = 10

/** Filtre des résultats, côté affichage seulement : la recherche reste la même. */
enum class SearchFilter(@StringRes val labelRes: Int) {
    ALL(R.string.home_search_filter_all),
    SONGS(R.string.enum_librarytab_songs),
    ARTISTS(R.string.enum_librarytab_artists),
    ALBUMS(R.string.enum_librarytab_albums),
    GENRES(R.string.enum_librarytab_genres),
}

/** Ce que montre l'écran sous le champ. */
enum class SearchPane { LOADING, IDLE, SEARCHING, RESULTS, NONE }

/**
 * @property isLoading premier scan de la bibliothèque en cours, rien à chercher encore.
 * @property isSearching la requête n'a pas encore de réponse fiable (évite « Aucun résultat »
 * le temps que la recherche parte).
 * @property genres noms des genres à parcourir quand le champ est vide.
 */
@Immutable
data class SearchState(
    val query: String = "",
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val results: SearchResults = SearchResults(),
    val recent: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val currentSongId: Long? = null,
    val downloadAvailable: Boolean = false,
    val passageMode: Boolean = false,
    val passages: List<fr.synxio.player.data.repo.Passage>? = null,
) {
    val pane: SearchPane
        get() = when {
            isLoading -> SearchPane.LOADING
            query.isBlank() -> SearchPane.IDLE
            !results.isEmpty -> SearchPane.RESULTS
            isSearching -> SearchPane.SEARCHING
            else -> SearchPane.NONE
        }

    /** Catégories non vides pour cette requête, « Tout » en tête. */
    val availableFilters: List<SearchFilter>
        get() = buildList {
            add(SearchFilter.ALL)
            if (results.songs.isNotEmpty()) add(SearchFilter.SONGS)
            if (results.artists.isNotEmpty()) add(SearchFilter.ARTISTS)
            if (results.albums.isNotEmpty()) add(SearchFilter.ALBUMS)
            if (results.genres.isNotEmpty()) add(SearchFilter.GENRES)
        }
}

/** Une catégorie choisie mais vide pour cette requête retombe sur « Tout ». */
internal fun SearchState.effectiveFilter(chosen: SearchFilter): SearchFilter =
    chosen.takeIf { it in availableFilters } ?: SearchFilter.ALL

/** Insère [query] en tête des récentes : sans doublon (casse ignorée), bornée à [MAX_RECENT_QUERIES]. */
internal fun List<String>.withRecent(query: String): List<String> {
    val clean = query.trim()
    if (clean.isEmpty()) return this
    return (listOf(clean) + filterNot { it.equals(clean, ignoreCase = true) }).take(MAX_RECENT_QUERIES)
}

class SearchActions(
    val onPassageMode: ((Boolean) -> Unit)? = null,
    val onPassage: (fr.synxio.player.data.repo.Passage) -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    /** La touche « Rechercher » : la recherche est en direct, elle mémorise la requête. */
    val onSubmit: () -> Unit = {},
    val onPickRecent: (String) -> Unit = {},
    val onClearRecent: () -> Unit = {},
    val onPlaySong: (Song, List<Song>) -> Unit = { _, _ -> },
    val onSongMenu: (Song) -> Unit = {},
    val onBulkEdit: ((Song) -> Unit)? = null,
    val onOpenAlbum: (Long) -> Unit = {},
    val onOpenArtist: (String) -> Unit = {},
    val onOpenGenre: (String) -> Unit = {},
    val onDescribePlaylist: () -> Unit = {},
    val onOpenAdvanced: () -> Unit = {},
    val onDownload: () -> Unit = {},
)

/** Recherche avancée : filtre plein texte sur tout le catalogue, en liste plate. */
@Immutable
data class AdvancedSearchState(
    val query: String = "",
    val isLoading: Boolean = false,
    val libraryEmpty: Boolean = false,
    val songs: List<Song> = emptyList(),
    val currentSongId: Long? = null,
)

class AdvancedSearchActions(
    val onQueryChange: (String) -> Unit = {},
    val onPlayAll: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlaySong: (Int) -> Unit = {},
    val onSongMenu: (Song) -> Unit = {},
    val onRescan: () -> Unit = {},
)

/** Repère de test de la carte d'un artiste (son nom apparaît aussi sous les titres). */
internal fun searchArtistTag(name: String) = "search-artist-$name"
