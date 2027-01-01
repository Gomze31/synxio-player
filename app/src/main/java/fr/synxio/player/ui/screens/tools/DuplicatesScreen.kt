package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.repo.DuplicateGroup
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.DangerButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.DuplicatesUiState

/** Étape de la chasse aux doublons, dérivée de l'état du modèle. */
enum class DuplicatesPhase { Scanning, Intro, Empty, Results }

internal fun duplicatesPhase(state: DuplicatesUiState): DuplicatesPhase = when {
    state.scanning -> DuplicatesPhase.Scanning
    !state.scanned -> DuplicatesPhase.Intro
    state.groups.isEmpty() -> DuplicatesPhase.Empty
    else -> DuplicatesPhase.Results
}

class DuplicatesActions(
    val onBack: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onCompare: ((DuplicateGroup) -> Unit)? = null,
    val onToggle: (DuplicateGroup, Song) -> Unit = { _, _ -> },
    /** Appelé une fois la mise à la corbeille confirmée dans la feuille. */
    val onDelete: () -> Unit = {},
)

/**
 * Chasse aux doublons : accueil, analyse (squelette statique), résultats par groupe. Chaque
 * copie est une ligne à cocher ; celle à garder est signalée. La mise à la corbeille passe par
 * une confirmation (bouton danger), puis par la boîte de dialogue système.
 */
@Composable
fun DuplicatesScreen(state: DuplicatesUiState, actions: DuplicatesActions, modifier: Modifier = Modifier) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    ToolPage(stringResource(R.string.tools_duplicates_title), actions.onBack, modifier) {
        when (duplicatesPhase(state)) {
            DuplicatesPhase.Intro -> IntroPane(actions.onScan, Modifier.weight(1f))
            DuplicatesPhase.Scanning -> {
                ToolNote(stringResource(R.string.tools_duplicates_scanning_title), strong = true)
                LoadingList(rows = 6)
            }
            DuplicatesPhase.Empty -> CenteredFill {
                EmptyState(
                    title = stringResource(R.string.tools_duplicates_empty_title),
                    message = stringResource(R.string.tools_duplicates_empty_subtitle),
                    icon = Icons.Rounded.ContentCopy,
                    actionLabel = stringResource(R.string.tools_action_rescan),
                    onAction = actions.onScan,
                )
            }
            DuplicatesPhase.Results -> {
                Summary(state)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = Space.l)) {
                    items(state.groups, key = { it.keeper.id }) { group ->
                        GroupBlock(group, onToggle = { actions.onToggle(group, it) })
                        actions.onCompare?.let { compare ->
                            fr.synxio.player.ui.design.SecondaryButton(
                                stringResource(R.string.aurora_compare), { compare(group) },
                                Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
                            )
                        }
                    }
                }
                ToolFooter {
                    val count = state.selectedCount
                    DangerButton(
                        text = if (count > 0) pluralStringResource(R.plurals.tools_duplicates_trash_action, count, count)
                        else stringResource(R.string.tools_duplicates_trash_hint),
                        onClick = { confirm = true },
                        enabled = count > 0,
                        icon = Icons.Rounded.DeleteSweep,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    if (confirm) {
        val count = state.selectedCount
        ConfirmSheet(
            title = pluralStringResource(R.plurals.tools_duplicates_confirm_title, count, count),
            message = stringResource(R.string.tools_duplicates_intro_trash),
            confirmLabel = stringResource(R.string.tools_duplicates_confirm_action),
            onDismiss = { confirm = false },
            onConfirm = {
                confirm = false
                actions.onDelete()
            },
            destructive = true,
        )
    }
}

@Composable
private fun IntroPane(onScan: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        ToolHeadline(stringResource(R.string.tools_duplicates_intro_title))
        InfoLine(Icons.Rounded.Search, null, stringResource(R.string.tools_duplicates_intro_compare))
        InfoLine(Icons.Rounded.Verified, null, stringResource(R.string.tools_duplicates_intro_versions))
        InfoLine(Icons.Rounded.RestoreFromTrash, null, stringResource(R.string.tools_duplicates_intro_trash))
        ToolFooter {
            PrimaryButton(stringResource(R.string.tools_duplicates_scan_action), onScan, icon = Icons.Rounded.Search, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Combien de groupes, combien d'espace regagné par ce qui est coché. */
@Composable
private fun Summary(state: DuplicatesUiState) {
    Text(
        pluralStringResource(R.plurals.tools_duplicates_summary, state.groups.size, state.groups.size, fileSize(state.reclaimedBytes)),
        style = CalmTheme.type.caption.tabular(),
        color = CalmTheme.colors.inkMuted,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
    )
}

@Composable
private fun GroupBlock(group: DuplicateGroup, onToggle: (Song) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = Space.s)) {
        ItemHeader(
            title = group.keeper.title,
            subtitle = group.keeper.displayArtist + " · " + stringResource(group.kind.labelRes),
            artworkModel = group.keeper.artworkUri,
        )
        val keeperChecked = stringResource(R.string.tools_duplicates_keeper_checked)
        val keeperUnchecked = stringResource(R.string.tools_duplicates_keeper_unchecked)
        group.all.forEach { song ->
            val isKeeper = song.id == group.keeper.id
            val selected = song.id in group.selectedIds
            CheckRow(
                checked = selected,
                onToggle = { onToggle(song) },
                stateLabel = if (isKeeper) (if (selected) keeperChecked else keeperUnchecked) else null,
            ) {
                CopyTexts(song, isKeeper, Modifier.weight(1f))
            }
        }
        HorizontalDivider(Modifier.padding(top = Space.s), color = CalmTheme.colors.hairline)
    }
}

@Composable
private fun CopyTexts(song: Song, isKeeper: Boolean, modifier: Modifier) {
    val c = CalmTheme.colors
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                song.fileName,
                style = CalmTheme.type.body,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (isKeeper) {
                Spacer(Modifier.padding(start = Space.s))
                Text(stringResource(R.string.tools_duplicates_keeper_badge), style = CalmTheme.type.overline, color = c.inkMuted)
            }
        }
        Text(
            "${song.extension} · ~${song.approxBitrateKbps} kb/s · ${fileSize(song.sizeBytes)} · ${song.durationMs.asDuration()}",
            style = CalmTheme.type.caption.tabular(),
            color = c.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Space.xs))
    }
}
