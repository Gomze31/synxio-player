package fr.synxio.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderTreeTest {

    private fun folder(path: String, count: Int = 1) = Folder(path, List(count) { fr.synxio.player.song(id = (path.hashCode() * 31L + it)) })

    @Test
    fun `la racine est l'ancetre commun`() {
        val root = FolderTree.build(listOf(folder("/storage/emulated/0/Music/Rock"), folder("/storage/emulated/0/Music/Jazz", 2)))
        assertEquals("/storage/emulated/0/Music", root.path)
        assertEquals(listOf("Jazz", "Rock"), root.children.map { it.name })
        assertEquals(3, root.totalCount)
    }

    @Test
    fun `les niveaux vides a enfant unique fusionnent`() {
        val root = FolderTree.build(
            listOf(folder("/m/Music/Rock/Live/2020"), folder("/m/Music/Jazz"), folder("/m/Download")),
        )
        val music = root.children.first { it.name == "Music" }
        assertEquals(listOf("Jazz", "Rock/Live/2020"), music.children.map { it.name })
        assertEquals("/m/Music/Rock/Live/2020", music.children.last().path)
    }

    @Test
    fun `un dossier garde ses titres directs et ses sous-dossiers`() {
        val root = FolderTree.build(listOf(folder("/m/A", 2), folder("/m/A/B", 3), folder("/m/C")))
        val a = root.children.first { it.name == "A" }
        assertEquals(2, a.songs.size)
        assertEquals(5, a.totalCount)
        assertEquals(listOf("B"), a.children.map { it.name })
    }

    @Test
    fun `un seul dossier, la racine le porte`() {
        val root = FolderTree.build(listOf(folder("/m/Music", 4)))
        assertEquals("/m/Music", root.path)
        assertEquals(4, root.songs.size)
        assertEquals(emptyList<FolderNode>(), root.children)
    }

    @Test
    fun `retrouver un noeud par chemin`() {
        val root = FolderTree.build(listOf(folder("/m/A"), folder("/m/A/B"), folder("/m/AB")))
        assertEquals("B", FolderTree.find(root, "/m/A/B")?.name)
        assertEquals("AB", FolderTree.find(root, "/m/AB")?.name)
        assertNull(FolderTree.find(root, "/m/Z"))
    }

    @Test
    fun `bibliotheque vide`() {
        assertEquals(0, FolderTree.build(emptyList()).totalCount)
    }
}
