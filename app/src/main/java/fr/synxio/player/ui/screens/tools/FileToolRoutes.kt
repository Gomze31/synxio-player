package fr.synxio.player.ui.screens.tools

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.res
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.BackupViewModel.BackupState
import fr.synxio.player.ui.viewmodel.BackupViewModel
import fr.synxio.player.ui.viewmodel.DiagnosticsViewModel
import fr.synxio.player.ui.viewmodel.TagEditorViewModel

/*
 * Routes des outils qui touchent aux fichiers : éditeur de tags, sauvegarde, à propos
 * (diagnostic). Les ViewModels gardent leur logique ; les messages vont à la barre de l'app.
 */

/** Éditeur de tags : le consentement Android 11+ relance l'écriture ; l'écran se ferme une fois enregistré. */
@Composable
fun TagEditorRoute(songId: Long, onBack: () -> Unit, onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: TagEditorViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ratings by viewModel.ratings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(songId) { viewModel.load(songId) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onConsentResult(result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(state.consentRequest) {
        state.consentRequest?.let { consent.launch(IntentSenderRequest.Builder(it).build()) }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            viewModel.consumeMessage()
            onMessage(it.resolve(context))
        }
    }
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    TagEditorScreen(
        state = state,
        rating = state.song?.id?.let { ratings[it] } ?: 0,
        actions = TagEditorActions(
            onBack = onBack,
            onEdit = viewModel::update,
            onRate = viewModel::rate,
            onSave = viewModel::save,
            onSearchOnline = { viewModel.searchOnline() },
            onRefine = { viewModel.searchOnline(it) },
            onApplyMatch = viewModel::applyMatch,
            onDismissMatches = viewModel::dismissMatches,
        ),
        modifier = modifier,
    )
}

/** À propos : liens ouverts dans le navigateur ; export du diagnostic par la feuille de partage. */
@Composable
fun AboutRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val diagnostics: DiagnosticsViewModel = hiltViewModel()
    val summary by diagnostics.summary.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val exportTitle = stringResource(R.string.onboarding_about_export_title)
    LaunchedEffect(exportTitle) {
        diagnostics.shareIntents.collect { intent ->
            runCatching { context.startActivity(Intent.createChooser(intent, exportTitle)) }
                .onFailure { diagnostics.reportShareFailure(it) }
        }
    }
    AboutScreen(
        state = AboutState(
            versionName = BuildConfig.VERSION_NAME,
            repo = BuildConfig.UPDATE_REPO,
            selfUpdate = StoreFeatures.SELF_UPDATE,
            logBytes = summary.logBytes,
            crashCount = summary.crashCount,
        ),
        actions = AboutActions(
            onBack = onBack,
            onOpenUrl = { runCatching { uriHandler.openUri(it) } },
            onExportDiagnostic = diagnostics::export,
            onClearDiagnostic = diagnostics::clear,
        ),
        modifier = modifier,
    )
}

/** Issue d'une opération de sauvegarde à annoncer, ou null tant qu'elle n'est pas finie. */
private fun BackupState.outcome(): UiText? = when (this) {
    is BackupState.ExportSuccess -> message
    is BackupState.ExportFailed -> res(R.string.tools_backup_export_failed, message)
    is BackupState.ImportSuccess -> message
    is BackupState.ImportFailed -> res(R.string.tools_backup_import_failed, message)
    is BackupState.InvalidFile -> message
    is BackupState.ClearSuccess -> message
    is BackupState.ClearFailed -> res(R.string.tools_backup_clear_failed, message)
    else -> null
}

/** Sauvegarde : sélecteurs de documents système, puis aperçu ou nommage avant d'importer. */
@Composable
fun BackupRoute(viewModel: AppViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val backup: BackupViewModel = hiltViewModel()
    val sync = androidx.compose.runtime.remember { mutableStateOf(false) }
    if (sync.value) SyncSheet(viewModel) { sync.value = false }
    val context = LocalContext.current
    val state by backup.backupState.collectAsStateWithLifecycle()
    val info by backup.backupInfo.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val busy = state is BackupState.Checking || state is BackupState.Exporting ||
        state is BackupState.Importing || state is BackupState.Clearing
    // Identifiant sauvegardé : l'activité peut être recréée pendant que le sélecteur est ouvert.
    var playlistToExportId by rememberSaveable { mutableStateOf<Long?>(null) }
    var m3uUri by remember { mutableStateOf<Uri?>(null) }
    var m3uName by rememberSaveable { mutableStateOf("") }

    val exportAll = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(backup::exportData)
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(backup::checkBackupFile)
    }
    val exportM3u = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val playlist = playlists.firstOrNull { it.id == playlistToExportId }
        if (uri != null && playlist != null) backup.exportPlaylistToM3u8(playlist, uri)
        playlistToExportId = null
    }
    val defaultName = stringResource(R.string.tools_backup_imported_playlist_default)
    val importM3u = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Nom proposé = nom du fichier sans extension ; modifiable avant l'import.
            val displayName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            }.getOrNull() ?: uri.lastPathSegment.orEmpty().substringAfterLast('/')
            m3uName = displayName.substringBeforeLast('.').ifBlank { defaultName }
            m3uUri = uri
        }
    }
    LaunchedEffect(state) {
        state.outcome()?.let {
            viewModel.showMessage(it.resolve(context))
            backup.resetState()
        }
    }
    BackupScreen(
        state = BackupScreenState(
            playlists = playlists,
            busy = busy,
            info = info,
            m3uName = m3uName.takeIf { m3uUri != null },
        ),
        actions = BackupActions(
            onSync = { sync.value = true },
            onBack = onBack,
            onExportAll = { exportAll.launch(backup.getDefaultBackupFilename()) },
            onExportPlaylist = { playlist ->
                playlistToExportId = playlist.id
                exportM3u.launch("${safeFileName(playlist.name)}.m3u8")
            },
            onImportPlaylist = {
                importM3u.launch(arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/vnd.apple.mpegurl", "*/*"))
            },
            onPickRestore = { restore.launch(arrayOf("application/json")) },
            onClear = backup::clearAllData,
            onConfirmRestore = backup::importData,
            onDismissRestore = backup::resetState,
            onConfirmM3u = { name ->
                m3uUri?.let { backup.importM3u8File(it, name) }
                m3uUri = null
            },
            onDismissM3u = { m3uUri = null },
        ),
        modifier = modifier,
    )
}
