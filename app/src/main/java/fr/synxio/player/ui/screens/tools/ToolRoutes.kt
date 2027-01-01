package fr.synxio.player.ui.screens.tools

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.viewmodel.DuplicatesViewModel
import fr.synxio.player.ui.viewmodel.EqualizerViewModel
import fr.synxio.player.ui.viewmodel.RepairViewModel

/*
 * Routes des outils : chacune tient le ViewModel existant (sa logique est inchangée), branche les
 * boîtes de dialogue système et relaie ses messages à la barre de messages de l'app ([onMessage]).
 */

/** Égaliseur : relit le casque connecté à l'ouverture pour proposer son profil. */
@Composable
fun EqualizerRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: EqualizerViewModel = hiltViewModel()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val bandLevels by viewModel.bandLevels.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeCurveId by viewModel.activeCurveId.collectAsStateWithLifecycle()
    val device by viewModel.connectedDevice.collectAsStateWithLifecycle()
    val deviceProfiles by viewModel.deviceProfiles.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refreshConnectedDevice() }
    EqualizerScreen(
        state = EqualizerState(
            capabilities = capabilities,
            bandLevels = bandLevels,
            enabled = settings.equalizerEnabled,
            presetIndex = settings.equalizerPreset,
            bassBoost = settings.bassBoost,
            virtualizer = settings.virtualizer,
            reverbPreset = settings.reverbPreset,
            loudness = settings.loudnessGain,
            activeCurveId = activeCurveId,
            connectedDevice = device,
            rememberedCurveId = deviceProfiles[device],
        ),
        actions = EqualizerActions(
            onBack = onBack,
            onRefresh = viewModel::refresh,
            onEnabled = viewModel::setEnabled,
            onBand = viewModel::setBand,
            onReset = viewModel::resetBands,
            onCurve = viewModel::applyCurve,
            onPreset = viewModel::applyPreset,
            onBassBoost = viewModel::setBassBoost,
            onVirtualizer = viewModel::setVirtualizer,
            onReverb = viewModel::setReverbPreset,
            onLoudness = viewModel::setLoudness,
            onRememberProfile = viewModel::rememberProfileForDevice,
            onForgetProfile = viewModel::forgetProfileForDevice,
        ),
        modifier = modifier,
    )
}

/** Atelier des tags : l'écriture d'un fichier d'une autre app passe par le consentement Android 11+. */
@Composable
fun RepairRoute(onBack: () -> Unit, onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: RepairViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cascade by viewModel.cascade.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onConsentResult(result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(state.consentRequest) {
        state.consentRequest?.let { consent.launch(IntentSenderRequest.Builder(it).build()) }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it.resolve(context))
            viewModel.consumeMessage()
        }
    }
    RepairScreen(
        state = state,
        cascade = cascade,
        actions = RepairActions(
            onBack = onBack,
            onAnalyse = viewModel::analyse,
            onCancel = viewModel::backToIntro,
            onFilter = viewModel::setFilter,
            onToggleField = viewModel::toggleField,
            onToggleTrack = viewModel::toggleTrack,
            onSelectVisible = viewModel::selectVisible,
            onClearVisible = viewModel::clearVisible,
            onBackup = viewModel::setBackup,
            onApply = viewModel::requestApply,
            onRestore = viewModel::requestRestore,
            onDeleteBackup = viewModel::deleteBackup,
        ),
        modifier = modifier,
    )
}

/** Doublons : après la confirmation de l'écran, Android demande la mise à la corbeille. */
@Composable
fun DuplicatesRoute(onBack: () -> Unit, onMessage: (String) -> Unit, modifier: Modifier = Modifier) {
    val viewModel: DuplicatesViewModel = hiltViewModel()
    val comparison = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<fr.synxio.player.data.repo.DuplicateGroup?>(null)
    }
    comparison.value?.let { group -> CompareCopiesSheet(viewModel, group) { comparison.value = null } }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val trash = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onDeleteResult(result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(state.deleteRequest) {
        state.deleteRequest?.let { trash.launch(IntentSenderRequest.Builder(it).build()) }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            onMessage(it.resolve(context))
            viewModel.consumeMessage()
        }
    }
    DuplicatesScreen(
        state = state,
        actions = DuplicatesActions(
            onBack = onBack,
            onScan = viewModel::scan,
            onCompare = { comparison.value = it },
            onToggle = viewModel::toggle,
            onDelete = viewModel::requestDelete,
        ),
        modifier = modifier,
    )
}
