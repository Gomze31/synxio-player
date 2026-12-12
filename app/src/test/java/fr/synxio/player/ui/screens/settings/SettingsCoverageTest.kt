package fr.synxio.player.ui.screens.settings

import fr.synxio.player.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Aucun réglage perdu dans le passage de l'écran unique (`SettingsScreen.kt`, 3 007 lignes) au hub
 * et à ses sept pages.
 *
 * [LEGACY] est la liste des réglages de l'ancien écran, figée avant sa suppression : les 77
 * entrées de son catalogue (lui-même tenu synchrone avec le source de l'écran par l'ancien
 * `SettingsCatalogTest`), par sous-menu et dans l'ordre d'affichage. Chacune va vers une des sept
 * pages, ou figure dans [REMOVED] avec la raison de son retrait (réglage devenu sans effet en 7.0,
 * sa clé convertie par `AppearanceMigration` quand elle portait une valeur utile).
 */
class SettingsCoverageTest {

    private val strings: Map<String, String> = loadStrings()
    private val names: Map<Int, String> = R.string::class.java.fields
        .filter { it.type == Int::class.javaPrimitiveType }
        .associate { it.getInt(null) to it.name }
    private val resolve: (Int) -> String = { id -> strings.getValue(names.getValue(id)) }

    @Test
    fun `chaque reglage de l'ancien ecran a une page ou un retrait justifie`() {
        assertEquals("liste figée : 77 réglages", 77, LEGACY.size)
        assertEquals(LEGACY.size, LEGACY.map { it.first }.toSet().size)
        val byId = SettingsCatalog.definitions.associateBy { it.id }
        LEGACY.forEach { (id, expected) ->
            if (expected == null) {
                assertTrue("$id retiré sans raison", !REMOVED[id].isNullOrBlank())
                assertTrue("$id retiré mais encore au catalogue", id !in byId)
            } else {
                val def = byId[RENAMED[id] ?: id]
                assertTrue("réglage perdu : $id", def != null)
                assertEquals("page de $id", expected, def!!.page)
            }
        }
        assertEquals(REMOVED.keys, LEGACY.filter { it.second == null }.map { it.first }.toSet())
    }

    @Test
    fun `chaque entree du catalogue pointe vers une des sept pages et une section connue`() {
        assertEquals(7, SettingsPage.entries.size)
        val ids = SettingsCatalog.definitions.map { it.id }
        assertEquals("identifiants uniques", ids.size, ids.toSet().size)
        SettingsCatalog.definitions.forEach { def ->
            assertTrue("${def.id} : page hors des sept", def.page in SettingsPage.entries)
            val sections = SettingsCatalog.sections.getValue(def.page)
            assertTrue("${def.id} : section inconnue ${def.section}", sections.any { it.key == def.section })
            assertTrue("${def.id} : mots-clés vides", resolve(def.keywordsRes).isNotBlank())
        }
        SettingsPage.entries.forEach { page ->
            assertTrue("page vide : $page", SettingsCatalog.definitions.any { it.page == page })
            assertEquals("route de $page", page, SettingsPage.fromKey(page.key))
        }
    }

    @Test
    fun `nouveaux reglages d'apparence au catalogue`() {
        val appearance = SettingsCatalog.definitions.filter { it.page == SettingsPage.APPEARANCE }.map { it.id }
        assertTrue("accent_color" in appearance)
        assertTrue("player_tint" in appearance)
        assertTrue("app_language" in appearance)
    }

    @Test
    fun `chaque titre du catalogue apparait dans le source de sa page, et reciproquement`() {
        SettingsPage.entries.forEach { page ->
            val source = sourcesOf(page).joinToString("\n") { it.readText() }
            val referenced = Regex("""R\.string\.(\w+)""").findAll(source).mapNotNull { strings[it.groupValues[1]] }.toSet()
            val defs = SettingsCatalog.definitions.filter { it.page == page }
            defs.filter { it.inSource }.forEach { def ->
                assertTrue("$page : « ${resolve(def.titleRes)} » absent de la page", resolve(def.titleRes) in referenced)
            }
            // Réciproque : tout réglage (interrupteur, curseur, choix, lien) à titre fixe est cherchable.
            // Les lignes d'état ou d'action à titre variable (SettingRow) n'en sont pas.
            val catalogued = defs.map { resolve(it.titleRes) }.toSet()
            val titled = Regex("""(?:SwitchRow|SliderRow|LinkRow|ChipsSetting)\(\s*title = stringResource\(R\.string\.(\w+)\)""")
                .findAll(source)
                .mapNotNull { strings[it.groupValues[1]] }.toSet()
            val missing = titled - catalogued
            assertTrue("$page : réglages absents du catalogue : $missing", missing.isEmpty())
        }
    }

    @Test
    fun `l'ancien ecran a disparu`() {
        assertTrue(!File("src/main/java/fr/synxio/player/ui/screens/SettingsScreen.kt").exists())
    }

