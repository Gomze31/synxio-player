package fr.synxio.player.playback

import fr.synxio.player.data.model.Song

/**
 * Retrait d'un titre de la file, mémorisé pour « Annuler ». Les voisins (identifiants des titres
 * juste avant et juste après, file une fois le titre retiré) et la taille attendue permettent de
 * savoir si la file a bougé entre le retrait et l'annulation.
 */
data class QueueRemoval(
    val song: Song,
    val index: Int,
    val beforeId: Long?,
    val afterId: Long?,
    val sizeAfter: Int,
) {
    /**
     * Où remettre le titre dans [queue] (la file au moment de l'annulation) : à sa place si la file
     * n'a pas bougé depuis, sinon à la fin, plutôt qu'à un index qui ne veut plus rien dire.
     */
    fun reinsertIndex(queue: List<Song>): Int {
        val unchanged = queue.size == sizeAfter &&
            queue.getOrNull(index - 1)?.id == beforeId &&
            queue.getOrNull(index)?.id == afterId
        return if (unchanged) index else queue.size
    }

    companion object {
        /** Retrait de [index] dans [queue] (la file avant retrait) ; nul si l'index est hors file. */
        fun of(queue: List<Song>, index: Int): QueueRemoval? {
            val song = queue.getOrNull(index) ?: return null
            return QueueRemoval(
                song = song,
                index = index,
                beforeId = queue.getOrNull(index - 1)?.id,
                afterId = queue.getOrNull(index + 1)?.id,
                sizeAfter = queue.size - 1,
            )
        }
    }
}

/** File vidée, mémorisée pour « Annuler » : titres, titre en cours, position et lecture en cours. */
data class QueueSnapshot(
    val songs: List<Song>,
    val index: Int,
    val positionMs: Long,
    val playing: Boolean,
) {
    companion object {
        /** Nul pour une file vide : rien à rétablir. Index et position sont bornés. */
        fun of(queue: List<Song>, index: Int, positionMs: Long, playing: Boolean): QueueSnapshot? =
            if (queue.isEmpty()) null
            else QueueSnapshot(queue, index.coerceIn(queue.indices), positionMs.coerceAtLeast(0L), playing)
    }
}
