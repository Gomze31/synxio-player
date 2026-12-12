package fr.synxio.player.ui.screens.modes

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import fr.synxio.player.R
import fr.synxio.player.playback.PartyControls
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Config(qualifiers = "w400dp-h2000dp")
@RunWith(RobolectricTestRunner::class)
class PartyScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val live = PartyState(enabled = true, url = "http://192.168.1.2:8080", qr = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).asImageBitmap(), guests = 2)

    private fun render(state: PartyState, actions: PartyActions = PartyActions()) {
        rule.setCalm { PartyScreen(state, actions) }
    }

    @Test
    fun phases_du_serveur() {
        assertEquals(PartyPhase.Off, partyPhase(enabled = false, url = "u", hasQr = true))
        assertEquals(PartyPhase.Starting, partyPhase(enabled = true, url = null, hasQr = false))
        assertEquals(PartyPhase.Live, partyPhase(enabled = true, url = "u", hasQr = true))
    }

    @Test
    fun eteinte_puis_allumer() {
        var toggled = 0
        render(PartyState(), PartyActions(onToggle = { toggled++ }))
        rule.onNodeWithText(str(R.string.player_party_off_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_party_enable)).performClick()
        assertEquals(1, toggled)
    }

    @Test
    fun en_ligne_lien_et_qr() {
        val calls = mutableListOf<String>()
        render(live, PartyActions(onCopy = { calls += "copy" }, onOpen = { calls += "open" }))
        rule.onNodeWithContentDescription(str(R.string.player_party_qr_description)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("http://192.168.1.2:8080").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_party_copy_link)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.player_party_link_copied)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.player_action_open)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.party_guests_connected, 2)).performScrollTo().assertIsDisplayed()
        assertEquals(listOf("copy", "open"), calls)
    }

    @Test
    fun verrou_du_jukebox() {
        var controls = PartyControls()
        render(live, PartyActions(onControls = { controls = it(controls) }))
        rule.onNodeWithText(str(R.string.party_lock_title)).performScrollTo().performClick()
        assertTrue(controls.locked)
    }

    @Test
    fun jukebox_verrouille_grise_les_invites() {
        render(live.copy(controls = PartyControls(locked = true)))
        rule.onNodeWithText(str(R.string.party_guests_add_title)).performScrollTo().assertIsNotEnabled()
    }
}
