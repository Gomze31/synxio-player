package fr.synxio.player.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.playback.engine.CrossfadeCurve
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.design.SwitchRow

/** Page Lecture : fondu, file d'attente, reprise et casque, minuterie, réveil. */
@Immutable
data class PlaybackSettingsState(
    val settings: Settings,
    /** Des titres ont leurs bornes de son analysées : « Caler sur l'énergie » a un effet. */
    val hasTraits: Boolean = false,
)

/** Actions de la page Lecture ; chacune ne fait rien par défaut. */
interface PlaybackSettingsActions {
    fun onBack() {}
    fun setCrossfade(ms: Int) {}
    fun setCrossfadeCurve(value: CrossfadeCurve) {}
    fun setCrossfadeEnergyAligned(value: Boolean) {}
    fun setSkipSilence(value: Boolean) {}
    fun setAutoDj(value: Boolean) {}
    fun setShuffleSkipsDisliked(value: Boolean) {}
    fun setRememberQueue(value: Boolean) {}
    fun setAutoRewindSec(value: Int) {}
    fun setResumeOnHeadsetConnect(value: Boolean) {}
    fun setHeadsetMultiClick(value: Boolean) {}
    fun setStopAfterInactivity(minutes: Int) {}
    fun setStillnessPauseMin(minutes: Int) {}
    fun openAlarms() {}
}

private val RewindValues = listOf(0, 3, 5)
private val StillnessValues = listOf(5, 10, 20)

@Composable
fun PlaybackSettingsScreen(state: PlaybackSettingsState, actions: PlaybackSettingsActions, modifier: Modifier = Modifier) {
    val s = state.settings
    val page = SettingsPage.PLAYBACK
    val off = stringResource(R.string.settings_state_off)
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        SettingsSection(page, "transitions") {
            SliderRow(
                title = stringResource(R.string.settings_crossfade_title),
                value = s.crossfadeMs / 1000f,
                onValueChange = { actions.setCrossfade((it * 1000).toInt()) },
                valueLabel = if (s.crossfadeMs < 500) off else "${s.crossfadeMs / 1000} s",
                valueRange = 0f..12f,
                steps = 11,
            )
            SettingNote(stringResource(R.string.settings_crossfade_subtitle))
            val curves = CrossfadeCurve.entries
            ChipsSetting(
                title = stringResource(R.string.settings_crossfade_curve_title),
                subtitle = stringResource(s.crossfadeCurve.descriptionRes),
                options = curves.map { stringResource(it.labelRes) },
                selectedIndex = curves.indexOf(s.crossfadeCurve),
                onSelect = { actions.setCrossfadeCurve(curves[it]) },
            )
            SwitchRow(
                title = stringResource(R.string.settings_crossfade_energy_title),
                subtitle = stringResource(
                    if (state.hasTraits) R.string.settings_crossfade_energy_subtitle else R.string.settings_crossfade_energy_unavailable,
                ),
                checked = s.crossfadeEnergyAligned && state.hasTraits,
                onCheckedChange = actions::setCrossfadeEnergyAligned,
                enabled = state.hasTraits,
            )
            SwitchRow(
                title = stringResource(R.string.settings_skip_silence_title),
                subtitle = stringResource(R.string.settings_skip_silence_subtitle),
                checked = s.skipSilence,
                onCheckedChange = actions::setSkipSilence,
            )
        }

        SettingsSection(page, "queue") {
            SwitchRow(
                title = stringResource(R.string.settings_catalog_auto_dj),
                subtitle = stringResource(R.string.settings_auto_dj_subtitle),
                checked = s.autoDjEnabled,
                onCheckedChange = actions::setAutoDj,
            )
            SwitchRow(
                title = stringResource(R.string.settings_shuffle_skips_title),
                subtitle = stringResource(R.string.settings_shuffle_skips_subtitle),
                checked = s.shuffleSkipsDisliked,
                onCheckedChange = actions::setShuffleSkipsDisliked,
            )
            SwitchRow(
                title = stringResource(R.string.settings_remember_queue_title),
                subtitle = stringResource(R.string.settings_remember_queue_subtitle),
                checked = s.rememberQueue,
                onCheckedChange = actions::setRememberQueue,
            )
        }

        SettingsSection(page, "resume") {
            ChipsSetting(
                title = stringResource(R.string.settings_rewind_title),
                subtitle = when (s.autoRewindSec) {
                    3 -> stringResource(R.string.settings_rewind_3s_description)
                    5 -> stringResource(R.string.settings_rewind_5s_description)
                    else -> null
                },
                options = listOf(off, "3 s", "5 s"),
                selectedIndex = RewindValues.indexOf(s.autoRewindSec).coerceAtLeast(0),
                onSelect = { actions.setAutoRewindSec(RewindValues[it]) },
            )
            SwitchRow(
                title = stringResource(R.string.settings_resume_headset_title),
                subtitle = stringResource(R.string.settings_resume_headset_subtitle),
                checked = s.resumeOnHeadsetConnect,
                onCheckedChange = actions::setResumeOnHeadsetConnect,
            )
            SwitchRow(
                title = stringResource(R.string.settings_headset_gestures_title),
                subtitle = stringResource(R.string.settings_headset_gestures_subtitle),
                checked = s.headsetMultiClick,
                onCheckedChange = actions::setHeadsetMultiClick,
            )
        }

        SettingsSection(page, "sleep") {
            SwitchRow(
                title = stringResource(R.string.settings_inactivity_title),
                subtitle = stringResource(R.string.settings_inactivity_subtitle),
                checked = s.stopAfterInactivityMin > 0,
                onCheckedChange = { actions.setStopAfterInactivity(if (it) 30 else 0) },
            )
            if (s.stopAfterInactivityMin > 0) {
                SliderRow(
                    title = stringResource(R.string.settings_inactivity_duration_title),
                    value = s.stopAfterInactivityMin.toFloat().coerceIn(5f, 120f),
                    onValueChange = { actions.setStopAfterInactivity(it.toInt()) },
                    valueLabel = "${s.stopAfterInactivityMin} min",
                    valueRange = 5f..120f,
                    steps = 22,
                )
                SettingNote(stringResource(R.string.settings_inactivity_duration_subtitle))
            }
            ChipsSetting(
                title = stringResource(R.string.settings_stillness_title),
                options = StillnessValues.map { "$it min" },
                selectedIndex = StillnessValues.indexOf(s.stillnessPauseMin).coerceAtLeast(0),
                onSelect = { actions.setStillnessPauseMin(StillnessValues[it]) },
            )
        }

        SettingsSection(page, "alarms") {
            LinkRow(
                title = stringResource(R.string.settings_alarms_title),
                subtitle = stringResource(R.string.settings_alarms_subtitle),
                onClick = actions::openAlarms,
            )
        }
    }
}
