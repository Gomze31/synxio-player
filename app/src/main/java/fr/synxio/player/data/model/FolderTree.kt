package fr.synxio.player.data.model

import androidx.compose.runtime.Immutable

/**
 * Un dossier de l'arbre : ses titres directs ([songs]) et ses sous-dossiers.
 * [name] peut couvrir plusieurs niveaux (« Rock/Live ») quand les niveaux intermédiaires
 * ne contiennent ni titre ni autre branche.
 */
@Immutable
data class FolderNode(
    val path: String,
    val name: String,
    val songs: List<Song>,
    val children: List<FolderNode>,
) {
    /** Titres du dossier puis de ses sous-dossiers, dans l'ordre de l'arbre. */
    val allSongs: List<Song> by lazy { songs + children.flatMap { it.allSongs } }
    val totalCount: Int get() = allSongs.size
}

/**
 * Arbre de dossiers construit à partir de la liste plate de la bibliothèque. Pur, sans Android.
 *
 * La racine est l'ancêtre commun le plus profond (on ne fait pas traverser `/storage/emulated/0`
 * à chaque visite) ; elle n'a pas de nom. Les chaînes de dossiers vides à enfant unique sont
 * fusionnées en un seul niveau.
 */
object FolderTree {

    fun build(folders: List<Folder>): FolderNode {
        if (folders.isEmpty()) return FolderNode("", "", emptyList(), emptyList())
        val split = folders.map { it to it.path.trim('/').split('/').filter(String::isNotEmpty) }
        var common = split.first().second
        split.forEach { (_, parts) -> common = common.zip(parts).takeWhile { (a, b) -> a == b }.map { it.first } }
        val absolute = folders.first().path.startsWith('/')
        val rootPath = (if (absolute) "/" else "") + common.joinToString("/")

        val root = Builder(rootPath)
        split.forEach { (folder, parts) ->
            var node = root
            parts.drop(common.size).forEach { part ->
                node = node.children.getOrPut(part) { Builder(join(node.path, part)) }
            }
            node.songs += folder.songs
        }
        return root.toNode(name = "")
    }

    /** Le nœud de chemin [path], ou null s'il n'existe plus (dossier vidé, bibliothèque rescannée). */
    fun find(root: FolderNode, path: String): FolderNode? {
        if (root.path == path) return root
        return root.children.firstNotNullOfOrNull { child ->
            if (path == child.path || path.startsWith(child.path + "/")) find(child, path) else null
        }
    }

    /** Le parent de [path] dans l'arbre (la racine pour un dossier de premier niveau), ou null. */
    fun parentOf(root: FolderNode, path: String): FolderNode? {
        if (root.children.any { it.path == path }) return root
        return root.children.firstNotNullOfOrNull { child ->
            if (path.startsWith(child.path + "/")) parentOf(child, path) else null
        }
    }

    private fun join(parent: String, part: String) = if (parent.endsWith('/') || parent.isEmpty()) parent + part else "$parent/$part"

    private class Builder(val path: String) {
        val songs = ArrayList<Song>()
        val children = LinkedHashMap<String, Builder>()

        fun toNode(name: String): FolderNode {
            // Dossier vide à enfant unique : on fusionne les deux niveaux.
            if (songs.isEmpty() && children.size == 1 && name.isNotEmpty()) {
                val (childName, child) = children.entries.first()
                return child.toNode("$name/$childName")
            }
            return FolderNode(
                path = path,
                name = name,
                songs = songs,
                children = children.entries
                    .map { (childName, child) -> child.toNode(childName) }
                    .sortedBy { it.name.lowercase() },
            )
        }
    }
}
