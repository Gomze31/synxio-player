package fr.synxio.player.ui.screens.listening

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import fr.synxio.player.R
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.AlbumStats
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.ArtistStats
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.StatsPeriod
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h1000dp")
@RunWith(RobolectricTestRunner::class)
class StatsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val songs = listOf(
        song(id = 1, title = "Aube", artist = "Alice"),
        song(id = 2, title = "Zénith", artist = "Bob"),
    )
    private val album = Album(id = 7, title = "Disque bleu", artist = "Yann", artistId = 1, year = 2001, songs = songs)
    private val artist = Artist(id = 1, name = "Zoé", albums = listOf(album))
    private val loaded = StatsState(
        period = StatsPeriod.ALL_TIME,
        allTimePlays = 40,
        periodPlays = 40,
        periodListenedMs = 3_600_000L * 3 + 5 * 60_000,
        librarySize = 120,
        artists = listOf(ArtistStats(artist, 12, 1_000)),
        albums = listOf(AlbumStats(album, 9)),
        genres = listOf("Rock" to 8, "Jazz" to 3),
        recentlyPlayed = songs,
        mostPlayed = listOf(song(id = 3, title = "Minuit", artist = "Carl"), song(id = 4, title = "Nuit", artist = "Dora")),
        weekday = mapOf("Lundi" to 4, "Mardi" to 0, "Mercredi" to 7),
        played = 30,
        unplayed = 90,
    )

    private fun render(state: StatsState, actions: StatsActions = StatsActions()) {
        rule.setCalm { StatsScreen(state, actions) }
    }

    private fun scrollTo(text: String) {
        rule.onNodeWithTag(LISTENING_LIST_TAG).performScrollToNode(hasText(text))
    }

    @Test
    fun etat_charge_montre_temps_podiums_et_titres() {
        render(loaded)
        rule.onNodeWithText(str(R.string.stats_title)).assertIsDisplayed()
        rule.onNodeWithContentDescription(
            str(R.string.stats_listening_time_description, "3 h 05", str(R.string.enum_statsperiod_all_time).lowercase()),
        ).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.stats_top_artists_title)).assertIsDisplayed()
        rule.onNodeWithText("Zoé").assertIsDisplayed()
        scrollTo(str(R.string.stats_most_played_title))
        rule.onNodeWithText(str(R.string.stats_most_played_title)).assertIsDisplayed()
    }

    @Test
    fun rien_d_ecoute_montre_l_etat_vide() {
        render(StatsState())
        rule.onNodeWithText(str(R.string.stats_empty_title)).assertIsDisplayed()
    }

    @Test
    fun periode_sans_ecoute_garde_les_puces_et_une_note() {
        render(StatsState(period = StatsPeriod.TODAY, allTimePlays = 40, periodPlays = 0))
        rule.onNodeWithText(str(R.string.stats_period_empty)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.enum_statsperiod_week)).assertIsDisplayed()
    }

    @Test
    fun graphiques_sont_decrits_pour_talkback() {
        render(loaded)
        rule.onNodeWithContentDescription(str(R.string.stats_genres_summary, "Rock, 8, Jazz, 3")).assertIsDisplayed()
        // Lundi 4, mardi 0, mercredi 7 : le jour le plus actif est le mercredi (index 2).
        scrollTo(str(R.string.stats_weekday_title))
        val day = { i: Int -> weekdayName(i, fr.synxio.player.core.util.AppLocale.current()) }
        val counts = listOf(4, 0, 7, 0, 0, 0, 0)
        rule.onNodeWithContentDescription(
            str(R.string.stats_weekday_summary_busiest, counts.indices.joinToString { "${day(it)} ${counts[it]}" }, day(2)),
        ).assertIsDisplayed()
        scrollTo(str(R.string.stats_coverage_title))
        rule.onNodeWithContentDescription(str(R.string.stats_coverage_description, 30, 120, 25, 90)).assertIsDisplayed()
    }

    @Test
    fun puces_podiums_titres_et_recap_relaient_les_gestes() {
        val calls = mutableListOf<String>()
        var played: Pair<List<Song>, Int>? = null
        val menus = mutableListOf<Long>()
        render(
            loaded,
            StatsActions(
                onBack = { calls += "back" },
                onTab = { calls += "tab:${it.name}" },
                onPeriod = { calls += "period:${it.name}" },
                onOpenArtist = { calls += "artist:$it" },
                onOpenAlbum = { calls += "album:$it" },
                onPlaySong = { list, i -> played = list to i },
                onSongMenu = { menus += it.id },
                onOpenRecap = { calls += "recap" },
            ),
        )
        rule.onNodeWithText(str(R.string.enum_statsperiod_week)).performClick()
        rule.onNodeWithText(str(R.string.stats_tab_insights)).performClick()
        rule.onNodeWithContentDescription(str(R.string.stats_recap_action)).performClick()
        rule.onNodeWithText("Zoé").performClick()
        rule.onNodeWithText("Disque bleu").performClick()
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        scrollTo(str(R.string.stats_recent_title))
        rule.onNodeWithText("Zénith").performClick()
        assertEquals(songs to 1, played)
        rule.onNodeWithText("Aube").performTouchInput { longClick() }
        assertEquals(listOf(1L), menus)
        assertEquals(
            listOf("period:WEEK", "tab:INSIGHTS", "recap", "artist:Zoé", "album:7", "back"),
            calls,
        )
    }
}
