package fr.synxio.player.ui.screens

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.design.SignatureMark
import fr.synxio.player.R
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.screens.settings.SettingsPage
import fr.synxio.player.ui.screens.settings.SettingsSection
import fr.synxio.player.ui.viewmodel.UpdateViewModel

// Le démarrage et les réglages partagent le même téléchargement, même après navigation.
@Composable
private fun sharedUpdates(): UpdateViewModel =
    hiltViewModel(viewModelStoreOwner = LocalActivity.current as ComponentActivity)

@Composable
internal fun StartupUpdateDialogs(snackbarHost: SnackbarHostState) {
    val vm = sharedUpdates()
    if (!vm.isConfigured) return
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.permissionResult()
    }
    LaunchedEffect(state.pendingIntent) {
        val intent = state.pendingIntent ?: return@LaunchedEffect
        val requesting = state.needsPermission
        vm.intentLaunched()
        runCatching {
            if (requesting) permission.launch(intent) else context.startActivity(intent)
        }.onFailure { vm.launchFailed() }
    }
    LaunchedEffect(state.message, state.visible) {
        if (!state.visible) state.message?.let { snackbarHost.showSnackbar(it) }
    }
    if (state.visible) {
        val prefs by vm.preferences.collectAsStateWithLifecycle(initialValue = null)
        Dialog(
            onDismissRequest = vm::close,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            UpdatePage(
                state, prefs?.autoCheckUpdates, prefs?.lastUpdateCheck ?: 0L,
                onClose = vm::close, onAuto = vm::setAutoCheck, onCancel = vm::cancel,
                onAction = { if (state.available == null) vm.checkNow() else vm.downloadAndInstall() },
            )
        }
    } else if (state.offer) {
        state.available?.let { release ->
            UpdateOfferSheet(
                release.versionName, release.notes,
                onConfirm = { vm.open(); vm.downloadAndInstall() },
                onLater = vm::close, onDetails = vm::open,
            )
        }
    }
}

@Composable
internal fun UpdateOfferSheet(
    versionName: String, notes: String, onConfirm: () -> Unit, onLater: () -> Unit,
    onDetails: (() -> Unit)? = null,
) {
    CalmSheet(onDismiss = onLater, title = stringResource(R.string.home_update_title)) {
        val preview = remember(notes) { releaseHighlights(notes).take(2).joinToString("\n").take(260) }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
            Text(stringResource(R.string.home_update_message, versionName, preview),
                style = CalmTheme.type.body, color = CalmTheme.colors.inkMuted)
            if (onDetails != null) CalmTextButton(stringResource(R.string.update_details), onDetails)
        }
        SheetButtons {
            CalmTextButton(stringResource(R.string.home_update_later), onLater)
            PrimaryButton(stringResource(R.string.home_update_confirm), onConfirm)
        }
    }
}

@Composable
internal fun UpdateSettingsSection(modifier: Modifier = Modifier) {
    val vm = sharedUpdates()
    if (!vm.isConfigured) return
    val state by vm.state.collectAsStateWithLifecycle()
    Column(modifier) {
        SettingsSection(SettingsPage.PRIVACY, "updates") {
            SettingRow(
                title = when {
                    state.downloading -> stringResource(R.string.settings_update_downloading, (state.progress * 100).toInt())
                    state.verifying -> stringResource(R.string.update_verify)
                    state.ready -> stringResource(R.string.update_ready)
                    state.available != null -> stringResource(R.string.settings_update_available_title, state.available?.versionName.orEmpty())
                    else -> stringResource(R.string.settings_update_check_title)
                },
                subtitle = if (state.checking) stringResource(R.string.settings_update_checking)
                    else stringResource(R.string.settings_update_installed, state.currentVersion),
                onClick = vm::open,
                trailing = { SignatureMark(Modifier.size(28.dp), CalmTheme.colors.ink) },
            )
        }
    }
}
