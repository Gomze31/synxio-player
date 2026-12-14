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

    @Test
    fun `reveils exacts sur autorisation, service d analyse en traitement media`() {
        val manifest = findMergedManifest()
        val doc = parse(manifest)
        val exact = elements(doc, "uses-permission")
            .firstOrNull { it.getAttributeNS(ANDROID_NS, "name") == "android.permission.SCHEDULE_EXACT_ALARM" }
        assertTrue("SCHEDULE_EXACT_ALARM absente ($manifest)", exact != null)
        assertTrue(
            "SCHEDULE_EXACT_ALARM bornée par maxSdkVersion : inutilisable en API 33+",
            exact!!.getAttributeNS(ANDROID_NS, "maxSdkVersion").isEmpty(),
        )
        assertTrue(
            "FOREGROUND_SERVICE_MEDIA_PROCESSING absente",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PROCESSING" in permissionsOf(manifest),
        )
        val workService = elements(doc, "service")
            .firstOrNull { it.getAttributeNS(ANDROID_NS, "name") == "androidx.work.impl.foreground.SystemForegroundService" }
        val types = workService?.getAttributeNS(ANDROID_NS, "foregroundServiceType").orEmpty().split('|')
        assertTrue("SystemForegroundService sans mediaProcessing : $types", "mediaProcessing" in types)
        assertTrue("SystemForegroundService sans dataSync : $types", "dataSync" in types)
    }

    @Test
    fun `la visibilite du client Discord est retiree du manifeste fusionne play`() {
        val manifest = findMergedManifest()
        val doc = parse(manifest)
        val packages = elements(doc, "package").map { it.getAttributeNS(ANDROID_NS, "name") }
        assertTrue("com.discord encore visible : $packages", "com.discord" !in packages)
        val actions = elements(doc, "action").map { it.getAttributeNS(ANDROID_NS, "name") }
        assertTrue("IDiscordRpcService encore déclaré", "com.discord.socialsdk.rpc.IDiscordRpcService" !in actions)
    }

    private fun parse(manifest: File) = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(manifest)

    private fun elements(doc: org.w3c.dom.Document, tag: String): List<Element> {
        val nodes = doc.getElementsByTagName(tag)
        return (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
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

    private fun permissionsOf(manifest: File): Set<String> =
        elements(parse(manifest), "uses-permission")
            .map { it.getAttributeNS(ANDROID_NS, "name") }
            .filter { it.isNotEmpty() }
            .toSet()

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
        val FORBIDDEN = listOf(
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.USE_EXACT_ALARM",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VISUAL_USER_SELECTED",
        )
    }
}
