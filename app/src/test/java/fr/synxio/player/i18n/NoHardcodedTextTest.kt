package fr.synxio.player.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Plancher de littéraux français dans `app/src/main/java`. Compte, par fichier, les chaînes
 * entre guillemets (hors commentaires) qui contiennent une lettre accentuée ou un mot français
 * courant. Un fichier ne doit jamais dépasser le compte figé dans `hardcoded-baseline.txt` ;
 * chaque étape d'extraction régénère la baseline (`SYNXIO_BASELINE=write`) et la committe.
 * À la fin de l'étape 7 de la 6.1, le fichier est vide et supprimé.
 */
class NoHardcodedTextTest {

    @Test
    fun `aucun fichier ne depasse sa baseline`() {
        val counts = countAll()
        if (System.getenv("SYNXIO_BASELINE") == "write") {
            BASELINE.parentFile.mkdirs()
            BASELINE.writeText(counts.filterValues { it > 0 }.toSortedMap().entries.joinToString("\n") { "${it.key}=${it.value}" } + "\n")
            return
        }
        val baseline = if (BASELINE.exists()) {
            BASELINE.readLines().filter { it.contains('=') }.associate { line ->
                line.substringBefore('=') to line.substringAfter('=').trim().toInt()
            }
        } else emptyMap()
        val regressions = counts.filter { (file, n) -> n > (baseline[file] ?: 0) }
            .map { (file, n) -> "$file : $n littéraux (baseline ${baseline[file] ?: 0})" }
        assertTrue(
            "Texte en dur ajouté, passe par strings.xml :\n" + regressions.joinToString("\n"),
            regressions.isEmpty(),
        )
    }

    @Test
    fun `le compteur ignore commentaires, logs et chaines techniques`() {
        val source = """
            // "Un commentaire à ignorer"
            /* "Bloc à ignorer" */
            val a = "Lire juste après"
            val b = "album/{albumId}"
            Log.d(TAG, "État reçu")
            val c = if (x) "Marquer comme lu" else "ok"
        """.trimIndent()
        assertEquals(2, count(source))
    }

    private fun countAll(): Map<String, Int> =
        SRC.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name !in WHITELIST }
            .associate { file -> file.relativeTo(SRC).path.replace('\\', '/') to count(file.readText()) }

    internal fun count(source: String): Int {
        val withoutBlocks = BLOCK_COMMENT.replace(source, "")
        return withoutBlocks.lines()
            .map { it.substringBefore("//") }
            .filterNot { line -> IGNORED_LINE.any { line.contains(it) } }
            .sumOf { line -> LITERAL.findAll(line).count { FRENCH.containsMatchIn(it.groupValues[1]) } }
    }

    private companion object {
        val SRC = File("src/main/java")
        val BASELINE = File("src/test/resources/hardcoded-baseline.txt")
        val WHITELIST = setOf("NaturalPlaylistParser.kt", "LibraryVocabulary.kt")
        val IGNORED_LINE = listOf("Log.", "diagnostics.log(", "Diagnostics.Level", "Timber.")
        val BLOCK_COMMENT = Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL)
        val LITERAL = Regex(""""((?:[^"\\]|\\.)*)"""")
        val FRENCH = Regex(
            """[éèêëàâçùûîïôœÉÈÊÀÂÇÙÛÎÔŒ]|\b(?:le|la|les|des|une?|du|au|aux|et|ou|pour|avec|sans|comme|titres?|lecture|aucune?|cette?|tous|toutes)\b""",
            RegexOption.IGNORE_CASE,
        )
    }
}
