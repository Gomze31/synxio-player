package fr.synxio.player.data.db

import fr.synxio.player.data.model.Song

internal enum class BatchMode { ADD, MOVE, REMOVE }

internal data class BatchChange(
    val before: List<PlaylistSongEntity>,
    val after: List<PlaylistSongEntity>,
    val added: Int,
    val removed: Int,
    val duplicates: Int,
)

internal fun batchChanges(
    entries: Map<Long, List<PlaylistSongEntity>>,
    selection: List<Song>,
    sources: Set<Long>,
    destinations: Set<Long>,
): Map<Long, BatchChange> {
    require(sources.intersect(destinations).isEmpty())
    val tracks = selection.distinctBy { it.id }
    val ids = tracks.mapTo(hashSetOf()) { it.id }
    val moving = if (sources.isEmpty()) ids else sources.flatMap { entries[it].orEmpty() }
        .mapNotNullTo(hashSetOf()) { it.songId.takeIf(ids::contains) }
    return (sources + destinations).associateWith { id ->
        val before = entries[id].orEmpty()
        val retained = if (id in sources) before.filterNot { it.songId in moving } else before
        val present = retained.mapTo(hashSetOf()) { it.songId }
        val candidates = if (id in destinations) tracks.filter { it.id in moving } else emptyList()
        val new = candidates.filterNot { it.id in present }.map {
            PlaylistSongEntity(playlistId = id, songId = it.id, songPath = it.path, position = 0)
        }
        val after = (retained + new).mapIndexed { i, row -> row.copy(rowId = 0, position = i) }
        BatchChange(before, after, new.size, before.size - retained.size, candidates.size - new.size)
    }
}
