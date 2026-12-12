package fr.synxio.player.ui.screens.modes

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.RunTarget
import fr.synxio.player.playback.RunMode
import fr.synxio.player.playback.RunState
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.screens.tools.ChipFlow
import fr.synxio.player.ui.screens.tools.ToolNote
import fr.synxio.player.ui.screens.tools.ToolSection
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmSystemBars
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.ui.theme.calm.rememberAccentSeed
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlin.math.roundToInt

private val RunPresets = listOf(150f, 160f, 170f, 180f)

/** Indication sous la cadence, selon l'autorisation, le capteur et la mesure. */
@StringRes
internal fun runHint(granted: Boolean, sensorMissing: Boolean, cadence: Int, stable: Boolean): Int = when {
    !granted -> R.string.player_run_hint_denied
    sensorMissing -> R.string.player_run_hint_no_sensor
    cadence == 0 -> R.string.player_run_hint_start
    stable -> R.string.player_run_hint_stable
    else -> R.string.player_run_hint_settling
}

/** Ce que fait la cible : verrouillée, à choisir (sans capteur), suivie ou en attente. */
@StringRes
internal fun runTargetNote(target: RunTarget, followAvailable: Boolean): Int = when {
    target.locked -> R.string.player_run_target_locked
    !followAvailable -> R.string.player_run_target_choose
    target.hasTarget -> R.string.player_run_target_following
    else -> R.string.player_run_target_pending
}

/** État du titre suivant quand il n'est pas encore choisi ; null s'il l'est. */
@StringRes
internal fun runNextStatus(state: RunState): Int? = when {
    state.nextTitle != null -> null
    !state.target.hasTarget -> R.string.player_run_next_pending
    state.noMatch -> R.string.player_run_next_no_match
    else -> R.string.player_run_next_searching
}

data class RunScreenState(
    val run: RunState,
    val granted: Boolean = true,
    val permanentlyDenied: Boolean = false,
    val currentTitle: String? = null,
    val currentArtist: String? = null,
)

class RunActions(
    val onExit: () -> Unit = {},
    val onAskPermission: () -> Unit = {},
    val onFollow: () -> Unit = {},
    val onLock: (Float) -> Unit = {},
    val onLockToCadence: () -> Unit = {},
    val onStop: () -> Unit = {},
)

/** Course au tempo : la cadence en grand, la cible (suivie ou verrouillée), le titre en cours et le suivant. */
@Composable
fun RunContent(state: RunScreenState, actions: RunActions, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val run = state.run
    val followAvailable = state.granted && !run.sensorMissing
    Column(modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        CalmTopBar(stringResource(R.string.player_run_title), onBack = actions.onExit)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Cadence(run, state.granted)
            if (!state.granted) {
                ToolSection(stringResource(R.string.player_run_permission_title))
                ToolNote(stringResource(R.string.player_run_permission_body))
                if (state.permanentlyDenied) {
                    ToolNote(stringResource(R.string.player_run_permission_denied))
                } else {
                    SecondaryButton(
                        stringResource(R.string.player_run_permission_allow),
                        actions.onAskPermission,
                        Modifier.padding(horizontal = Space.screen),
                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                    )
                }
            } else if (run.sensorMissing) {
                ToolNote(stringResource(R.string.player_run_no_sensor_long))
            }
            Target(run, followAvailable, actions)
            ToolSection(stringResource(R.string.player_run_now_label))
            val title = state.currentTitle
            if (title == null) ToolNote(stringResource(R.string.player_run_now_empty))
            else TrackLine(title, state.currentArtist, run.currentBpm, run.currentSpeed)
            ToolSection(stringResource(R.string.player_up_next))
            val nextTitle = run.nextTitle
            val status = runNextStatus(run)
            if (nextTitle != null) TrackLine(nextTitle, run.nextArtist, run.nextBpm, run.nextSpeed)
            else if (status != null) ToolNote(stringResource(status))
            Spacer(Modifier.height(Space.xl))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m)) {
            PrimaryButton(stringResource(R.string.player_run_stop), actions.onStop, Modifier.fillMaxWidth(), icon = Icons.Rounded.Stop)
        }
    }
}

