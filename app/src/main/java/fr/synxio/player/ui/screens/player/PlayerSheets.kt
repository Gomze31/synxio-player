package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.playback.SleepTimerState
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.ChipRow
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import java.util.Locale

/**
 * Minuterie de veille : durée (raccourcis et curseur), finir le morceau, veille adaptative ;
 * « Arrêter après ce titre », et pour un livre audio « Fin du chapitre » avec le temps qu'il
 * reste. Minuterie en cours : temps restant et annulation en tête.
 */
@Composable
internal fun SleepTimerSheet(
    state: SleepTimerState,
    /** (minutes, finir le morceau, veille adaptative). */
    onStart: (Int, Boolean, Boolean) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    chapterEndLabel: String? = null,
    onChapterEnd: (() -> Unit)? = null,
) {
    val c = CalmTheme.colors
    var minutes by remember { mutableIntStateOf(30) }
    var finishTrack by remember { mutableStateOf(false) }
    var adaptive by remember { mutableStateOf(false) }
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.player_sleep_title)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                stringResource(if (adaptive) R.string.player_sleep_intro_adaptive else R.string.player_sleep_intro),
                style = CalmTheme.type.body,
                color = c.inkMuted,
                modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.xs),
            )
            if (state.active) {
                Text(
                    stringResource(R.string.player_sleep_stops_in, state.remainingMs.asDuration()) +
                        (if (state.finishCurrentTrack) " " + stringResource(R.string.player_sleep_suffix_track) else "") +
                        (if (state.adaptive) " " + stringResource(R.string.player_sleep_suffix_adaptive) else ""),
                    style = CalmTheme.type.bodyStrong.tabular(),
                    color = c.accent,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                )
                SecondaryButton(
                    stringResource(R.string.player_sleep_cancel),
                    { onCancel(); onDismiss() },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen),
                )
            }
            ChipRow(Modifier.padding(top = Space.m)) {
                listOf(15, 30, 45, 60).forEach { preset ->
                    CalmChip(minutesLabel(preset), selected = minutes == preset, onClick = { minutes = preset })
                }
            }
            SliderRow(
                title = stringResource(R.string.player_sleep_duration),
                value = minutes.toFloat(),
                onValueChange = { minutes = it.toInt() },
                valueLabel = minutesLabel(minutes),
                valueRange = 5f..180f,
                steps = 34,
            )
            SwitchRow(stringResource(R.string.player_sleep_finish_track), finishTrack, { finishTrack = it })
            SwitchRow(
                stringResource(R.string.player_sleep_adaptive_title),
                adaptive,
                { adaptive = it },
                subtitle = stringResource(R.string.player_sleep_adaptive_subtitle),
            )
            Column(
                Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
                verticalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                // Sans durée : arrêt à la fin du titre en cours, sans fondu vers le suivant.
                SecondaryButton(
                    stringResource(R.string.sleep_stop_after_track),
                    { onStart(0, true, false); onDismiss() },
                    icon = Icons.Rounded.Stop,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onChapterEnd != null) {
                    SecondaryButton(
                        listOfNotNull(stringResource(R.string.player_sleep_chapter_end), chapterEndLabel).joinToString(" · "),
                        { onChapterEnd(); onDismiss() },
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                PrimaryButton(
                    stringResource(R.string.player_sleep_start),
                    { onStart(minutes, finishTrack, adaptive); onDismiss() },
                    icon = Icons.Rounded.Bedtime,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun minutesLabel(minutes: Int): String = "$minutes min"

/**
 * Vitesse et tonalité. Tonalité liée par défaut quand elle suit déjà la vitesse. Podcast ou
 * livre audio : la vitesse est retenue pour cette émission ([showName]).
 */
@Composable
internal fun SpeedSheet(
    speed: Float,
    pitch: Float,
    onApply: (Float, Float) -> Unit,
    onDismiss: () -> Unit,
    showName: String? = null,
) {
    var currentSpeed by remember { mutableFloatStateOf(speed) }
    var currentPitch by remember { mutableFloatStateOf(pitch) }
    var linkPitch by remember { mutableStateOf(pitch == speed) }
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.player_speed_title)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            if (showName != null) {
                Text(
                    stringResource(R.string.player_speed_show_memorised, showName),
                    style = CalmTheme.type.body,
                    color = CalmTheme.colors.inkMuted,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.xs),
                )
            }
            SliderRow(
                title = stringResource(R.string.player_menu_speed),
                value = currentSpeed,
                onValueChange = {
                    currentSpeed = it
                    if (linkPitch) currentPitch = it
                },
                valueLabel = stringResource(R.string.player_speed_value, ratio(currentSpeed)),
                valueRange = 0.5f..2.5f,
            )
            ChipRow {
                listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { preset ->
                    CalmChip(
                        "${preset}×",
                        selected = currentSpeed == preset,
                        onClick = {
                            currentSpeed = preset
                            if (linkPitch) currentPitch = preset
                        },
                    )
                }
            }
            SwitchRow(
                stringResource(R.string.player_speed_link_pitch),
                linkPitch,
                {
                    linkPitch = it
                    if (it) currentPitch = currentSpeed
                },
            )
            if (!linkPitch) {
                SliderRow(
                    title = stringResource(R.string.player_speed_pitch),
                    value = currentPitch,
                    onValueChange = { currentPitch = it },
                    valueLabel = stringResource(R.string.player_speed_pitch_value, ratio(currentPitch)),
                    valueRange = 0.5f..2f,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
            ) {
                SecondaryButton(stringResource(R.string.player_action_reset), { onApply(1f, 1f); onDismiss() }, Modifier.weight(1f))
                PrimaryButton(
                    stringResource(R.string.player_action_apply),
                    { onApply(currentSpeed, currentPitch); onDismiss() },
                    Modifier.weight(1f),
                )
            }
        }
    }
}

private fun ratio(value: Float): String = String.format(Locale.getDefault(), "%.2f", value)

@Composable
internal fun SleepResumeSheet(
    range: fr.synxio.player.playback.SleepRange,
    files: List<fr.synxio.player.data.model.Song>,
    onResume: (fr.synxio.player.playback.BookPoint) -> Unit,
    dismiss: () -> Unit,
) {
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.aurora_sleep_resume)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
            val options = listOf(
                R.string.aurora_sleep_end to range.end,
                R.string.aurora_sleep_short to range.rewind(files, 30_000),
                R.string.aurora_sleep_long to range.rewind(files, 120_000),
                R.string.aurora_sleep_start to range.start,
            )
            options.forEach { (label, point) ->
                val file = files.firstOrNull { it.id == point?.songId }
                if (point != null && file != null) {
                    fr.synxio.player.ui.design.TrackRow(
                        title = stringResource(label),
                        subtitle = "${file.title} · ${point.positionMs.asDuration()}",
                        onClick = { onResume(point); dismiss() },
                    )
                }
            }
        }
    }
}

