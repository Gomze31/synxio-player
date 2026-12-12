package fr.synxio.player.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.screens.settings.ProgressRow
import fr.synxio.player.ui.screens.tools.ToolProgress
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.UpdateViewModel

/*
 * Mises à jour depuis les releases GitHub : saveur github seulement. Le reste de l'app
 * n'y accède que par `StoreScreens`.
 */

/**
 * Vérification au démarrage : propose la version publiée, puis suit son téléchargement.
 * L'installation passe par l'intent système ; les messages vont à [snackbarHost].
 */
@Composable
internal fun StartupUpdateDialogs(snackbarHost: SnackbarHostState) {
    val updateViewModel: UpdateViewModel = hiltViewModel()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(updateState.pendingIntent) {
        updateState.pendingIntent?.let { intent ->
            context.startActivity(intent)
            updateViewModel.consumeIntent()
        }
    }

    LaunchedEffect(updateState.message) {
        updateState.message?.let { msg ->
            snackbarHost.showSnackbar(msg)
            updateViewModel.consumeMessage()
        }
    }

    var dismissUpdate by remember { mutableStateOf(false) }
    // Feuille de progression refermée : le téléchargement continue (suivi aussi dans les réglages).
    var hideProgress by remember { mutableStateOf(false) }

    if (updateState.hasUpdate && !dismissUpdate && !updateState.downloading) {
        UpdateOfferSheet(
            versionName = updateState.available?.versionName.orEmpty(),
            notes = updateState.available?.notes.orEmpty(),
            onConfirm = {
                hideProgress = false
                updateViewModel.downloadAndInstall()
            },
            onLater = { dismissUpdate = true },
        )
    }

    if (updateState.downloading && !hideProgress) {
        UpdateProgressSheet(
            progress = updateState.progress,
            onCancel = updateViewModel::cancel,
            onDismiss = { hideProgress = true },
        )
    }
}

/** Proposition de la version publiée : « Mettre à jour » (action principale) ou « Plus tard ». */
@Composable
internal fun UpdateOfferSheet(versionName: String, notes: String, onConfirm: () -> Unit, onLater: () -> Unit) {
    CalmSheet(onDismiss = onLater, title = stringResource(R.string.home_update_title)) {
        Text(
            stringResource(R.string.home_update_message, versionName, notes),
            style = CalmTheme.type.body,
            color = CalmTheme.colors.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.home_update_later), onLater)
            PrimaryButton(stringResource(R.string.home_update_confirm), onConfirm)
        }
    }
}

/** Téléchargement de la mise à jour : avancement (0..1) et « Annuler ». */
@Composable
internal fun UpdateProgressSheet(progress: Float, onCancel: () -> Unit, onDismiss: () -> Unit) {
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.home_update_downloading_title)) {
        ToolProgress(
            label = stringResource(R.string.home_update_downloading_message),
            fraction = progress,
            counter = stringResource(R.string.tools_percent, (progress * 100).toInt()),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onCancel)
        }
    }
}

/**
 * Mises à jour depuis les releases GitHub.
 *
 * La section ne s'affiche que si un dépôt de publication est configuré à la compilation :
 * sans lui, proposer « Rechercher une mise à jour » serait un bouton qui ne peut pas
 * aboutir. Elle porte donc elle-même son groupe, pour ne pas laisser une carte vide.
 */
@Composable
internal fun UpdateSettingsSection(onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: UpdateViewModel = hiltViewModel()
    if (!viewModel.isConfigured) return

    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Installation et autorisation système passent toutes deux par un intent : c'est
    // Android qui affiche la confirmation finale, jamais l'application.
    LaunchedEffect(state.pendingIntent) {
        state.pendingIntent?.let {
            runCatching { context.startActivity(it) }
            viewModel.consumeIntent()
        }
    }

    // Le message remonte au bandeau global : cet écran n'a pas de `Scaffold`, donc pas
    // d'emplacement correct pour un `SnackbarHost` local.
    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it)
            viewModel.consumeMessage()
        }
    }

    Column(modifier) {
        Spacer(Modifier.height(Space.l))
        SectionHeader(title = stringResource(R.string.settings_updates_title))
        val release = state.available
        when {
            state.downloading -> {
                ProgressRow(
                    label = stringResource(R.string.settings_update_downloading, (state.progress * 100).toInt()),
                    fraction = state.progress,
                    actionLabel = stringResource(R.string.common_action_cancel),
                    onAction = viewModel::cancel,
                )
            }

            release != null -> {
                SettingRow(
                    title = stringResource(R.string.settings_update_available_title, release.versionName),
                    subtitle = buildString {
                        append(stringResource(R.string.settings_update_published, release.publishedAt))
                        if (release.sizeBytes > 0) {
                            append(" · ${fileSize(release.sizeBytes)}")
                        }
                        if (release.notes.isNotBlank()) {
                            append("\n${release.notes.lineSequence().first()}")
                        }
                    },
                    onClick = viewModel::downloadAndInstall,
                )
            }

            else -> {
                val checkTitle = stringResource(R.string.settings_update_check_title)
                SettingRow(
                    title = checkTitle,
                    subtitle = if (state.checking) stringResource(R.string.settings_update_checking)
                    else stringResource(R.string.settings_update_installed, state.currentVersion),
                    onClick = viewModel::checkNow,
                )
            }
        }
    }
}
