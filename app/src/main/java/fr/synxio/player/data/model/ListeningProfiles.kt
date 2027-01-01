package fr.synxio.player.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ListeningShortcut(
    val name: String,
    val playlist: Long? = null,
    val book: String? = null,
    val shuffle: Boolean = false,
    val speed: Float = 1f,
    val minutes: Int = 0,
    val equalizer: Boolean = false,
    val bands: String = "",
) {
    fun valid() = name.isNotBlank() && name.length <= 60 && (playlist == null) != (book == null) &&
        speed in 0.5f..2f && minutes in 0..180 && bands.length <= 512
}

@Serializable
data class BookSeries(val name: String, val volumes: List<String>) {
    fun next(path: String): String? {
        val index = volumes.indexOf(path)
        return if (index < 0) null else volumes.getOrNull(index + 1)
    }

    fun progress(books: Map<String, BookProgress>): Int {
        val total = volumes.sumOf { books[it]?.totalMs ?: 0L }
        if (total <= 0L) return 0
        val played = volumes.sumOf { books[it]?.elapsedMs ?: 0L }
        return (100.0 * played / total).toInt().coerceIn(0, 100)
    }
}

@Serializable
data class ListeningProfiles(
    val shortcuts: List<ListeningShortcut> = emptyList(),
    val series: List<BookSeries> = emptyList(),
)
