package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.meta.BackupSession
import fr.synxio.player.data.meta.FieldFix
import fr.synxio.player.data.meta.FixField
import fr.synxio.player.data.meta.TrackFix
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.WorkshopFilter
import fr.synxio.player.ui.viewmodel.WorkshopUiState
import java.text.DateFormat
import java.util.Date

/** Nombre de fichiers d'un filtre de la revue. */
internal fun WorkshopUiState.countFor(filter: WorkshopFilter): Int = when (filter) {
    WorkshopFilter.ALL -> fixes.size
    WorkshopFilter.SURE -> sureCount
    WorkshopFilter.CHECK -> checkCount
    WorkshopFilter.ARTWORK -> artworkCount
}

/** Revue : bilan, filtres, sélection rapide, propositions, puis sauvegarde et écriture en pied fixe. */
@Composable
internal fun ReviewPane(state: WorkshopUiState, actions: RepairActions, modifier: Modifier) {
    Column(modifier) {
        Text(
            pluralStringResource(R.plurals.tools_repair_corrections_count, state.selectedFields, state.selectedFields) +
                " · " + pluralStringResource(R.plurals.tools_repair_files_count, state.selectedFiles, state.selectedFiles),
            style = CalmTheme.type.title.tabular(),
            color = CalmTheme.colors.ink,
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
        )
        ChipRow {
            WorkshopFilter.entries.forEach { filter ->
                CalmChip("${stringResource(filter.labelRes)} · ${state.countFor(filter)}", state.filter == filter, { actions.onFilter(filter) })
            }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen - Space.s),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                stringResource(R.string.tools_repair_select_label),
                style = CalmTheme.type.label,
                color = CalmTheme.colors.inkMuted,
                modifier = Modifier.align(Alignment.CenterVertically).padding(start = Space.s),
            )
            CalmTextButton(stringResource(R.string.tools_repair_select_sure), { actions.onSelectVisible(false) })
            CalmTextButton(stringResource(R.string.tools_repair_select_all), { actions.onSelectVisible(true) })
            CalmTextButton(stringResource(R.string.tools_repair_select_none), actions.onClearVisible)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = Space.l)) {
            items(state.visible, key = { it.path }) { fix ->
                FixBlock(
                    fix = fix,
                    selected = state.selection[fix.path].orEmpty(),
                    onToggleField = { actions.onToggleField(fix, it) },
                    onToggleTrack = { actions.onToggleTrack(fix) },
                )
            }
        }
        HorizontalDivider(color = CalmTheme.colors.hairline)
        val fits = state.backupFits
        SwitchRow(
            title = stringResource(R.string.tools_repair_backup_toggle),
            subtitle = if (fits) stringResource(R.string.tools_repair_backup_kept, fileSize(state.backupBytes))
            else stringResource(R.string.tools_repair_backup_no_space, fileSize(state.backupBytes)),
            checked = state.backup && fits,
            onCheckedChange = actions.onBackup,
            enabled = fits,
        )
        ToolFooter {
            val files = state.selectedFiles
            PrimaryButton(
                text = if (files == 0) stringResource(R.string.tools_repair_write_hint)
                else pluralStringResource(R.plurals.tools_repair_write_action, files, files),
                onClick = actions.onApply,
                enabled = files > 0,
                icon = Icons.Rounded.AutoFixHigh,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Un fichier : en-tête cochable (tout le fichier), puis une ligne cochable par champ. */
@Composable
private fun FixBlock(fix: TrackFix, selected: Set<FixField>, onToggleField: (FixField) -> Unit, onToggleTrack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = Space.s)) {
        CheckRow(checked = selected.size == fix.fixes.size, onToggle = onToggleTrack) {
            ItemHeader(
                title = fix.displayTitle,
                subtitle = listOfNotNull(fix.displayArtist, fix.fileName).joinToString(" · ") +
                    if (!fix.sure) " · " + stringResource(R.string.tools_repair_filter_check) else "",
                artworkModel = fix.previewUri,
                modifier = Modifier.weight(1f),
                horizontalPadding = 0.dp,
            )
        }
        fix.fixes.forEach { fieldFix ->
            CheckRow(checked = fieldFix.field in selected, onToggle = { onToggleField(fieldFix.field) }) {
                FieldTexts(fieldFix, checked = fieldFix.field in selected, modifier = Modifier.weight(1f).padding(start = Space.xxxl + Space.m))
            }
        }
        HorizontalDivider(Modifier.padding(top = Space.s), color = CalmTheme.colors.hairline)
    }
}

