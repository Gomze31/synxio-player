package fr.synxio.player.ui.viewmodel

import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.viewmodel.HistoryViewModel.HistoryDay

enum class ListeningWindow {
    ALL, MORNING, AFTERNOON, EVENING, NIGHT;

    fun containsHour(hour: Int): Boolean = when (this) {
        ALL -> true
        MORNING -> hour in 6..11
        AFTERNOON -> hour in 12..17
        EVENING -> hour in 18..21
        NIGHT -> hour in 22..23 || hour in 0..5
    }
}

data class HistoryFilter(val query: String = "", val window: ListeningWindow = ListeningWindow.ALL) {
    val active: Boolean get() = query.isNotBlank() || window != ListeningWindow.ALL
}

internal data class HistorySelection(
    val days: List<HistoryDay> = emptyList(),
    val count: Int = 0,
    val distinctSongs: Int = 0,
    val listenedMs: Long = 0L,
    val filter: HistoryFilter = HistoryFilter(),
)

private val spaces = Regex("\\s+")

/** Le dépôt livre les écoutes les plus récentes en premier. Conserver les clés des occurrences. */
internal fun selectHistory(days: List<HistoryDay>, filter: HistoryFilter): HistorySelection {
    val terms = filter.query.normalizeForSearch().split(spaces).filter(String::isNotEmpty)
    val ids = HashSet<Long>()
    val metadata = HashMap<Long, String>()
    var elapsed = 0L
    var count = 0
    if (!filter.active) {
        days.forEach { day ->
            count += day.entries.size
            day.entries.forEach { entry ->
                ids.add(entry.item.song.id)
                elapsed += entry.item.listenedMs.coerceAtLeast(0)
            }
        }
        return HistorySelection(days, count, ids.size, elapsed, filter)
    }
    val matches = days.mapNotNull { day ->
        val date = if (terms.isEmpty()) "" else day.label.normalizeForSearch() + " " + day.key
        val entries = day.entries.filter { entry ->
            if (!filter.window.containsHour(entry.hour)) return@filter false
            val song = entry.item.song
            if (terms.isNotEmpty()) {
                val text = metadata.getOrPut(song.id) {
                    "${song.title} ${song.displayArtist} ${song.displayAlbum}".normalizeForSearch()
                }
                if (!terms.all { it in text || it in date || it in entry.time }) return@filter false
            }
            ids.add(song.id)
            elapsed += entry.item.listenedMs.coerceAtLeast(0)
            count++
            true
        }
        when (entries.size) {
            0 -> null
            day.entries.size -> day
            else -> day.copy(entries = entries)
        }
    }
    return HistorySelection(matches, count, ids.size, elapsed, filter)
}

internal fun HistoryDay.replaySongs(): List<Song> = entries.asReversed().map { it.item.song }

internal fun HistoryDay.playlistSongs(): List<Song> = replaySongs().distinctBy { it.id }
