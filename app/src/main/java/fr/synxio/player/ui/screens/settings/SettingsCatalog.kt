package fr.synxio.player.ui.screens.settings

import android.content.Context
import fr.synxio.player.BuildConfig
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.ui.graphics.vector.ImageVector
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.store.StoreFeatures

/**
 * Les sept pages des Réglages (spec 7.0, §2.2), dans l'ordre du hub. [key] : segment de la route
 * `settings/{page}`.
 */
enum class SettingsPage(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val key: String,
) {
    PLAYBACK(R.string.settings_page_playback_title, R.string.settings_page_playback_subtitle, Icons.Rounded.PlayCircle, "playback"),
    SOUND(R.string.settings_page_sound_title, R.string.settings_page_sound_subtitle, Icons.Rounded.GraphicEq, "sound"),
    LIBRARY(R.string.settings_page_library_title, R.string.settings_page_library_subtitle, Icons.Rounded.LibraryMusic, "library"),
    APPEARANCE(R.string.settings_page_appearance_title, R.string.settings_page_appearance_subtitle, Icons.Rounded.Palette, "appearance"),
    LYRICS(R.string.settings_page_lyrics_title, R.string.settings_page_lyrics_subtitle, Icons.Rounded.Lyrics, "lyrics"),
    CONNECTIONS(R.string.settings_page_connections_title, R.string.settings_page_connections_subtitle, Icons.Rounded.Link, "connections"),
    PRIVACY(R.string.settings_page_privacy_title, R.string.settings_page_privacy_subtitle, Icons.Rounded.Shield, "privacy");

    companion object {
        fun fromKey(key: String?): SettingsPage? = entries.firstOrNull { it.key == key }
    }
}

/** Une section d'une page : sa clé et son titre. */
data class SettingSectionDef(val key: String, @StringRes val titleRes: Int)

/**
 * Un réglage du catalogue, porté comme donnée : ids de ressources, jamais une phrase.
 *
 * @param id identifiant stable ; ceux de l'ancien écran sont gardés (voir `SettingsCoverageTest`).
 * @param keywordsRes chaîne de mots-clés de recherche, séparés par des virgules.
 * @param inSource vrai si le titre apparaît tel quel dans le source de sa page (vérifié par test) ;
 *   faux pour les titres construits à l'exécution ou portés par un écran de saveur.
 * @param available faux si le réglage n'existe pas dans la saveur courante ([StoreFeatures]) :
 *   il n'apparaît alors pas dans la recherche.
 */
data class SettingDef(
    val id: String,
    @StringRes val titleRes: Int,
    val page: SettingsPage,
    val section: String,
    @StringRes val keywordsRes: Int,
    val inSource: Boolean = true,
    val available: Boolean = true,
)

/** Un réglage cherchable, résolu dans la langue de l'app. */
data class SettingEntry(
    val id: String,
    val title: String,
    val page: SettingsPage,
    val section: String,
    val keywords: List<String> = emptyList(),
    val sectionTitle: String = "",
    val pageTitle: String = "",
)

/**
 * Catalogue des Réglages : sections par page dans l'ordre d'affichage, et réglages.
 *
 * Tenu à la main, vérifié par `SettingsCoverageTest` contre le source des pages : une ligne titrée
 * ajoutée à une page sans entrée ici fait échouer le test. Libellés dans `strings_settings_catalog.xml`.
 */
object SettingsCatalog {

