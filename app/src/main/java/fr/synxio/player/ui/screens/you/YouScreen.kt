package fr.synxio.player.ui.screens.you

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.design.RowGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.ui.design.DestinationHeader
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.theme.calm.Space

/** Les trois groupes du hub « Toi » (spec 7.0, §2.1). */
enum class YouSection(@StringRes val titleRes: Int) {
    LISTENING(R.string.you_section_listening),
    MODES(R.string.you_section_modes),
    TOOLS(R.string.you_section_tools),
}

/**
 * Une entrée du hub, dans l'ordre d'affichage. [section] nulle : entrées de fin de liste
 * (Réglages, À propos), hors groupe.
 */
enum class YouEntry(@StringRes val titleRes: Int, val icon: ImageVector, val section: YouSection?) {
    STATS(R.string.you_stats, Icons.Rounded.Insights, YouSection.LISTENING),
    RECAP(R.string.you_recap, Icons.Rounded.AutoAwesome, YouSection.LISTENING),
    HISTORY(R.string.you_history, Icons.Rounded.History, YouSection.LISTENING),
    DRIVE(R.string.you_drive, Icons.Rounded.DirectionsCar, YouSection.MODES),
    RUN(R.string.you_run, Icons.AutoMirrored.Rounded.DirectionsRun, YouSection.MODES),
    PARTY(R.string.you_party, Icons.Rounded.Celebration, YouSection.MODES),
    ALARMS(R.string.you_alarms, Icons.Rounded.Alarm, YouSection.MODES),
    EQUALIZER(R.string.you_equalizer, Icons.Rounded.Equalizer, YouSection.TOOLS),
    REPAIR(R.string.you_repair, Icons.Rounded.AutoFixHigh, YouSection.TOOLS),
    DUPLICATES(R.string.you_duplicates, Icons.Rounded.ContentCopy, YouSection.TOOLS),
    BACKUP(R.string.you_backup, Icons.Rounded.Backup, YouSection.TOOLS),
    /** Téléchargement yt-dlp : version GitHub seulement ([YouState.showDownload]). */
    DOWNLOAD(R.string.you_download, Icons.Rounded.Download, YouSection.TOOLS),
    SETTINGS(R.string.you_settings, Icons.Rounded.Settings, null),
    ABOUT(R.string.you_about, Icons.Rounded.Info, null),
}

@Immutable
data class YouState(val showDownload: Boolean)

@Immutable
data class YouActions(val onOpen: (YouEntry) -> Unit)

/** Point d'entrée de la destination « Toi » : rien à collecter, l'état vient de la saveur. */
@Composable
fun YouRoute(onOpen: (YouEntry) -> Unit, modifier: Modifier = Modifier) {
    YouScreen(
        state = YouState(showDownload = StoreFeatures.YTDLP_DOWNLOAD),
        actions = YouActions(onOpen = onOpen),
        modifier = modifier,
    )
}

/** Hub « Toi » : Écoute, Modes, Outils, puis Réglages et À propos. Sans état. */
@Composable
fun YouScreen(state: YouState, actions: YouActions, modifier: Modifier = Modifier) {
    val visible = YouEntry.entries.filter { it != YouEntry.DOWNLOAD || state.showDownload }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        DestinationHeader(title = stringResource(R.string.nav_you))
        YouSection.entries.forEach { section ->
            Spacer(Modifier.height(Space.s))
            SectionHeader(title = stringResource(section.titleRes))
            val entries = visible.filter { it.section == section }
            if (section == YouSection.MODES && LocalDensity.current.fontScale <= 1.3f) {
                RowGroup {
                    entries.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth()) {
                            pair.forEach { entry ->
                                Row(Modifier.weight(1f).heightIn(min = 60.dp)
                                    .clickable(role = Role.Button) { actions.onOpen(entry) }
                                    .padding(horizontal = Space.m, vertical = Space.s),
                                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(entry.icon, null, tint = CalmTheme.colors.accent)
                                    Text(stringResource(entry.titleRes), style = CalmTheme.type.label, color = CalmTheme.colors.ink)
                                }
                            }
                        }
                    }
                }
            } else RowGroup { entries.forEach { EntryRow(it, actions) } }
        }
        Spacer(Modifier.height(Space.l))
        RowGroup { visible.filter { it.section == null }.forEach { entry -> EntryRow(entry, actions) } }
        Spacer(Modifier.height(Space.xxl))
    }
}

@Composable
private fun EntryRow(entry: YouEntry, actions: YouActions) {
    NavRow(icon = entry.icon, title = stringResource(entry.titleRes), onClick = { actions.onOpen(entry) })
}
