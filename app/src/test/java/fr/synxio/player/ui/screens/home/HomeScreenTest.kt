package fr.synxio.player.ui.screens.home

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import fr.synxio.player.R
import fr.synxio.player.data.model.DailyMix
import fr.synxio.player.data.model.DailyMixKind
import fr.synxio.player.data.model.Insights
import fr.synxio.player.data.model.Memory
import fr.synxio.player.data.model.Streak
import fr.synxio.player.data.model.MonthOverMonth
import fr.synxio.player.data.model.Song
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val played = listOf(
        song(id = 1, title = "Lent matin", artist = "Alice"),
        song(id = 2, title = "Écouté deux", artist = "Bob"),
    )
    private val added = listOf(song(id = 3, title = "Nouveauté", artist = "Carol"))
    private val daily = DailyMix(key = "daily", kind = DailyMixKind.DAILY, songs = played)
    private val flow = DailyMix(key = "flow", kind = DailyMixKind.FLOW, songs = played, bpmStart = 90, bpmPeak = 120, bpmEnd = 100)
    private val insights = Insights(
        heatmap = emptyList(), streak = Streak(current = 4, best = 9), clock = IntArray(24), peakHour = null,
        monthOverMonth = MonthOverMonth(YearMonth.of(2026, 5), 0, 0, 0, 0, null, null),
        tempo = null, firsts = emptyList(), weekMinutes = 200,
    )
    private val loaded = HomeState(
        resume = played[0],
        recentlyPlayed = listOf(played[1]),
        recentlyAdded = added,
        mixes = listOf(daily),
        flow = flow,
        insights = insights,
    )

    private fun render(state: HomeState, actions: HomeActions = HomeActions()) {
        rule.setCalm { HomeScreen(state, actions) }
    }

    /** Les sections basses d'une liste paresseuse n'existent qu'une fois défilées jusqu'à elles. */
    private fun scrolled(text: String): SemanticsNodeInteraction {
        rule.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText(text))
        rule.waitForIdle()
        return rule.onNodeWithText(text)
    }

    @Test
    fun les_raccourcis_ouvrent_les_collections_sans_lancer_de_lecture() {
        val clicks = mutableListOf<String>()
        val album = fr.synxio.player.data.model.Album(25, "Atlas", "Bob", 35, 2025, played, null)
        render(HomeState(
            playlists = listOf(fr.synxio.player.data.model.Playlist(17, "Train", 0, 0, played)),
            artists = listOf(fr.synxio.player.data.model.Artist(35, "Alice", listOf(album))),
            albums = listOf(album),
        ), HomeActions(
            onOpenPlaylist = { clicks += "p$it" }, onOpenArtist = { clicks += it },
            onOpenAlbum = { clicks += "a$it" }, onPlay = { _, _ -> error("Lecture inattendue") },
        ))
        scrolled("Train").performClick()
        scrolled("Atlas").performClick()
        scrolled("Alice").performClick()
        assertEquals(listOf("p17", "a25", "Alice"), clicks)
    }

    @Test
    fun bibliotheque_vide_propose_de_rescanner() {
        var rescans = 0
        render(HomeState(isEmpty = true), HomeActions(onRescan = { rescans++ }))
        rule.onNodeWithText(str(R.string.home_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.home_action_rescan)).performClick()
        assertEquals(1, rescans)
    }

    @Test
    fun chargement_affiche_le_squelette() {
        render(HomeState(isLoading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun etat_charge_montre_toutes_les_sections() {
        render(loaded)
        listOf(
            R.string.home_resume_title, R.string.mix_flow_title, R.string.home_mixes_title,
            R.string.home_added_title, R.string.home_recent_title, R.string.home_week_title,
        ).forEach { scrolled(str(it)).assertIsDisplayed() }
    }

    @Test
    fun sections_sans_contenu_sont_absentes() {
        render(HomeState(resume = played[0]))
        listOf(
            R.string.home_flow_title, R.string.home_mixes_title, R.string.home_added_title,
            R.string.home_recent_title, R.string.home_week_title, R.string.home_book_title,
        ).forEach { rule.onNodeWithText(str(it)).assertDoesNotExist() }
    }

    @Test
    fun toucher_un_titre_ecoute_recemment_le_lance_dans_sa_liste() {
        val calls = mutableListOf<Pair<Song, List<Song>>>()
        render(loaded, HomeActions(onPlay = { s, q -> calls += s to q }))
        scrolled("Écouté deux").performClick()
        assertEquals(listOf(played[1] to listOf(played[1])), calls)
    }

    @Test
    fun toucher_un_ajout_recent_le_lance() {
        val calls = mutableListOf<Pair<Song, List<Song>>>()
        render(loaded, HomeActions(onPlay = { s, q -> calls += s to q }))
        scrolled("Nouveauté").performClick()
        assertEquals(listOf(added[0] to added), calls)
    }

    @Test
    fun reprendre_lance_ou_ouvre_le_lecteur() {
        val calls = mutableListOf<Pair<Song, List<Song>>>()
        var opened = 0
        render(loaded, HomeActions(onPlay = { s, q -> calls += s to q }, onOpenPlayer = { opened++ }))
        rule.onNodeWithText(str(R.string.home_action_resume)).performClick()
        assertEquals(listOf(played[0] to played), calls)
        assertEquals(0, opened)
    }

    @Test
    fun titre_en_cours_ouvre_le_lecteur_et_bascule_la_lecture() {
        var opened = 0
        var toggled = 0
        render(
            loaded.copy(currentSongId = 1, isPlaying = true),
            HomeActions(onOpenPlayer = { opened++ }, onTogglePlayPause = { toggled++ }),
        )
        rule.onNodeWithContentDescription(str(R.string.design_pause)).performClick()
        assertEquals(1, toggled)
        rule.onNodeWithTag(HOME_RESUME_TAG).performClick()
        assertEquals(1, opened)
    }

    @Test
    fun toucher_un_mix_le_lance() {
        val mixes = mutableListOf<DailyMix>()
        render(loaded, HomeActions(onPlayMix = { mixes += it }))
        // Le bandeau Flow repousse l'étagère sous le bord de la petite fenêtre de test : on passe
        // par l'action d'accessibilité du toucher, celle qu'utilise TalkBack.
        scrolled(str(R.string.mix_daily_title)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(daily), mixes)
    }

    @Test
    fun flow_texte_agrandi_conserve_le_tempo_et_la_commande() {
        val mixes = mutableListOf<DailyMix>()
        rule.setCalm {
            val density = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides
                    androidx.compose.ui.unit.Density(density.density, fontScale = 1.8f),
            ) {
                HomeScreen(HomeState(flow = flow), HomeActions(onPlayMix = { mixes += it }))
            }
        }
        val tempo = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.mix_flow_subtitle, flow.count, flow.count, flow.bpmStart, flow.bpmPeak, flow.bpmEnd)
        rule.onNodeWithText(tempo).assertIsDisplayed().performClick()
        assertEquals(listOf(flow), mixes)
    }

    @Test
    fun explorer_le_flow_ne_change_pas_la_file_avant_le_choix() {
        val calls = mutableListOf<Pair<Song, List<Song>>>()
        render(HomeState(flow = flow), HomeActions(
            onPlayMix = { error("Un aperçu ne doit pas démarrer la lecture") },
            onPlay = { song, queue -> calls += song to queue },
        ))
        rule.onNodeWithText(str(R.string.signature_explore_flow)).performClick()
        assertTrue(calls.isEmpty())
        rule.onNodeWithText(played[1].title).performClick()
        assertEquals(listOf(played[1] to played), calls)
    }

    @Test
    fun toucher_le_bandeau_flow_le_lance() {
        val mixes = mutableListOf<DailyMix>()
        render(loaded, HomeActions(onPlayMix = { mixes += it }))
        scrolled(str(R.string.mix_flow_title)).performClick()
        assertEquals(listOf(flow), mixes)
    }

    @Test
    fun souvenirs_se_lancent_et_se_sauvent_en_playlist() {
        val memory = Memory.FirstTimes(played)
        val played2 = mutableListOf<Memory>()
        val saved = mutableListOf<Memory>()
        render(
            loaded.copy(memories = listOf(memory)),
            HomeActions(onPlayMemory = { played2 += it }, onSaveMemory = { saved += it }),
        )
        scrolled(str(R.string.home_memories_title)).assertIsDisplayed()
        val card = rule.onNodeWithText(str(R.string.memory_firsttimes_title))
        card.performClick()
        card.performTouchInput { longClick() }
        assertEquals(listOf(memory), played2)
        assertEquals(listOf(memory), saved)
    }

    @Test
    fun souvenirs_absents_quand_vides() {
        render(loaded)
        rule.onNodeWithText(str(R.string.home_memories_title)).assertDoesNotExist()
    }

    @Test
    fun carte_course_seulement_si_demandee() {
        render(loaded)
        rule.onNodeWithText(str(R.string.home_run_title)).assertDoesNotExist()
    }

    @Test
    fun carte_course_ouvre_la_course() {
        var runs = 0
        render(loaded.copy(showRun = true), HomeActions(onOpenRun = { runs++ }))
        scrolled(str(R.string.home_run_title)).performClick()
        assertEquals(1, runs)
    }

    @Test
    fun decrire_une_playlist_est_propose() {
        var described = 0
        render(loaded, HomeActions(onDescribePlaylist = { described++ }))
        scrolled(str(R.string.home_describe_title)).performClick()
        assertEquals(1, described)
    }

    @Test
    fun carte_semaine_resume_la_serie_et_ouvre_les_stats() {
        var stats = 0
        render(loaded, HomeActions(onOpenStats = { stats++ }))
        scrolled(str(R.string.home_week_title)).performClick()
        assertEquals(1, stats)
        val streak = RuntimeEnvironment.getApplication().resources.getQuantityString(R.plurals.home_insights_streak, 4, 4)
        rule.onNodeWithText(streak, substring = true).assertExists()
    }

    @Test
    fun tout_voir_des_ajouts_ouvre_les_recents() {
        var seen = 0
        render(loaded, HomeActions(onSeeRecents = { seen++ }))
        scrolled(str(R.string.design_see_all)).performClick()
        assertEquals(1, seen)
    }

    @Test
    fun engrenage_ouvre_les_reglages() {
        var settings = 0
        render(loaded, HomeActions(onOpenSettings = { settings++ }))
        rule.onNodeWithContentDescription(str(R.string.nav_settings)).performClick()
        assertTrue(settings == 1)
    }

    @Test
    fun livre_audio_reprend_et_ouvre() {
        val chapters = listOf(song(id = 10, title = "Chap 1"))
        val progress = fr.synxio.player.data.model.BookProgress(
            chapterIndex = 0, chapterCount = 1, chapterSongId = 10, chapterPositionMs = 1_000,
            elapsedMs = 1_000, totalMs = 100_000, finished = false,
        )
        val book = HomeBook("/livres/Dune", "Dune", progress, chapters, isPlaying = false)
        val resumed = mutableListOf<HomeBook>()
        val opened = mutableListOf<String>()
        render(
            loaded.copy(book = book),
            HomeActions(onResumeBook = { resumed += it }, onOpenBook = { opened += it }),
        )
        scrolled("Dune").performClick()
        assertEquals(listOf("/livres/Dune"), opened)
        rule.onNodeWithTag(HOME_BOOK_PLAY_TAG).performClick()
        assertEquals(listOf(book), resumed)
    }
}