    val sections: Map<SettingsPage, List<SettingSectionDef>> = mapOf(
        SettingsPage.PLAYBACK to listOf(
            SettingSectionDef("transitions", R.string.settings_catalog_group_transitions),
            SettingSectionDef("queue", R.string.settings_catalog_group_queue),
            SettingSectionDef("resume", R.string.settings_catalog_group_resume),
            SettingSectionDef("sleep", R.string.settings_catalog_group_sleep),
            SettingSectionDef("alarms", R.string.settings_catalog_group_alarms),
        ),
        SettingsPage.SOUND to listOf(
            SettingSectionDef("eq", R.string.settings_catalog_group_eq),
            SettingSectionDef("normalize", R.string.settings_catalog_group_normalize),
            SettingSectionDef("limit", R.string.settings_catalog_group_limit),
        ),
        SettingsPage.LIBRARY to listOf(
            SettingSectionDef("index", R.string.settings_catalog_group_index),
            SettingSectionDef("tools", R.string.settings_catalog_group_tools),
            SettingSectionDef("metadata", R.string.settings_catalog_group_metadata),
            SettingSectionDef("radio", R.string.settings_catalog_group_radio),
            SettingSectionDef("stats", R.string.settings_catalog_group_stats),
        ),
        SettingsPage.APPEARANCE to listOf(
            SettingSectionDef("theme", R.string.settings_catalog_group_theme),
            SettingSectionDef("display", R.string.settings_catalog_group_display),
            SettingSectionDef("player", R.string.settings_center_player),
            SettingSectionDef("accessibility", R.string.settings_center_accessibility),
            SettingSectionDef("motion", R.string.settings_catalog_group_motion),
            SettingSectionDef("language", R.string.settings_catalog_group_language),
            SettingSectionDef("widgets", R.string.settings_catalog_group_widgets),
        ),
        SettingsPage.LYRICS to listOf(
            SettingSectionDef("lyrics", R.string.settings_catalog_group_lyrics),
        ),
        SettingsPage.CONNECTIONS to listOf(
            SettingSectionDef("lastfm", R.string.settings_catalog_group_lastfm),
            SettingSectionDef("listenbrainz", R.string.settings_catalog_listenbrainz_group),
            SettingSectionDef("discord", R.string.settings_catalog_group_discord),
            SettingSectionDef("cars", R.string.settings_catalog_group_cars),
            SettingSectionDef("car-connect", R.string.settings_catalog_group_car_connect),
            SettingSectionDef("car-disconnect", R.string.settings_catalog_group_car_disconnect),
            SettingSectionDef("buds", R.string.settings_catalog_group_buds),
        ),
        SettingsPage.PRIVACY to listOf(
            SettingSectionDef("backup", R.string.settings_catalog_group_backup),
            SettingSectionDef("downloads", R.string.settings_center_downloads),
            SettingSectionDef("updates", R.string.settings_catalog_group_updates),
            SettingSectionDef("maintenance", R.string.settings_catalog_group_maintenance),
            SettingSectionDef("about", R.string.settings_catalog_group_about),
        ),
    )

    /** Titre de la section [key] de [page] ; une page affiche ses sections avec lui. */
    @StringRes
    fun sectionTitleRes(page: SettingsPage, key: String): Int =
        sections.getValue(page).first { it.key == key }.titleRes

    private fun d(
        id: String,
        page: SettingsPage,
        section: String,
        @StringRes titleRes: Int,
        @StringRes keywordsRes: Int,
        inSource: Boolean = true,
        available: Boolean = true,
    ) = SettingDef(id, titleRes, page, section, keywordsRes, inSource, available)

