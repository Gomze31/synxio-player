package fr.synxio.player.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.synxio.player.data.model.StatsPeriod
import fr.synxio.player.data.model.PlayHistory
import fr.synxio.player.data.repo.HistoryRepository
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.repo.startMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

/**
 * ViewModel pour gérer l'historique de lecture.
 */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /**
     * Flux de tout l'historique de lecture.
     */
    val history: StateFlow<List<fr.synxio.player.data.model.PlayHistory>> = historyRepository.history

    /**
     * Flux de l'historique récent (limité à 50 éléments).
     */
    val recentHistory: StateFlow<List<fr.synxio.player.data.model.PlayHistory>> =
        historyRepository.recentHistory(50)

    /**
     * Filtre de période pour l'historique.
     */
    private val _periodFilter = MutableStateFlow(StatsPeriod.ALL_TIME)
    val periodFilter: StateFlow<StatsPeriod> = _periodFilter.asStateFlow()

    /**
     * Flux de l'historique filtré par période.
     */
    val filteredHistory: StateFlow<List<fr.synxio.player.data.model.PlayHistory>> = combine(
        history,
        _periodFilter
    ) { historyList, period ->
        val start = period.startMillis() / 1000
        if (period == StatsPeriod.ALL_TIME) historyList else historyList.filter { it.playedAt.epochSecond >= start }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _filter = MutableStateFlow(HistoryFilter())
    val filter = _filter.asStateFlow()

    fun setFilter(value: HistoryFilter) {
        _filter.value = value
    }

    /**
     * Définit la période de filtre.
     */
    fun setPeriodFilter(period: StatsPeriod) {
        _periodFilter.value = period
    }

    /**
     * Efface une entrée de l'historique.
     */
    fun delete(id: Long) = viewModelScope.launch {
        historyRepository.delete(id)
    }

    /**
     * Efface l'historique pour un morceau.
     */
    fun deleteForSong(songId: Long) = viewModelScope.launch {
        historyRepository.deleteForSong(songId)
    }

    /**
     * Efface tout l'historique.
     */
    fun clear() = viewModelScope.launch {
        historyRepository.clear()
    }

    /**
     * Efface tout l'historique et remet à l'appelant de quoi le rétablir : [onCleared] reçoit la
     * fonction « Annuler », qui remet les écoutes avec leur identifiant d'origine.
     */
    fun clearWithUndo(onCleared: (restore: () -> Unit) -> Unit) = viewModelScope.launch {
        // Non annulable : quitter l'écran entre le vidage et le message ne doit pas perdre « Annuler ».
        withContext(NonCancellable) {
            historyRepository.clearWithUndo()?.let { restore -> onCleared(restore) }
        }
    }

    /**
     * Compte le nombre total d'entrées dans l'historique.
     */
    val historyCount: StateFlow<Int> = historyRepository.history
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /**
     * Récupère le temps total d'écoute.
     */
    fun getTotalListenedMs(): Long {
        return history.value.sumOf { it.listenedMs }
    }

    /**
     * Récupère l'historique pour un morceau spécifique.
     */
    fun getHistoryForSong(songId: Long): StateFlow<List<fr.synxio.player.data.model.PlayHistory>> =
        historyRepository.historyForSong(songId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Écoutes des sept derniers jours, du plus ancien à aujourd'hui, jours vides compris.
     * (L'ancienne version triait des dates formatées comme du texte : l'ordre était faux.)
     */
    val lastSevenDays: StateFlow<List<DayCount>> = history
        .map { historyList ->
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val shortDay = DateTimeFormatter.ofPattern("EEE", AppLocale.current())
            val counts = historyList.groupingBy { it.playedAt.atZone(zone).toLocalDate() }.eachCount()
            (6 downTo 0).map { offset ->
                val day = today.minusDays(offset.toLong())
                DayCount(
                    shortLabel = day.format(shortDay),
                    fullLabel = dayLabel(day, today),
                    count = counts[day] ?: 0,
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Historique filtré, groupé par jour, avec l'heure déjà formatée : la liste n'a plus
     * qu'à afficher (le groupement et le formatage se faisaient à chaque composition
     * d'une ligne, avec des `indexOf` en O(n²)).
     */
    val days: StateFlow<List<HistoryDay>> = filteredHistory
        .map { list ->
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val seen = HashMap<String, Int>()
            list.groupBy { it.playedAt.atZone(zone).toLocalDate() }
                .map { (day, items) ->
                    HistoryDay(
                        key = day.toString(),
                        label = dayLabel(day, today),
                        entries = items.map { item ->
                            val base = "${item.playedAt.toEpochMilli()}-${item.song.id}"
                            val n = seen.merge(base, 1, Int::plus) ?: 1
                            val localTime = item.playedAt.atZone(zone).toLocalTime()
                            HistoryEntry(
                                key = if (n == 1) base else "$base-$n",
                                item = item,
                                time = localTime.format(TIME),
                                hour = localTime.hour,
                            )
                        },
                    )
                }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    internal val selection = combine(days, filter, ::selectHistory)
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorySelection())

    data class DayCount(val shortLabel: String, val fullLabel: String, val count: Int)
    data class HistoryEntry(val key: String, val item: PlayHistory, val time: String, val hour: Int = time.take(2).toIntOrNull() ?: -1)
    data class HistoryDay(val key: String, val label: String, val entries: List<HistoryEntry>)

    private fun dayLabel(day: LocalDate, today: LocalDate): String {
        val locale = AppLocale.current()
        return when (day) {
            today -> AppLocale.localized(context).getString(R.string.enum_statsperiod_today)
            today.minusDays(1) -> AppLocale.localized(context).getString(R.string.history_yesterday)
            else -> {
                val pattern = if (locale.language == "en") "EEEE, MMMM d" else "EEEE d MMMM"
                val year = if (day.year == today.year) "" else " yyyy"
                day.format(DateTimeFormatter.ofPattern(pattern + year, locale)).replaceFirstChar { it.titlecase(locale) }
            }
        }
    }

    private companion object {
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    }

    /**
     * Récupère les statistiques par jour de la semaine.
     */
    val weekdayStats: StateFlow<Map<String, Int>> = history
        .map { historyList ->
            val weekdayCounts = mutableMapOf<String, Int>()
            val weekdayNames = listOf("Dimanche", "Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi")

            historyList.forEach { item ->
                val date = java.util.Date(item.playedAt.toEpochMilli())
                val calendar = java.util.Calendar.getInstance().apply { time = date }
                val dayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK) - 1
                val weekday = weekdayNames.getOrNull(dayOfWeek) ?: "Inconnu"
                weekdayCounts[weekday] = (weekdayCounts[weekday] ?: 0) + 1
            }

            // Initialiser tous les jours avec 0
            weekdayNames.forEach { day ->
                if (day !in weekdayCounts) {
                    weekdayCounts[day] = 0
                }
            }

            weekdayCounts.entries
                .sortedBy { weekdayNames.indexOf(it.key) }
                .associate { it.toPair() }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}
