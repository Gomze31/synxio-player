package fr.synxio.player.ui.nav

import android.util.Base64
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import fr.synxio.player.R
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.screens.StatsTab
import kotlinx.coroutines.flow.collect

/**
 * Destinations de la barre de navigation basse.
 *
 * Cinq au plus (règle Material) : les livres audio, sixième onglet auparavant, sont
 * accessibles depuis l'en-tête de la bibliothèque. Libellés courts volontairement :
 * "Bibliothèque" passerait à la ligne sur un écran étroit.
 */
enum class TopLevel(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    HOME("home", R.string.home_nav_home, Icons.Rounded.Home),
    LIBRARY("library", R.string.home_nav_library, Icons.Rounded.LibraryMusic),
    SEARCH("search", R.string.home_nav_search, Icons.Rounded.Search),
    RADIOS("radios", R.string.home_nav_radios, Icons.Rounded.Radio),
    SETTINGS("settings", R.string.home_nav_settings, Icons.Rounded.Settings),
}

object Routes {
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
    const val AUDIOBOOKS = "audiobooks"
    const val PARTY_MODE = "party_mode"
    const val TRIM = "trim/{songId}"

    fun album(id: Long) = "album/$id"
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
