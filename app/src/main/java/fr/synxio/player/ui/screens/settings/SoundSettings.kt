package fr.synxio.player.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.data.repo.LoudnessProgress
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.design.SwitchRow

/** Page Son : égaliseur (lien), normalisation et son analyse, protection auditive. */
@Immutable
data class SoundSettingsState(
    val settings: Settings,
    val loudness: LoudnessProgress = LoudnessProgress(),
    /** Titres dont le volume n'est pas encore mesuré. */
    val pendingLoudness: Int = 0,
    val nominalSampleRate: Int? = null,
)

/** Actions de la page Son ; chacune ne fait rien par défaut. */
interface SoundSettingsActions {
    fun onBack() {}
    fun openEqualizer() {}
    fun setNormalizeVolume(value: Boolean) {}
    fun setNormalizeTargetDbfs(value: Float) {}
    fun analyseLoudness() {}
    fun cancelLoudness() {}
    fun resetLoudness() {}
    fun setMaxVolumeLimit(value: Boolean) {}
    fun setMaxVolumeValue(value: Float) {}
}

@Composable
fun SoundSettingsScreen(state: SoundSettingsState, actions: SoundSettingsActions, modifier: Modifier = Modifier) {
    val s = state.settings
    val page = SettingsPage.SOUND
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        SettingsSection(page, "eq") {
            LinkRow(
                title = stringResource(R.string.settings_eq_open_title),
                subtitle = stringResource(if (s.equalizerEnabled) R.string.settings_eq_open_subtitle_on else R.string.settings_eq_open_subtitle_off),
                onClick = actions::openEqualizer,
            )
            SettingNote(stringResource(R.string.settings_eq_note))
            state.nominalSampleRate?.let { rate ->
                SettingRow(title = stringResource(R.string.settings_center_audio_device), subtitle = stringResource(R.string.settings_center_audio_rate, rate))
                SettingNote(stringResource(R.string.settings_center_audio_rate_note))
            }
        }

        // Interrupteur, analyse et niveau cible vont ensemble : l'analyse n'est pas une option,
        // c'est la condition pour que l'interrupteur produise un effet.
        SettingsSection(page, "normalize") {
            SwitchRow(
                title = stringResource(R.string.settings_normalize_title),
                subtitle = stringResource(R.string.settings_normalize_subtitle),
                checked = s.normalizeVolume,
                onCheckedChange = actions::setNormalizeVolume,
            )
            if (s.normalizeVolume) {
                when (workStage(state.loudness.running, state.pendingLoudness)) {
                    WorkStage.RUNNING -> ProgressRow(
                        label = stringResource(R.string.settings_normalize_progress, state.loudness.done, state.loudness.total),
                        fraction = state.loudness.fraction,
                        actionLabel = stringResource(R.string.settings_normalize_stop),
                        onAction = actions::cancelLoudness,
                    )
                    WorkStage.PENDING -> SettingRow(
                        title = pluralStringResource(R.plurals.settings_normalize_analyse_count, state.pendingLoudness, state.pendingLoudness),
                        subtitle = stringResource(R.string.settings_normalize_pending_subtitle),
                        onClick = actions::analyseLoudness,
                    )
                    WorkStage.DONE -> SettingRow(
                        title = stringResource(R.string.settings_normalize_done_title),
                        subtitle = stringResource(R.string.settings_normalize_done_subtitle),
                        onClick = actions::resetLoudness,
                    )
                }
                SliderRow(
                    title = stringResource(R.string.settings_normalize_target_title),
                    value = s.normalizeTargetDbfs,
                    onValueChange = actions::setNormalizeTargetDbfs,
                    valueLabel = "${s.normalizeTargetDbfs.toInt()} dB",
                    valueRange = -24f..-6f,
                    steps = 17,
                )
                SettingNote(stringResource(R.string.settings_normalize_target_subtitle))
            }
        }

        SettingsSection(page, "limit") {
            SwitchRow(
                title = stringResource(R.string.settings_volume_limit_title),
                subtitle = stringResource(R.string.settings_volume_limit_subtitle),
                checked = s.maxVolumeLimit,
                onCheckedChange = actions::setMaxVolumeLimit,
            )
            if (s.maxVolumeLimit) {
                SliderRow(
                    title = stringResource(R.string.settings_volume_max_title),
                    value = s.maxVolumeValue,
                    onValueChange = actions::setMaxVolumeValue,
                    valueLabel = "${(s.maxVolumeValue * 100).toInt()}%",
                    valueRange = 0.5f..1f,
                    steps = 5,
                )
                SettingNote(stringResource(R.string.settings_volume_max_subtitle))
            }
        }
    }
}