/** Champ, source, valeur actuelle barrée, valeur proposée, doute éventuel. */
@Composable
private fun FieldTexts(fix: FieldFix, checked: Boolean, modifier: Modifier) {
    val c = CalmTheme.colors
    val ink = if (checked) c.ink else c.inkMuted
    Column(modifier) {
        Text(
            stringResource(fix.field.labelRes) + " · " + stringResource(fix.origin.labelRes),
            style = CalmTheme.type.caption,
            color = c.inkMuted,
        )
        if (fix.current != null) {
            Text(
                fix.current,
                style = CalmTheme.type.caption,
                color = c.inkFaint,
                textDecoration = TextDecoration.LineThrough,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            if (fix.field == FixField.ARTWORK) stringResource(R.string.tools_repair_artwork_embedded) else fix.proposed,
            style = CalmTheme.type.body,
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        fix.doubt?.let { Text(it.resolve(), style = CalmTheme.type.caption, color = c.danger) }
    }
}

/**
 * Sauvegardes des originaux : restaurer remplace les tags écrits (confirmé), supprimer efface
 * les copies et rend la séance impossible à annuler (confirmé, bouton danger).
 */
@Composable
internal fun RepairBackupsSheet(
    backups: List<BackupSession>,
    onRestore: (BackupSession) -> Unit,
    onDelete: (BackupSession) -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmRestore by remember { mutableStateOf<BackupSession?>(null) }
    var confirmDelete by remember { mutableStateOf<BackupSession?>(null) }
    val c = CalmTheme.colors
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.tools_repair_backups_action)) {
        ToolNote(stringResource(R.string.tools_repair_backups_body))
        if (backups.isEmpty()) ToolNote(stringResource(R.string.tools_repair_backups_empty), strong = true)
        backups.forEach { session ->
            Row(
                Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s, top = Space.xs, bottom = Space.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(session.createdAt)),
                        style = CalmTheme.type.body,
                        color = c.ink,
                    )
                    Text(
                        pluralStringResource(R.plurals.tools_repair_files_count, session.files.size, session.files.size) +
                            " · " + fileSize(session.totalBytes),
                        style = CalmTheme.type.caption.tabular(),
                        color = c.inkMuted,
                    )
                }
                IconAction(Icons.Rounded.Restore, stringResource(R.string.tools_repair_backup_restore), { confirmRestore = session })
                IconAction(Icons.Rounded.Delete, stringResource(R.string.tools_repair_backup_delete), { confirmDelete = session }, tint = c.danger)
            }
        }
        Spacer(Modifier.height(Space.m))
    }
    confirmRestore?.let { session ->
        ConfirmSheet(
            title = pluralStringResource(R.plurals.tools_repair_restore_confirm_title, session.files.size, session.files.size),
            message = stringResource(R.string.tools_repair_restore_confirm_body),
            confirmLabel = stringResource(R.string.tools_backup_action_restore),
            onDismiss = { confirmRestore = null },
            onConfirm = { confirmRestore = null; onRestore(session) },
        )
    }
    confirmDelete?.let { session ->
        ConfirmSheet(
            title = stringResource(R.string.tools_repair_backup_delete),
            message = stringResource(R.string.tools_repair_backup_delete_body),
            confirmLabel = stringResource(R.string.common_action_delete),
            onDismiss = { confirmDelete = null },
            onConfirm = { confirmDelete = null; onDelete(session) },
            destructive = true,
        )
    }
}
