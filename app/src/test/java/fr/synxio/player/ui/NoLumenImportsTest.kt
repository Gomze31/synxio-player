package fr.synxio.player.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde-fou Onde. L'ancien Lumen 6.x (shaders, scènes, visualiseur, pont de compatibilité,
 * paquet `ui.theme` hors `calm`) et Lumen 2 (aurore, halos, signature) restent supprimés ; les
 * effets vivent d'un seul endroit : verre, environnement de pochette et onde dans
 * `ui/theme/calm/Onde.kt`. Hors `ui/theme` (et
 * hors widgets Glance, qui ne voient pas le thème Compose), aucun écran ne dessine son propre
 * dégradé ni ne code une couleur en dur.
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
    fun couleurs_et_degrades_restent_dans_le_theme() {
        val offences = sources()
            .filter { "/ui/theme/" !in it.invariantSeparatorsPath && "/widget/" !in it.invariantSeparatorsPath }
            .flatMap { file ->
                code(file).flatMap { (number, line) ->
                    THEME_ONLY.filter { it.containsMatchIn(line) }.map { "${file.invariantSeparatorsPath}:$number : ${line.trim()}" }
                }
            }
        assertTrue("Couleur ou dégradé hors du thème (${offences.size}) :\n" + offences.joinToString("\n"), offences.isEmpty())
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
            "theme/calm/Lumen.kt",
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
            // Lumen 2, remplacé par Onde en 8.0.
            Regex("""\b(Aurora|LumenSignature|LocalSignature|Sparks)\b"""),
            Regex("""\bLumen\.(signature|textBrush)\b|\.(glow|halo)\("""),
            Regex("""\b(LegacyBridge|LumenBridge|LocalCalmBridge|SceneMapper|ScenePulse|LocalScenePulse|rememberScenePulse)\b"""),
            Regex("""\b(SceneUniforms|LocalSceneUniforms|ShaderSupport|LocalShaderSupport|AgslUniforms|ShaderMode)\b"""),
            Regex("""\b(SynxioAppTheme|LocalArtworkColors|LocalSynxioColors|SynxioColors|SynxioShape)\b"""),
            Regex("""\b(brandBrush|brandBrushHorizontal|glowShadow|AmbientBackdrop|placeholderBrush|isDarkSurface|synxioTopBarColors)\b"""),
            Regex("""\b(EyebrowTextStyle|LyricsTextStyle|SynxioTypography|SynxioFonts|SynxioShapes)\b"""),
            Regex("""\b(BrandButton|GlassButton|BrandProgressBar|BrandPlayButton|GlassCard|LumenChip|SheetHandle)\b"""),
            Regex("""\b(SkeletonSongRow|SkeletonCard|SynxioSnackbar|ScreenHeader|PlayPauseIcon|AudioVisualizer)\b"""),
            Regex("""\b(pressBounce|enterCascade|pulseAlpha)\b"""),
            Regex("""\bSynxioTheme\s*\."""),
        )

        /** Réservé à `ui/theme` : la palette et les dégradés Lumen ne se redessinent pas ailleurs. */
        val THEME_ONLY = listOf(
            Regex("""\bBrush\.(radial|linear|vertical|horizontal|sweep)Gradient\b"""),
            Regex("""\bColor\(0x"""),
        )
    }
}
