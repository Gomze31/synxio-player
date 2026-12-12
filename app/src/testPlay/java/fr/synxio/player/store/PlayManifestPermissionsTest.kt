package fr.synxio.player.store

import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Le manifeste fusionné de la saveur play ne doit contenir aucune permission refusée par
 * la politique du Play Store, y compris une permission réintroduite par une bibliothèque.
 *
 * Les tâches de test play dépendent de la fusion du manifeste playDebug (app/build.gradle.kts).
 */
class PlayManifestPermissionsTest {

    @Test
    fun `aucune permission interdite dans le manifeste fusionne play`() {
        val manifest = findMergedManifest()
        val declared = permissionsOf(manifest)
        assertTrue("manifeste sans permission lu : $manifest", declared.isNotEmpty())
        val forbidden = FORBIDDEN.filter { it in declared }
        assertTrue("permissions interdites en play : $forbidden ($manifest)", forbidden.isEmpty())
    }

    private fun findMergedManifest(): File {
        val root = File("build/intermediates")
        val candidates = root.walkTopDown()
            .filter { it.isFile && it.name == "AndroidManifest.xml" }
            .filter { file -> file.invariantSeparatorsPath.split('/').let { "playDebug" in it && it.any { p -> p.startsWith("merged_manifest") } } }
            .toList()
        assertTrue("manifeste fusionné playDebug introuvable sous ${root.absolutePath}", candidates.isNotEmpty())
        // `merged_manifests` (manifeste final) d'abord, sinon `merged_manifest`.
        return candidates.maxBy { if ("/merged_manifests/" in it.invariantSeparatorsPath) 1 else 0 }
    }

    private fun permissionsOf(manifest: File): Set<String> {
        val nodes = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(manifest).getElementsByTagName("uses-permission")
        return (0 until nodes.length).mapNotNull { i ->
            (nodes.item(i) as? Element)?.getAttributeNS(ANDROID_NS, "name")?.takeIf { it.isNotEmpty() }
        }.toSet()
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
        val FORBIDDEN = listOf(
            "android.permission.REQUEST_INSTALL_PACKAGES",
        )
    }
}
