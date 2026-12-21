package fr.synxio.player.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.store.StoreFeatures

/** Visible categories are composed from the existing settings sections. Legacy routes still work. */
data class SettingsDestination(
    val key: String,
    val page: SettingsPage,
    val sections: Set<String>,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val icon: ImageVector,
)

data class SettingsGroup(@StringRes val title: Int, val destinations: List<SettingsDestination>)

object SettingsCenter {
    private fun destination(
        key: String, page: SettingsPage, title: Int, description: Int,
        icon: ImageVector = page.icon, vararg sections: String,
    ) = SettingsDestination(key, page, sections.toSet(), title, description, icon)

    val groups = listOf(
        SettingsGroup(R.string.settings_center_personal, listOf(
            destination("style", SettingsPage.APPEARANCE, R.string.settings_center_style, R.string.settings_center_style_desc,
                Icons.Rounded.Palette, "theme", "motion"),
            destination("navigation", SettingsPage.APPEARANCE, R.string.settings_center_navigation, R.string.settings_center_navigation_desc,
                Icons.Rounded.Home, "display"),
            destination("player", SettingsPage.APPEARANCE, R.string.settings_center_player, R.string.settings_center_player_desc,
                Icons.Rounded.PlayCircle, "player"),
            destination("accessibility", SettingsPage.APPEARANCE, R.string.settings_center_accessibility, R.string.settings_center_accessibility_desc,
                Icons.Rounded.AccessibilityNew, "accessibility", "language"),
        )),
        SettingsGroup(R.string.settings_center_listening, listOf(
            destination("listening", SettingsPage.PLAYBACK, R.string.settings_page_playback_title, R.string.settings_center_playback_desc,
                Icons.Rounded.PlayCircle, "transitions", "resume", "sleep", "alarms"),
            destination("flow", SettingsPage.PLAYBACK, R.string.settings_center_flow, R.string.settings_center_flow_desc,
                Icons.Rounded.Shuffle, "queue"),
            destination("audio", SettingsPage.SOUND, R.string.settings_page_sound_title, R.string.settings_center_sound_desc,
                Icons.Rounded.GraphicEq, "eq", "normalize", "limit"),
            destination("words", SettingsPage.LYRICS, R.string.settings_page_lyrics_title, R.string.settings_center_lyrics_desc,
                Icons.Rounded.Lyrics, "lyrics"),
            destination("collection", SettingsPage.LIBRARY, R.string.settings_page_library_title, R.string.settings_center_library_desc,
                Icons.Rounded.LibraryMusic, "index", "tools", "metadata", "radio", "stats"),
        )),
        SettingsGroup(R.string.settings_center_connections, listOf(
            destination("services", SettingsPage.CONNECTIONS, R.string.settings_center_services, R.string.settings_center_services_desc,
                Icons.Rounded.Link, "lastfm", "listenbrainz", "discord"),
            destination("devices", SettingsPage.CONNECTIONS, R.string.settings_center_devices, R.string.settings_center_devices_desc,
                Icons.Rounded.Headphones, "cars", "car-connect", "car-disconnect", "buds"),
            destination("widgets", SettingsPage.APPEARANCE, R.string.settings_center_widgets, R.string.settings_center_widgets_desc,
                Icons.Rounded.Widgets, "widgets"),
        )),
        SettingsGroup(R.string.settings_center_system, buildList {
            if (StoreFeatures.YTDLP_DOWNLOAD) add(destination("offline", SettingsPage.PRIVACY, R.string.settings_center_downloads, R.string.settings_center_downloads_desc, Icons.Rounded.Download, "downloads"))
            add(destination("data", SettingsPage.PRIVACY, R.string.settings_center_data, R.string.settings_center_data_desc,
                Icons.Rounded.Shield, "backup", "maintenance"))
            if (StoreFeatures.SELF_UPDATE && BuildConfig.UPDATE_REPO.isNotBlank()) {
                add(destination("updates", SettingsPage.PRIVACY, R.string.settings_catalog_group_updates, R.string.settings_center_updates_desc,
                    Icons.Rounded.SystemUpdate, "updates"))
            }
            add(destination("information", SettingsPage.PRIVACY, R.string.settings_catalog_group_about, R.string.settings_center_about_desc,
                Icons.Rounded.Info, "about"))
        }),
    )
    val destinations = groups.flatMap { it.destinations }

    /** Search opens the precise subsection, including conditional controls in their parent section. */
    fun forEntry(entry: SettingEntry): SettingsDestination? =
        destinations.firstOrNull { it.page == entry.page && entry.section in it.sections }
            ?.copy(key = "${entry.page.key}~${entry.section}", sections = setOf(entry.section))

    fun fromKey(key: String?): SettingsDestination? {
        destinations.firstOrNull { it.key == key }?.let { return it }
        val parts = key?.split('~') ?: return null
        if (parts.size != 2) return null
        val page = SettingsPage.fromKey(parts[0]) ?: return null
        val section = parts[1]
        return destinations.firstOrNull { it.page == page && section in it.sections }
            ?.copy(key = key, sections = setOf(section))
    }
}
