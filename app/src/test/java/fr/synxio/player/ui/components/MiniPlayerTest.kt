package fr.synxio.player.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.playback.PlayerUiState
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MiniPlayerTest {
    @get:Rule
    val rule = createComposeRule()

    private val song = Song(
        id = 1, title = "Aube", artist = "Les Pâles", artistId = 1, album = "Matin", albumId = 1,
        albumArtist = null, genre = null, durationMs = 200_000, track = 1, disc = 1, year = 2020,
        dateAddedSec = 0, dateModifiedSec = 0, sizeBytes = 0, mimeType = "audio/mpeg", path = "/a.mp3",
    )

    private fun state(playing: Boolean = false, hasNext: Boolean = true) =
        PlayerUiState(currentSong = song, isPlaying = playing, hasNext = hasNext, hasPrevious = true)

    private val position = MutableStateFlow(PlayerPosition(positionMs = 50_000, durationMs = 200_000))

    @Test
    fun affiche_titre_et_artiste() {
        rule.setCalm { MiniPlayer(state(), position, onExpand = {}, onPlayPause = {}, onNext = {}) }
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText("Les Pâles").assertIsDisplayed()
        rule.onNodeWithTag(MiniPlayerTags.ROOT).assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun sans_titre_courant_rien_n_est_affiche() {
        rule.setCalm { MiniPlayer(PlayerUiState(), position, onExpand = {}, onPlayPause = {}, onNext = {}) }
        rule.onNodeWithTag(MiniPlayerTags.ROOT).assertDoesNotExist()
    }

    @Test
    fun filet_de_progression_suit_la_position() {
        rule.setCalm { MiniPlayer(state(), position, onExpand = {}, onPlayPause = {}, onNext = {}) }
        val info = rule.onNodeWithTag(MiniPlayerTags.PROGRESS).fetchSemanticsNode()
            .config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(0.25f, info.current, 0.01f)
    }

    @Test
    fun toucher_la_barre_ouvre_le_lecteur() {
        var expanded = 0
        rule.setCalm { MiniPlayer(state(), position, onExpand = { expanded++ }, onPlayPause = {}, onNext = {}) }
        rule.onNodeWithText("Aube").performClick()
        assertEquals(1, expanded)
    }

    @Test
    fun bouton_lecture_bascule_et_change_de_libelle() {
        var toggled = 0
        var playing by mutableStateOf(false)
        rule.setCalm { MiniPlayer(state(playing), position, onExpand = {}, onPlayPause = { toggled++; playing = !playing }, onNext = {}) }
        rule.onNodeWithContentDescription(str(R.string.design_play)).performClick()
        assertEquals(1, toggled)
        rule.onNodeWithContentDescription(str(R.string.design_pause)).assertIsDisplayed()
    }

    @Test
    fun bouton_suivant_appelle_onNext_et_se_desactive_sans_suivant() {
        var next = 0
        rule.setCalm { MiniPlayer(state(), position, onExpand = {}, onPlayPause = {}, onNext = { next++ }) }
        rule.onNodeWithContentDescription(str(R.string.mini_player_next)).performClick()
        assertEquals(1, next)
    }

    @Test
    fun suivant_desactive_quand_il_n_y_en_a_pas() {
        rule.setCalm { MiniPlayer(state(hasNext = false), position, onExpand = {}, onPlayPause = {}, onNext = {}) }
        rule.onNodeWithContentDescription(str(R.string.mini_player_next)).assertIsNotEnabled()
    }

    @Test
    fun balayage_vers_la_gauche_passe_au_suivant() {
        var next = 0
        var previous = 0
        rule.setCalm {
            MiniPlayer(state(), position, onExpand = {}, onPlayPause = {}, onNext = { next++ }, onPrevious = { previous++ })
        }
        rule.onNodeWithTag(MiniPlayerTags.ROOT).performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(1, next)
        assertEquals(0, previous)
    }

    @Test
    fun balayage_vers_la_droite_revient_au_precedent() {
        var next = 0
        var previous = 0
        rule.setCalm {
            MiniPlayer(state(), position, onExpand = {}, onPlayPause = {}, onNext = { next++ }, onPrevious = { previous++ })
        }
        rule.onNodeWithTag(MiniPlayerTags.ROOT).performTouchInput { swipeRight() }
        rule.waitForIdle()
        assertEquals(0, next)
        assertEquals(1, previous)
    }

    @Test
    fun balayage_vers_le_haut_ouvre_le_lecteur() {
        var released = 0
        var expanded = 0
        // Animations réduites (setCalm) : le geste se replie sur onExpand.
        rule.setCalm {
            MiniPlayer(
                state(), position,
                onExpand = { expanded++ }, onPlayPause = {}, onNext = {},
                onExpandRelease = { released++ },
            )
        }
        rule.onNodeWithTag(MiniPlayerTags.ROOT).performTouchInput { swipe(Offset(centerX, bottom), Offset(centerX, bottom - 240.dp.toPx())) }
        rule.waitForIdle()
        assertTrue("le lecteur doit s'ouvrir", expanded + released >= 1)
    }
}
