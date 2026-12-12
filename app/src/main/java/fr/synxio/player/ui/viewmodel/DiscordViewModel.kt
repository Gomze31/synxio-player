package fr.synxio.player.ui.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.data.discord.DiscordPresenceRepository
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.data.discord.PresenceStatus
import fr.synxio.player.data.repo.DiscordRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiscordUiState(
    val enabled: Boolean = false,
    val webhookUrl: String = "",
    val testing: Boolean = false,
    val message: String? = null,
    val presenceEnabled: Boolean = false,
    val presenceConfigured: Boolean = false,
    val presenceStatus: PresenceStatus = PresenceStatus.IDLE,
    /** Statut d'activité proposé dans cette saveur (absent en play ; le webhook reste). */
    val presenceAvailable: Boolean = StoreFeatures.DISCORD_RPC,
    /** Résout un id de ressource dans la langue de l'app ; fourni par le ViewModel. */
    private val strings: ((Int) -> String)? = null,
) {
    /** Ce que l'ecran doit dire de la liaison au client Discord, comme ressource. */
    @get:StringRes
    val presenceSubtitleRes: Int
        get() = when {
            !presenceConfigured -> R.string.discord_presence_not_configured
            !presenceEnabled -> R.string.discord_presence_hint
            else -> when (presenceStatus) {
                PresenceStatus.PUBLISHING -> R.string.discord_presence_publishing
                PresenceStatus.REFUSED -> R.string.discord_presence_refused
                PresenceStatus.UNREACHABLE -> R.string.discord_presence_unreachable
                PresenceStatus.NOT_CONFIGURED -> R.string.discord_presence_not_configured
                PresenceStatus.IDLE -> R.string.discord_presence_idle
            }
        }

    /** [presenceSubtitleRes] résolu ; vide si l'état n'a pas été créé par le ViewModel. */
    val presenceSubtitle: String
        get() = strings?.invoke(presenceSubtitleRes).orEmpty()

    val urlLooksValid: Boolean
        get() = webhookUrl.startsWith("https://discord.com/api/webhooks/") ||
            webhookUrl.startsWith("https://discordapp.com/api/webhooks/")

    /**
     * Affichage tronqué de l'URL.
     *
     * Le jeton en fin d'URL suffit à écrire dans le salon : l'afficher en entier dans
     * les réglages l'exposerait à toute personne regardant l'écran.
     */
    val maskedUrl: String
        get() = if (webhookUrl.length <= 40) webhookUrl
        else webhookUrl.take(37) + "…"
}

@HiltViewModel
class DiscordViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val discord: DiscordRepository,
    private val presence: DiscordPresenceRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    /** Lit la ressource dans la langue de l'app au moment de l'appel. */
    private fun string(@StringRes id: Int): String = AppLocale.localized(context).getString(id)

    private val _state = MutableStateFlow(DiscordUiState(strings = ::string))
    val state: StateFlow<DiscordUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val s = settings.settings.first()
            _state.value = _state.value.copy(
                enabled = s.discordEnabled,
                webhookUrl = s.discordWebhookUrl,
                presenceEnabled = s.discordPresenceEnabled,
                presenceConfigured = presence.isConfigured,
            )
        }
        viewModelScope.launch {
            presence.status.collect { _state.value = _state.value.copy(presenceStatus = it) }
        }
    }

    fun setPresenceEnabled(value: Boolean) {
        _state.value = _state.value.copy(presenceEnabled = value)
        viewModelScope.launch {
            settings.setDiscordPresenceEnabled(value)
            // Desactiver doit effacer le statut : le laisser affiche apres coup ferait
            // croire que Synxio joue encore.
            if (!value) presence.clear()
        }
    }

    fun setUrl(value: String) {
        _state.value = _state.value.copy(webhookUrl = value)
        viewModelScope.launch { settings.setDiscordWebhookUrl(value) }
    }

    fun setEnabled(value: Boolean) {
        // Activer sans URL valide donnerait un interrupteur sans effet : on le refuse
        // en expliquant, plutôt que de laisser croire que la publication fonctionne.
        if (value && !_state.value.urlLooksValid) {
            _state.value = _state.value.copy(
                message = string(R.string.discord_webhook_required)
            )
            return
        }
        _state.value = _state.value.copy(enabled = value)
        viewModelScope.launch { settings.setDiscordEnabled(value) }
    }

    fun sendTest() {
        val url = _state.value.webhookUrl
        if (!_state.value.urlLooksValid) {
            _state.value = _state.value.copy(message = string(R.string.discord_webhook_invalid))
            return
        }
        _state.value = _state.value.copy(testing = true)
        viewModelScope.launch {
            val result = discord.sendTest(url)
            _state.value = _state.value.copy(
                testing = false,
                message = string(
                    if (result.isSuccess) R.string.discord_test_sent else R.string.discord_test_refused,
                ),
            )
        }
    }

    fun consumeMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
