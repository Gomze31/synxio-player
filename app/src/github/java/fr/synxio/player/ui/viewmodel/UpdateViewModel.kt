package fr.synxio.player.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.repo.InvalidUpdate
import fr.synxio.player.data.repo.Release
import fr.synxio.player.data.repo.UpdateCheck
import fr.synxio.player.data.repo.UpdateRepository
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UpdateUiState(
    val checking: Boolean = false,
    val checked: Boolean = false,
    val available: Release? = null,
    val installedRelease: Release? = null,
    val downloading: Boolean = false,
    val verifying: Boolean = false,
    val progress: Float = 0f,
    val message: String? = null,
    val pendingIntent: Intent? = null,
    val needsPermission: Boolean = false,
    val visible: Boolean = false,
    val offer: Boolean = false,
    val ready: Boolean = false,
    val currentVersion: String = BuildConfig.VERSION_NAME,
) {
    val busy: Boolean get() = checking || downloading || verifying
}

@HiltViewModel
class UpdateViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val updates: UpdateRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(UpdateUiState())
    val state = _state.asStateFlow()
    val preferences = settings.settings
    val isConfigured: Boolean get() = updates.isConfigured
    private var job: Job? = null
    private var cached: File? = null

    private fun string(@StringRes id: Int) = AppLocale.localized(context).getString(id)

    init {
        viewModelScope.launch {
            val prefs = preferences.first()
            if (prefs.autoCheckUpdates && isConfigured && !_state.value.checked &&
                System.currentTimeMillis() - prefs.lastUpdateCheck >= 86_400_000L
            ) checkNow(automatic = true)
        }
    }

    fun open() {
        _state.update { it.copy(visible = true, offer = false) }
        if (!_state.value.checked && _state.value.available == null) checkNow()
    }

    fun close() = _state.update { it.copy(visible = false, offer = false) }

    fun checkNow(automatic: Boolean = false) {
        if (_state.value.busy) return
        _state.update { it.copy(checking = true, message = null) }
        viewModelScope.launch {
            val result = updates.check()
            _state.update { s ->
                when (result) {
                    is UpdateCheck.Available -> s.copy(
                        checking = false, checked = true, available = result.release,
                        installedRelease = null, offer = automatic && !s.visible,
                    )
                    is UpdateCheck.UpToDate -> s.copy(
                        checking = false, checked = true, installedRelease = result.latest, available = null,
                    )
                    is UpdateCheck.Failed -> s.copy(
                        checking = false, checked = !automatic || s.visible,
                        message = result.reason.takeIf { !automatic || s.visible },
                    )
                }
            }
            if (result !is UpdateCheck.Failed) settings.setLastUpdateCheck(System.currentTimeMillis())
        }
    }

    fun downloadAndInstall() {
        val release = _state.value.available ?: return
        if (_state.value.busy || _state.value.pendingIntent != null) return
        if (!updates.canInstall()) {
            _state.update { it.copy(needsPermission = true, pendingIntent = updates.installPermissionIntent()) }
            return
        }
        val existing = cached?.takeIf { it.isFile }
        _state.update {
            it.copy(downloading = existing == null, verifying = existing != null,
                progress = 0f, message = null, ready = false)
        }
        job = viewModelScope.launch {
            val apk = existing ?: updates.download(release) { fraction ->
                if (isActive) _state.update { if (isActive) it.copy(progress = fraction) else it }
            }.getOrElse { error ->
                if (isActive) fail(if (error is InvalidUpdate) R.string.update_invalid else R.string.update_network_error)
                return@launch
            }
            _state.update { it.copy(downloading = false, verifying = true) }
            if (!withContext(Dispatchers.IO) { updates.hasMatchingSignature(apk) }) {
                apk.delete()
                cached = null
                fail(R.string.update_signature_mismatch)
                return@launch
            }
            cached = apk
            val intent = runCatching { updates.installIntent(apk) }.getOrElse {
                fail(R.string.update_launcher_error)
                return@launch
            }
            _state.update { it.copy(verifying = false, ready = true, progress = 1f, pendingIntent = intent) }
        }
    }

    private fun fail(@StringRes id: Int) {
        _state.update { it.copy(downloading = false, verifying = false, progress = 0f, message = string(id)) }
    }

    fun cancel() {
        if (!_state.value.downloading) return
        job?.cancel()
        _state.update { it.copy(downloading = false, progress = 0f) }
    }

    fun intentLaunched() = _state.update { it.copy(pendingIntent = null, needsPermission = false) }

    fun permissionResult() {
        if (updates.canInstall()) downloadAndInstall() else fail(R.string.update_permission_needed)
    }

    fun launchFailed() = fail(R.string.update_launcher_error)

    fun setAutoCheck(value: Boolean) {
        viewModelScope.launch { settings.setAutoCheckUpdates(value) }
    }
}
