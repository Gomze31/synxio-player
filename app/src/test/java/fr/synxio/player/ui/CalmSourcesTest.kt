package fr.synxio.player.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde-fou de la tâche 6.1 : les écrans de détail et les composants partagés qu'ils utilisent
 * (menu de titre, dialogues, lignes) ne passent plus que par `ui/design` et `ui/theme/calm`.
 * Le test global `NoLumenImportsTest` (6.4) généralisera la règle à toute l'application.
 */
class CalmSourcesTest {

    private val root = File("src/main/java/fr/synxio/player/ui")

    private val sharedFiles = listOf(
        "components/SongMenuHost.kt",
        "components/SongOptionsSheet.kt",
        "components/StarRating.kt",
        "components/Bookmarks.kt",
        "components/ReorderSongsSheet.kt",
        "components/MetadataProgress.kt",
        "components/Common.kt",
        "components/Lists.kt",
        "design/Dialogs.kt",
        "screens/library/AudiobookFoldersSheet.kt",
    )

    private fun calmFiles(): List<File> {
        val detail = File(root, "screens/detail").listFiles { f -> f.extension == "kt" }.orEmpty().toList()
        return sharedFiles.map { File(root, it) } + detail
    }

    @Test
    fun les_ecrans_de_detail_vivent_dans_screens_detail() {
        val detail = File(root, "screens/detail").listFiles { f -> f.extension == "kt" }.orEmpty()
        assertTrue("ui/screens/detail/ est vide", detail.isNotEmpty())
        assertFalse("DetailScreens.kt doit être découpé", File(root, "screens/DetailScreens.kt").exists())
        assertFalse("AudiobooksScreen.kt doit être réparti (détail, bibliothèque)", File(root, "screens/AudiobooksScreen.kt").exists())
    }

    @Test
    fun aucun_fichier_ne_depasse_six_cents_lignes() {
        val tooLong = calmFiles().filter { it.exists() && it.readLines().size > 600 }.map { it.name }
        assertTrue("Fichiers trop longs : $tooLong", tooLong.isEmpty())
    }

    @Test
    fun aucun_style_lumen_dans_le_perimetre_calme() {
        val offences = calmFiles().flatMap { file ->
            assertTrue("${file.path} manquant", file.exists())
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
        val FORBIDDEN = listOf(
            // Tout `ui.theme` hors `ui.theme.calm` : Glass, Motion, Space Lumen, SynxioShape, LegacyBridge…
            Regex("""import fr\.synxio\.player\.ui\.theme\.(?!calm\.)"""),
            Regex("""\bMaterialTheme\b"""),
            Regex("""\b(BrandButton|GlassButton|BrandProgressBar|BrandPlayButton|GlassCard|SheetHandle|SkeletonSongRow)\b"""),
            Regex("""\b(glass|glowShadow|pressBounce|enterCascade|shimmer|sharedNavElement)\s*\("""),
            Regex("""\b(brandBrush|placeholderBrush|AmbientBackdrop|LocalGlowEffects|EyebrowTextStyle|TabularNumbers)\b"""),
            Regex("""\bBrush\.(radial|linear|vertical|horizontal)Gradient\b"""),
            Regex("""\.blur\("""),
            Regex("""\bAlertDialog\b"""),
        )
    }
}
