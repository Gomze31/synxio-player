package fr.synxio.player.data.repo

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.data.media.Chapter
import fr.synxio.player.data.model.Song
import java.time.LocalDate
import java.time.MonthDay
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.aurora by preferencesDataStore("aurora")
private val json = Json { ignoreUnknownKeys = true }

@Serializable
internal data class SavedSession(val name: String, val queue: SharedSession, val ids: List<Long>) {
    fun preview(songs: Map<Long, Song>, resolve: (SyncTrack) -> Song?): SessionPreview {
        require(ids.size == queue.tracks.size)
        return previewOccurrences(queue) { index, track ->
            songs[ids[index]]?.takeIf(track::matches) ?: resolve(track)
        }
    }
}

@Serializable
internal data class Marker(val start: Long, val title: String)

@Serializable
internal data class ChapterEdit(val duration: Long, val markers: List<Marker>) {
    fun chapters(song: Song): List<Chapter>? {
        if (duration != song.durationMs || markers.firstOrNull()?.start != 0L) return null
        return markers.mapIndexed { index, marker ->
            val end = markers.getOrNull(index + 1)?.start ?: duration
            if (marker.start >= end || marker.title.isBlank()) return null
            Chapter(marker.title, marker.start, end)
        }
    }
}

internal fun editMarkers(
    source: List<Marker>, duration: Long, previous: Long?, replacement: Marker?,
): List<Marker> {
    require(previous == null || source.any { it.start == previous })
    require(previous != 0L || replacement?.start == 0L)
    val result = source.filterNot { it.start == previous }.toMutableList()
    if (replacement != null) {
        require(replacement.start in 0 until duration && replacement.title.isNotBlank())
        require(result.none { it.start == replacement.start })
        result.add(replacement)
    }
    return result.sortedBy { it.start }
}

internal enum class Occasion(val seed: Long) {
    SPRING(0xff42c893), SUMMER(0xffffb534), AUTUMN(0xffee804a), WINTER(0xff59c9ee),
    CHRISTMAS(0xfff0bf62), NEW_YEAR(0xffa998ff), HALLOWEEN(0xffff853a),
    VALENTINE(0xffff6d9d), BIRTHDAY(0xffd68cfe), CUSTOM(0xff42d4d7)
}

@Serializable
internal data class Decoration(
    val color: Long? = null,
    val background: Boolean = true,
    val illustration: Boolean = true,
    val animation: Boolean = true,
    val image: String? = null,
)

@Serializable
internal data class CalendarTheme(
    val automatic: Boolean = true,
    val manual: Occasion? = null,
    val birthday: String? = null,
    val event: String = "",
    val start: String? = null,
    val end: String? = null,
    val styles: Map<Occasion, Decoration> = emptyMap(),
) {
    fun active(today: LocalDate): Occasion? {
        if (!automatic) return manual
        val day = MonthDay.from(today)
        if (day == birthday?.let(::parseDay)) return Occasion.BIRTHDAY
        val first = start?.let(::parseDay)
        val last = end?.let(::parseDay)
        if (first != null && last != null && event.isNotBlank()) {
            val inside = if (first <= last) day in first..last else day >= first || day <= last
            if (inside) return Occasion.CUSTOM
        }
        return when (today.monthValue) {
            1 -> if (today.dayOfMonth <= 3) Occasion.NEW_YEAR else Occasion.WINTER
            2 -> if (today.dayOfMonth == 14) Occasion.VALENTINE else Occasion.WINTER
            in 3..5 -> Occasion.SPRING
            in 6..8 -> Occasion.SUMMER
            10 -> if (today.dayOfMonth >= 28) Occasion.HALLOWEEN else Occasion.AUTUMN
            12 -> when (today.dayOfMonth) {
                31 -> Occasion.NEW_YEAR
                in 15..26 -> Occasion.CHRISTMAS
                else -> Occasion.WINTER
            }
            else -> Occasion.AUTUMN
        }
    }
}

internal fun parseDay(input: String): MonthDay? {
    val parts = input.trim().split('/')
    if (parts.size != 2 || parts.any { it.length !in 1..2 || !it.all(Char::isDigit) }) return null
    return runCatching { MonthDay.of(parts[1].toInt(), parts[0].toInt()) }.getOrNull()
}

@Singleton
class AuroraStore @Inject constructor(@ApplicationContext context: Context) {
    private val store = context.aurora
    private val sessionsKey = stringPreferencesKey("sessions")
    private val chaptersKey = stringPreferencesKey("chapters")
    private val themeKey = stringPreferencesKey("calendar")

    private inline fun <reified T> read(raw: String?, fallback: T): T =
        if (raw == null) fallback else json.decodeFromString<T>(raw)

    private inline fun <reified T> observe(key: androidx.datastore.preferences.core.Preferences.Key<String>, fallback: T) =
        store.data.map { it[key] }.distinctUntilChanged().map { raw ->
            try {
                read(raw, fallback)
            } catch (_: IllegalArgumentException) {
                fallback
            }
        }

    internal val sessions = observe(sessionsKey, emptyList<SavedSession>())
    internal val chapters = observe(chaptersKey, emptyMap<Long, ChapterEdit>())
    internal val theme = observe(themeKey, CalendarTheme())

    internal suspend fun updateSessions(change: (List<SavedSession>) -> List<SavedSession>) {
        store.edit { prefs ->
            val list = change(read(prefs[sessionsKey], emptyList()))
            require(list.size <= 30 && list.all { it.name.isNotBlank() && it.name.length <= 64 })
            require(list.distinctBy { it.name.lowercase() }.size == list.size)
            prefs[sessionsKey] = json.encodeToString(list)
        }
    }

    internal suspend fun updateChapter(song: Song, base: List<Marker>, previous: Long?, marker: Marker?) {
        store.edit { prefs ->
            val edits = read(prefs[chaptersKey], emptyMap<Long, ChapterEdit>())
            val current = edits[song.id]?.takeIf { it.duration == song.durationMs }?.markers ?: base
            require(current == base)
            val markers = editMarkers(current, song.durationMs, previous, marker)
            prefs[chaptersKey] = json.encodeToString(edits + (song.id to ChapterEdit(song.durationMs, markers)))
        }
    }

    internal suspend fun resetChapters(id: Long) {
        store.edit { prefs ->
            val edits = read(prefs[chaptersKey], emptyMap<Long, ChapterEdit>())
            prefs[chaptersKey] = json.encodeToString(edits - id)
        }
    }

    internal suspend fun updateTheme(change: (CalendarTheme) -> CalendarTheme) {
        store.edit { prefs -> prefs[themeKey] = json.encodeToString(change(read(prefs[themeKey], CalendarTheme()))) }
    }
}
