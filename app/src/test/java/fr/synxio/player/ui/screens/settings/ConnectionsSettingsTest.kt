package fr.synxio.player.ui.screens.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.buds.SpatialStatus
import fr.synxio.player.core.car.CarDevice
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.DiscordUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConnectionsSettingsTest {
    @get:Rule
    val rule = createComposeRule()

    private val spatial = SpatialStatus(supported = false, available = false, enabled = false, headTracking = false)

    private fun state(
        lastFm: Boolean = true,
        permitted: Boolean = true,
        bonded: List<CarDevice> = emptyList(),
        settings: Settings = Settings(),
    ) = ConnectionsSettingsState(
        settings = settings,
        lastFmAvailable = lastFm,
        discord = DiscordUiState(presenceAvailable = false),
        bluetoothPermitted = permitted,
        spatial = spatial,
        bonded = bonded,
    )

    private fun render(state: ConnectionsSettingsState, actions: ConnectionsSettingsActions = object : ConnectionsSettingsActions {}) {
        rule.setCalm { ConnectionsSettingsScreen(state, actions) }
    }

    @Test
    fun services_voiture_et_ecouteurs() {
        render(state())
        rule.onNodeWithText(str(R.string.settings_page_connections_title)).assertIsDisplayed()
        listOf(
            R.string.settings_lastfm_scrobble_title, R.string.listenbrainz_scrobble_title, R.string.listenbrainz_token_title,
            R.string.settings_discord_announce_title, R.string.settings_car_notify_title, R.string.settings_car_exit_title,
            R.string.settings_buds_auto_eq_title, R.string.settings_buds_spatial_title, R.string.settings_buds_anc_title,
        ).forEach { rule.onNodeWithText(str(it)).performScrollTo().assertIsDisplayed() }
        rule.onNodeWithText(str(R.string.settings_discord_presence_title)).assertDoesNotExist()
    }

    @Test
    fun last_fm_masque_sans_cle() {
        render(state(lastFm = false))
        rule.onNodeWithText(str(R.string.settings_lastfm_scrobble_title)).assertDoesNotExist()
    }

    @Test
    fun interrupteurs_transmis() {
        var announce: Boolean? = null
        var notify: Boolean? = null
        var budsEq: Boolean? = null
        render(state(), object : ConnectionsSettingsActions {
            override fun setDiscordEnabled(value: Boolean) { announce = value }
            override fun setCarNotify(value: Boolean) { notify = value }
            override fun setBudsAutoEq(value: Boolean) { budsEq = value }
        })
        rule.onNodeWithText(str(R.string.settings_discord_announce_title)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.settings_car_notify_title)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.settings_buds_auto_eq_title)).performScrollTo().performClick()
        assertEquals(true, announce)
        assertEquals(!Settings().carNotify, notify)
        assertEquals(!Settings().budsAutoEq, budsEq)
    }

    @Test
    fun voitures_appairees_a_cocher() {
        var picked: Pair<String, Boolean>? = null
        render(state(bonded = listOf(CarDevice("AA:BB", "Ma voiture"))), object : ConnectionsSettingsActions {
            override fun setCarChosen(address: String, chosen: Boolean) { picked = address to chosen }
        })
        rule.onNodeWithText("Ma voiture").performScrollTo().performClick()
        assertEquals("AA:BB" to true, picked)
    }

    @Test
    fun sans_permission_bluetooth_la_ligne_la_demande() {
        var asked = 0
        render(state(permitted = false), object : ConnectionsSettingsActions { override fun requestBluetooth() { asked++ } })
        rule.onNodeWithText(str(R.string.settings_car_permission_hint)).performScrollTo().performClick()
        assertEquals(1, asked)
    }

    @Test
    fun jeton_listenbrainz_saisi_dans_une_feuille() {
        var token: String? = null
        render(state(), object : ConnectionsSettingsActions { override fun setListenBrainzToken(value: String) { token = value } })
        rule.onNodeWithText(str(R.string.listenbrainz_token_title)).performScrollTo().performClick()
        rule.onNode(hasSetTextAction()).assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("  abc  ")
        rule.onNodeWithText(str(R.string.common_action_save)).performClick()
        assertEquals("abc", token)
    }
}
