package fr.synxio.player.ui.screens.listening

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import fr.synxio.player.R
import fr.synxio.player.data.model.PlayHistory
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.StatsPeriod
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.HistoryViewModel
import java.time.Instant
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.ui.viewmodel.HistoryFilter
import fr.synxio.player.ui.viewmodel.ListeningWindow
import fr.synxio.player.ui.viewmodel.selectHistory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1000dp")
@RunWith(RobolectricTestRunner::class)
class HistoryScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val aube = song(id = 1, title = "Aube", artist = "Alice")
    private val zenith = song(id = 2, title = "Zénith", artist = "Bob")
    private fun entry(key: String, s: Song, time: String) =
        HistoryViewModel.HistoryEntry(key, PlayHistory(s, Instant.EPOCH, 1_000), time)

    private val days = listOf(
        HistoryViewModel.HistoryDay("2026-12-12", "Aujourd'hui", listOf(entry("a", aube, "09:15"), entry("b", zenith, "08:40"))),
    )
    private val week = (0..6).map { HistoryViewModel.DayCount("L$it", "Jour $it", it) }
    private val loaded = HistoryState(
        days = days, period = StatsPeriod.ALL_TIME, filteredCount = 2, totalCount = 2, lastSevenDays = week,
    )

    @Test fun replay_keeps_repeats_and_save_uses_first_occurrence() {
        val day = days.first().copy(entries = listOf(
            entry("c", zenith, "11:12"), entry("a", aube, "09:15"), entry("b", zenith, "08:40"),
        ))
        var replay = emptyList<Song>()
        var saved = emptyList<Song>()
        render(loaded.copy(days = listOf(day)), HistoryActions(onReplay = { replay = it }, onSave = { saved = it }))
        rule.onNodeWithContentDescription(str(R.string.history_replay, day.label)).performClick()
        rule.onNodeWithContentDescription(str(R.string.history_save, day.label)).performClick()
        assertEquals(listOf(zenith, aube, zenith), replay)
        assertEquals(listOf(zenith, aube), saved)
    }

    @Test fun bilan_compte_les_repetitions_et_ignore_les_durees_negatives() {
        val repeated = days.first().copy(entries = listOf(
            entry("a", aube, "12:04"), entry("b", aube, "11:58"),
            HistoryViewModel.HistoryEntry("c", PlayHistory(zenith, Instant.EPOCH, -100), "11:50"),
        ))
        val result = selectHistory(listOf(repeated), HistoryFilter())
        assertEquals(3, result.count)
        assertEquals(2, result.distinctSongs)
        assertEquals(2_000L, result.listenedMs)
        assertEquals(1, selectHistory(listOf(repeated), HistoryFilter(window = ListeningWindow.AFTERNOON)).count)
    }

    @Test fun combine_album_artiste_heure_et_accents() {
        val result = selectHistory(days, HistoryFilter("08:40 ZENITH bob album", ListeningWindow.MORNING))
        assertEquals(listOf("b"), result.days.single().entries.map { it.key })
        assertEquals(1, result.count)
        assertEquals(1, result.distinctSongs)
        assertEquals(1000L, result.listenedMs)
        assertEquals(0, selectHistory(days, HistoryFilter("zenith", ListeningWindow.NIGHT)).count)
        assertEquals(2, selectHistory(days, HistoryFilter("2026-12-12")).count)
    }

    @Test fun chaque_heure_est_dans_un_seul_creneau() {
        for (hour in 0..23) {
            assertEquals(1, ListeningWindow.entries.drop(1).count { it.containsHour(hour) })
        }
        assertEquals(true, ListeningWindow.NIGHT.containsHour(0))
        assertEquals(true, ListeningWindow.MORNING.containsHour(6))
        assertEquals(true, ListeningWindow.AFTERNOON.containsHour(12))
        assertEquals(true, ListeningWindow.EVENING.containsHour(18))
        assertEquals(true, ListeningWindow.NIGHT.containsHour(22))
    }

    @Test fun recherche_masque_effacement_et_retour_retire_le_filtre() {
        val filters = mutableListOf<HistoryFilter>()
        render(loaded, HistoryActions(onFilter = { filters.add(it) }))
        rule.onNodeWithContentDescription(str(R.string.history_search)).performClick()
        rule.onNodeWithContentDescription(str(R.string.stats_history_clear_action)).assertDoesNotExist()
        rule.onNodeWithContentDescription(str(R.string.history_search)).performTextInput("alice")
        assertEquals("alice", filters.last().query)
        rule.onNodeWithText(str(R.string.history_morning)).performClick()
        assertEquals(ListeningWindow.MORNING, filters.last().window)
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        assertEquals(HistoryFilter(), filters.last())
    }

    @Test fun aucun_resultat_permet_de_reinitialiser_sans_effacer() {
        var reset = false
        render(loaded.copy(days = emptyList(), filter = HistoryFilter("x")), HistoryActions(onFilter = { reset = !it.active }))
        rule.onNodeWithText(str(R.string.history_empty)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.history_reset)).performClick()
        assertEquals(true, reset)
    }

    private fun render(state: HistoryState, actions: HistoryActions = HistoryActions()) {
        rule.setCalm { HistoryScreen(state, actions) }
    }

    @Test
    fun etat_charge_montre_jour_titres_heures_et_resume() {
        render(loaded)
        rule.onNodeWithText(str(R.string.stats_history_title)).assertIsDisplayed()
        rule.onNodeWithText("Aujourd'hui").assertIsDisplayed()
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText("09:15").assertIsDisplayed()
        rule.onNodeWithContentDescription(
            str(R.string.stats_history_week_summary, week.joinToString { "${it.fullLabel} ${it.count}" }),
        ).assertIsDisplayed()
    }

    @Test
    fun historique_vide_propose_un_message_et_cache_l_effacement() {
        render(HistoryState(totalCount = 0))
        rule.onNodeWithText(str(R.string.stats_history_empty_title)).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.stats_history_clear_action)).assertDoesNotExist()
    }

    @Test
    fun periode_sans_ecoute_garde_les_puces_et_une_note() {
        render(HistoryState(days = emptyList(), period = StatsPeriod.TODAY, filteredCount = 0, totalCount = 12))
        rule.onNodeWithText(str(R.string.stats_history_period_empty)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.enum_statsperiod_week)).assertIsDisplayed()
    }

    @Test
    fun puces_titres_menu_et_effacement_relaient_les_gestes() {
        val calls = mutableListOf<String>()
        val menus = mutableListOf<Long>()
        var played: Song? = null
        var period: StatsPeriod? = null
        render(
            loaded,
            HistoryActions(
                onBack = { calls += "back" },
                onPeriod = { period = it },
                onPlaySong = { played = it },
                onSongMenu = { menus += it.id },
                onClear = { calls += "clear" },
            ),
        )
        rule.onNodeWithText(str(R.string.enum_statsperiod_week)).performClick()
        rule.onNodeWithText("Zénith").performClick()
        rule.onNodeWithText("Aube").performTouchInput { longClick() }
        rule.onNodeWithContentDescription(str(R.string.lists_options_for, "Zénith")).performClick()
        rule.onNodeWithContentDescription(str(R.string.stats_history_clear_action)).performClick()
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        assertEquals(StatsPeriod.WEEK, period)
        assertEquals(zenith, played)
        assertEquals(listOf(1L, 2L), menus)
        assertEquals(listOf("clear", "back"), calls)
    }
}