    private fun sourcesOf(page: SettingsPage): List<File> {
        val names = when (page) {
            SettingsPage.PLAYBACK -> listOf("PlaybackSettings.kt")
            SettingsPage.SOUND -> listOf("SoundSettings.kt")
            SettingsPage.LIBRARY -> listOf("LibrarySettings.kt")
            SettingsPage.APPEARANCE -> listOf("AppearanceSettings.kt")
            SettingsPage.LYRICS -> listOf("LyricsSettings.kt")
            SettingsPage.CONNECTIONS -> listOf("ConnectionsSettings.kt", "ConnectionsDevices.kt")
            SettingsPage.PRIVACY -> listOf("PrivacySettings.kt")
        }
        return names.map { File(DIR, it) }.onEach { assertTrue("source manquant : $it", it.exists()) }
    }

    private fun loadStrings(): Map<String, String> {
        val out = mutableMapOf<String, String>()
        File(VALUES).listFiles { f -> f.name.startsWith("strings") && f.extension == "xml" }.orEmpty().forEach { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i) as? Element ?: continue
                if (node.tagName == "string") out[node.getAttribute("name")] = node.textContent.replace(Regex("""\\(.)""")) { it.groupValues[1] }
            }
        }
        return out
    }

    private companion object {
        const val DIR = "src/main/java/fr/synxio/player/ui/screens/settings"
        const val VALUES = "src/main/res/values"

        val P = SettingsPage.PLAYBACK
        val S = SettingsPage.SOUND
        val L = SettingsPage.LIBRARY
        val A = SettingsPage.APPEARANCE
        val Y = SettingsPage.LYRICS
        val C = SettingsPage.CONNECTIONS
        val D = SettingsPage.PRIVACY

        /** Réglages de l'ancien écran, figés avant sa suppression → page d'arrivée (null : retiré). */
        val LEGACY: List<Pair<String, SettingsPage?>> = listOf(
            // Apparence
            "theme_mode" to A, "app_colors" to A, "theme_preset" to null, "player_style" to null,
            "blurred_background" to null, "visualizer" to null, "keep_screen_on" to A, "album_grid_columns" to A,
            "text_size" to A, "reduce_motion" to A, "glow_effects" to null, "reactive_scene" to null,
            "animated_canvas" to null, "retry_shaders" to null, "haptics" to A, "widget_compact" to A, "widget_large" to A,
            // Lecture et audio
            "crossfade" to P, "crossfade_curve" to P, "energy_align" to P, "skip_silence" to P, "auto_dj" to P,
            "shuffle_no_skipped" to P, "restore_queue" to P, "auto_rewind" to P, "resume_headset" to P,
            "headset_button" to P, "sleep_inactivity" to P, "inactivity_duration" to P, "stillness" to P,
            "analyze_sound" to L, "analyze_charging" to L,
            "buds_auto_eq" to C, "buds_double_tap" to C, "buds_triple_tap" to C, "buds_on_connect" to C,
            "buds_low_battery" to C, "buds_audio_360" to C, "buds_anc" to C, "music_alarms" to P,
            // Voiture
            "my_cars" to C, "car_suggest_mode" to C, "car_start_playback" to C, "car_what_to_play" to C,
            "car_playlist" to C, "car_open_auto" to C, "car_exit_with_car" to C, "car_pause_on_disconnect" to C,
            // Volume
            "normalize_volume" to S, "target_level" to S, "limit_volume" to S, "max_volume" to S,
            // Bibliothèque
            "min_duration" to L, "default_tab" to L, "rescan" to L, "tag_workshop" to L, "delete_duplicates" to L,
            "advanced_search" to L, "complete_online" to L, "folder_images" to L, "reanalyze_all" to L,
            // Égaliseur
            "open_equalizer" to S,
            // Paroles et connexions
            "lyrics_online" to Y, "lyrics_translate" to Y, "lastfm_scrobbling" to C, "listenbrainz_scrobbling" to C,
            "listenbrainz_token" to C, "listenbrainz_check" to C, "discord_presence" to C, "discord_announce" to C,
            // Statistiques et historique
            "my_stats" to L, "play_history" to D,
            // Sauvegarde
            "backup_restore" to D,
            // Système et à propos
            "check_update" to D, "app_language" to A, "clear_caches" to D, "about_synxio" to D,
        )

        /** Réglages repris sous un autre identifiant. */
        val RENAMED = mapOf("app_colors" to "accent_color")

        /** Réglages retirés en 7.0, chacun sans effet dans l'interface Calme. */
        val REMOVED = mapOf(
            "theme_preset" to "neuf presets Lumen, sans effet sous CalmTheme ; leur accent devient un accent fixe (AppearanceMigration)",
            "player_style" to "quatre skins du lecteur, remplacés par le lecteur Calme unique",
            "blurred_background" to "le lecteur Calme n'a pas de flou (fond teinté à la place : player_tint)",
            "visualizer" to "pas de visualiseur dans le lecteur Calme",
            "glow_effects" to "plus de halos ni de lueurs dans l'interface Calme (Lumen supprimé en 6.4)",
            "reactive_scene" to "plus d'aurore ni de scène réactive à la musique (Lumen supprimé en 6.4)",
            "animated_canvas" to "pas de canvas derrière la pochette du lecteur Calme",
            "retry_shaders" to "plus aucun shader décoratif à réessayer (Lumen supprimé en 6.4)",
        )
    }
}