    val definitions: List<SettingDef> = buildList {
        val p = SettingsPage.PLAYBACK
        add(d("crossfade", p, "transitions", R.string.settings_catalog_crossfade, R.string.settings_catalog_crossfade_keywords))
        add(d("crossfade_curve", p, "transitions", R.string.settings_catalog_crossfade_curve, R.string.settings_catalog_crossfade_curve_keywords))
        add(d("energy_align", p, "transitions", R.string.settings_catalog_energy_align, R.string.settings_catalog_energy_align_keywords))
        add(d("skip_silence", p, "transitions", R.string.settings_catalog_skip_silence, R.string.settings_catalog_skip_silence_keywords))
        add(d("auto_dj", p, "queue", R.string.settings_catalog_auto_dj, R.string.settings_catalog_auto_dj_keywords))
        add(d("shuffle_no_skipped", p, "queue", R.string.settings_catalog_shuffle_no_skipped, R.string.settings_catalog_shuffle_no_skipped_keywords))
        add(d("restore_queue", p, "queue", R.string.settings_catalog_restore_queue, R.string.settings_catalog_restore_queue_keywords))
        add(d("auto_rewind", p, "resume", R.string.settings_catalog_auto_rewind, R.string.settings_catalog_auto_rewind_keywords))
        add(d("resume_headset", p, "resume", R.string.settings_catalog_resume_headset, R.string.settings_catalog_resume_headset_keywords))
        add(d("headset_button", p, "resume", R.string.settings_catalog_headset_button, R.string.settings_catalog_headset_button_keywords))
        add(d("sleep_inactivity", p, "sleep", R.string.settings_catalog_sleep_inactivity, R.string.settings_catalog_sleep_inactivity_keywords))
        add(d("inactivity_duration", p, "sleep", R.string.settings_catalog_inactivity_duration, R.string.settings_catalog_inactivity_duration_keywords))
        add(d("stillness", p, "sleep", R.string.settings_catalog_stillness, R.string.settings_catalog_stillness_keywords))
        add(d("music_alarms", p, "alarms", R.string.settings_catalog_music_alarms, R.string.settings_catalog_music_alarms_keywords))

        val s = SettingsPage.SOUND
        add(d("open_equalizer", s, "eq", R.string.settings_catalog_open_equalizer, R.string.settings_catalog_open_equalizer_keywords))
        add(d("normalize_volume", s, "normalize", R.string.settings_catalog_normalize_volume, R.string.settings_catalog_normalize_volume_keywords))
        add(d("target_level", s, "normalize", R.string.settings_catalog_target_level, R.string.settings_catalog_target_level_keywords))
        add(d("limit_volume", s, "limit", R.string.settings_catalog_limit_volume, R.string.settings_catalog_limit_volume_keywords))
        add(d("max_volume", s, "limit", R.string.settings_catalog_max_volume, R.string.settings_catalog_max_volume_keywords))

        val l = SettingsPage.LIBRARY
        add(d("min_duration", l, "index", R.string.settings_catalog_min_duration, R.string.settings_catalog_min_duration_keywords))
        add(d("default_tab", l, "index", R.string.settings_catalog_default_tab, R.string.settings_catalog_default_tab_keywords))
        add(d("rescan", l, "tools", R.string.settings_catalog_rescan, R.string.settings_catalog_rescan_keywords))
        add(d("tag_workshop", l, "tools", R.string.settings_catalog_tag_workshop, R.string.settings_catalog_tag_workshop_keywords))
        add(d("delete_duplicates", l, "tools", R.string.settings_catalog_delete_duplicates, R.string.settings_catalog_delete_duplicates_keywords))
        add(d("advanced_search", l, "tools", R.string.settings_catalog_advanced_search, R.string.settings_catalog_advanced_search_keywords))
        add(d("complete_online", l, "metadata", R.string.settings_catalog_complete_online, R.string.settings_catalog_complete_online_keywords))
        add(d("folder_images", l, "metadata", R.string.settings_catalog_folder_images, R.string.settings_catalog_folder_images_keywords, available = StoreFeatures.BROAD_IMAGE_ACCESS))
        add(d("reanalyze_all", l, "metadata", R.string.settings_catalog_reanalyze_all, R.string.settings_catalog_reanalyze_all_keywords))
        // Titre au pluriel construit à l'exécution (« Analyser 12 titres »).
        add(d("analyze_sound", l, "radio", R.string.settings_catalog_analyze_sound, R.string.settings_catalog_analyze_sound_keywords, inSource = false))
        add(d("analyze_charging", l, "radio", R.string.settings_catalog_analyze_charging, R.string.settings_catalog_analyze_charging_keywords))
        add(d("my_stats", l, "stats", R.string.settings_catalog_my_stats, R.string.settings_catalog_my_stats_keywords))

        val a = SettingsPage.APPEARANCE
        add(d("theme_mode", a, "theme", R.string.settings_catalog_theme_mode, R.string.settings_catalog_theme_mode_keywords))
        add(d("calendar", a, "theme", R.string.a95_calendar, R.string.a95_keywords))
        add(d("accent_color", a, "theme", R.string.settings_catalog_accent_color, R.string.settings_catalog_accent_color_keywords))
        add(d("player_tint", a, "player", R.string.settings_catalog_player_tint, R.string.settings_catalog_player_tint_keywords))
        add(d("home_layout", a, "display", R.string.layout_home, R.string.layout_hint))
        add(d("text_size", a, "accessibility", R.string.settings_catalog_text_size, R.string.settings_catalog_text_size_keywords))
        add(d("compact_rows", a, "display", R.string.rows_compact, R.string.rows_compact_help))
        add(d("quick_playlist", a, "display", R.string.pick_quick, R.string.pick_quick_help))
        add(d("album_grid_columns", a, "display", R.string.settings_catalog_album_grid_columns, R.string.settings_catalog_album_grid_columns_keywords))
        add(d("keep_screen_on", a, "player", R.string.settings_catalog_keep_screen_on, R.string.settings_catalog_keep_screen_on_keywords))
        add(d("fluid_spectrum", a, "player", R.string.fluid_spectrum, R.string.fluid_spectrum_hint))
        add(d("glow_effects", a, "motion", R.string.settings_catalog_glow_effects, R.string.settings_catalog_glow_effects_keywords))
        add(d("reduce_motion", a, "accessibility", R.string.settings_catalog_reduce_motion, R.string.settings_catalog_reduce_motion_keywords))
        add(d("haptics", a, "accessibility", R.string.settings_catalog_haptics, R.string.settings_catalog_haptics_keywords))
        add(d("shake_to_skip", a, "player", R.string.settings_center_gesture, R.string.settings_center_gesture_desc))
        add(d("app_language", a, "language", R.string.settings_catalog_app_language, R.string.settings_catalog_app_language_keywords))
        add(d("widget_compact", a, "widgets", R.string.settings_catalog_widget_compact, R.string.settings_catalog_widget_compact_keywords))
        add(d("widget_large", a, "widgets", R.string.settings_catalog_widget_large, R.string.settings_catalog_widget_large_keywords))

        val y = SettingsPage.LYRICS
        add(d("lyrics_online", y, "lyrics", R.string.settings_catalog_lyrics_online, R.string.settings_catalog_lyrics_online_keywords))
        add(d("lyrics_translate", y, "lyrics", R.string.settings_catalog_lyrics_translate, R.string.settings_catalog_lyrics_translate_keywords))

        val c = SettingsPage.CONNECTIONS
        add(d("lastfm_scrobbling", c, "lastfm", R.string.settings_catalog_lastfm_scrobbling, R.string.settings_catalog_lastfm_scrobbling_keywords))
        add(d("listenbrainz_scrobbling", c, "listenbrainz", R.string.settings_catalog_listenbrainz_scrobbling, R.string.settings_catalog_listenbrainz_scrobbling_keywords))
        add(d("listenbrainz_token", c, "listenbrainz", R.string.settings_catalog_listenbrainz_token, R.string.settings_catalog_listenbrainz_token_keywords))
        add(d("listenbrainz_check", c, "listenbrainz", R.string.settings_catalog_listenbrainz_check, R.string.settings_catalog_listenbrainz_check_keywords))
        add(d("discord_presence", c, "discord", R.string.settings_catalog_discord_presence, R.string.settings_catalog_discord_presence_keywords, available = StoreFeatures.DISCORD_RPC))
        add(d("discord_announce", c, "discord", R.string.settings_catalog_discord_announce, R.string.settings_catalog_discord_announce_keywords))
        // Titre de la section : la ligne d'état porte le nom de la voiture connectée.
        add(d("my_cars", c, "cars", R.string.settings_catalog_my_cars, R.string.settings_catalog_my_cars_keywords, inSource = false))
        add(d("car_suggest_mode", c, "car-connect", R.string.settings_catalog_car_suggest_mode, R.string.settings_catalog_car_suggest_mode_keywords))
        add(d("car_start_playback", c, "car-connect", R.string.settings_catalog_car_start_playback, R.string.settings_catalog_car_start_playback_keywords))
        add(d("car_what_to_play", c, "car-connect", R.string.settings_catalog_car_what_to_play, R.string.settings_catalog_car_what_to_play_keywords))
        add(d("car_playlist", c, "car-connect", R.string.settings_catalog_car_playlist, R.string.settings_catalog_car_playlist_keywords))
        add(d("car_open_auto", c, "car-connect", R.string.settings_catalog_car_open_auto, R.string.settings_catalog_car_open_auto_keywords))
        add(d("car_exit_with_car", c, "car-disconnect", R.string.settings_catalog_car_exit_with_car, R.string.settings_catalog_car_exit_with_car_keywords))
        add(d("car_pause_on_disconnect", c, "car-disconnect", R.string.settings_catalog_car_pause_on_disconnect, R.string.settings_catalog_car_pause_on_disconnect_keywords))
        add(d("buds_auto_eq", c, "buds", R.string.settings_catalog_buds_auto_eq, R.string.settings_catalog_buds_auto_eq_keywords))
        add(d("buds_double_tap", c, "buds", R.string.settings_catalog_buds_double_tap, R.string.settings_catalog_buds_double_tap_keywords))
        add(d("buds_triple_tap", c, "buds", R.string.settings_catalog_buds_triple_tap, R.string.settings_catalog_buds_triple_tap_keywords))
        add(d("buds_on_connect", c, "buds", R.string.settings_catalog_buds_on_connect, R.string.settings_catalog_buds_on_connect_keywords))
        add(d("buds_low_battery", c, "buds", R.string.settings_catalog_buds_low_battery, R.string.settings_catalog_buds_low_battery_keywords))
        add(d("buds_audio_360", c, "buds", R.string.settings_catalog_buds_audio_360, R.string.settings_catalog_buds_audio_360_keywords))
        add(d("buds_anc", c, "buds", R.string.settings_catalog_buds_anc, R.string.settings_catalog_buds_anc_keywords))

        val v = SettingsPage.PRIVACY
        add(d("download_quality", v, "downloads", R.string.settings_center_download_quality, R.string.settings_center_downloads_desc, available = StoreFeatures.YTDLP_DOWNLOAD))
        add(d("open_downloads", v, "downloads", R.string.settings_center_download_open, R.string.settings_center_downloads_desc, available = StoreFeatures.YTDLP_DOWNLOAD))
        add(d("export_prefs", v, "backup", R.string.settings_center_export_prefs, R.string.settings_center_export_desc))
        add(d("import_prefs", v, "backup", R.string.settings_center_import_prefs, R.string.settings_center_import_desc))
        add(d("backup_restore", v, "backup", R.string.settings_catalog_backup_restore, R.string.settings_catalog_backup_restore_keywords))
        add(d("play_history", v, "backup", R.string.settings_catalog_play_history, R.string.settings_catalog_play_history_keywords))
        // Section portée par StoreScreens (saveur github), hors du source de la page.
        add(d("check_update", v, "updates", R.string.settings_catalog_check_update, R.string.settings_catalog_check_update_keywords, inSource = false, available = StoreFeatures.SELF_UPDATE && BuildConfig.UPDATE_REPO.isNotBlank()))
        add(d("app_permissions", v, "maintenance", R.string.settings_center_app_permissions, R.string.settings_center_app_permissions_desc))
        add(d("clear_caches", v, "maintenance", R.string.settings_catalog_clear_caches, R.string.settings_catalog_clear_caches_keywords))
        add(d("about_synxio", v, "about", R.string.settings_catalog_about_synxio, R.string.settings_catalog_about_synxio_keywords))
    }

