package fr.synxio.player.ui.screens.modes

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class DriveModeScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val current = song(1, "Aube", artist = "Alice")
    private val next = song(2, "Suivant", artist = "Bob")
    private val playing = DriveState(song = current, isPlaying = false, upNext = listOf(IndexedValue(5, next)))

    private fun render(state: DriveState, actions: DriveActions = DriveActions()) {
        rule.setCalm { DriveModeContent(state, actions) }
    }

    @Test
    fun glissement_horizontal() {
        assertEquals(DriveSwipe.PREVIOUS, driveSwipe(120f, 80f))
        assertEquals(DriveSwipe.NEXT, driveSwipe(-90f, 80f))
        assertNull(driveSwipe(40f, 80f))
    }

    @Test
    fun sans_titre_un_etat_vide_et_la_sortie() {
        var exited = 0
        render(DriveState(song = null), DriveActions(onExit = { exited++ }))
        rule.onNodeWithText(str(R.string.player_drive_empty_title)).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.player_drive_exit)).performClick()
        assertEquals(1, exited)
    }

    @Test
    fun commandes_geantes() {
        render(playing)
        rule.onNodeWithText("Aube").assertIsDisplayed()
        listOf(
            R.string.player_drive_exit, R.string.mini_player_previous, R.string.mini_player_next,
            R.string.design_play, R.string.favorite_action_add, R.string.player_shuffle_enable, R.string.player_drive_assistant,
        ).forEach { id ->
            rule.onNodeWithContentDescription(str(id)).assertWidthIsAtLeast(64.dp).assertHeightIsAtLeast(64.dp)
        }
    }

    @Test
    fun chaque_commande_appelle_son_action() {
        val calls = mutableListOf<String>()
        render(
            playing,
            DriveActions(
                onPrevious = { calls += "prev" },
                onNext = { calls += "next" },
                onTogglePlay = { calls += "play" },
                onFavorite = { calls += "fav" },
                onShuffle = { calls += "shuffle" },
                onSkipTo = { calls += "skip=$it" },
            ),
        )
        rule.onNodeWithContentDescription(str(R.string.mini_player_previous)).performClick()
        rule.onNodeWithContentDescription(str(R.string.design_play)).performClick()
        rule.onNodeWithContentDescription(str(R.string.mini_player_next)).performClick()
        rule.onNodeWithContentDescription(str(R.string.favorite_action_add)).performScrollTo().performClick()
        rule.onNodeWithContentDescription(str(R.string.player_shuffle_enable)).performScrollTo().performClick()
        rule.onNodeWithText("Suivant").performScrollTo().performClick()
        assertEquals(listOf("prev", "play", "next", "fav", "shuffle", "skip=5"), calls)
    }
}
