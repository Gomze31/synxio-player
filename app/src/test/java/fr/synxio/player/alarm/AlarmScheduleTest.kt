package fr.synxio.player.alarm

import fr.synxio.player.R
import fr.synxio.player.data.model.raw
import fr.synxio.player.data.model.res
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.util.Locale

class AlarmScheduleTest {

    /** Mercredi 21 octobre 2026, 10:00. */
    private val now = LocalDateTime.of(2026, 10, 21, 10, 0)

    @Test
    fun `reveil unique plus tard dans la journee`() {
        assertEquals(LocalDateTime.of(2026, 10, 21, 11, 30), AlarmSchedule.nextTrigger(11, 30, 0, now))
    }

    @Test
    fun `reveil unique deja passe aujourd'hui sonne demain`() {
        assertEquals(LocalDateTime.of(2026, 10, 22, 7, 0), AlarmSchedule.nextTrigger(7, 0, 0, now))
    }

    @Test
    fun `l'heure exacte de maintenant est consideree passee`() {
        assertEquals(LocalDateTime.of(2026, 10, 22, 10, 0), AlarmSchedule.nextTrigger(10, 0, 0, now))
    }

    @Test
    fun `reveil de semaine le mercredi matin passe sonne jeudi`() {
        val weekdays = AlarmSchedule.mask(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
        )
        assertEquals(LocalDateTime.of(2026, 10, 22, 7, 0), AlarmSchedule.nextTrigger(7, 0, weekdays, now))
    }

    @Test
    fun `reveil du week-end saute jusqu'au samedi`() {
        val weekend = AlarmSchedule.mask(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        assertEquals(LocalDateTime.of(2026, 10, 24, 9, 0), AlarmSchedule.nextTrigger(9, 0, weekend, now))
    }

    @Test
    fun `reveil du seul mercredi deja passe sonne la semaine suivante`() {
        val wednesday = AlarmSchedule.mask(DayOfWeek.WEDNESDAY)
        assertEquals(LocalDateTime.of(2026, 10, 28, 7, 0), AlarmSchedule.nextTrigger(7, 0, wednesday, now))
    }

    @Test
    fun `libelle des jours - ressources et noms de jours de la langue`() {
        assertEquals(res(R.string.playback_alarm_days_once), AlarmSchedule.daysText(0, Locale.FRENCH))
        assertEquals(res(R.string.playback_alarm_days_every_day), AlarmSchedule.daysText(AlarmSchedule.EVERY_DAY, Locale.FRENCH))
        assertEquals(res(R.string.playback_alarm_days_weekdays), AlarmSchedule.daysText(AlarmSchedule.WEEKDAYS, Locale.FRENCH))
        assertEquals(
            res(R.string.playback_alarm_days_weekend),
            AlarmSchedule.daysText(AlarmSchedule.mask(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), Locale.FRENCH),
        )
        val days = AlarmSchedule.mask(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        assertEquals("lun., mer.".raw(), AlarmSchedule.daysText(days, Locale.FRENCH))
    }
}
