package fr.synxio.player.alarm

import fr.synxio.player.R
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.raw
import fr.synxio.player.data.model.res
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

/**
 * Calendrier des réveils : jours codés en masque de bits (lundi = bit 0 … dimanche =
 * bit 6), 0 pour un réveil qui ne sonne qu'une fois.
 */
object AlarmSchedule {

    const val EVERY_DAY = 0b111_1111
    const val WEEKDAYS = 0b001_1111
    private const val WEEKEND = 0b110_0000

    fun mask(vararg days: DayOfWeek): Int = days.fold(0) { acc, day -> acc or bit(day) }

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun has(days: Int, day: DayOfWeek): Boolean = days and bit(day) != 0

    /**
     * Prochain déclenchement strictement après [now].
     *
     * L'heure exacte de [now] compte comme passée : reprogrammer un réveil au moment où il
     * sonne doit viser la fois suivante, pas le refaire sonner aussitôt.
     */
    fun nextTrigger(hour: Int, minute: Int, days: Int, now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(hour, minute)
        if (days == 0) return if (today.isAfter(now)) today else today.plusDays(1)
        for (offset in 0L..7L) {
            val candidate = today.plusDays(offset)
            if (candidate.isAfter(now) && has(days, candidate.dayOfWeek)) return candidate
        }
        error("Invalid days mask: $days")
    }

    /**
     * Libellé des jours dans la langue de l'app : [locale] sert aux noms de jours abrégés,
     * le reste vient des ressources à la résolution du [UiText].
     */
    fun daysText(days: Int, locale: Locale): UiText = when (days) {
        0 -> res(R.string.playback_alarm_days_once)
        EVERY_DAY -> res(R.string.playback_alarm_days_every_day)
        WEEKDAYS -> res(R.string.playback_alarm_days_weekdays)
        WEEKEND -> res(R.string.playback_alarm_days_weekend)
        else -> DayOfWeek.entries
            .filter { has(days, it) }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
            .raw()
    }
}
