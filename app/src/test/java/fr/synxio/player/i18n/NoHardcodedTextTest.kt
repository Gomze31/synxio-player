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
            BASELINE.parentFile?.mkdirs()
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
            val m = "audio/*"
            val d = "Titre inconnu"
            val u = "https://example.com" ; val e = "Dernière écoute"
        """.trimIndent()
        assertEquals(4, count(source))
    }

    private fun countAll(): Map<String, Int> =
        SRC.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && it.name !in WHITELIST }
            .associate { file -> file.relativeTo(SRC).path.replace('\\', '/') to count(file.readText()) }

    internal fun count(source: String): Int {
        return stripComments(source).lines()
            .filterNot { line -> IGNORED_LINE.any { line.contains(it) } }
            .sumOf { line -> LITERAL.findAll(line).count { FRENCH.containsMatchIn(it.groupValues[1]) } }
    }

    /**
     * Retire les commentaires de ligne et de bloc en parcourant le texte caractère par caractère :
     * une regex ou un `substringBefore("//")` se trompent sur un littéral contenant une barre oblique suivie d'une étoile, ou une URL, car
     * ils ignorent qu'on est à l'intérieur d'une chaîne. Les sauts de ligne sont conservés pour
     * que le filtre par ligne (`IGNORED_LINE`) reste valable.
     */
    internal fun stripComments(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        val n = source.length
        while (i < n) {
            val c = source[i]
            when {
                source.startsWith("//", i) -> {
                    while (i < n && source[i] != '\n') i++
                }
                source.startsWith("/*", i) -> {
                    i += 2
                    while (i < n && !source.startsWith("*/", i)) {
                        if (source[i] == '\n') out.append('\n')
                        i++
                    }
                    i = minOf(i + 2, n)
                }
                source.startsWith("\"\"\"", i) -> {
                    val end = source.indexOf("\"\"\"", i + 3).let { if (it < 0) n else it + 3 }
                    out.append(source, i, end)
                    i = end
                }
                c == '"' -> {
                    out.append(c)
                    i++
                    while (i < n && source[i] != '"') {
                        if (source[i] == '\\' && i + 1 < n) { out.append(source[i]); i++ }
                        out.append(source[i])
                        i++
                    }
                    if (i < n) { out.append('"'); i++ }
                }
                else -> { out.append(c); i++ }
            }
        }
        return out.toString()
    }

    private companion object {
        val SRC = File("src/main/java")
        val BASELINE = File("src/test/resources/hardcoded-baseline.txt")
        val WHITELIST = setOf(
            "NaturalPlaylistParser.kt",
            "LibraryVocabulary.kt",
            // noms de notes : grammaire d'entrée des règles et de « Décris ta playlist »
            "TrackTraits.kt",
        )
        val IGNORED_LINE = listOf("Log.", "diagnostics.log(", "Diagnostics.Level", "Timber.")
        val LITERAL = Regex(""""((?:[^"\\]|\\.)*)"""")
        val FRENCH = Regex(
            """«|»|[éèêëàâçùûîïôœÉÈÊÀÂÇÙÛÎÔŒ]|\b(?:le|la|les|des|une?|du|au|aux|et|ou|pour|avec|sans|comme|titres?|lecture|aucune?|cette?|tous|toutes|de|ouvrir|lire|favoris?|options?)\b|\bl'|\bd'""",
            RegexOption.IGNORE_CASE,
        )
    }
}
