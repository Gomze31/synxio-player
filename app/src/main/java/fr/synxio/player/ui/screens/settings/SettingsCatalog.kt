package fr.synxio.player.ui.screens.settings

import android.content.Context
import androidx.annotation.StringRes
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.ui.screens.SettingsSubMenu

/** Un groupe de verre d'une sous-page : sa clé d'élément de liste et son surtitre. */
data class SettingGroupDef(val key: String, @StringRes val titleRes: Int)

/**
 * Un réglage du catalogue, porté comme donnée : ids de ressources, jamais une phrase.
 *
 * @param keywordsRes chaîne de mots-clés de recherche, séparés par des virgules.
 * @param inSource vrai si le titre apparaît tel quel dans `SettingsScreen.kt` (le test de
 *   synchronisation le vérifie) ; faux pour les titres construits à l'exécution ou portés
 *   par un écran de saveur.
 * @param available faux si le réglage n'existe pas dans la saveur courante ([StoreFeatures]) :
 *   il n'apparaît alors pas dans la recherche.
 */
data class SettingDef(
    @StringRes val titleRes: Int,
    val menu: SettingsSubMenu,
    val group: String,
    @StringRes val keywordsRes: Int,
    val inSource: Boolean = true,
    val available: Boolean = true,
)

/**
 * Un réglage cherchable, résolu dans la langue de l'app.
 *
 * @param inSource voir [SettingDef.inSource].
 * @param groupTitle surtitre du groupe, résolu ; sert à la recherche.
 * @param menuTitle titre du sous-menu, résolu ; sert à la recherche.
 */
data class SettingEntry(
    val title: String,
    val menu: SettingsSubMenu,
    val group: String,
    val keywords: List<String> = emptyList(),
    val inSource: Boolean = true,
    val groupTitle: String = "",
    val menuTitle: String = "",
)

/**
 * Catalogue des Réglages : groupes par sous-menu dans l'ordre de l'écran, et réglages.
 *
 * Tenu à la main, vérifié par `SettingsCatalogTest` contre le source de l'écran : un
 * titre ajouté à l'écran sans entrée ici fait échouer le test.
 *
 * Les libellés vivent dans `strings_settings_catalog.xml`. [entries] et [groupTitle] sans
 * argument passent par le résolveur lié avec [bind] ; les variantes prenant un `Context`
 * ou un résolveur n'ont besoin d'aucune liaison.
 */
object SettingsCatalog {

    /** Résolveur lié par l'écran ; `null` tant que [bind] n'a pas été appelé. */
    @Volatile
    private var bound: ((Int) -> String)? = null

    /** Lie le catalogue aux ressources de [context], dans la langue de l'app. */
    fun bind(context: Context) {
        val localized = AppLocale.localized(context)
        bound = { id -> localized.getString(id) }
    }

    /** Lie le catalogue à un résolveur quelconque (tests JVM). */
    fun bind(resolve: (Int) -> String) {
        bound = resolve
    }

