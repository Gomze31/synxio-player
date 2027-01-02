package fr.synxio.player.data.repo

import fr.synxio.player.data.model.Song
import kotlinx.serialization.Serializable

@Serializable
internal data class SharedSession(
    val author: String,
    val created: Long,
    val tracks: List<SyncTrack>,
    val index: Int,
    val positionMs: Long,
    val order: List<Int>,
    val priority: List<Int>,
    val repeat: Int,
) {
    fun validate() {
        require(author.length in 1..64 && created > 0 && tracks.size in 1..5000)
        require(index in tracks.indices && positionMs in 0..tracks[index].duration)
        require(tracks.all { it.duration > 0 && it.file.isNotBlank() })
        require(repeat in 0..2)
        require(order.isEmpty() || order.size == tracks.size && order.toSet().size == tracks.size &&
            order.all { it in tracks.indices })
        require(priority.distinct().size == priority.size && priority.all { it in tracks.indices })
    }
}

internal data class SessionPreview(
    val source: SharedSession,
    val songs: List<Song>,
    val missing: List<SyncTrack>,
    val index: Int,
    val order: List<Int>,
    val priority: Set<Int>,
) {
    val playable get() = index in songs.indices
}

/** Les indices identifient les occurrences, y compris les répétitions d'un même titre. */
internal fun previewSession(source: SharedSession, resolve: (SyncTrack) -> Song?): SessionPreview {
    return previewOccurrences(source) { _, track -> resolve(track) }
}

internal fun previewOccurrences(source: SharedSession, resolve: (Int, SyncTrack) -> Song?): SessionPreview {
    source.validate()
    val resolved = source.tracks.mapIndexed(resolve)
    val positions = resolved.indices.filter { resolved[it] != null }
    val remap = positions.withIndex().associate { it.value to it.index }
    return SessionPreview(
        source, resolved.filterNotNull(), source.tracks.filterIndexed { i, _ -> resolved[i] == null },
        remap[source.index] ?: -1, source.order.mapNotNull(remap::get), source.priority.mapNotNull(remap::get).toSet(),
    )
}
