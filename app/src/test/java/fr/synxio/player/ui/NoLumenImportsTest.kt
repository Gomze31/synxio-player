package fr.synxio.player.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde-fou de la tâche 6.4 : Lumen (verre, aurore, halos, scènes et shaders décoratifs, pont
 * de compatibilité) a disparu. Aucune source de l'app (`main`, `github`, `play`) ne doit plus
 * y faire référence, sans exception : le thème passe uniquement par `ui/theme/calm` et les
 * composants par `ui/design`.
 */
class NoLumenImportsTest {

    private val roots = listOf("src/main/java", "src/github/java", "src/play/java").map(::File)

    private fun sources(): List<File> = roots.flatMap { root ->
        root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
    }

    @Test
    fun les_sources_sont_trouvees() {
        assertTrue("Aucune source trouvée depuis ${File(".").absolutePath}", sources().size > 100)
    }

    @Test
    fun aucune_source_ne_reference_lumen() {
        val offences = sources().flatMap { file ->
            code(file).flatMap { (number, line) ->
                FORBIDDEN.filter { it.containsMatchIn(line) }.map { "${file.invariantSeparatorsPath}:$number : ${line.trim()}" }
            }
        }
        assertTrue("Lumen encore référencé (${offences.size}) :\n" + offences.joinToString("\n"), offences.isEmpty())
    }

    @Test
    fun les_fichiers_lumen_sont_supprimes() {
        val left = DELETED.filter { File("src/main/java/fr/synxio/player/ui", it).exists() }
        assertTrue("Fichiers Lumen encore présents : $left", left.isEmpty())
        val theme = File("src/main/java/fr/synxio/player/ui/theme")
        val stray = theme.listFiles().orEmpty().filter { it.name != "calm" }.map { it.name }
        assertTrue("ui/theme ne doit plus contenir que calm/ : $stray", stray.isEmpty())
    }

    /** Lignes de code numérotées, commentaires retirés (les KDoc racontent volontiers l'histoire de Lumen). */
    private fun code(file: File): List<Pair<Int, String>> {
        var inBlock = false
        return file.readLines().mapIndexedNotNull { index, raw ->
            var line = raw
            if (inBlock) {
                val end = line.indexOf("*/")
                if (end < 0) return@mapIndexedNotNull null
                line = line.substring(end + 2)
                inBlock = false
            }
            val start = line.indexOf("/*")
            if (start >= 0) {
                inBlock = !line.substring(start).contains("*/")
                line = line.substring(0, start)
            }
            line.substringBefore("//").takeIf { it.isNotBlank() }?.let { index + 1 to it }
        }
    }

    private companion object {
        val DELETED = listOf(
            "components/Lumen.kt",
            "components/AudioVisualizer.kt",
            "components/MotionModifiers.kt",
            "theme/Glass.kt",
            "theme/LegacyBridge.kt",
            "theme/SceneMapper.kt",
            "theme/ScenePulse.kt",
            "theme/Tokens.kt",
            "theme/Color.kt",
            "theme/Shape.kt",
            "theme/Type.kt",
            "theme/Theme.kt",
            "theme/ArtworkColors.kt",
            "theme/shaders",
        )

        val FORBIDDEN = listOf(
            // Tout l'ancien paquet `ui.theme` (Glass, Tokens, LegacyBridge, SceneMapper, ScenePulse,
            // shaders…), en import comme en nom qualifié : seul `ui.theme.calm` subsiste.
            Regex("""fr\.synxio\.player\.ui\.theme\.(?!calm\b)"""),
            Regex("""fr\.synxio\.player\.ui\.components\.(Lumen|AudioVisualizer|MotionModifiers)\b"""),
            Regex("""\b(LegacyBridge|LumenBridge|LocalCalmBridge|SceneMapper|ScenePulse|LocalScenePulse|rememberScenePulse)\b"""),
            Regex("""\b(SceneUniforms|LocalSceneUniforms|ShaderSupport|LocalShaderSupport|AgslUniforms|ShaderMode)\b"""),
            Regex("""\b(SynxioAppTheme|LocalArtworkColors|LocalSynxioColors|SynxioColors|LocalGlowEffects|SynxioShape)\b"""),
            Regex("""\b(brandBrush|brandBrushHorizontal|glowShadow|AmbientBackdrop|placeholderBrush|isDarkSurface|synxioTopBarColors)\b"""),
            Regex("""\b(EyebrowTextStyle|LyricsTextStyle|SynxioTypography|SynxioFonts|SynxioShapes)\b"""),
            Regex("""\b(BrandButton|GlassButton|BrandProgressBar|BrandPlayButton|GlassCard|LumenChip|SheetHandle)\b"""),
            Regex("""\b(SkeletonSongRow|SkeletonCard|SynxioSnackbar|ScreenHeader|PlayPauseIcon|AudioVisualizer)\b"""),
            Regex("""\b(pressBounce|enterCascade|pulseAlpha)\b"""),
            Regex("""\.glass\s*\("""),
            Regex("""\bSynxioTheme\s*\."""),
        )
    }
}
