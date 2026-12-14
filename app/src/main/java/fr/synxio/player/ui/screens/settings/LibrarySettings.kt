package fr.synxio.player.ui.screens.settings

import androidx.compose.foundation.layout.Column
import fr.synxio.player.ui.design.LocalRowInset
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.data.meta.EnrichProgress
import fr.synxio.player.data.meta.MetadataStats
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.repo.AnalysisProgress
import fr.synxio.player.ui.components.overallFraction
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import java.text.DateFormat
import java.util.Date

/** Page Bibliothèque : indexation, outils, métadonnées, analyse du son, statistiques. */
@Immutable
data class LibrarySettingsState(
    val settings: Settings,
    /** Version GitHub sans accès aux images : la ligne « Lire les images des dossiers » est proposée. */
    val needsImagePermission: Boolean = false,
    val selectedImagesOnly: Boolean = false,
    val songCount: Int = 0,
    val totalDurationMs: Long = 0L,
    /** Dernière synchronisation (epoch ms), nulle si jamais faite. */
    val lastScanAt: Long? = null,
    val metadata: EnrichProgress = EnrichProgress(),
    val metadataStats: MetadataStats? = null,
    val fingerprints: AnalysisProgress = AnalysisProgress(),
    /** Titres dont le son n'est pas encore analysé (radio, transitions). */
    val pendingFingerprints: Int = 0,
)

/** Actions de la page Bibliothèque ; chacune ne fait rien par défaut. */
interface LibrarySettingsActions {
    fun onBack() {}
    fun setMinDuration(seconds: Int) {}
    fun setDefaultTab(tab: LibraryTab) {}
    fun rescan() {}
    fun openTagWorkshop() {}
    fun openDuplicates() {}
    fun openAdvancedSearch() {}
    fun setOnlineMetadata(value: Boolean) {}
    fun requestImages() {}
    fun reanalyseMetadata() {}
    fun analyseFingerprints() {}
    fun cancelFingerprints() {}
    fun resetFingerprints() {}
    fun setAnalyseOnlyWhenCharging(value: Boolean) {}
    fun openStats() {}
}

