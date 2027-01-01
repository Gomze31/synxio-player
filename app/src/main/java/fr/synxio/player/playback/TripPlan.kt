package fr.synxio.player.playback

import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.TrackTraits
import fr.synxio.player.playback.engine.DualDeckScheduler
import kotlin.math.ceil
import java.util.TreeSet

data class TripPlan(val songs: List<Song>, val durationMs: Long, val fits: Boolean, val indices: Set<Int> = emptySet())

/** Les indices distinguent les répétitions volontaires d'un même titre. */
fun planTrip(
    songs: List<Song>,
    locked: Set<Int>,
    minutes: Int,
    fadeMs: Int,
    energyAligned: Boolean,
    speed: Float,
    traits: (Song) -> TrackTraits?,
): TripPlan {
    val limit = minutes * 60_000L
    if (minutes !in 1..480 || !speed.isFinite() || speed <= 0f ||
        locked.any { it !in songs.indices || songs[it].durationMs <= 0 }) {
        return TripPlan(emptyList(), 0, false)
    }
    val scheduler = DualDeckScheduler()
    val config = DualDeckScheduler.Config(fadeMs, energyAligned)
    val timings = songs.map { song ->
        val feature = if (energyAligned) traits(song) else null
        val plan = scheduler.plan(song.durationMs, config, feature?.let {
            DualDeckScheduler.Traits(it.introMs, it.outroMs)
        })
        val intro = feature?.introMs?.coerceIn(0L, song.durationMs.coerceAtLeast(0L)) ?: 0L
        Timing(song.durationMs, plan?.overlapStartMs, intro)
    }
    fun saving(left: Int?, right: Int?): Long {
        if (left == null || right == null) return 0L
        val before = timings[left]
        val start = before.start ?: return 0L
        return before.length - start + timings[right].intro
    }
    fun elapsed(total: Long) = ceil(total.coerceAtLeast(0L) / speed.toDouble()).toLong()
    val chosen = TreeSet(locked)
    var total = chosen.sumOf { timings[it].length } - chosen.zipWithNext().sumOf { (a, b) -> saving(a, b) }
    if (elapsed(total) > limit) return TripPlan(chosen.map(songs::get), elapsed(total), false, chosen)
    // Seuls les deux raccords voisins changent lorsqu'un titre est inséré.
    repeat(2) {
        for (index in songs.indices) {
            if (songs[index].durationMs <= 0L || index in chosen) continue
            val left = chosen.lower(index)
            val right = chosen.higher(index)
            val candidate = total + timings[index].length + saving(left, right) -
                saving(left, index) - saving(index, right)
            if (elapsed(candidate) <= limit) {
                chosen.add(index)
                total = candidate
            }
        }
    }
    return TripPlan(chosen.map(songs::get), elapsed(total), chosen.isNotEmpty(), chosen)
}

private data class Timing(val length: Long, val start: Long?, val intro: Long)