    val groups: Map<SettingsSubMenu, List<SettingGroupDef>> = mapOf(
        SettingsSubMenu.APPEARANCE to listOf(
            SettingGroupDef("theme", R.string.settings_catalog_group_theme),
            SettingGroupDef("player", R.string.settings_catalog_group_player),
            SettingGroupDef("display", R.string.settings_catalog_group_display),
            SettingGroupDef("motion", R.string.settings_catalog_group_motion),
            SettingGroupDef("widgets", R.string.settings_catalog_group_widgets),
        ),
        SettingsSubMenu.PLAYBACK to listOf(
            SettingGroupDef("transitions", R.string.settings_catalog_group_transitions),
            SettingGroupDef("queue", R.string.settings_catalog_group_queue),
            SettingGroupDef("resume", R.string.settings_catalog_group_resume),
            SettingGroupDef("sleep", R.string.settings_catalog_group_sleep),
            SettingGroupDef("radio", R.string.settings_catalog_group_radio),
            SettingGroupDef("buds", R.string.settings_catalog_group_buds),
            SettingGroupDef("alarms", R.string.settings_catalog_group_alarms),
        ),
        SettingsSubMenu.CAR to listOf(
            SettingGroupDef("cars", R.string.settings_catalog_group_cars),
            SettingGroupDef("car-connect", R.string.settings_catalog_group_car_connect),
            SettingGroupDef("car-disconnect", R.string.settings_catalog_group_car_disconnect),
        ),
        SettingsSubMenu.VOLUME to listOf(
            SettingGroupDef("normalize", R.string.settings_catalog_group_normalize),
            SettingGroupDef("limit", R.string.settings_catalog_group_limit),
        ),
        SettingsSubMenu.LIBRARY to listOf(
            SettingGroupDef("index", R.string.settings_catalog_group_index),
            SettingGroupDef("tools", R.string.settings_catalog_group_tools),
            SettingGroupDef("metadata", R.string.settings_catalog_group_metadata),
        ),
        SettingsSubMenu.EQUALIZER to listOf(
            SettingGroupDef("eq", R.string.settings_catalog_group_eq),
        ),
        SettingsSubMenu.LYRICS_AND_SOCIAL to listOf(
            SettingGroupDef("lyrics", R.string.settings_catalog_group_lyrics),
            SettingGroupDef("lastfm", R.string.settings_catalog_group_lastfm),
            SettingGroupDef("listenbrainz", R.string.settings_catalog_listenbrainz_group),
            SettingGroupDef("discord", R.string.settings_catalog_group_discord),
        ),
        SettingsSubMenu.STATS_AND_HISTORY to listOf(
            SettingGroupDef("stats", R.string.settings_catalog_group_stats),
        ),
        SettingsSubMenu.BACKUP_AND_RESTORE to listOf(
            SettingGroupDef("backup", R.string.settings_catalog_group_backup),
        ),
        SettingsSubMenu.SYSTEM_AND_ABOUT to listOf(
            SettingGroupDef("updates", R.string.settings_catalog_group_updates),
            SettingGroupDef("language", R.string.settings_catalog_group_language),
            SettingGroupDef("maintenance", R.string.settings_catalog_group_maintenance),
            SettingGroupDef("about", R.string.settings_catalog_group_about),
        ),
    )

    @StringRes
    fun menuTitleRes(menu: SettingsSubMenu): Int = when (menu) {
        SettingsSubMenu.APPEARANCE -> R.string.settings_catalog_menu_appearance
        SettingsSubMenu.PLAYBACK -> R.string.settings_catalog_menu_playback
        SettingsSubMenu.CAR -> R.string.settings_catalog_menu_car
        SettingsSubMenu.VOLUME -> R.string.settings_catalog_menu_volume
        SettingsSubMenu.LIBRARY -> R.string.settings_catalog_menu_library
        SettingsSubMenu.EQUALIZER -> R.string.settings_catalog_menu_equalizer
        SettingsSubMenu.LYRICS_AND_SOCIAL -> R.string.settings_catalog_menu_lyrics_social
        SettingsSubMenu.STATS_AND_HISTORY -> R.string.settings_catalog_menu_stats_history
        SettingsSubMenu.BACKUP_AND_RESTORE -> R.string.settings_catalog_menu_backup_restore
        SettingsSubMenu.SYSTEM_AND_ABOUT -> R.string.settings_catalog_menu_system_about
    }

    /** Surtitre du groupe par le résolveur lié ; la clé elle-même tant que rien n'est lié. */
    fun groupTitle(menu: SettingsSubMenu, key: String): String =
        bound?.let { groupTitle(menu, key, it) } ?: key

    fun groupTitle(context: Context, menu: SettingsSubMenu, key: String): String {
        val localized = AppLocale.localized(context)
        return groupTitle(menu, key) { id -> localized.getString(id) }
    }

    fun groupTitle(menu: SettingsSubMenu, key: String, resolve: (Int) -> String): String =
        groups[menu]?.firstOrNull { it.key == key }?.let { resolve(it.titleRes) } ?: key

    /** Indice de l'élément de liste du groupe : l'en-tête de sous-page est l'élément 0. */
    fun indexOfGroup(menu: SettingsSubMenu, key: String): Int =
        1 + (groups[menu]?.indexOfFirst { it.key == key } ?: 0).coerceAtLeast(0)