@Composable
private fun Cadence(run: RunState, granted: Boolean) {
    val c = CalmTheme.colors
    val cadence = run.cadence.roundToInt()
    val spoken = if (cadence > 0) stringResource(R.string.player_run_cadence_spoken, cadence) else stringResource(R.string.player_run_cadence_unknown)
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.l), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.player_run_cadence_label), style = CalmTheme.type.label, color = c.inkMuted)
        Text(
            if (cadence > 0) "$cadence" else "—",
            style = CalmTheme.type.display.tabular(),
            color = c.ink,
            modifier = Modifier.semantics { contentDescription = spoken },
        )
        Text(stringResource(R.string.player_run_cadence_unit), style = CalmTheme.type.bodyStrong, color = c.inkMuted)
        Text(
            stringResource(runHint(granted, run.sensorMissing, cadence, run.stable)),
            style = CalmTheme.type.body,
            color = c.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Space.xs),
        )
    }
}

@Composable
private fun Target(run: RunState, followAvailable: Boolean, actions: RunActions) {
    val c = CalmTheme.colors
    val target = run.target
    ToolSection(stringResource(R.string.player_run_target_label))
    Column(Modifier.padding(horizontal = Space.screen)) {
        Text(
            if (target.hasTarget) stringResource(R.string.player_run_bpm, target.bpm.roundToInt()) else stringResource(R.string.player_run_target_waiting),
            style = CalmTheme.type.headline.tabular(),
            color = c.ink,
        )
        Text(stringResource(runTargetNote(target, followAvailable)), style = CalmTheme.type.body, color = c.inkMuted)
    }
    if (followAvailable) {
        ChipFlow {
            CalmChip(stringResource(RunMode.FOLLOW.labelRes), run.mode == RunMode.FOLLOW, actions.onFollow)
            CalmChip(stringResource(RunMode.LOCKED.labelRes), run.mode == RunMode.LOCKED, actions.onLockToCadence)
        }
    }
    Text(
        stringResource(R.string.player_run_lock_label),
        style = CalmTheme.type.label,
        color = c.inkMuted,
        modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
    )
    ChipFlow {
        RunPresets.forEach { preset ->
            CalmChip("${preset.roundToInt()}", target.locked && target.bpm == preset, { actions.onLock(preset) })
        }
        if (run.cadence > 0f) {
            val mine = run.cadence.roundToInt()
            CalmChip(stringResource(R.string.player_run_my_cadence, mine), target.locked && target.bpm == mine.toFloat(), actions.onLockToCadence)
        }
    }
}

@Composable
private fun TrackLine(title: String, artist: String?, bpm: Float?, speed: Float) {
    val c = CalmTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.xs), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = CalmTheme.type.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (artist != null) Text(artist, style = CalmTheme.type.body, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                if (bpm != null) stringResource(R.string.player_run_bpm, bpm.roundToInt()) else stringResource(R.string.player_run_bpm_unknown),
                style = CalmTheme.type.bodyStrong.tabular(),
                color = c.ink,
            )
            if (speed != 1f) {
                Text(String.format(AppLocale.current(), "×%.2f", speed), style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Route de la course : écran allumé, thème sombre forcé, autorisation « activité physique »
 * demandée une fois (Android 10+) ; sans elle, la cible se choisit à la main.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RunRoute(viewModel: AppViewModel, onExit: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    // Sombre imposé (lisible au volant / en plein effort), même accent que l'app.
    CalmTheme(
        mode = CalmThemeMode.DARK,
        accentSeed = rememberAccentSeed(settings.accentSource, settings.accentFixed, dark = true),
        reduceMotion = CalmTheme.reduceMotion,
    ) {
        CalmSystemBars(dark = true)
        val haptics = LocalSynxioHaptics.current
        val run by viewModel.runState.collectAsStateWithLifecycle()
        val player by viewModel.playerState.collectAsStateWithLifecycle()
        val permission: PermissionState? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) rememberPermissionState(Manifest.permission.ACTIVITY_RECOGNITION) else null
        val granted = permission?.status?.isGranted ?: true
        var asked by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            viewModel.startRun(sensorAllowed = granted)
            if (!granted && !asked) {
                asked = true
                permission.launchPermissionRequest()
            }
        }
        LaunchedEffect(granted) { viewModel.setRunSensorAllowed(granted) }
        RunContent(
            state = RunScreenState(
                run = run,
                granted = granted,
                permanentlyDenied = asked && permission != null && !permission.status.shouldShowRationale,
                currentTitle = player.currentSong?.title,
                currentArtist = player.currentSong?.displayArtist,
            ),
            actions = RunActions(
                onExit = onExit,
                onAskPermission = { permission?.launchPermissionRequest() },
                onFollow = { haptics.tap(); viewModel.followRun() },
                onLock = { haptics.tap(); viewModel.lockRun(it) },
                onLockToCadence = { haptics.tap(); viewModel.lockRunToCadence() },
                onStop = {
                    haptics.confirm()
                    viewModel.stopRun()
                    onExit()
                },
            ),
        )
    }
}
