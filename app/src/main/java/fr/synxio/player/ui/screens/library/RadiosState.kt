package fr.synxio.player.ui.screens.library

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import fr.synxio.player.R
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.data.repo.Mood

/** Catégories de la page Radios. [tag] : genre interrogé dans l'annuaire, `null` pour les listes à part. */
enum class RadioCategory(@StringRes val labelRes: Int, val tag: String?) {
    FRANCE(R.string.stats_radios_category_france, null),
    FAVORITES(R.string.stats_radios_category_favorites, null),
    /** Radios d'ambiance tirées de la bibliothèque (ex-onglet « Ambiances »). */
    MOODS(R.string.enum_librarytab_radios, null),
    WORLD(R.string.stats_radios_category_world, null),
    POP(R.string.stats_radios_category_pop, "pop"),
    ROCK(R.string.stats_radios_category_rock, "rock"),
    ELECTRO(R.string.stats_radios_category_electro, "electro"),
    JAZZ(R.string.stats_radios_category_jazz, "jazz"),
    CLASSICAL(R.string.stats_radios_category_classical, "classical"),
    NEWS(R.string.stats_radios_category_news, "news"),
}

/** Part minimale de la bibliothèque à analyser avant de proposer les ambiances. */
internal const val MOOD_ANALYSIS_THRESHOLD = 0.9f

/** Ambiances : elles demandent une analyse du son de la bibliothèque. */
@Immutable
data class MoodsState(
    val totalSongs: Int = 0,
    val analysedCount: Int = 0,
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    /** Carte « Course au tempo » : seulement avec un podomètre. */
    val showRun: Boolean = false,
) {
    val ready: Boolean get() = totalSongs > 0 && !running && analysedCount >= totalSongs * MOOD_ANALYSIS_THRESHOLD
    val pending: Int get() = (totalSongs - analysedCount).coerceAtLeast(0)
}

@Immutable
data class RadiosState(
    val query: String = "",
    val category: RadioCategory = RadioCategory.FRANCE,
    val stations: List<RadioStation> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    /** Titre diffusé : le nom de la station à l'antenne. */
    val currentTitle: String? = null,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
    val moods: MoodsState = MoodsState(),
) {
    val isSearching: Boolean get() = query.isNotBlank()
}

@Immutable
data class RadiosActions(
    val onQueryChange: (String) -> Unit = {},
    val onCategory: (RadioCategory) -> Unit = {},
    val onReload: () -> Unit = {},
    val onPlay: (RadioStation) -> Unit = {},
    val onToggleFavorite: (RadioStation) -> Unit = {},
    val onMood: (Mood) -> Unit = {},
    val onAnalyse: () -> Unit = {},
    val onOpenRun: () -> Unit = {},
)
