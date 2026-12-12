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
