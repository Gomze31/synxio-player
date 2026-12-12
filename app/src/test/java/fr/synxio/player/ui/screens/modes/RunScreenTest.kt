package fr.synxio.player.ui.screens.modes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.data.model.RunTarget
import fr.synxio.player.playback.RunMode
import fr.synxio.player.playback.RunState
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
class RunScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val running = RunState(active = true, cadence = 172f, stable = true, target = RunTarget(172f, locked = false))

    private fun render(state: RunScreenState, actions: RunActions = RunActions()) {
        rule.setCalm { RunContent(state, actions) }
    }

    @Test
    fun indications_selon_le_capteur() {
        assertEquals(R.string.player_run_hint_denied, runHint(granted = false, sensorMissing = false, cadence = 0, stable = false))
        assertEquals(R.string.player_run_hint_no_sensor, runHint(true, sensorMissing = true, cadence = 0, stable = false))
        assertEquals(R.string.player_run_hint_start, runHint(true, false, cadence = 0, stable = false))
        assertEquals(R.string.player_run_hint_stable, runHint(true, false, cadence = 170, stable = true))
        assertEquals(R.string.player_run_hint_settling, runHint(true, false, cadence = 170, stable = false))
        assertEquals(R.string.player_run_target_locked, runTargetNote(RunTarget(160f, locked = true), followAvailable = true))
        assertEquals(R.string.player_run_target_choose, runTargetNote(RunTarget.NONE, followAvailable = false))
        assertNull(runNextStatus(running.copy(nextTitle = "B")))
        assertEquals(R.string.player_run_next_pending, runNextStatus(RunState()))
        assertEquals(R.string.player_run_next_no_match, runNextStatus(running.copy(noMatch = true)))
    }

    @Test
    fun cadence_cible_et_reglages() {
        val calls = mutableListOf<String>()
        render(
            RunScreenState(run = running, currentTitle = "Aube", currentArtist = "Alice"),
            RunActions(onFollow = { calls += "follow" }, onLock = { calls += "lock=${it.toInt()}" }, onStop = { calls += "stop" }),
        )
        rule.onNodeWithContentDescription(str(R.string.player_run_cadence_spoken, 172)).assertIsDisplayed()
        rule.onNodeWithText("Aube").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(RunMode.FOLLOW.labelRes)).performScrollTo().performClick()
        rule.onNodeWithText("160").performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.player_run_stop)).performClick()
        assertEquals(listOf("follow", "lock=160", "stop"), calls)
    }

    @Test
    fun sans_titre_ni_autorisation() {
        var asked = 0
        render(RunScreenState(run = RunState(), granted = false), RunActions(onAskPermission = { asked++ }))
        rule.onNodeWithText(str(R.string.player_run_permission_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_run_now_empty)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_run_permission_allow)).performScrollTo().performClick()
        assertEquals(1, asked)
    }
}
