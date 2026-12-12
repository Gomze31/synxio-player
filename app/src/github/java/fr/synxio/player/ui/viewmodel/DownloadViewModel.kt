package fr.synxio.player.ui.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.repo.DownloadError
import fr.synxio.player.data.repo.DownloadRepository
import fr.synxio.player.data.repo.ytdlp.YtDlpUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Téléchargement audio par yt-dlp et mise à jour de yt-dlp (saveur github seulement).
 *
 * Obtenu avec l'activité pour propriétaire (voir `StoreScreens`) : un téléchargement lancé
 * continue après la fermeture de l'écran. Les retours passent par [onMessage], la snackbar
 * globale de l'app.
 */
@HiltViewModel
class DownloadViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    private val _ytDlpVersion = MutableStateFlow<String?>(null)
    val ytDlpVersion: StateFlow<String?> = _ytDlpVersion.asStateFlow()

    private val _ytDlpOutdated = MutableStateFlow(false)
    val ytDlpOutdated: StateFlow<Boolean> = _ytDlpOutdated.asStateFlow()

    private val _isUpdatingYtDlp = MutableStateFlow(false)
    val isUpdatingYtDlp: StateFlow<Boolean> = _isUpdatingYtDlp.asStateFlow()

    /** Texte dans la langue de l'app (et non celle du système). */
    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocale.localized(appContext).getString(id, *args)

    fun refreshYtDlpVersion() = viewModelScope.launch {
        _ytDlpVersion.value = downloadRepository.ytDlpVersion()
    }

    /** Télécharge l'audio de [url] ; [onLibraryChanged] relit la bibliothèque après succès. */
    fun downloadYoutube(url: String, onMessage: (String) -> Unit, onLibraryChanged: () -> Unit) =
        viewModelScope.launch {
            _isDownloading.value = true
            onMessage(str(R.string.player_msg_download_starting))
            val result = try {
                downloadRepository.downloadAudio(url) { progress ->
                    _downloadProgress.value = progress
                }
            } finally {
                _isDownloading.value = false
            }
            result.onSuccess { message ->
                _ytDlpOutdated.value = false
                onMessage(message)
                onLibraryChanged()
            }.onFailure { error ->
                if (error is DownloadError.YtDlpOutdated) _ytDlpOutdated.value = true
                onMessage(str(R.string.player_msg_download_error, error.message.orEmpty()))
            }
        }

    fun updateYtDlp(onMessage: (String) -> Unit) = viewModelScope.launch {
        if (_isUpdatingYtDlp.value) return@launch
        _isUpdatingYtDlp.value = true
        val result = try {
            downloadRepository.updateYtDlp()
        } finally {
            _isUpdatingYtDlp.value = false
        }
        when (result) {
            is YtDlpUpdater.Result.Updated -> {
                _ytDlpOutdated.value = false
                onMessage(str(R.string.player_msg_ytdlp_updated, result.version))
            }
            YtDlpUpdater.Result.AlreadyUpToDate -> onMessage(str(R.string.player_msg_ytdlp_up_to_date))
            is YtDlpUpdater.Result.Rejected ->
                if (result.lost) {
                    onMessage(str(R.string.player_msg_ytdlp_rejected, result.reason))
                } else {
                    onMessage(str(R.string.player_msg_ytdlp_rejected_kept, result.reason))
                }
        }
        refreshYtDlpVersion()
    }
}
