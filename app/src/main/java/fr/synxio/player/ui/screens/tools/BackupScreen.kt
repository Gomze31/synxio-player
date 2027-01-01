package fr.synxio.player.ui.screens.tools

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.repo.BackupRepository
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.CalmTextField
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Caractères refusés par la plupart des fournisseurs de documents dans un nom de fichier. */
internal fun safeFileName(name: String): String =
    name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "playlist" }

/**
 * État de l'écran Sauvegarde. [info] : aperçu d'une sauvegarde valide en attente de
 * confirmation ; [m3uName] : nom proposé pour une playlist M3U8 choisie, en attente d'import.
 */
data class BackupScreenState(
    val playlists: List<Playlist> = emptyList(),
    val busy: Boolean = false,
    val info: BackupRepository.BackupInfo? = null,
    val m3uName: String? = null,
)

class BackupActions(
    val onBack: () -> Unit = {},
    val onSync: (() -> Unit)? = null,
    val onExportAll: () -> Unit = {},
    val onExportPlaylist: (Playlist) -> Unit = {},
    val onImportPlaylist: () -> Unit = {},
    val onPickRestore: () -> Unit = {},
    val onClear: () -> Unit = {},
    val onConfirmRestore: (Uri) -> Unit = {},
    val onDismissRestore: () -> Unit = {},
    val onConfirmM3u: (String) -> Unit = {},
    val onDismissM3u: () -> Unit = {},
)

/**
 * Sauvegarde et restauration : export complet (JSON), playlists en M3U8, restauration après
 * aperçu, remise à zéro confirmée (bouton danger). Pendant une opération, une barre
 * indéterminée l'annonce et les actions s'éteignent, pour éviter un double import.
 */
@Composable
fun BackupScreen(state: BackupScreenState, actions: BackupActions, modifier: Modifier = Modifier) {
    var pickPlaylist by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val idle = !state.busy
    ToolPage(stringResource(R.string.tools_backup_title), actions.onBack, modifier) {
        if (state.busy) {
            ToolProgress(stringResource(R.string.tools_backup_busy), fraction = null)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ToolHeadline(stringResource(R.string.tools_backup_hero_title))
            ToolNote(stringResource(R.string.tools_backup_hero_body))
            ToolFooter {
                PrimaryButton(
                    stringResource(R.string.tools_backup_export_all),
                    actions.onExportAll,
                    enabled = idle,
                    icon = Icons.Rounded.Upload,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            actions.onSync?.let { sync ->
                SettingRow(
                    title = stringResource(R.string.aurora_sync),
                    subtitle = stringResource(R.string.aurora_sync_summary),
                    onClick = sync, enabled = idle,
                )
            }
            ToolSection(stringResource(R.string.tools_backup_group_playlists))
            SettingRow(
                title = stringResource(R.string.tools_backup_playlist_export_title),
                subtitle = stringResource(
                    if (state.playlists.isEmpty()) R.string.tools_backup_playlist_export_empty
                    else R.string.tools_backup_playlist_export_description,
                ),
                onClick = { pickPlaylist = true },
                enabled = idle && state.playlists.isNotEmpty(),
            )
            SettingRow(
                title = stringResource(R.string.tools_backup_playlist_import_title),
                subtitle = stringResource(R.string.tools_backup_playlist_import_description),
                onClick = actions.onImportPlaylist,
                enabled = idle,
            )
            ToolSection(stringResource(R.string.tools_backup_action_restore))
            SettingRow(
                title = stringResource(R.string.tools_backup_restore_title),
                subtitle = stringResource(R.string.tools_backup_restore_description),
                onClick = actions.onPickRestore,
                enabled = idle,
            )
            ToolSection(stringResource(R.string.tools_backup_group_danger))
            SettingRow(
                title = stringResource(R.string.tools_backup_clear_title),
                subtitle = stringResource(R.string.tools_backup_clear_description),
                onClick = { confirmClear = true },
                enabled = idle,
            )
            ToolSection(stringResource(R.string.tools_backup_group_about))
            InfoLine(Icons.Rounded.MusicNote, stringResource(R.string.tools_backup_about_content_title), stringResource(R.string.tools_backup_about_content_body))
            InfoLine(Icons.Rounded.Save, stringResource(R.string.tools_backup_about_format_title), stringResource(R.string.tools_backup_about_format_body))
            InfoLine(Icons.Rounded.Folder, stringResource(R.string.tools_backup_about_location_title), stringResource(R.string.tools_backup_about_location_body))
            Spacer(Modifier.height(Space.xxl))
        }
    }
    if (pickPlaylist) {
        CalmSheet(onDismiss = { pickPlaylist = false }, title = stringResource(R.string.tools_backup_playlist_pick_title)) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                state.playlists.forEach { playlist ->
                    SettingRow(
                        title = playlist.name,
                        subtitle = songsCount(playlist.songCount),
                        onClick = { pickPlaylist = false; actions.onExportPlaylist(playlist) },
                    )
                }
            }
            Spacer(Modifier.height(Space.l))
        }
    }
    if (confirmClear) {
        ConfirmSheet(
            title = stringResource(R.string.tools_backup_clear_dialog_title),
            message = stringResource(R.string.tools_backup_clear_dialog_body),
            confirmLabel = stringResource(R.string.tools_backup_clear_confirm),
            onDismiss = { confirmClear = false },
            onConfirm = { confirmClear = false; actions.onClear() },
            destructive = true,
        )
    }
    state.info?.let { info -> RestorePreview(info, actions.onConfirmRestore, actions.onDismissRestore) }
    state.m3uName?.let { name -> M3uNameSheet(name, actions.onConfirmM3u, actions.onDismissM3u) }
}

/** Aperçu d'une sauvegarde valide : la restauration n'a lieu qu'après confirmation. */
@Composable
private fun RestorePreview(info: BackupRepository.BackupInfo, onConfirm: (Uri) -> Unit, onDismiss: () -> Unit) {
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.tools_backup_restore_dialog_title)) {
        PreviewRow(stringResource(R.string.tools_backup_info_exported_at), info.exportedAt)
        PreviewRow(stringResource(R.string.tools_backup_info_version), "${info.version}")
        PreviewRow(stringResource(R.string.tools_backup_group_playlists), "${info.playlistCount}")
        PreviewRow(stringResource(R.string.tools_backup_info_favorites), "${info.favoriteCount}")
        PreviewRow(stringResource(R.string.tools_backup_info_history), "${info.historyCount}")
        ToolNote(stringResource(R.string.tools_backup_restore_dialog_body))
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
            PrimaryButton(stringResource(R.string.tools_backup_action_restore), { onConfirm(info.uri) })
        }
    }
}

@Composable
private fun PreviewRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.xs)) {
        Text(label, style = CalmTheme.type.body, color = CalmTheme.colors.inkMuted, modifier = Modifier.weight(1f))
        Text(value, style = CalmTheme.type.bodyStrong.tabular(), color = CalmTheme.colors.ink)
    }
}

/** Nom de la playlist importée, proposé d'après le fichier et modifiable. */
@Composable
private fun M3uNameSheet(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.tools_backup_m3u_dialog_title)) {
        ToolNote(stringResource(R.string.tools_backup_m3u_dialog_body))
        CalmTextField(
            value = name,
            onValueChange = { name = it },
            label = stringResource(R.string.tools_backup_m3u_name_label),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
            PrimaryButton(stringResource(R.string.tools_backup_action_import), { onConfirm(name.trim()) }, enabled = name.isNotBlank())
        }
    }
}
