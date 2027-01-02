package fr.synxio.player.data.repo

import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.bookChapters
import fr.synxio.player.data.model.msToChapterEnd
import fr.synxio.player.song
import fr.synxio.player.ui.screens.player.parseChapterTime
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class AuroraTest {
    @Test fun automaticEventsRespectDatesAndManualOverride() {
        val theme = CalendarTheme()
        assertTrue(theme.automatic)
        val dates = mapOf(
            "2026-12-14" to Occasion.WINTER, "2026-12-15" to Occasion.CHRISTMAS,
            "2026-12-26" to Occasion.CHRISTMAS, "2026-12-27" to Occasion.WINTER,
            "2026-12-31" to Occasion.NEW_YEAR, "2027-01-03" to Occasion.NEW_YEAR,
            "2027-01-04" to Occasion.WINTER, "2027-02-14" to Occasion.VALENTINE,
            "2027-03-01" to Occasion.SPRING, "2027-06-01" to Occasion.SUMMER,
            "2027-09-01" to Occasion.AUTUMN, "2027-10-31" to Occasion.HALLOWEEN,
            "2027-11-01" to Occasion.AUTUMN,
        )
        dates.forEach { (date, expected) -> assertEquals(expected, theme.active(LocalDate.parse(date))) }
        val custom = theme.copy(birthday = "01/01", event = "Vacances", start = "28/12", end = "04/01")
        val saved = Json.decodeFromString<CalendarTheme>(Json.encodeToString(custom))
        assertEquals(Occasion.BIRTHDAY, saved.active(LocalDate.parse("2027-01-01")))
        assertEquals(Occasion.CUSTOM, saved.active(LocalDate.parse("2027-01-02")))
        assertEquals(Occasion.WINTER, saved.active(LocalDate.parse("2027-01-05")))
        assertNull(saved.copy(automatic = false).active(LocalDate.now()))
        assertEquals(Occasion.SUMMER, saved.copy(automatic = false, manual = Occasion.SUMMER).active(LocalDate.now()))
        assertNull(parseDay("31/04"))
        assertNotNull(parseDay("29/02"))
    }

    @Test fun chaptersChangeNavigationAndSleepTime() {
        val file = song(id = 1, durationMs = 120_000L)
        val base = listOf(Marker(0, "Intro"))
        val created = editMarkers(base, file.durationMs, null, Marker(60_000, "Partie 2"))
        val moved = editMarkers(created, file.durationMs, 60_000, Marker(90_000, "Fin"))
        val edits = ChapterEdit(file.durationMs, moved)
        val chapters = mapOf(file.id to requireNotNull(edits.chapters(file)))
        assertEquals(90_000L, bookChapters(listOf(file), chapters).first().durationMs)
        val live = requireNotNull(BookProgress.live(listOf(file), file.id, 60_000, chapters))
        assertEquals(20_000L, live.msToChapterEnd(1.5f))
        assertEquals(base, editMarkers(moved, file.durationMs, 90_000, null))
        assertThrows(IllegalArgumentException::class.java) { editMarkers(moved, file.durationMs, null, Marker(90_000, "X")) }
        assertThrows(IllegalArgumentException::class.java) { editMarkers(base, file.durationMs, 0, null) }
        assertNull(parseChapterTime("00:60:00"))
        assertEquals(90_000L, parseChapterTime("00:01:30"))
    }

    @Test fun repeatedTracksKeepTheirIdentityAndPriorities() {
        val a = song(id = 1, durationMs = 60_000L)
        val b = a.copy(id = 2)
        val queue = SharedSession("local", 1, listOf(a, b, a).map(::SyncTrack), 1, 1500,
            listOf(1, 2, 0), listOf(2), 1)
        val saved = SavedSession("Test", queue, listOf(1, 2, 1))
        val decoded = Json.decodeFromString<SavedSession>(Json.encodeToString(saved))
        val preview = decoded.preview(mapOf(1L to a, 2L to b)) { null }
        assertEquals(listOf(a, b, a), preview.songs)
        assertEquals(listOf(1, 2, 0), preview.order)
        assertEquals(setOf(2), preview.priority)
        assertFalse(decoded.preview(mapOf(1L to a)) { null }.playable)
    }
}
