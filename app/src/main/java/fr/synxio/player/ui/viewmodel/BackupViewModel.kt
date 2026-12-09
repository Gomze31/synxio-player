package fr.synxio.player.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.synxio.player.R
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.plural
import fr.synxio.player.data.model.raw
import fr.synxio.player.data.model.res
import fr.synxio.player.data.repo.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel pour gérer la sauvegarde et la restauration des données.
 */
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository
) : ViewModel() {

    /**
     * État de l'opération en cours.
     */
    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState.asStateFlow()

    /**
     * Informations sur le fichier de sauvegarde sélectionné.
     */
    private val _backupInfo = MutableStateFlow<BackupRepository.BackupInfo?>(null)
    val backupInfo: StateFlow<BackupRepository.BackupInfo?> = _backupInfo.asStateFlow()

    /**
     * Exporte les données vers un fichier.
     */
    fun exportData(uri: Uri) = viewModelScope.launch {
        _backupState.value = BackupState.Exporting
        val result = backupRepository.exportToFile(uri)
        _backupState.value = if (result.isSuccess) {
            BackupState.ExportSuccess(res(R.string.tools_backup_export_done))
        } else {
            BackupState.ExportFailed(result.exceptionOrNull().asUiText())
        }
    }

    /** Message de l'exception s'il existe, sinon « erreur inconnue » dans la langue de l'app. */
    private fun Throwable?.asUiText(): UiText =
        this?.message?.raw() ?: res(R.string.tools_error_unknown)

    /**
     * Importe les données depuis un fichier.
     */
    fun importData(uri: Uri) = viewModelScope.launch {
        // L'aperçu du fichier a servi à confirmer : on le ferme dès que l'import démarre.
        _backupInfo.value = null
        _backupState.value = BackupState.Importing
        val result = backupRepository.importFromFile(uri)
        _backupState.value = if (result.isSuccess) {
            BackupState.ImportSuccess(res(R.string.tools_backup_import_done))
        } else {
            BackupState.ImportFailed(result.exceptionOrNull().asUiText())
        }
    }

    /**
     * Vérifie si un fichier est un fichier de sauvegarde valide.
     */
    fun checkBackupFile(uri: Uri) = viewModelScope.launch {
        _backupState.value = BackupState.Checking
        val result = backupRepository.isValidBackupFile(uri)
        _backupState.value = if (result) {
            // Récupérer les infos du fichier
            val infoResult = backupRepository.getBackupInfo(uri)
            if (infoResult.isSuccess) {
                _backupInfo.value = infoResult.getOrNull()
                BackupState.ValidFile
            } else {
                BackupState.InvalidFile(res(R.string.tools_backup_file_invalid))
            }
        } else {
            BackupState.InvalidFile(res(R.string.tools_backup_file_not_synxio))
        }
    }

    /**
     * Efface toutes les données locales.
     */
    fun clearAllData() = viewModelScope.launch {
        _backupState.value = BackupState.Clearing
        val result = backupRepository.clearAllData()
        _backupState.value = if (result.isSuccess) {
            BackupState.ClearSuccess(res(R.string.tools_backup_clear_done))
        } else {
            BackupState.ClearFailed(result.exceptionOrNull().asUiText())
        }
    }

    /**
     * Réinitialise l'état.
     */
    fun resetState() {
        _backupState.value = BackupState.Idle
        _backupInfo.value = null
    }

    /**
     * Exporte une playlist vers un fichier M3U8.
     */
    fun exportPlaylistToM3u8(playlist: fr.synxio.player.data.model.Playlist, uri: Uri) =
        viewModelScope.launch {
            _backupState.value = BackupState.Exporting
            val result = backupRepository.exportPlaylistToM3u8(playlist, uri)
            _backupState.value = if (result.isSuccess) {
                BackupState.ExportSuccess(res(R.string.tools_backup_playlist_export_done))
            } else {
                BackupState.ExportFailed(result.exceptionOrNull().asUiText())
            }
        }

    /**
     * Importe un fichier M3U8 et crée une playlist avec les titres retrouvés.
     * Le message dit combien d'entrées manquaient : un import partiel ne doit pas
     * passer pour un import complet.
     */
    fun importM3u8File(uri: Uri, playlistName: String) = viewModelScope.launch {
        _backupState.value = BackupState.Importing
        val result = backupRepository.importM3u8File(uri, playlistName)
        _backupState.value = result.fold(
            onSuccess = { report ->
                val missing = report.total - report.found
                val songs = plural(R.plurals.common_songs_count, report.found)
                BackupState.ImportSuccess(
                    if (missing > 0) {
                        plural(R.plurals.tools_backup_m3u_imported_missing, missing, report.playlistName, songs, missing)
                    } else {
                        res(R.string.tools_backup_m3u_imported, report.playlistName, songs)
                    }
                )
            },
            onFailure = { BackupState.ImportFailed(it.asUiText()) },
        )
    }

    /**
     * Récupère le nom de fichier de sauvegarde par défaut.
     */
    fun getDefaultBackupFilename(): String = backupRepository.getDefaultBackupFilename()

    /**
     * État des opérations de sauvegarde.
     */
    sealed class BackupState {
        object Idle : BackupState()
        object Checking : BackupState()
        object Exporting : BackupState()
        object Importing : BackupState()
        object Clearing : BackupState()
        object ValidFile : BackupState()
        data class InvalidFile(val message: UiText) : BackupState()
        data class ExportSuccess(val message: UiText) : BackupState()
        data class ExportFailed(val message: UiText) : BackupState()
        data class ImportSuccess(val message: UiText) : BackupState()
        data class ImportFailed(val message: UiText) : BackupState()
        data class ClearSuccess(val message: UiText) : BackupState()
        data class ClearFailed(val message: UiText) : BackupState()
    }
}