    /** Réglages résolus dans la langue de l'app. */
    fun entries(context: Context): List<SettingEntry> {
        val localized = AppLocale.localized(context)
        return entries { id -> localized.getString(id) }.filter { entry ->
            when (entry.id) {
                "shake_to_skip" -> context.getSystemService(android.hardware.SensorManager::class.java)?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) != null
                "lastfm_scrobbling" -> BuildConfig.LASTFM_API_KEY.isNotBlank() && BuildConfig.LASTFM_SECRET.isNotBlank()
                else -> true
            }
        }
    }

    fun entries(resolve: (Int) -> String): List<SettingEntry> = definitions.filter { it.available }.map { def ->
        SettingEntry(
            id = def.id,
            title = resolve(def.titleRes),
            page = def.page,
            section = def.section,
            keywords = resolve(def.keywordsRes).split(',').map { it.trim() }.filter { it.isNotEmpty() },
            sectionTitle = resolve(sectionTitleRes(def.page, def.section)),
            pageTitle = resolve(def.page.titleRes),
        )
    }
}

/** Recherche floue dans le catalogue : accents et casse ignorés, tous les mots doivent correspondre. */
object SettingsSearch {

    fun search(query: String, entries: List<SettingEntry>): List<SettingEntry> {
        val tokens = query.normalizeForSearch().split(' ').filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()
        return entries.mapNotNull { entry ->
            val title = entry.title.normalizeForSearch()
            val keywords = entry.keywords.map { it.normalizeForSearch() }
            val section = entry.sectionTitle.normalizeForSearch()
            val page = entry.pageTitle.normalizeForSearch()
            var score = 0
            for (token in tokens) {
                score += when {
                    title.startsWith(token) -> 4
                    title.contains(token) -> 3
                    keywords.any { it.contains(token) } -> 2
                    section.contains(token) || page.contains(token) -> 1
                    else -> return@mapNotNull null
                }
            }
            entry to score
        }.sortedByDescending { it.second }.map { it.first }
    }
}
