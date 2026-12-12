package fr.synxio.player.ui.nav

import android.util.Base64
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import fr.synxio.player.R
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.screens.listening.StatsTab

/**
 * Les quatre destinations principales (spec 7.0, §2.1), dans la barre basse sous 600 dp et
 * dans le rail au-dessus. Les Radios (puce de la Bibliothèque) et les Réglages (entrée de
 * « Toi », engrenage de l'Accueil) sont des routes secondaires : [Routes.RADIOS],
 * [Routes.SETTINGS].
 */
enum class TopLevel(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    HOME("home", R.string.nav_home, Icons.Rounded.Home),
    LIBRARY("library", R.string.nav_library, Icons.Rounded.LibraryMusic),
    SEARCH("search", R.string.nav_search, Icons.Rounded.Search),
    YOU("you", R.string.nav_you, Icons.Rounded.Person);

    companion object {
        fun fromRoute(route: String?): TopLevel? = entries.firstOrNull { it.route == route }
    }
}

/**
 * Écrans plein écran : ils ont leur propre barre de titre et un bouton retour, la barre (ou le
 * rail) de navigation s'efface. Les routes secondaires absentes d'ici (Radios, Réglages,
 * Réveils, Récap, Livres audio) gardent la navigation.
 */
fun isFullScreenRoute(route: String): Boolean =
    FULL_SCREEN_PREFIXES.any { route.startsWith(it) } || route in FULL_SCREEN_ROUTES

private val FULL_SCREEN_PREFIXES = listOf(
    "album/", "artist/", "genre/", "folder/", "playlist/", "smart/", "rule/", "rule_editor/", "tags/", "trim/",
)

private val FULL_SCREEN_ROUTES = setOf(
    Routes.EQUALIZER, Routes.REPAIR, Routes.DOWNLOAD, Routes.STATS, Routes.HISTORY, Routes.BACKUP, Routes.ABOUT,
    Routes.ADVANCED_SEARCH, Routes.DUPLICATES, Routes.RECENTS, Routes.DRIVE_MODE, Routes.RUN_MODE, Routes.NATURAL,
    Routes.PARTY_MODE,
)

object Routes {
    /** Radios : route secondaire depuis la 7.0, atteinte depuis l'en-tête de la Bibliothèque. */
    const val RADIOS = "radios"
    /** Réglages : route secondaire depuis la 7.0 (entrée de « Toi », engrenage de l'Accueil). */
    const val SETTINGS = "settings"
    /** Une des sept pages des Réglages ; `page` : [fr.synxio.player.ui.screens.settings.SettingsPage.key]. */
    const val SETTINGS_PAGE = "settings/{page}"
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{artistName}"
    const val GENRE = "genre/{genreName}"
    const val FOLDER = "folder/{folderPath}"
    const val PLAYLIST = "playlist/{playlistId}"
    const val EQUALIZER = "equalizer"
    const val REPAIR = "repair"
    const val DOWNLOAD = "download"
    const val TAGS = "tags/{songId}"
    /** `tab` facultatif : `stats` ouvre le résumé, `stats?tab=INSIGHTS` le volet Insights. */
    const val STATS = "stats?tab={tab}"
    const val RECAP = "recap"
    const val ALARMS = "alarms"
    const val HISTORY = "history"
    const val BACKUP = "backup"
    const val ABOUT = "about"
    const val ADVANCED_SEARCH = "advanced_search"
    const val DUPLICATES = "duplicates"
    const val RECENTS = "recents"
    const val DRIVE_MODE = "drive_mode"
    const val RUN_MODE = "run_mode"
    const val SMART = "smart/{smartId}"
    const val RULE = "rule/{ruleId}"
    /** `draft` : nom et règles proposés par « Décris ta playlist », encodés par [ruleEditorDraft]. */
    const val RULE_EDITOR = "rule_editor/{ruleId}?draft={draft}"
    const val NATURAL = "natural"
    const val PARTY_MODE = "party_mode"
    const val TRIM = "trim/{songId}"

    fun album(id: Long) = "album/$id"
    fun settingsPage(key: String) = "settings/$key"
    fun stats(tab: StatsTab? = null) = if (tab == null) "stats" else "stats?tab=${tab.name}"
    fun smart(id: SmartPlaylistId) = "smart/${id.name}"
    fun rule(id: Long) = "rule/$id"
    fun ruleEditor(id: Long = -1L) = "rule_editor/$id"
    /** Éditeur en création, prérempli : première ligne le nom, puis le JSON des règles. */
    fun ruleEditorDraft(name: String, rules: fr.synxio.player.data.model.RulePlaylistRules) =
        "rule_editor/-1?draft=${(name + "\n" + rules.toJson()).encode()}"

    fun decodeRuleDraft(raw: String?): Pair<String, fr.synxio.player.data.model.RulePlaylistRules>? {
        val parts = raw?.let(::decode)?.split("\n", limit = 2) ?: return null
        if (parts.size != 2) return null
        return parts[0] to fr.synxio.player.data.model.RulePlaylistRules.fromJson(parts[1])
    }
    fun artist(name: String) = "artist/${name.encode()}"
    fun genre(name: String) = "genre/${name.encode()}"
    fun folder(path: String) = "folder/${path.encode()}"
    fun playlist(id: Long) = "playlist/$id"
    fun tags(songId: Long) = "tags/$songId"
    fun trim(songId: Long) = "trim/$songId"

    // Base64 URL-safe plutôt qu'URL-encoding : les noms d'artistes et les chemins de
    // dossiers contiennent des "/" et des "+" que Navigation décode déjà une fois,
    // ce qui casserait un double encodage classique.
    private val FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    private fun String.encode(): String =
        Base64.encodeToString(toByteArray(Charsets.UTF_8), FLAGS)

    fun decode(value: String): String =
        runCatching { String(Base64.decode(value, FLAGS), Charsets.UTF_8) }.getOrDefault(value)
}

/**
 * Navigation gardée : n'agit que si l'écran courant est au premier plan. Un double appui rapide
 * n'ouvre donc pas deux fois le même écran, et deux appuis sur « Retour » ne vident pas la pile.
 */
internal fun NavHostController.go(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navigate(route)
}

internal fun NavHostController.back() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) popBackStack()
}

/** Un seul exemplaire de chaque onglet dans la pile, état conservé. */
internal fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Appui sur un onglet. Un autre onglet : on y va, son état est conservé. L'onglet déjà actif
 * ([selected], y compris quand une route secondaire ou un détail est ouvert par-dessus) : retour à
 * sa racine, la pile est vidée jusqu'à elle.
 */
internal fun NavHostController.selectTopLevel(tab: TopLevel, selected: TopLevel?) {
    if (tab == selected) {
        if (!popBackStack(tab.route, inclusive = false)) navigateToTopLevel(tab.route)
    } else {
        navigateToTopLevel(tab.route)
    }
}