@Composable
internal fun OutputProfileSheet(
    viewModel: fr.synxio.player.ui.viewmodel.AppViewModel,
    settings: fr.synxio.player.core.prefs.Settings,
    output: fr.synxio.player.playback.AudioOutput,
    onEqualizer: () -> Unit,
    dismiss: () -> Unit,
) {
    var confirm by remember(output) { mutableStateOf(false) }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.aurora_device_profile)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(output.name, Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                style = CalmTheme.type.title, color = CalmTheme.colors.ink)
            SwitchRow(
                title = stringResource(R.string.aurora_profile_use),
                subtitle = stringResource(R.string.aurora_profile_hint),
                checked = settings.outputProfile,
                onCheckedChange = { enabled ->
                    if (enabled) viewModel.setOutputProfile(output, true) else confirm = true
                },
            )
            if (settings.outputProfile) {
                SliderRow(
                    title = stringResource(R.string.settings_crossfade_title),
                    value = settings.crossfadeMs / 1000f,
                    onValueChange = { viewModel.setProfileFade(it.toInt()) },
                    valueLabel = "${settings.crossfadeMs / 1000} s",
                    valueRange = 0f..12f, steps = 11,
                )
                SwitchRow(stringResource(R.string.aurora_normalize), settings.normalizeVolume,
                    { viewModel.setProfileNormalization(it) })
                if (settings.normalizeVolume) {
                    SliderRow(
                        title = stringResource(R.string.settings_normalize_target_title),
                        value = settings.normalizeTargetDbfs,
                        onValueChange = { viewModel.setProfileTarget(it) },
                        valueLabel = "${settings.normalizeTargetDbfs.toInt()} dB",
                        valueRange = -24f..-6f, steps = 17,
                    )
                }
                SwitchRow(stringResource(R.string.player_eq_enable), settings.equalizerEnabled,
                    { viewModel.setProfileEq(it) })
                SecondaryButton(stringResource(R.string.player_eq_title), onEqualizer,
                    Modifier.fillMaxWidth().padding(Space.screen))
            }
        }
    }
    if (confirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.aurora_profile_remove)) },
            text = { Text(stringResource(R.string.aurora_profile_reset)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    viewModel.setOutputProfile(output, false)
                    confirm = false
                }) { Text(stringResource(R.string.aurora_profile_remove)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirm = false }) {
                    Text(stringResource(R.string.common_action_cancel))
                }
            },
        )
    }
}
