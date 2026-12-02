package fr.synxio.player.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * `values/` (français, défaut) et `values-en/` doivent être des miroirs exacts : mêmes clés,
 * mêmes arguments `%`, pluriels `one` + `other` des deux côtés. Couvre l'app et la montre.
 */
class StringsParityTest {

    private data class Entry(val key: String, val args: List<String>, val quantities: Set<String>)

    private val resDirs = listOf(File("src/main/res"), File("../wear/src/main/res"))

    @Test
    fun `chaque dossier res a un values-en`() {
        resDirs.forEach { res ->
            assertTrue("dossier manquant : ${res.path}/values-en", File(res, "values-en").isDirectory)
        }
    }

    @Test
    fun `memes cles fr et en`() {
        resDirs.forEach { res ->
            val fr = load(File(res, "values"))
            val en = load(File(res, "values-en"))
            val missingEn = fr.keys - en.keys
            val extraEn = en.keys - fr.keys
            assertTrue("${res.path} : clés sans anglais : $missingEn", missingEn.isEmpty())
            assertTrue("${res.path} : clés anglaises sans français : $extraEn", extraEn.isEmpty())
        }
    }

    @Test
    fun `memes arguments et memes quantites`() {
        resDirs.forEach { res ->
            val fr = load(File(res, "values"))
            val en = load(File(res, "values-en"))
            fr.forEach { (key, f) ->
                val e = en[key] ?: return@forEach
                assertEquals("${res.path} : arguments différents pour $key", f.args, e.args)
                if (f.quantities.isNotEmpty() || e.quantities.isNotEmpty()) {
                    assertTrue("${res.path} : $key doit avoir one et other en fr", f.quantities.containsAll(setOf("one", "other")))
                    assertTrue("${res.path} : $key doit avoir one et other en en", e.quantities.containsAll(setOf("one", "other")))
                }
            }
        }
    }

    private fun load(dir: File): Map<String, Entry> {
        val files = dir.listFiles { f -> f.name.startsWith("strings") && f.extension == "xml" }.orEmpty()
        val out = mutableMapOf<String, Entry>()
        files.forEach { file ->
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            val nodes = doc.documentElement.childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i) as? Element ?: continue
                val name = node.getAttribute("name")
                if (node.getAttribute("translatable") == "false") continue
                when (node.tagName) {
                    "string" -> out[name] = Entry(name, argsOf(node.textContent), emptySet())
                    "plurals" -> {
                        val items = node.getElementsByTagName("item")
                        val quantities = mutableSetOf<String>()
                        var args: List<String> = emptyList()
                        for (j in 0 until items.length) {
                            val item = items.item(j) as Element
                            quantities += item.getAttribute("quantity")
                            if (item.getAttribute("quantity") == "other") args = argsOf(item.textContent)
                        }
                        out[name] = Entry(name, args, quantities)
                    }
                }
            }
        }
        return out
    }

    private fun argsOf(text: String): List<String> =
        ARG.findAll(text).map { it.value }.sorted().toList()

    private companion object {
        /** `%s`, `%d`, `%1$s`, `%.1f`, `%02d`, `%1$.1f` ; `%%` n'est pas un argument. */
        val ARG = Regex("""%(?!%)(\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[sdfeExXob]""")
    }
}
