package fr.synxio.player.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.ui.design.IconBadge
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.auroraPanel

@Immutable
data class SettingsHubState(
    val query: String = "",
    val results: List<SettingEntry> = emptyList(),
    val trackCount: Int? = null,
)

@Immutable
data class SettingsHubActions(
    val onBack: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onOpenDestination: (SettingsDestination) -> Unit = {},
)

fun settingsHubState(query: String, catalog: List<SettingEntry>): SettingsHubState =
    SettingsHubState(query, if (query.isBlank()) emptyList() else SettingsSearch.search(query, catalog))

@Composable
fun SettingsHubRoute(
    onBack: () -> Unit,
    onOpenDestination: (SettingsDestination) -> Unit,
    modifier: Modifier = Modifier,
    trackCount: Int? = null,
) {
    val context = LocalContext.current
    val catalog = remember(context) { SettingsCatalog.entries(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val state = remember(query, catalog, trackCount) { settingsHubState(query, catalog).copy(trackCount = trackCount) }
    SettingsHubScreen(state, SettingsHubActions(onBack, { query = it }, onOpenDestination), modifier)
}

/** A compact hub with semantic headings and a layout based on the actual available width. */
@Composable
fun SettingsHubScreen(state: SettingsHubState, actions: SettingsHubActions, modifier: Modifier = Modifier) {
    SettingsPageScaffold(stringResource(R.string.nav_settings), actions.onBack, modifier, wide = true) {
        if (state.query.isBlank()) LocalProfileHeader(state.trackCount)
        SearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(R.string.settings_search_placeholder),
            label = stringResource(R.string.settings_hub_search_label),
            clearLabel = stringResource(R.string.settings_search_clear),
        )
        Spacer(Modifier.height(8.dp))
        when {
            state.query.isBlank() -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 740.dp && LocalDensity.current.fontScale <= 1.25f
                if (twoColumns) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Column(Modifier.weight(1f)) {
                            SettingsCenter.groups.take(2).forEach { Group(it, actions.onOpenDestination) }
                        }
                        Column(Modifier.weight(1f)) {
                            SettingsCenter.groups.drop(2).forEach { Group(it, actions.onOpenDestination) }
                        }
                    }
                } else {
                    Column { SettingsCenter.groups.forEach { Group(it, actions.onOpenDestination) } }
                }
            }
            state.results.isEmpty() -> {
                CenterHeading(stringResource(R.string.settings_search_empty_title))
                SettingNote(stringResource(R.string.settings_search_empty_hint))
            }
            else -> {
                CenterHeading(stringResource(R.string.settings_search_results_title))
                SettingsGroupPanel {
                    state.results.forEach { entry ->
                        val destination = SettingsCenter.forEntry(entry) ?: return@forEach
                        val categoryTitle = stringResource(destination.title)
                        CenterRow(
                            destination, entry.title,
                            if (categoryTitle == entry.sectionTitle) categoryTitle else stringResource(R.string.settings_search_result_path, categoryTitle, entry.sectionTitle),
                        ) { actions.onOpenDestination(destination) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalProfileHeader(trackCount: Int?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 10.dp)
            .auroraPanel(16.dp, .14f).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(Icons.Rounded.Person)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings_center_local), style = CalmTheme.type.bodyStrong, color = CalmTheme.colors.ink)
            val detail = trackCount?.let { pluralStringResource(R.plurals.settings_center_tracks, it, it) }
                ?: stringResource(R.string.settings_center_local_desc)
            Text(detail, style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted)
        }
        Text(BuildConfig.VERSION_NAME, style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted)
    }
}

@Composable
private fun Group(group: SettingsGroup, onOpen: (SettingsDestination) -> Unit) {
    CenterHeading(stringResource(group.title))
    SettingsGroupPanel {
        group.destinations.forEach { destination ->
            CenterRow(destination, stringResource(destination.title), stringResource(destination.description)) { onOpen(destination) }
        }
    }
}

@Composable
internal fun CenterHeading(title: String) {
    Text(
        title, style = CalmTheme.type.bodyStrong, color = CalmTheme.colors.accent,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 12.dp).semantics { heading() },
    )
}

@Composable
private fun SettingsGroupPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen).auroraPanel(16.dp, .12f).padding(vertical = 3.dp), content = content)
}

@Composable
private fun CenterRow(destination: SettingsDestination, title: String, description: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(destination.icon, Modifier.size(36.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = CalmTheme.type.bodyStrong, color = CalmTheme.colors.ink)
            Text(description, style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = CalmTheme.colors.inkFaint, modifier = Modifier.size(20.dp))
    }
}