    private fun d(
        menu: SettingsSubMenu,
        group: String,
        @StringRes titleRes: Int,
        @StringRes keywordsRes: Int,
        inSource: Boolean = true,
        available: Boolean = true,
    ) = SettingDef(titleRes, menu, group, keywordsRes, inSource, available)

    val definitions: List<SettingDef> = buildList {
        add(d(SettingsSubMenu.APPEARANCE, "theme", R.string.settings_catalog_theme_mode, R.string.settings_catalog_theme_mode_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "theme", R.string.settings_catalog_app_colors, R.string.settings_catalog_app_colors_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "theme", R.string.settings_catalog_theme_preset, R.string.settings_catalog_theme_preset_keywords, inSource = false))
        add(d(SettingsSubMenu.APPEARANCE, "player", R.string.settings_catalog_player_style, R.string.settings_catalog_player_style_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "player", R.string.settings_catalog_blurred_background, R.string.settings_catalog_blurred_background_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "player", R.string.settings_catalog_visualizer, R.string.settings_catalog_visualizer_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "player", R.string.settings_catalog_keep_screen_on, R.string.settings_catalog_keep_screen_on_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "display", R.string.settings_catalog_album_grid_columns, R.string.settings_catalog_album_grid_columns_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "display", R.string.settings_catalog_text_size, R.string.settings_catalog_text_size_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "motion", R.string.settings_catalog_reduce_motion, R.string.settings_catalog_reduce_motion_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "motion", R.string.settings_catalog_glow_effects, R.string.settings_catalog_glow_effects_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "motion", R.string.settings_catalog_reactive_scene, R.string.settings_catalog_reactive_scene_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "motion", R.string.settings_catalog_animated_canvas, R.string.settings_catalog_animated_canvas_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "motion", R.string.settings_catalog_retry_shaders, R.string.settings_catalog_retry_shaders_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "motion", R.string.settings_catalog_haptics, R.string.settings_catalog_haptics_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "widgets", R.string.settings_catalog_widget_compact, R.string.settings_catalog_widget_compact_keywords))
        add(d(SettingsSubMenu.APPEARANCE, "widgets", R.string.settings_catalog_widget_large, R.string.settings_catalog_widget_large_keywords))

        add(d(SettingsSubMenu.PLAYBACK, "transitions", R.string.settings_catalog_crossfade, R.string.settings_catalog_crossfade_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "transitions", R.string.settings_catalog_crossfade_curve, R.string.settings_catalog_crossfade_curve_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "transitions", R.string.settings_catalog_energy_align, R.string.settings_catalog_energy_align_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "transitions", R.string.settings_catalog_skip_silence, R.string.settings_catalog_skip_silence_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "queue", R.string.settings_catalog_auto_dj, R.string.settings_catalog_auto_dj_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "queue", R.string.settings_catalog_shuffle_no_skipped, R.string.settings_catalog_shuffle_no_skipped_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "queue", R.string.settings_catalog_restore_queue, R.string.settings_catalog_restore_queue_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "resume", R.string.settings_catalog_auto_rewind, R.string.settings_catalog_auto_rewind_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "resume", R.string.settings_catalog_resume_headset, R.string.settings_catalog_resume_headset_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "resume", R.string.settings_catalog_headset_button, R.string.settings_catalog_headset_button_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "sleep", R.string.settings_catalog_sleep_inactivity, R.string.settings_catalog_sleep_inactivity_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "sleep", R.string.settings_catalog_inactivity_duration, R.string.settings_catalog_inactivity_duration_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "sleep", R.string.settings_catalog_stillness, R.string.settings_catalog_stillness_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "radio", R.string.settings_catalog_analyze_sound, R.string.settings_catalog_analyze_sound_keywords, inSource = false))
        add(d(SettingsSubMenu.PLAYBACK, "radio", R.string.settings_catalog_analyze_charging, R.string.settings_catalog_analyze_charging_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_auto_eq, R.string.settings_catalog_buds_auto_eq_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_double_tap, R.string.settings_catalog_buds_double_tap_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_triple_tap, R.string.settings_catalog_buds_triple_tap_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_on_connect, R.string.settings_catalog_buds_on_connect_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_low_battery, R.string.settings_catalog_buds_low_battery_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_audio_360, R.string.settings_catalog_buds_audio_360_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "buds", R.string.settings_catalog_buds_anc, R.string.settings_catalog_buds_anc_keywords))
        add(d(SettingsSubMenu.PLAYBACK, "alarms", R.string.settings_catalog_music_alarms, R.string.settings_catalog_music_alarms_keywords))

        add(d(SettingsSubMenu.CAR, "cars", R.string.settings_catalog_my_cars, R.string.settings_catalog_my_cars_keywords, inSource = false))
        add(d(SettingsSubMenu.CAR, "car-connect", R.string.settings_catalog_car_suggest_mode, R.string.settings_catalog_car_suggest_mode_keywords))
        add(d(SettingsSubMenu.CAR, "car-connect", R.string.settings_catalog_car_start_playback, R.string.settings_catalog_car_start_playback_keywords))
        add(d(SettingsSubMenu.CAR, "car-connect", R.string.settings_catalog_car_what_to_play, R.string.settings_catalog_car_what_to_play_keywords))
        add(d(SettingsSubMenu.CAR, "car-connect", R.string.settings_catalog_car_playlist, R.string.settings_catalog_car_playlist_keywords))
        add(d(SettingsSubMenu.CAR, "car-connect", R.string.settings_catalog_car_open_auto, R.string.settings_catalog_car_open_auto_keywords))
        add(d(SettingsSubMenu.CAR, "car-disconnect", R.string.settings_catalog_car_exit_with_car, R.string.settings_catalog_car_exit_with_car_keywords))
        add(d(SettingsSubMenu.CAR, "car-disconnect", R.string.settings_catalog_car_pause_on_disconnect, R.string.settings_catalog_car_pause_on_disconnect_keywords))

        add(d(SettingsSubMenu.VOLUME, "normalize", R.string.settings_catalog_normalize_volume, R.string.settings_catalog_normalize_volume_keywords))
        add(d(SettingsSubMenu.VOLUME, "normalize", R.string.settings_catalog_target_level, R.string.settings_catalog_target_level_keywords))
        add(d(SettingsSubMenu.VOLUME, "limit", R.string.settings_catalog_limit_volume, R.string.settings_catalog_limit_volume_keywords))
        add(d(SettingsSubMenu.VOLUME, "limit", R.string.settings_catalog_max_volume, R.string.settings_catalog_max_volume_keywords))

        add(d(SettingsSubMenu.LIBRARY, "index", R.string.settings_catalog_min_duration, R.string.settings_catalog_min_duration_keywords))
        add(d(SettingsSubMenu.LIBRARY, "index", R.string.settings_catalog_default_tab, R.string.settings_catalog_default_tab_keywords))
        add(d(SettingsSubMenu.LIBRARY, "tools", R.string.settings_catalog_rescan, R.string.settings_catalog_rescan_keywords))
        add(d(SettingsSubMenu.LIBRARY, "tools", R.string.settings_catalog_tag_workshop, R.string.settings_catalog_tag_workshop_keywords))
        add(d(SettingsSubMenu.LIBRARY, "tools", R.string.settings_catalog_delete_duplicates, R.string.settings_catalog_delete_duplicates_keywords))
        add(d(SettingsSubMenu.LIBRARY, "tools", R.string.settings_catalog_advanced_search, R.string.settings_catalog_advanced_search_keywords))
        add(d(SettingsSubMenu.LIBRARY, "metadata", R.string.settings_catalog_complete_online, R.string.settings_catalog_complete_online_keywords))
        add(d(SettingsSubMenu.LIBRARY, "metadata", R.string.settings_catalog_folder_images, R.string.settings_catalog_folder_images_keywords, available = StoreFeatures.BROAD_IMAGE_ACCESS))
        add(d(SettingsSubMenu.LIBRARY, "metadata", R.string.settings_catalog_reanalyze_all, R.string.settings_catalog_reanalyze_all_keywords))

        add(d(SettingsSubMenu.EQUALIZER, "eq", R.string.settings_catalog_open_equalizer, R.string.settings_catalog_open_equalizer_keywords))

        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "lyrics", R.string.settings_catalog_lyrics_online, R.string.settings_catalog_lyrics_online_keywords))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "lyrics", R.string.settings_catalog_lyrics_translate, R.string.settings_catalog_lyrics_translate_keywords))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "lastfm", R.string.settings_catalog_lastfm_scrobbling, R.string.settings_catalog_lastfm_scrobbling_keywords))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "listenbrainz", R.string.settings_catalog_listenbrainz_scrobbling, R.string.settings_catalog_listenbrainz_scrobbling_keywords))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "listenbrainz", R.string.settings_catalog_listenbrainz_token, R.string.settings_catalog_listenbrainz_token_keywords))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "listenbrainz", R.string.settings_catalog_listenbrainz_check, R.string.settings_catalog_listenbrainz_check_keywords))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "discord", R.string.settings_catalog_discord_presence, R.string.settings_catalog_discord_presence_keywords, available = StoreFeatures.DISCORD_RPC))
        add(d(SettingsSubMenu.LYRICS_AND_SOCIAL, "discord", R.string.settings_catalog_discord_announce, R.string.settings_catalog_discord_announce_keywords))

        add(d(SettingsSubMenu.STATS_AND_HISTORY, "stats", R.string.settings_catalog_my_stats, R.string.settings_catalog_my_stats_keywords))
        add(d(SettingsSubMenu.STATS_AND_HISTORY, "stats", R.string.settings_catalog_play_history, R.string.settings_catalog_play_history_keywords))

        add(d(SettingsSubMenu.BACKUP_AND_RESTORE, "backup", R.string.settings_catalog_backup_restore, R.string.settings_catalog_backup_restore_keywords))

        // Section portée par StoreScreens (saveur github), hors de SettingsScreen.kt.
        add(d(SettingsSubMenu.SYSTEM_AND_ABOUT, "updates", R.string.settings_catalog_check_update, R.string.settings_catalog_check_update_keywords, inSource = false, available = StoreFeatures.SELF_UPDATE))
        add(d(SettingsSubMenu.SYSTEM_AND_ABOUT, "language", R.string.settings_catalog_app_language, R.string.settings_catalog_app_language_keywords))
        add(d(SettingsSubMenu.SYSTEM_AND_ABOUT, "maintenance", R.string.settings_catalog_clear_caches, R.string.settings_catalog_clear_caches_keywords))
        add(d(SettingsSubMenu.SYSTEM_AND_ABOUT, "about", R.string.settings_catalog_about_synxio, R.string.settings_catalog_about_synxio_keywords))
    }

    /** Réglages résolus par le résolveur lié ; vide tant que [bind] n'a pas été appelé. */
    val entries: List<SettingEntry>
        get() = bound?.let { entries(it) } ?: emptyList()

    /** Réglages résolus dans la langue de l'app. */
    fun entries(context: Context): List<SettingEntry> {
        val localized = AppLocale.localized(context)
        return entries { id -> localized.getString(id) }
    }

    fun entries(resolve: (Int) -> String): List<SettingEntry> = definitions.filter { it.available }.map { def ->
        SettingEntry(
            title = resolve(def.titleRes),
            menu = def.menu,
            group = def.group,
            keywords = resolve(def.keywordsRes).split(',').map { it.trim() }.filter { it.isNotEmpty() },
            inSource = def.inSource,
            groupTitle = groupTitle(def.menu, def.group, resolve),
            menuTitle = resolve(menuTitleRes(def.menu)),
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
            val group = entry.groupTitle.normalizeForSearch()
            val menu = entry.menuTitle.normalizeForSearch()
            var score = 0
            for (token in tokens) {
                score += when {
                    title.startsWith(token) -> 4
                    title.contains(token) -> 3
                    keywords.any { it.contains(token) } -> 2
                    group.contains(token) || menu.contains(token) -> 1
                    else -> return@mapNotNull null
                }
            }
            entry to score
        }.sortedByDescending { it.second }.map { it.first }
    }
}