@Composable
fun LibrarySettingsScreen(state: LibrarySettingsState, actions: LibrarySettingsActions, modifier: Modifier = Modifier) {
    val s = state.settings
    val page = SettingsPage.LIBRARY
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        SettingsSection(page, "index") {
            SliderRow(
                title = stringResource(R.string.settings_min_duration_title),
                value = s.minDurationSec.toFloat(),
                onValueChange = { actions.setMinDuration(it.toInt()) },
                valueLabel = if (s.minDurationSec < 1) stringResource(R.string.settings_min_duration_none) else "${s.minDurationSec} s",
                valueRange = 0f..120f,
                steps = 11,
            )
            SettingNote(stringResource(R.string.settings_min_duration_subtitle))
            val tabs = LibraryTab.entries
            ChipsSetting(
                title = stringResource(R.string.settings_default_tab_title),
                options = tabs.map { it.label() },
                selectedIndex = tabs.indexOf(s.defaultTab),
                onSelect = { actions.setDefaultTab(tabs[it]) },
            )
        }

        SettingsSection(page, "tools") {
            val lastSync = state.lastScanAt?.takeIf { it > 0 }?.let {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
            }
            LinkRow(
                title = stringResource(R.string.settings_rescan_title),
                subtitle = listOfNotNull(
                    "${songsCount(state.songCount)} · ${longDuration(state.totalDurationMs)}",
                    lastSync?.let { stringResource(R.string.settings_scan_last_sync, it) },
                ).joinToString("\n"),
                onClick = actions::rescan,
            )
            LinkRow(
                title = stringResource(R.string.settings_tag_workshop_title),
                subtitle = stringResource(R.string.settings_tag_workshop_subtitle),
                onClick = actions::openTagWorkshop,
            )
            LinkRow(
                title = stringResource(R.string.settings_duplicates_title),
                subtitle = stringResource(R.string.settings_duplicates_subtitle),
                onClick = actions::openDuplicates,
            )
            LinkRow(
                title = stringResource(R.string.settings_advanced_search_title),
                subtitle = stringResource(R.string.settings_advanced_search_subtitle),
                onClick = actions::openAdvancedSearch,
            )
        }

        SettingsSection(page, "metadata") {
            MetadataStatus(state.metadata, state.metadataStats)
            SwitchRow(
                title = stringResource(R.string.settings_online_metadata_title),
                subtitle = stringResource(R.string.settings_online_metadata_subtitle),
                checked = s.onlineMetadataEnabled,
                onCheckedChange = actions::setOnlineMetadata,
            )
            if (state.needsImagePermission) {
                LinkRow(
                    title = stringResource(R.string.settings_folder_images_title),
                    subtitle = stringResource(if (state.selectedImagesOnly) R.string.settings_folder_images_partial else R.string.settings_folder_images_subtitle),
                    onClick = actions::requestImages,
                )
            }
            LinkRow(
                title = stringResource(R.string.settings_reanalyse_title),
                subtitle = stringResource(R.string.settings_reanalyse_subtitle),
                onClick = actions::reanalyseMetadata,
            )
        }

        SettingsSection(page, "radio") {
            when (workStage(state.fingerprints.running, state.pendingFingerprints)) {
                WorkStage.RUNNING -> ProgressRow(
                    label = stringResource(R.string.settings_fingerprint_progress, state.fingerprints.done, state.fingerprints.total),
                    fraction = state.fingerprints.fraction,
                    actionLabel = stringResource(R.string.settings_action_stop),
                    onAction = actions::cancelFingerprints,
                )
                WorkStage.PENDING -> SettingRow(
                    title = pluralStringResource(R.plurals.settings_fingerprint_analyse_count, state.pendingFingerprints, state.pendingFingerprints),
                    subtitle = stringResource(R.string.settings_fingerprint_pending_subtitle),
                    onClick = actions::analyseFingerprints,
                )
                WorkStage.DONE -> SettingRow(
                    title = stringResource(R.string.settings_fingerprint_done_title),
                    subtitle = stringResource(R.string.settings_fingerprint_done_subtitle),
                    onClick = actions::resetFingerprints,
                )
            }
            SwitchRow(
                title = stringResource(R.string.settings_analyse_charging_title),
                subtitle = stringResource(R.string.settings_analyse_charging_subtitle),
                checked = s.analyseOnlyWhenCharging,
                onCheckedChange = actions::setAnalyseOnlyWhenCharging,
            )
        }

        SettingsSection(page, "stats") {
            LinkRow(
                title = stringResource(R.string.settings_stats_title),
                subtitle = stringResource(R.string.settings_stats_subtitle),
                onClick = actions::openStats,
            )
        }
    }
}

/** Bilan de la cascade de métadonnées, ou son avancement en cours. */
@Composable
private fun MetadataStatus(progress: EnrichProgress, stats: MetadataStats?) {
    val c = CalmTheme.colors
    val heading = if (progress.running) {
        buildString {
            append(progress.phase.labelRes?.let { stringResource(it) }.orEmpty())
            if (progress.total > 0) append(" · ${progress.done}/${progress.total}")
        }
    } else {
        stringResource(R.string.settings_metadata_done_title)
    }
    val summary = when {
        stats == null && progress.running -> stringResource(R.string.settings_metadata_running_hint)
        stats == null -> stringResource(R.string.settings_metadata_waiting_hint)
        else -> buildList {
            add(songsCount(stats.total))
            add(
                if (stats.unknownArtist == 0) stringResource(R.string.settings_metadata_all_artists)
                else stringResource(R.string.settings_metadata_unknown_artists, stats.unknownArtist),
            )
            add(
                if (stats.noArtwork == 0) stringResource(R.string.settings_metadata_all_artwork)
                else stringResource(R.string.settings_metadata_no_artwork, stats.noArtwork),
            )
            if (stats.fromOnline > 0) add(pluralStringResource(R.plurals.settings_metadata_online_count, stats.fromOnline, stats.fromOnline))
        }.joinToString(" · ")
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Space.m).semantics(mergeDescendants = true) {},
    ) {
        Text(heading, style = CalmTheme.type.body, color = c.ink)
        Text(summary, style = CalmTheme.type.caption, color = c.inkMuted)
        if (progress.running) {
            Spacer(Modifier.height(Space.s))
            LinearProgressIndicator(
                progress = { progress.overallFraction() },
                modifier = Modifier.fillMaxWidth(),
                color = c.accent,
                trackColor = c.surfaceSunken,
            )
        }
    }
}
