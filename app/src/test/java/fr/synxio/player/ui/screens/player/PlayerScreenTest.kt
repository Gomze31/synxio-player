package fr.synxio.player.ui.screens.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.bookChapters
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.data.model.LyricLine
import fr.synxio.player.data.model.Lyrics
import fr.synxio.player.data.model.RepeatMode
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.LyricsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Téléphone courant : la pochette (ou le panneau) a la place de s'afficher sous l'en-tête. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class PlayerScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val queue = listOf(
        song(id = 1, title = "Premier", artist = "Alice", album = "Matin", durationMs = 225_000),
        song(id = 2, title = "Deuxième", artist = "Bob"),
        song(id = 3, title = "Troisième", artist = "Carol"),
    )
    @Test fun recherche_dans_la_file_conserve_la_position_originale() {
        var skipped = -1
        rule.setCalm { QueuePanel(PlayerState(queue = queue, queueIndex = 0), PlayerActions(onSkipTo = { skipped = it })) }
        rule.onNodeWithContentDescription(str(R.string.queue_search)).performClick()
        rule.onNodeWithContentDescription(str(R.string.queue_search)).performTextInput("carol troisieme")
        rule.onNodeWithText("Troisième").performClick()
        org.junit.Assert.assertEquals(2, skipped)
    }

    @Test fun lire_ensuite_depuis_la_recherche_deplace_sans_copier() {
        var moved = -1 to -1
        rule.setCalm {
            QueuePanel(PlayerState(queue = queue, queueIndex = 2),
                PlayerActions(onMoveInQueue = { from, target -> moved = from to target }))
        }
        rule.onNodeWithContentDescription(str(R.string.queue_search)).performClick()
        rule.onNodeWithContentDescription(str(R.string.queue_search)).performTextInput("matin")
        rule.onNodeWithContentDescription(str(R.string.queue_move_next_song, "Premier")).performClick()
        org.junit.Assert.assertEquals(0 to 2, moved)
    }

    private val playing = PlayerState(
        song = queue[0],
        isPlaying = false,
        hasNext = true,
        queue = queue,
        queueIndex = 0,
    )
    private val synced = LyricsUiState(
        songId = 1,
        lyrics = Lyrics(
            lines = listOf(LyricLine(1_000, "Première ligne"), LyricLine(9_000, "Ligne suivante")),
            synced = true,
            source = "test",
        ),
    )

    private fun render(
        state: PlayerState,
        actions: PlayerActions = PlayerActions(),
        position: PlayerPosition = PlayerPosition(positionMs = 83_000, durationMs = 225_000),
    ) {
        rule.setCalm { PlayerScreen(state, actions, position = { position }) }
    }

    /** Écran avec l'état du panneau tenu comme dans la route. */
    private fun renderStateful(state: PlayerState) {
        rule.setCalm {
            var panel by remember { mutableStateOf(state.panel) }
            val current = state.copy(panel = panel)
            PlayerScreen(
                current,
                PlayerActions(onPanel = { panel = togglePanel(current.shown, it, current.wide) }),
                position = { PlayerPosition(positionMs = 0, durationMs = 225_000) },
            )
        }
    }

    @Test
    fun rien_en_lecture() {
        render(PlayerState())
        rule.onNodeWithText(str(R.string.player_nothing_playing)).assertIsDisplayed()
    }

    @Test
    fun titre_artiste_et_provenance() {
        render(playing)
        rule.onNodeWithText("Premier").assertIsDisplayed()
        rule.onNodeWithText("Alice").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_from, "Matin")).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_np_eyebrow_position, "1 / 3")).assertIsDisplayed()
    }

    @Test
    fun commandes_appellent_leurs_actions() {
        val calls = mutableListOf<String>()
        render(
            playing,
            PlayerActions(
                onPlayPause = { calls += "play" },
                onPrevious = { calls += "previous" },
                onNext = { calls += "next" },
                onShuffle = { calls += "shuffle" },
                onRepeat = { calls += "repeat" },
                onToggleFavorite = { calls += "favorite" },
                onCollapse = { calls += "collapse" },
                onSongMenu = { calls += "menu" },
                onMore = { calls += "more" },
                onOutput = { calls += "output" },
                onSleepTimer = { calls += "timer" },
            ),
        )
        rule.onNodeWithContentDescription(str(R.string.design_play)).performClick()
        rule.onNodeWithContentDescription(str(R.string.mini_player_previous)).performClick()
        rule.onNodeWithContentDescription(str(R.string.mini_player_next)).performClick()
        rule.onNodeWithContentDescription(str(R.string.player_shuffle_label)).performClick()
        rule.onNodeWithContentDescription(str(R.string.player_repeat_label)).performClick()
        rule.onNodeWithContentDescription(str(R.string.favorite_action_add)).performClick()
        rule.onNodeWithContentDescription(str(R.string.player_np_collapse)).performClick()
        rule.onNodeWithContentDescription(str(R.string.player_np_more_options)).performClick()
        rule.onNodeWithText(str(R.string.player_action_more)).performClick()
        rule.onNodeWithText(str(R.string.player_action_output)).performClick()
        rule.onNodeWithText(str(R.string.player_np_chip_timer)).performClick()
        assertEquals(
            listOf("play", "previous", "next", "shuffle", "repeat", "favorite", "collapse", "menu", "more", "output", "timer"),
            calls,
        )
    }

    @Test
    fun titre_ouvre_l_album_artiste_ouvre_l_artiste() {
        val calls = mutableListOf<String>()
        render(playing, PlayerActions(onOpenAlbum = { calls += "album" }, onOpenArtist = { calls += "artist" }))
        rule.onNodeWithText("Premier").performClick()
        rule.onNodeWithText("Alice").performClick()
        assertEquals(listOf("album", "artist"), calls)
    }

    @Test
    fun etats_annonces_pause_aleatoire_repetition_favori() {
        render(playing.copy(isPlaying = true, shuffle = true, repeatMode = RepeatMode.ONE, isFavorite = true))
        rule.onNodeWithContentDescription(str(R.string.design_pause)).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.player_shuffle_label))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, str(R.string.player_state_on_f)))
        rule.onNodeWithContentDescription(str(R.string.player_repeat_label))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, str(R.string.player_repeat_state_one)))
        rule.onNodeWithContentDescription(str(R.string.favorite_action_remove)).assertIsDisplayed()
    }

    @Test
    fun temps_ecoule_et_restant_formates() {
        render(playing)
        rule.onNodeWithTag(PlayerTags.ELAPSED).assertTextEquals("1:23")
        rule.onNodeWithTag(PlayerTags.REMAINING).assertTextEquals("−2:22")
        rule.onNodeWithTag(PlayerTags.SEEK)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, str(R.string.player_seek_state, "1:23", "3:45")))
    }

    @Test
    fun toucher_le_temps_restant_montre_la_duree() {
        render(playing)
        rule.onNodeWithTag(PlayerTags.REMAINING).performClick()
        rule.onNodeWithTag(PlayerTags.REMAINING).assertTextEquals("3:45")
    }

    @Test
    fun duree_de_la_bibliotheque_si_le_lecteur_ne_la_connait_pas() {
        render(playing, position = PlayerPosition(positionMs = 0, durationMs = 0))
        rule.onNodeWithTag(PlayerTags.REMAINING).assertTextEquals("−3:45")
    }

    @Test
    fun paroles_basculent_le_panneau() {
        renderStateful(playing.copy(lyrics = synced))
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertExists()
        rule.onNodeWithText(str(R.string.player_np_chip_lyrics)).performClick()
        rule.onNodeWithTag(PlayerTags.LYRICS).assertExists()
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertDoesNotExist()
        rule.onNodeWithText("Première ligne").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_np_chip_lyrics)).performClick()
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertExists()
        rule.onNodeWithTag(PlayerTags.LYRICS).assertDoesNotExist()
    }

    @Test
    fun file_bascule_le_panneau() {
        renderStateful(playing)
        rule.onNodeWithText(str(R.string.player_np_chip_queue_count, 2)).performClick()
        rule.onNodeWithTag(PlayerTags.QUEUE).assertExists()
        rule.onNodeWithText("Troisième").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_np_chip_queue_count, 2)).performClick()
        rule.onNodeWithTag(PlayerTags.QUEUE).assertDoesNotExist()
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertExists()
    }

    @Test
    fun ligne_de_paroles_deplace_la_lecture() {
        var seek = -1L
        render(playing.copy(panel = PlayerPanel.LYRICS, lyrics = synced), PlayerActions(onSeek = { seek = it }))
        rule.onNodeWithText("Ligne suivante").performClick()
        assertEquals(9_000L, seek)
    }

    @Test
    fun paroles_absentes_message_explicite() {
        render(playing.copy(panel = PlayerPanel.LYRICS, lyrics = LyricsUiState(songId = 1)))
        rule.onNodeWithText(str(R.string.player_lyrics_empty_default)).assertIsDisplayed()
    }

    @Test
    fun file_toucher_une_ligne_y_va_et_le_menu_la_retire() {
        var skipped = -1
        var removed = -1
        render(
            playing.copy(panel = PlayerPanel.QUEUE),
            PlayerActions(onSkipTo = { skipped = it }, onRemoveFromQueue = { removed = it }),
        )
        rule.onNodeWithText("Deuxième").performClick()
        assertEquals(1, skipped)
        rule.onNodeWithContentDescription(str(R.string.player_queue_item_options, "Troisième")).performClick()
        rule.onNodeWithText(str(R.string.player_queue_remove_item)).performClick()
        assertEquals(2, removed)
    }

    @Test
    fun file_vide_etat_vide() {
        render(playing.copy(queue = emptyList(), queueIndex = -1, panel = PlayerPanel.QUEUE))
        rule.onNodeWithText(str(R.string.player_queue_empty_title)).assertIsDisplayed()
    }

    @Test
    fun minuterie_active_montre_le_temps_restant() {
        render(playing.copy(sleepRemainingMs = 600_000))
        rule.onNodeWithText("10:00").assertIsDisplayed()
    }

    /** Livre audio et raison du Flow : le plus haut bloc de commandes possible. */
    private fun renderTall(fontScale: Float) {
        val files = queue.map { it.copy(isAudiobook = true) }
        val state = playing.copy(
            song = files[0],
            queue = files,
            book = PlayerBook(files, emptyMap(), bookChapters(files)),
            flowActive = true,
            flowReason = UiText.Raw("127 \u2192 129 BPM \u00B7 8A \u2192 9A, voisines \u00B7 \u00E9nergie +0,1"),
        )
        rule.setCalm {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                PlayerScreen(state, PlayerActions(), position = { PlayerPosition(positionMs = 10_000, durationMs = 180_000) })
            }
        }
    }

    private fun commandesAtteignables() {
        rule.onNodeWithContentDescription(str(R.string.design_play)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_action_more)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_np_chip_timer)).performScrollTo().assertIsDisplayed()
        // La pochette garde sa hauteur minimale au lieu de disparaître.
        rule.onNodeWithTag(PlayerTags.ARTWORK).performScrollTo()
        // Marges verticales de la pochette (2 × 16 dp) retirées.
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertHeightIsAtLeast(MinPanel - 32.dp)
    }

    @Test
    @Config(qualifiers = "w359dp-h640dp")
    fun petit_ecran_police_1_3_commandes_atteignables() {
        renderTall(1.3f)
        commandesAtteignables()
    }

    @Test
    @Config(qualifiers = "w359dp-h640dp")
    fun petit_ecran_police_2_commandes_atteignables() {
        renderTall(2f)
        commandesAtteignables()
    }

    @Test
    fun ecran_courant_rien_ne_defile() {
        render(playing)
        val scrollsVertically = SemanticsMatcher("défile verticalement") { node ->
            val range = node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)
            range != null && range.maxValue() > 0f
        }
        rule.onAllNodes(scrollsVertically).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w800dp-h600dp")
    fun deux_colonnes_le_volet_montre_les_paroles_et_les_onglets() {
        renderStateful(playing.copy(wide = true, lyrics = synced))
        rule.onNodeWithTag(PlayerTags.SIDE_PANE).assertExists()
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertExists()
        rule.onNodeWithText("Première ligne").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_split_tab_queue)).performClick()
        rule.onNodeWithTag(PlayerTags.QUEUE).assertExists()
        rule.onNodeWithTag(PlayerTags.LYRICS).assertDoesNotExist()
        // La pochette reste en scène à côté du volet.
        rule.onNodeWithTag(PlayerTags.ARTWORK).assertExists()
    }
}
