package fr.synxio.player.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.text.format.Formatter
import androidx.compose.ui.platform.LocalContext
import fr.synxio.player.ui.design.SettingRow
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.prefs.DownloadAudioQuality
import fr.synxio.player.store.StoreFeatures

/** Page Confidentialité et données : sauvegarde, historique, mises à jour, caches, à propos. */
@Immutable
data class PrivacySettingsState(val versionName: String, val versionCode: Int, val cacheBytes: Long? = null, val downloadFolderBytes: Long? = null, val downloadAudioQuality: DownloadAudioQuality = DownloadAudioQuality.BEST)

/** Actions de la page Confidentialité et données ; chacune ne fait rien par défaut. */
interface PrivacySettingsActions {
    fun onBack() {}
    fun openBackup() {}
    fun openHistory() {}
    fun clearCaches() {}
    fun openPermissions() {}
    fun openDownloads() {}
    fun setDownloadAudioQuality(value: DownloadAudioQuality) {}
    fun exportPreferences() {}
    fun importPreferences() {}
    fun openAbout() {}
}

/**
 * [updates] : section des mises à jour fournie par la saveur (`StoreScreens.UpdateSettingsSection`),
 * vide dans la version Play.
 */
@Composable
fun PrivacySettingsScreen(
    state: PrivacySettingsState,
    actions: PrivacySettingsActions,
    modifier: Modifier = Modifier,
    updates: @Composable () -> Unit = {},
) {
    val page = SettingsPage.PRIVACY
    val context = LocalContext.current
    var confirmCache by remember { mutableStateOf(false) }
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        if (StoreFeatures.YTDLP_DOWNLOAD) SettingsSection(page, "downloads") {
            val qualities = DownloadAudioQuality.entries
            ChipsSetting(
                title = stringResource(R.string.settings_center_download_quality),
                subtitle = stringResource(R.string.settings_center_download_quality_note),
                options = listOf(stringResource(R.string.settings_center_quality_best), "192 kb/s", "128 kb/s"),
                selectedIndex = qualities.indexOf(state.downloadAudioQuality),
                onSelect = { actions.setDownloadAudioQuality(qualities[it]) },
            )
            state.downloadFolderBytes?.let { bytes ->
                SettingRow(title = stringResource(R.string.settings_center_download_size), subtitle = Formatter.formatFileSize(context, bytes))
            }
            LinkRow(title = stringResource(R.string.settings_center_download_open), onClick = actions::openDownloads)
        }
        SettingsSection(page, "backup") {
            LinkRow(title = stringResource(R.string.settings_center_export_prefs), subtitle = stringResource(R.string.settings_center_export_desc), onClick = actions::exportPreferences)
            LinkRow(title = stringResource(R.string.settings_center_import_prefs), subtitle = stringResource(R.string.settings_center_import_desc), onClick = actions::importPreferences)
            LinkRow(
                title = stringResource(R.string.settings_backup_title),
                subtitle = stringResource(R.string.settings_backup_subtitle),
                onClick = actions::openBackup,
            )
            LinkRow(
                title = stringResource(R.string.settings_history_title),
                subtitle = stringResource(R.string.settings_history_subtitle),
                onClick = actions::openHistory,
            )
        }

        if (showsSettingsSection(page, "updates")) updates()

        SettingsSection(page, "maintenance") {
            SettingRow(title = stringResource(R.string.settings_center_cache_size), subtitle = state.cacheBytes?.let { Formatter.formatFileSize(context, it) } ?: stringResource(R.string.settings_center_cache_unavailable))
            LinkRow(title = stringResource(R.string.settings_center_app_permissions), subtitle = stringResource(R.string.settings_center_app_permissions_desc), onClick = actions::openPermissions)
            LinkRow(
                title = stringResource(R.string.settings_caches_title),
                subtitle = stringResource(R.string.settings_caches_subtitle),
                onClick = { confirmCache = true },
            )
        }

        SettingsSection(page, "about") {
            LinkRow(
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_about_subtitle, state.versionName, state.versionCode),
                onClick = actions::openAbout,
            )
        }
    }
    if (confirmCache) {
        AlertDialog(
            onDismissRequest = { confirmCache = false },
            title = { Text(stringResource(R.string.settings_center_cache_clear_title)) },
            text = { Text(stringResource(R.string.settings_center_cache_clear_message)) },
            confirmButton = { TextButton(onClick = { confirmCache = false; actions.clearCaches() }) {
                Text(stringResource(R.string.settings_center_cache_confirm))
            } },
            dismissButton = { TextButton(onClick = { confirmCache = false }) {
                Text(stringResource(R.string.settings_center_cancel))
            } },
        )
    }}
