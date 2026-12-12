package fr.synxio.player.ui.screens.settings

import fr.synxio.player.R
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.ui.screens.SettingsSubMenu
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
    fun `entrees uniques et chaque sous-menu couvert`() {
        val keys = entries.map { Triple(it.menu, it.group, it.title) }
        assertEquals(keys.size, keys.toSet().size)
        SettingsSubMenu.entries.forEach { menu ->
            assertTrue("sous-menu sans entrée : $menu", entries.any { it.menu == menu })
            assertTrue("sous-menu sans groupe : $menu", !SettingsCatalog.groups[menu].isNullOrEmpty())
        }
        entries.forEach { entry ->
            assertTrue("groupe inconnu ${entry.group} pour ${entry.title}", SettingsCatalog.groups.getValue(entry.menu).any { it.key == entry.group })
            assertTrue("titre vide pour ${entry.group}", entry.title.isNotBlank())
            assertTrue("mots-clés vides pour ${entry.title}", entry.keywords.isNotEmpty())
        }
    }

    @Test
    fun `synchronisation avec le source de l'ecran`() {
        val source = File(SOURCE).readLines()
        val menuRegex = Regex("""SettingsSubMenu\.([A-Z_]+) -> \{""")
        // Le surtitre et le titre sont soit un littéral, soit une ressource sans argument.
        val groupRegex = Regex("""group\(\d+, "([^"]+)", (?:"([^"]+)"|(?:stringResource\(\s*)?R\.string\.(\w+)(?:\s*\))?)\)""")
        val titleRegex = Regex("""^\s+title = (?:"([^"$]+)"|stringResource\(\s*R\.string\.(\w+)\s*\))""")
        fun textOf(match: MatchResult, literal: Int, key: Int): String? =
            match.groupValues[literal].ifEmpty { strings[match.groupValues[key]].orEmpty() }.ifEmpty { null }

        var menu: SettingsSubMenu? = null
        var group: String? = null
        val found = mutableListOf<Triple<SettingsSubMenu, String, String>>()
        for (line in source) {
            if (line.contains("// HUB")) break
            menuRegex.find(line)?.let { menu = SettingsSubMenu.valueOf(it.groupValues[1]); group = null }
            groupRegex.find(line)?.let { m ->
                group = m.groupValues[1]
                val current = menu ?: return@let
                val title = textOf(m, 2, 3) ?: return@let
                assertEquals("surtitre du groupe ${m.groupValues[1]}", title, SettingsCatalog.groupTitle(current, m.groupValues[1], resolve))
            }
            titleRegex.find(line)?.let { m ->
                val currentMenu = menu ?: return@let
                val currentGroup = group ?: "updates"
                val title = textOf(m, 1, 2) ?: return@let
                found += Triple(currentMenu, currentGroup, title)
            }
        }
        assertTrue("aucun titre lu dans le source", found.size > 40)
        // Toutes les définitions, saveur comprise : l'écran garde le code des deux saveurs.
        val catalogued = SettingsCatalog.definitions.map { Triple(it.menu, it.group, resolve(it.titleRes)) }.toSet()
        val missing = found.filter { it !in catalogued }
        assertTrue("réglages absents du catalogue : $missing", missing.isEmpty())

        val text = source.joinToString("\n")
        val referenced = Regex("""R\.string\.(\w+)""").findAll(text).mapNotNull { strings[it.groupValues[1]] }.toSet()
        val phantom = entries.filter { it.inSource && !text.contains("\"${it.title}\"") && it.title !in referenced }
        assertTrue("entrées du catalogue sans titre dans l'écran : ${phantom.map { it.title }}", phantom.isEmpty())
    }

    @Test
    fun `les reglages absents de la saveur sont hors de la recherche`() {
        val titles = entries.map { it.title }.toSet()
        assertEquals(StoreFeatures.SELF_UPDATE, "Rechercher une mise à jour" in titles)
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
        assertTrue(SettingsSearch.search("zzz", entries).isEmpty())
        assertTrue(SettingsSearch.search("a", entries).isEmpty())
    }

    @Test
    fun `lie a un resolveur, le catalogue sans argument se resout`() {
        SettingsCatalog.bind(resolve)
        assertEquals(entries, SettingsCatalog.entries)
        assertEquals("Thème", SettingsCatalog.groupTitle(SettingsSubMenu.APPEARANCE, "theme"))
        assertEquals("inconnu", SettingsCatalog.groupTitle(SettingsSubMenu.APPEARANCE, "inconnu"))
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
        const val SOURCE = "src/main/java/fr/synxio/player/ui/screens/SettingsScreen.kt"
        const val VALUES = "src/main/res/values"
    }
}
