package fr.synxio.player.ui.screens.listening

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import fr.synxio.player.R
import fr.synxio.player.data.model.DayMinutes
import fr.synxio.player.data.model.FirstListen
import fr.synxio.player.data.model.Insights
import fr.synxio.player.data.model.MonthOverMonth
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.Streak
import fr.synxio.player.data.model.Tempo
import fr.synxio.player.data.model.TempoBand
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1000dp")
@RunWith(RobolectricTestRunner::class)
class InsightsSectionTest {
    @get:Rule
    val rule = createComposeRule()

    private val first = song(id = 5, title = "Découverte", artist = "Alice")
    private val today = LocalDate.of(2026, 12, 12)
    private val insights = Insights(
        heatmap = (0 until 371).map { DayMinutes(today.minusDays(370L - it), if (it % 7 == 0) 30 else 0) },
        streak = Streak(current = 4, best = 9),
        clock = IntArray(24) { if (it == 21) 90 else 5 },
        peakHour = 21,
        monthOverMonth = MonthOverMonth(YearMonth.of(2026, 12), 600, 300, 40, 25, "Alice", "Bob"),
        tempo = Tempo(118f, 110f, 0.6f, mapOf(TempoBand.SLOW to 0.2f, TempoBand.MEDIUM to 0.5f, TempoBand.FAST to 0.3f)),
        firsts = listOf(FirstListen(first, today.minusDays(3), 4)),
        weekMinutes = 185,
    )

    private fun render(insights: Insights?, onPlay: (List<Song>, Int) -> Unit = { _, _ -> }) {
        rule.setCalm {
            StatsScreen(
                StatsState(tab = StatsTab.INSIGHTS, allTimePlays = 3, insights = insights),
                StatsActions(onPlaySong = onPlay),
            )
        }
    }

    private fun scrollTo(text: String) {
        rule.onNodeWithTag(LISTENING_LIST_TAG).performScrollToNode(hasText(text))
    }

    @Test
    fun serie_semaine_et_graphiques_sont_decrits() {
        render(insights)
        rule.onNodeWithContentDescription(str(R.string.stats_insights_week_description, "3 h 05")).assertIsDisplayed()
        rule.onNodeWithContentDescription(
            org.robolectric.RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.stats_insights_streak_description, 4, 4, 9),
        ).assertIsDisplayed()
        scrollTo(str(R.string.stats_insights_clock_title))
        rule.onNodeWithContentDescription(
            str(R.string.stats_insights_clock_description, 21, "1 h 30", str(R.string.stats_insights_daypart_evening)),
        ).assertIsDisplayed()
    }

    @Test
    fun mois_contre_mois_et_tempo_sont_decrits() {
        render(insights)
        val res = org.robolectric.RuntimeEnvironment.getApplication().resources
        val locale = fr.synxio.player.core.util.AppLocale.current()
        val dec = java.time.Month.DECEMBER.getDisplayName(java.time.format.TextStyle.FULL, locale)
        val nov = java.time.Month.NOVEMBER.getDisplayName(java.time.format.TextStyle.FULL, locale)
        val songs = { n: Int -> res.getQuantityString(R.plurals.common_songs_count, n, n) }
        // 600 min (10 h 00) contre 300 min (5 h 00) : +5 h 00 par rapport à novembre.
        val month = str(R.string.stats_insights_month_summary_artist, dec, "10 h 00", songs(40), "Alice") + ". " +
            str(R.string.stats_insights_month_summary_artist, nov, "5 h 00", songs(25), "Bob") + ". " +
            str(R.string.stats_insights_month_more, "5 h 00", nov)
        scrollTo(str(R.string.stats_insights_month_title))
        rule.onNodeWithContentDescription(month).assertIsDisplayed()
        // 118 BPM contre 110 : plus rapide de 8 ; énergie 60 % ; lent 20, moyen 50, rapide 30.
        val headline = str(
            R.string.stats_insights_tempo_headline_compared, 118, str(R.string.stats_insights_tempo_faster, 8),
        )
        val bands = "${str(R.string.enum_tempoband_slow)} 20 %, ${str(R.string.enum_tempoband_medium)} 50 %, ${str(R.string.enum_tempoband_fast)} 30 %"
        scrollTo(str(R.string.stats_insights_tempo_title))
        rule.onNodeWithContentDescription(str(R.string.stats_insights_tempo_description, headline, 60, bands)).assertIsDisplayed()
    }

    @Test
    fun heatmap_tempo_et_premieres_fois_sont_presents() {
        var played: Pair<List<Song>, Int>? = null
        render(insights) { list, i -> played = list to i }
        scrollTo(str(R.string.stats_insights_heatmap_title))
        rule.onNodeWithText(str(R.string.stats_insights_heatmap_title)).assertIsDisplayed()
        scrollTo(str(R.string.stats_insights_tempo_title))
        rule.onNodeWithText(str(R.string.stats_insights_tempo_title)).assertIsDisplayed()
        scrollTo("Découverte")
        rule.onNodeWithText("Découverte").performClick()
        assertEquals(listOf(first) to 0, played)
    }

    @Test
    fun sans_analyse_le_tempo_oriente_vers_les_reglages() {
        render(insights.copy(tempo = null))
        scrollTo(str(R.string.stats_insights_tempo_no_analysis))
        rule.onNodeWithText(str(R.string.stats_insights_tempo_no_analysis)).assertIsDisplayed()
    }

    @Test
    fun rien_a_raconter_montre_l_etat_vide() {
        render(insights.copy(heatmap = emptyList(), streak = Streak(0, 0), peakHour = null, firsts = emptyList()))
        rule.onNodeWithText(str(R.string.stats_insights_empty_title)).assertIsDisplayed()
    }

    @Test
    fun premier_calcul_en_cours_n_affiche_pas_de_faux_vide() {
        render(null)
        rule.onNodeWithText(str(R.string.stats_insights_empty_title)).assertDoesNotExist()
    }
}
