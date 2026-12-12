package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.data.meta.BackupSession
import fr.synxio.player.data.meta.EnrichProgress
import fr.synxio.player.data.meta.FixField
import fr.synxio.player.data.meta.TrackFix
import fr.synxio.player.data.meta.WorkshopReport
import fr.synxio.player.ui.components.overallFraction
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.WorkshopFilter
import fr.synxio.player.ui.viewmodel.WorkshopPhase
import fr.synxio.player.ui.viewmodel.WorkshopUiState

class RepairActions(
    val onBack: () -> Unit = {},
    val onAnalyse: () -> Unit = {},
    /** Arrête l'analyse et revient à l'accueil. */
    val onCancel: () -> Unit = {},
    val onFilter: (WorkshopFilter) -> Unit = {},
    val onToggleField: (TrackFix, FixField) -> Unit = { _, _ -> },
    val onToggleTrack: (TrackFix) -> Unit = {},
    /** Coche les propositions visibles : `true` y compris les douteuses. */
    val onSelectVisible: (Boolean) -> Unit = {},
    val onClearVisible: () -> Unit = {},
    val onBackup: (Boolean) -> Unit = {},
    val onApply: () -> Unit = {},
    val onRestore: (BackupSession) -> Unit = {},
    val onDeleteBackup: (BackupSession) -> Unit = {},
)

/**
 * Atelier des tags : écrit dans les fichiers ce que la cascade de métadonnées a retrouvé.
 * Rien n'est écrit sans être montré : chaque valeur proposée est présentée champ par champ avec
 * sa source ; les douteuses arrivent décochées. Les originaux sont sauvegardés et une séance
 * s'annule ; supprimer une sauvegarde est confirmé (bouton danger).
 */
@Composable
fun RepairScreen(state: WorkshopUiState, cascade: EnrichProgress, actions: RepairActions, modifier: Modifier = Modifier) {
    var showBackups by rememberSaveable { mutableStateOf(false) }
    ToolPage(
        title = stringResource(R.string.tools_repair_title),
        onBack = actions.onBack,
        modifier = modifier,
        actions = {
            if (state.backups.isNotEmpty() && state.phase != WorkshopPhase.WRITING) {
                IconAction(Icons.Rounded.History, stringResource(R.string.tools_repair_backups_action), { showBackups = true })
            }
        },
    ) {
        when (state.phase) {
            WorkshopPhase.INTRO -> IntroPane(state, cascade, actions.onAnalyse, { showBackups = true }, Modifier.weight(1f))
            WorkshopPhase.ANALYSING -> {
                val running = cascade.running
                ToolProgress(
                    label = if (running) cascade.phase.labelRes?.let { stringResource(it) }.orEmpty() else stringResource(R.string.tools_repair_comparing),
                    fraction = if (running) cascade.overallFraction() else state.fraction,
                    counter = counter(R.string.tools_repair_progress_songs, if (running) cascade.done else state.done, if (running) cascade.total else state.total),
                    modifier = Modifier.padding(top = Space.l),
                )
                ToolFooter { SecondaryButton(stringResource(R.string.tools_repair_stop_action), actions.onCancel, icon = Icons.Rounded.Stop) }
            }
            // Interrompre une écriture laisserait une séance à moitié appliquée : pas d'arrêt.
            WorkshopPhase.WRITING -> ToolProgress(
                label = stringResource(if (state.restoring) R.string.tools_repair_restoring else R.string.tools_repair_writing),
                fraction = state.fraction,
                counter = counter(R.string.tools_repair_progress_files, state.done, state.total),
                modifier = Modifier.padding(top = Space.l),
            )
            WorkshopPhase.EMPTY -> CenteredFill {
                EmptyState(
                    title = stringResource(R.string.tools_repair_empty_title),
                    message = stringResource(R.string.tools_repair_empty_subtitle),
                    icon = Icons.Rounded.TaskAlt,
                    actionLabel = stringResource(R.string.tools_action_rescan),
                    onAction = actions.onAnalyse,
                )
            }
            WorkshopPhase.REVIEW -> ReviewPane(state, actions, Modifier.weight(1f))
            WorkshopPhase.DONE -> DonePane(state.report, actions, Modifier.weight(1f))
        }
    }
    if (showBackups) {
        RepairBackupsSheet(
            backups = state.backups,
            onRestore = { showBackups = false; actions.onRestore(it) },
            onDelete = actions.onDeleteBackup,
            onDismiss = { showBackups = false },
        )
    }
}

@Composable
private fun counter(id: Int, done: Int, total: Int): String? = if (total > 0) stringResource(id, done, total) else null

@Composable
private fun IntroPane(state: WorkshopUiState, cascade: EnrichProgress, onStart: () -> Unit, onShowBackups: () -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        ToolHeadline(stringResource(R.string.tools_repair_intro_title))
        ToolNote(stringResource(R.string.tools_repair_intro_body))
        InfoLine(Icons.Rounded.AutoFixHigh, stringResource(R.string.tools_repair_step_fields_title), stringResource(R.string.tools_repair_step_fields_body))
        InfoLine(Icons.Rounded.WarningAmber, stringResource(R.string.tools_repair_step_doubts_title), stringResource(R.string.tools_repair_step_doubts_body))
        InfoLine(Icons.Rounded.Shield, stringResource(R.string.tools_repair_step_backup_title), stringResource(R.string.tools_repair_step_backup_body))
        if (cascade.running) {
            ToolProgress(cascade.phase.labelRes?.let { stringResource(it) }.orEmpty(), cascade.overallFraction())
            ToolNote(stringResource(R.string.tools_repair_intro_waiting))
        }
        ToolFooter {
            PrimaryButton(stringResource(R.string.tools_repair_start_action), onStart, icon = Icons.Rounded.AutoFixHigh, modifier = Modifier.fillMaxWidth())
            val backups = state.backups.size
            if (backups > 0) {
                SecondaryButton(
                    pluralStringResource(R.plurals.tools_repair_backups_count, backups, backups),
                    onShowBackups,
                    icon = Icons.Rounded.History,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        ToolNote(stringResource(R.string.tools_repair_intro_footnote))
    }
}

@Composable
private fun DonePane(report: WorkshopReport?, actions: RepairActions, modifier: Modifier) {
    val ok = report?.ok ?: 0
    val failed = report?.failed.orEmpty()
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = Space.xl)) {
        item(key = "title") {
            ToolHeadline(pluralStringResource(R.plurals.tools_repair_done_title, ok, ok))
            ToolNote(
                report?.backup?.let { stringResource(R.string.tools_repair_done_backed_up, fileSize(it.totalBytes)) }
                    ?: stringResource(R.string.tools_repair_done_no_backup),
            )
        }
        if (failed.isNotEmpty()) {
            item(key = "failures") { ToolSection(stringResource(R.string.tools_repair_failures_title, failed.size)) }
            items(failed, key = { it.first }) { (file, reason) -> InfoLine(Icons.Rounded.WarningAmber, file, reason) }
        }
        item(key = "actions") {
            ToolFooter {
                PrimaryButton(stringResource(R.string.common_action_done), actions.onBack, icon = Icons.Rounded.TaskAlt, modifier = Modifier.fillMaxWidth())
                val backup = report?.backup
                if (backup != null && ok > 0) {
                    SecondaryButton(stringResource(R.string.tools_repair_undo_action), { actions.onRestore(backup) }, icon = Icons.Rounded.Restore, modifier = Modifier.fillMaxWidth())
                }
                CalmTextButton(stringResource(R.string.tools_action_rescan), actions.onAnalyse)
            }
        }
    }
}
