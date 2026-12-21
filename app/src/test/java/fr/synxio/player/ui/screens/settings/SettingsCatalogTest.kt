package fr.synxio.player.ui.screens.settings

import fr.synxio.player.R
import fr.synxio.player.store.StoreFeatures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SettingsCatalogTest {

    /** Textes français par nom de ressource, lus dans `res/values/strings*.xml`. */
    private val strings: Map<String, String> = loadStrings()

    /** Nom de ressource par id, lu sur la classe `R.string` compilée. */
    private val names: Map<Int, String> = R.string::class.java.fields
        .filter { it.type == Int::class.javaPrimitiveType }
        .associate { it.getInt(null) to it.name }

    private val resolve: (Int) -> String = { id -> strings.getValue(names.getValue(id)) }

    private val entries: List<SettingEntry> = SettingsCatalog.entries(resolve)

    @Test
    fun `entrees uniques, chacune avec titre, section et mots-cles`() {
        val keys = entries.map { Triple(it.page, it.section, it.title) }
        assertEquals(keys.size, keys.toSet().size)
        entries.forEach { entry ->
            assertTrue("titre vide pour ${entry.id}", entry.title.isNotBlank())
            assertTrue("mots-clés vides pour ${entry.title}", entry.keywords.isNotEmpty())
            assertTrue("section sans titre pour ${entry.title}", entry.sectionTitle.isNotBlank())
            assertEquals(resolve(entry.page.titleRes), entry.pageTitle)
        }
    }

    @Test
    fun `les reglages absents de la saveur sont hors de la recherche`() {
        val titles = entries.map { it.title }.toSet()
        assertEquals(StoreFeatures.SELF_UPDATE && fr.synxio.player.BuildConfig.UPDATE_REPO.isNotBlank(), "Rechercher une mise à jour" in titles)
        assertEquals(StoreFeatures.DISCORD_RPC, "Statut d'activité Discord" in titles)
        assertEquals(StoreFeatures.BROAD_IMAGE_ACCESS, "Lire les images des dossiers" in titles)
        // Le webhook n'a rien de propre à une saveur.
        assertTrue("Annoncer sur Discord" in titles)
    }

    @Test
    fun `recherche - titre, mot-cle, accents, rien`() {
        assertEquals("Fondu entre les morceaux", SettingsSearch.search("fondu", entries).first().title)
        assertEquals("Fondu entre les morceaux", SettingsSearch.search("crossfade", entries).first().title)
        assertTrue(SettingsSearch.search("egaliseur", entries).any { it.title == "Ouvrir l'égaliseur complet" })
        assertTrue(SettingsSearch.search("casque bouton", entries).first().title == "Gestes du bouton de casque")
        assertEquals(SettingsPage.APPEARANCE, SettingsSearch.search("accent", entries).first().page)
        assertTrue(SettingsSearch.search("zzz", entries).isEmpty())
        assertTrue(SettingsSearch.search("a", entries).isEmpty())
    }

    private fun loadStrings(): Map<String, String> {
        val out = mutableMapOf<String, String>()
        val files = File(VALUES).listFiles { f -> f.name.startsWith("strings") && f.extension == "xml" }.orEmpty()
        files.forEach { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement.childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i) as? Element ?: continue
                if (node.tagName == "string") out[node.getAttribute("name")] = unescape(node.textContent)
            }
        }
        return out
    }

    /** Défait l'échappement Android (`\'`, `\"`, `\n`) ; les entités XML sont déjà résolues. */
    private fun unescape(raw: String): String =
        raw.replace(Regex("""\\(.)""")) { m -> if (m.groupValues[1] == "n") "\n" else m.groupValues[1] }

    private companion object {
        const val VALUES = "src/main/res/values"
    }
}
