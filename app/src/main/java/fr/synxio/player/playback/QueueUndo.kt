package fr.synxio.player.playback

import androidx.media3.common.MediaItem
import fr.synxio.player.data.model.Song

/**
 * Retrait d'un titre de la file, mémorisé pour « Annuler ». Les voisins (identifiants des titres
 * juste avant et juste après, file une fois le titre retiré) et la taille attendue permettent de
 * savoir si la file a bougé entre le retrait et l'annulation. [item] est l'élément tel que le
 * lecteur l'avait : une webradio ou un fichier ouvert depuis une autre app n'a pas d'adresse
 * MediaStore, le reconstruire depuis [song] le rendrait illisible.
 */
data class QueueRemoval(
    val song: Song,
    val index: Int,
    val beforeId: Long?,
    val afterId: Long?,
    val sizeAfter: Int,
    val item: MediaItem? = null,
) {
    /** L'élément à remettre : celui du lecteur, à défaut celui reconstruit depuis le morceau. */
    fun itemToRestore(): MediaItem = item ?: song.toMediaItem()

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
        fun of(queue: List<Song>, index: Int, item: MediaItem? = null): QueueRemoval? {
            val song = queue.getOrNull(index) ?: return null
            return QueueRemoval(
                song = song,
                index = index,
                beforeId = queue.getOrNull(index - 1)?.id,
                afterId = queue.getOrNull(index + 1)?.id,
                sizeAfter = queue.size - 1,
                item = item,
            )
        }
    }
}

/**
 * File vidée, mémorisée pour « Annuler » : titres, titre en cours, position et lecture en cours.
 * [items] : les éléments tels que le lecteur les avait (mêmes raisons que [QueueRemoval.item]).
 */
data class QueueSnapshot(
    val songs: List<Song>,
    val index: Int,
    val positionMs: Long,
    val playing: Boolean,
    val items: List<MediaItem> = emptyList(),
) {
    /**
     * La file à remettre : les éléments d'avant le vidage, en tête (l'index et la position mémorisés
     * restent valables), puis [addedSince], ce qui a été mis dans la file entre le vidage et
     * l'annulation, plutôt que de l'effacer sans prévenir.
     */
    fun itemsToRestore(addedSince: List<MediaItem>): List<MediaItem> =
        items.ifEmpty { songs.toMediaItems() } + addedSince

    companion object {
        /** Nul pour une file vide : rien à rétablir. Index et position sont bornés. */
        fun of(queue: List<Song>, index: Int, positionMs: Long, playing: Boolean, items: List<MediaItem> = emptyList()): QueueSnapshot? =
            if (queue.isEmpty()) null
            else QueueSnapshot(queue, index.coerceIn(queue.indices), positionMs.coerceAtLeast(0L), playing, items)

        /**
         * Vidage effectué : [cleared] est ce que le lecteur a retiré, nul s'il n'a rien vidé
         * (lecteur déconnecté). Sans vidage, pas d'« Annuler » : rétablir une file restée en place
         * la doublerait.
         */
        fun afterClear(queue: List<Song>, index: Int, positionMs: Long, playing: Boolean, cleared: List<MediaItem>?): QueueSnapshot? =
            cleared?.let { of(queue, index, positionMs, playing, items = it) }
    }
}
