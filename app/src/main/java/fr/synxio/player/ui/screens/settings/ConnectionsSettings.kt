package fr.synxio.player.ui.screens.settings

import androidx.compose.foundation.clickable
import fr.synxio.player.ui.design.LocalRowInset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import fr.synxio.player.R
import fr.synxio.player.buds.BudsConnectSource
import fr.synxio.player.buds.BudsState
import fr.synxio.player.buds.BudsTapAction
import fr.synxio.player.buds.SpatialStatus
import fr.synxio.player.core.car.CarDevice
import fr.synxio.player.core.car.CarPlaySource
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.repo.DiscordWebhookUrl
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.DiscordUiState

/** Page Connexions : Last.fm, ListenBrainz, Discord, voiture, Galaxy Buds. */
@Immutable
data class ConnectionsSettingsState(
    val settings: Settings,
    /** Clé Last.fm présente dans cette version : le scrobbling est proposé. */
    val lastFmAvailable: Boolean = false,
    val listenBrainzRejected: Boolean = false,
    val listenBrainzChecking: Boolean = false,
    val discord: DiscordUiState = DiscordUiState(),
    /** BLUETOOTH_CONNECT accordée (toujours vraie avant Android 12). */
    val bluetoothPermitted: Boolean = true,
    val car: CarDevice? = null,
    val bonded: List<CarDevice> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val buds: BudsState? = null,
    val spatial: SpatialStatus = SpatialStatus(supported = false, available = false, enabled = false, headTracking = false),
    val wearableInstalled: Boolean = false,
)

/** Actions de la page Connexions ; chacune ne fait rien par défaut. */
interface ConnectionsSettingsActions {
    fun onBack() {}
    fun setScrobbleEnabled(value: Boolean) {}
    fun setListenBrainzEnabled(value: Boolean) {}
    fun setListenBrainzToken(value: String) {}
    fun checkListenBrainzToken() {}
    fun openListenBrainzHelp() {}
    fun setDiscordPresence(value: Boolean) {}
    fun setDiscordEnabled(value: Boolean) {}
    fun setDiscordUrl(value: String) {}
    fun sendDiscordTest() {}
    fun requestBluetooth() {}
    fun refreshBonded() {}
    fun setCarChosen(address: String, chosen: Boolean) {}
    fun setCarNotify(value: Boolean) {}
    fun setCarAutoPlay(value: Boolean) {}
    fun setCarPlaySource(value: CarPlaySource) {}
    fun setCarPlaylistId(id: Long) {}
    fun setCarOpenDriveMode(value: Boolean) {}
    fun setCarExitWithCar(value: Boolean) {}
    fun setCarPauseOnDisconnect(value: Boolean) {}
    fun setBudsAutoEq(value: Boolean) {}
    fun setBudsDoubleTap(value: BudsTapAction) {}
    fun setBudsTripleTap(value: BudsTapAction) {}
    fun setBudsConnectSource(value: BudsConnectSource) {}
    fun setBudsBatteryAlert(value: Boolean) {}
    fun setSpatialAudio(value: Boolean) {}
    fun openWearable() {}
}

@Composable
fun ConnectionsSettingsScreen(state: ConnectionsSettingsState, actions: ConnectionsSettingsActions, modifier: Modifier = Modifier) {
    val s = state.settings
    val page = SettingsPage.CONNECTIONS
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        if (state.lastFmAvailable) {
            SettingsSection(page, "lastfm") {
                SwitchRow(
                    title = stringResource(R.string.settings_lastfm_scrobble_title),
                    subtitle = s.lastFmUsername.takeIf { it.isNotBlank() }
                        ?.let { stringResource(R.string.settings_lastfm_connected_as, it) }
                        ?: stringResource(R.string.settings_lastfm_connect_hint),
                    checked = s.scrobbleEnabled,
                    onCheckedChange = actions::setScrobbleEnabled,
                )
            }
        }

        SettingsSection(page, "listenbrainz") {
            ListenBrainzSettings(state, actions)
        }

        SettingsSection(page, "discord") {
            DiscordSettings(state.discord, actions)
        }

        SettingsSection(page, "cars") {
            CarsSettings(state, actions)
        }
        SettingsSection(page, "car-connect") {
            CarConnectSettings(state, actions)
        }
        SettingsSection(page, "car-disconnect") {
            SwitchRow(
                title = stringResource(R.string.settings_car_exit_title),
                subtitle = stringResource(R.string.settings_car_exit_subtitle),
                checked = s.carExitWithCar,
                onCheckedChange = actions::setCarExitWithCar,
            )
            SwitchRow(
                title = stringResource(R.string.settings_car_pause_title),
                subtitle = stringResource(R.string.settings_car_pause_subtitle),
                checked = s.carPauseOnDisconnect,
                onCheckedChange = actions::setCarPauseOnDisconnect,
            )
        }

        SettingsSection(page, "buds") {
            BudsSettings(state, actions)
        }
    }
}

