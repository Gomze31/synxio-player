package fr.synxio.player.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.ui.components.BrandButton
import fr.synxio.player.ui.components.BrandProgressBar
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.viewmodel.UpdateViewModel
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.screens.settings.ProgressRow
import fr.synxio.player.ui.theme.calm.Space
import androidx.compose.foundation.layout.height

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

    if (updateState.hasUpdate && !dismissUpdate && !updateState.downloading) {
        AlertDialog(
            onDismissRequest = { dismissUpdate = true },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.home_update_title), style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    stringResource(
                        R.string.home_update_message,
                        updateState.available?.versionName.orEmpty(),
                        updateState.available?.notes.orEmpty(),
                    )
                )
            },
            confirmButton = {
                BrandButton(
                    text = stringResource(R.string.home_update_confirm),
                    onClick = { updateViewModel.downloadAndInstall() },
                )
            },
            dismissButton = {
                TextButton(onClick = { dismissUpdate = true }) {
                    Text(stringResource(R.string.home_update_later))
                }
            }
        )
    }

    if (updateState.downloading) {
        AlertDialog(
            onDismissRequest = { },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.home_update_downloading_title), style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    Text(stringResource(R.string.home_update_downloading_message))
                    Spacer(Modifier.padding(8.dp))
                    BrandProgressBar(
                        progress = updateState.progress,
                        height = 6.dp,
                    )
                }
            },
            confirmButton = { },
            dismissButton = {
                TextButton(onClick = { updateViewModel.cancel() }) {
                    Text(stringResource(R.string.common_action_cancel))
                }
            }
        )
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
