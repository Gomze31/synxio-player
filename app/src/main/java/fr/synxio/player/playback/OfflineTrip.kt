package fr.synxio.player.playback

import fr.synxio.player.data.model.Song
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.math.abs

internal data class TripReplacement(val original: Song, val alternative: Song?, val locked: Boolean)

internal data class OfflineTrip(val plan: TripPlan, val changes: List<TripReplacement>) {
    val playable get() = plan.fits && changes.none { it.locked && it.alternative == null }
}

/** Les indices restent stables jusqu'au dernier calcul, même pour les doublons. */
internal suspend fun checkTrip(
    songs: List<Song>,
    locked: Set<Int>,
    library: List<Song>,
    accessible: (Song) -> Boolean,
    plan: (List<Song>, Set<Int>) -> TripPlan,
): OfflineTrip {
    val cache = mutableMapOf<Long, Boolean>()
    fun available(song: Song) = cache.getOrPut(song.id) { accessible(song) }
    val used = songs.mapTo(mutableSetOf()) { it.id }
    val pool = library.filter { it.durationMs > 0 && !it.isAudiobook && !it.isPodcast && it.id !in used }
    val revised = songs.toMutableList()
    val fixed = locked.toMutableSet()
    val changes = mutableListOf<TripReplacement>()
    val removed = mutableSetOf<Int>()
    while (true) {
        currentCoroutineContext().ensureActive()
        val indices = revised.indices.filterNot { it in removed }
        val mapped = indices.indices.filterTo(mutableSetOf()) { indices[it] in fixed }
        val current = plan(indices.map(revised::get), mapped)
        if (!current.fits) return OfflineTrip(current, changes)
        val missing = current.indices.map(indices::get).filterNot { available(revised[it]) }
        if (missing.isEmpty()) return OfflineTrip(current, changes)
        for (index in missing) {
            currentCoroutineContext().ensureActive()
            val original = revised[index]
            val alternative = pool.asSequence().filter { it.id !in used }
                .sortedBy { abs(it.durationMs - original.durationMs) }
                .firstOrNull { candidate ->
                    available(candidate) && plan(
                        indices.map { if (it == index) candidate else revised[it] },
                        mapped + indices.indexOf(index),
                    ).fits
                }
            changes += TripReplacement(original, alternative, index in locked)
            if (alternative == null) {
                removed += index
            } else {
                revised[index] = alternative
                used += alternative.id
                fixed += index
                mapped += indices.indexOf(index)
            }
        }
    }
}