/**
 * Scrobbling ListenBrainz : pas de connexion par mot de passe, l'utilisateur colle le jeton
 * personnel de sa page de réglages. Le jeton n'est jamais affiché en clair.
 */
@Composable
private fun ListenBrainzSettings(state: ConnectionsSettingsState, actions: ConnectionsSettingsActions) {
    val token = state.settings.listenBrainzToken
    var editing by remember { mutableStateOf(false) }
    SwitchRow(
        title = stringResource(R.string.listenbrainz_scrobble_title),
        subtitle = when {
            token.isBlank() -> stringResource(R.string.listenbrainz_scrobble_hint)
            state.listenBrainzRejected -> stringResource(R.string.listenbrainz_scrobble_rejected)
            else -> stringResource(R.string.listenbrainz_scrobble_ready)
        },
        checked = state.settings.listenBrainzEnabled,
        onCheckedChange = actions::setListenBrainzEnabled,
    )
    LinkRow(
        title = stringResource(R.string.listenbrainz_token_title),
        subtitle = stringResource(if (token.isBlank()) R.string.listenbrainz_token_missing else R.string.listenbrainz_token_saved),
        onClick = { editing = true },
    )
    if (token.isNotBlank()) {
        val checkTitle = stringResource(if (state.listenBrainzChecking) R.string.listenbrainz_check_running else R.string.listenbrainz_check_title)
        SettingRow(
            title = checkTitle,
            subtitle = stringResource(R.string.listenbrainz_check_subtitle),
            onClick = { if (!state.listenBrainzChecking) actions.checkListenBrainzToken() },
        )
    }
    Text(
        text = stringResource(R.string.listenbrainz_token_help),
        style = CalmTheme.type.caption,
        color = CalmTheme.colors.accent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = actions::openListenBrainzHelp)
            .padding(horizontal = LocalRowInset.current, vertical = Space.m),
    )

    if (editing) {
        val context = LocalContext.current
        ValueEntrySheet(
            title = stringResource(R.string.listenbrainz_token_title),
            help = stringResource(R.string.listenbrainz_token_dialog_help),
            label = stringResource(R.string.listenbrainz_token_label),
            warning = stringResource(R.string.listenbrainz_token_warning),
            initial = token,
            // Masqué comme un mot de passe : le jeton donne accès en écriture au compte.
            secret = true,
            onSave = {
                actions.setListenBrainzToken(it)
                editing = false
            },
            onDismiss = { editing = false },
            trailing = { setValue ->
                IconButton(onClick = {
                    val clip = runCatching {
                        (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager)
                            ?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                    }.getOrNull()
                    if (!clip.isNullOrBlank()) setValue(clip)
                }) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.listenbrainz_token_paste))
                }
            },
        )
    }
}

/** Discord : statut d'activité (saveur github), annonce par webhook et son test. */
@Composable
private fun DiscordSettings(discord: DiscordUiState, actions: ConnectionsSettingsActions) {
    var editing by remember { mutableStateOf(false) }
    // Statut d'activité (passerelle du client Discord) : absent de la saveur play.
    if (discord.presenceAvailable) {
        SwitchRow(
            title = stringResource(R.string.settings_discord_presence_title),
            subtitle = discord.presenceSubtitle,
            checked = discord.presenceEnabled,
            onCheckedChange = actions::setDiscordPresence,
        )
    }
    SwitchRow(
        title = stringResource(R.string.settings_discord_announce_title),
        subtitle = stringResource(R.string.settings_discord_announce_subtitle),
        checked = discord.enabled,
        onCheckedChange = actions::setDiscordEnabled,
    )
    val webhookTitle = stringResource(
        if (discord.webhookUrl.isBlank()) R.string.settings_discord_webhook_setup else R.string.settings_discord_webhook_ready,
    )
    SettingRow(
        title = webhookTitle,
        subtitle = if (discord.webhookUrl.isBlank()) stringResource(R.string.settings_discord_webhook_path) else discord.maskedUrl,
        onClick = { editing = true },
    )
    if (discord.webhookUrl.isNotBlank()) {
        val testTitle = stringResource(if (discord.testing) R.string.settings_discord_test_sending else R.string.settings_discord_test_title)
        SettingRow(
            title = testTitle,
            subtitle = stringResource(R.string.settings_discord_test_subtitle),
            onClick = actions::sendDiscordTest,
        )
    }

    if (editing) {
        ValueEntrySheet(
            title = stringResource(R.string.settings_discord_dialog_title),
            help = stringResource(R.string.settings_discord_dialog_help),
            label = stringResource(R.string.settings_discord_url_label),
            warning = stringResource(R.string.settings_discord_url_warning),
            initial = discord.webhookUrl,
            // Champ vide = suppression du webhook, donc accepté ; sinon l'URL doit être un
            // vrai webhook Discord, sans quoi on n'enregistre rien.
            isValid = { it.isBlank() || DiscordWebhookUrl.isValid(it) },
            errorText = stringResource(R.string.settings_discord_url_error),
            onSave = {
                actions.setDiscordUrl(it)
                editing = false
            },
            onDismiss = { editing = false },
        )
    }
}
