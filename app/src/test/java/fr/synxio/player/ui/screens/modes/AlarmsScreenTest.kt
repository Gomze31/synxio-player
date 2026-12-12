package fr.synxio.player.ui.screens.modes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.data.db.AlarmEntity
import fr.synxio.player.data.db.AlarmSource
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class AlarmsScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val mix = Playlist(id = 9, name = "Matin", createdAt = 0, updatedAt = 0, songs = emptyList())
    private val alarm = NEW_ALARM.copy(id = 3, hour = 7, minute = 30)

    private fun render(state: AlarmsState, actions: AlarmsActions = AlarmsActions()) {
        rule.setCalm { AlarmsScreen(state, actions) }
    }

    @Test
    fun brouillon_de_reveil() {
        val onPlaylist = NEW_ALARM.copy(source = AlarmSource.PLAYLIST.name)
        assertFalse(AlarmDraft.from(onPlaylist, emptyList()).canSave)
        val draft = AlarmDraft.from(onPlaylist, listOf(mix))
        assertEquals(9L, draft.playlistId)
        assertTrue(draft.canSave)
        val favorites = draft.copy(source = AlarmSource.FAVORITES, hour = 6, rampSeconds = 30).applyTo(alarm)
        assertNull(favorites.playlistId)
        assertEquals(AlarmSource.FAVORITES.name, favorites.source)
        assertEquals(6, favorites.hour)
        assertEquals(3L, favorites.id)
    }

    @Test
    fun vide_puis_nouveau_reveil_enregistre() {
        var saved: AlarmEntity? = null
        render(AlarmsState(), AlarmsActions(onSave = { saved = it }))
        rule.onNodeWithText(str(R.string.player_alarms_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_alarms_new)).performClick()
        rule.onNodeWithText(str(R.string.common_action_save)).performScrollTo().performClick()
        assertEquals(7, saved?.hour)
        assertEquals(0L, saved?.id)
    }

    @Test
    fun liste_avec_echeance_et_bascule() {
        var toggled: Boolean? = null
        render(
            AlarmsState(alarms = listOf(alarm), until = mapOf(3L to "dans 2 h")),
            AlarmsActions(onToggle = { _, on -> toggled = on }),
        )
        rule.onNodeWithText("07:30").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_alarms_rings, "dans 2 h")).assertIsDisplayed()
        rule.onNode(isToggleable()).performClick()
        assertEquals(false, toggled)
    }

    @Test
    fun ouvrir_puis_supprimer_ou_essayer() {
        val calls = mutableListOf<String>()
        render(
            AlarmsState(alarms = listOf(alarm)),
            AlarmsActions(onDelete = { calls += "delete-${it.id}" }, onTry = { calls += "try-${it.id}" }),
        )
        rule.onNodeWithText("07:30").performClick()
        rule.onNodeWithText(str(R.string.common_action_delete)).performScrollTo().performClick()
        rule.onNodeWithText("07:30").performClick()
        rule.onNodeWithText(str(R.string.player_alarms_try)).performScrollTo().performClick()
        assertEquals(listOf("delete-3", "try-3"), calls)
    }

    @Test
    fun reveils_approximatifs_signales() {
        var asked = 0
        render(AlarmsState(alarms = listOf(alarm), exactAllowed = false), AlarmsActions(onAllowExact = { asked++ }))
        rule.onNodeWithText(str(R.string.player_alarms_inexact_body)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_alarms_inexact_action)).performClick()
        assertEquals(1, asked)
    }
}
