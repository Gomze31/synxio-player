package fr.synxio.player.ui.screens.tools

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde-fou de la tâche 6.3 : les outils et les modes vivent dans `ui/screens/tools` et
 * `ui/screens/modes` (découpe : `src/github/…/screens/tools`), ne passent plus que par
 * `ui/design` et `ui/theme/calm`, et aucun fichier ne dépasse ~600 lignes.
 *
 * Seule exception aux imports `ui.theme` : le thème de l'app lui-même ([ALLOWED_THEME]), que
 * les modes Voiture et Course appliquent en sombre forcé (il ne dessine rien de Lumen).
 */
class ToolsSourcesTest {

    private val main = File("src/main/java/fr/synxio/player/ui")
    private val github = File("src/github/java/fr/synxio/player/ui")

    private fun dir(root: File, path: String): List<File> =
        File(root, path).listFiles { f -> f.extension == "kt" }.orEmpty().toList()

    private fun calmFiles(): List<File> =
        dir(main, "screens/tools") + dir(main, "screens/modes") + dir(github, "screens/tools")

    @Test
    fun les_anciens_ecrans_ont_quitte_ui_screens() {
        val left = OLD_SCREENS.filter { File(main, "screens/$it.kt").exists() || File(github, "screens/$it.kt").exists() }
        assertTrue("Anciens écrans encore présents : $left", left.isEmpty())
    }

    @Test
    fun les_nouveaux_ecrans_existent() {
        val missing = NEW_SCREENS.filter { (root, path) -> !File(if (root == "github") github else main, path).exists() }
        assertTrue("Écrans Calme manquants : $missing", missing.isEmpty())
    }

    @Test
    fun aucun_fichier_ne_depasse_six_cents_lignes() {
        val tooLong = calmFiles().filter { it.readLines().size > 600 }.map { it.name }
        assertTrue("Fichiers trop longs : $tooLong", tooLong.isEmpty())
    }

    @Test
    fun aucun_style_lumen_dans_les_outils_et_modes() {
        val files = calmFiles()
        assertFalse("ui/screens/tools est vide", files.isEmpty())
        val offences = files.flatMap { file ->
            code(file).flatMap { line ->
                FORBIDDEN.filter { it.containsMatchIn(line) }.map { "${file.name} : ${line.trim()}" }
            }
        }
        assertTrue("Lumen encore présent :\n" + offences.joinToString("\n"), offences.isEmpty())
    }

    /** Lignes de code, commentaires retirés (les KDoc parlent volontiers de verre et de halo). */
    private fun code(file: File): List<String> {
        var inBlock = false
        return file.readLines().mapNotNull { raw ->
            var line = raw
            if (inBlock) {
                val end = line.indexOf("*/")
                if (end < 0) return@mapNotNull null
                line = line.substring(end + 2)
                inBlock = false
            }
            val start = line.indexOf("/*")
            if (start >= 0) {
                inBlock = !line.substring(start).contains("*/")
                line = line.substring(0, start)
            }
            line.substringBefore("//").takeIf { it.isNotBlank() }
        }
    }

    private companion object {
        val OLD_SCREENS = listOf(
            "EqualizerScreen", "RepairScreen", "DuplicatesScreen",
            "TagEditorScreen", "AboutScreen", "BackupScreen", "TrimScreen",
            "AlarmsScreen", "DriveModeScreen", "RunScreen", "PartyScreen",
            "NaturalPlaylistScreen", "RulePlaylistEditorScreen",
        )

        val NEW_SCREENS = listOf(
            "main" to "screens/tools/EqualizerScreen.kt",
            "main" to "screens/tools/RepairScreen.kt",
            "main" to "screens/tools/DuplicatesScreen.kt",
            "main" to "screens/tools/TagEditorScreen.kt",
            "main" to "screens/tools/AboutScreen.kt",
            "main" to "screens/tools/BackupScreen.kt",
            "github" to "screens/tools/TrimScreen.kt",
            "main" to "screens/modes/AlarmsScreen.kt",
            "main" to "screens/modes/DriveModeScreen.kt",
            "main" to "screens/modes/RunScreen.kt",
            "main" to "screens/modes/PartyScreen.kt",
            "main" to "screens/modes/NaturalPlaylistScreen.kt",
            "main" to "screens/modes/RulePlaylistEditorScreen.kt",
        )

        const val ALLOWED_THEME = "SynxioAppTheme|LocalArtworkColors"

        val FORBIDDEN = listOf(
            Regex("""import fr\.synxio\.player\.ui\.theme\.(?!calm\.)(?!($ALLOWED_THEME)$)"""),
            Regex("""import fr\.synxio\.player\.ui\.components\.(Lumen|AudioVisualizer|SynxioSnackbar|EmptyState|Artwork\b|SongRow)"""),
            Regex("""\bMaterialTheme\b"""),
            Regex("""\b(BrandButton|GlassButton|BrandProgressBar|BrandPlayButton|GlassCard|SheetHandle|SkeletonSongRow|LumenChip)\b"""),
            Regex("""\b(glass|glowShadow|pressBounce|enterCascade|shimmer|sharedNavElement)\s*\("""),
            Regex("""\b(brandBrush|placeholderBrush|AmbientBackdrop|LocalGlowEffects|EyebrowTextStyle|synxioTopBarColors)\b"""),
            Regex("""\bBrush\.(radial|linear|vertical|horizontal)Gradient\b"""),
            Regex("""\.blur\("""),
            Regex("""\bAlertDialog\b"""),
            Regex("""\b(TopAppBar|LargeTopAppBar|Scaffold)\s*\("""),
        )
    }
}
