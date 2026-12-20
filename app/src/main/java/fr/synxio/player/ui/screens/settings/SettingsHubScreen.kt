package fr.synxio.player.ui.screens.settings

import fr.synxio.player.ui.theme.calm.auroraPanel
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.design.IconBadge
import androidx.compose.foundation.layout.Spacer
import fr.synxio.player.ui.design.RowGroup
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.theme.calm.Space

/** État du hub : la recherche saisie et ses résultats (vides tant que rien n'est saisi). */
@Immutable
data class SettingsHubState(
    val query: String = "",
    val results: List<SettingEntry> = emptyList(),
)

@Immutable
data class SettingsHubActions(
    val onBack: () -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onOpenPage: (SettingsPage) -> Unit = {},
)

/** État du hub pour [query] dans [catalog] ; fonction pure. */
fun settingsHubState(query: String, catalog: List<SettingEntry>): SettingsHubState =
    SettingsHubState(query = query, results = if (query.isBlank()) emptyList() else SettingsSearch.search(query, catalog))

/**
 * Point d'entrée de la route `settings` (icône de l'Accueil, « Toi ») : la recherche porte sur le
 * catalogue résolu dans la langue de l'app.
 */
@Composable
fun SettingsHubRoute(onBack: () -> Unit, onOpenPage: (SettingsPage) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val catalog = remember(context) { SettingsCatalog.entries(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val state = remember(query, catalog) { settingsHubState(query, catalog) }
    SettingsHubScreen(
        state = state,
        actions = SettingsHubActions(onBack = onBack, onQueryChange = { query = it }, onOpenPage = onOpenPage),
        modifier = modifier,
    )
}

/** Hub des Réglages : recherche en tête, puis les sept pages ; pendant une recherche, ses résultats. */
@Composable
fun SettingsHubScreen(state: SettingsHubState, actions: SettingsHubActions, modifier: Modifier = Modifier) {
    SettingsPageScaffold(title = stringResource(R.string.nav_settings), onBack = actions.onBack, modifier = modifier) {
        SearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(R.string.settings_search_placeholder),
            label = stringResource(R.string.settings_hub_search_label),
            clearLabel = stringResource(R.string.settings_search_clear),
        )
        Spacer(Modifier.height(Space.m))
        when {
            state.query.isBlank() -> {
                val pages = listOf(SettingsPage.APPEARANCE, SettingsPage.LIBRARY,
                    SettingsPage.PLAYBACK, SettingsPage.SOUND, SettingsPage.LYRICS,
                    SettingsPage.CONNECTIONS, SettingsPage.PRIVACY)
                val width = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize.width
                val largeText = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
                val columns = when {
                    largeText || width < 360.dp -> 1
                    width >= 800.dp -> 3
                    else -> 2
                }
                pages.chunked(columns).forEach { group ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 5.dp)
                        .height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        group.forEach { page ->
                            Column(Modifier.weight(1f).fillMaxHeight().auroraPanel(18.dp, .18f)
                                .clickable(role = Role.Button) { actions.onOpenPage(page) }.padding(14.dp)) {
                                IconBadge(page.icon)
                                Spacer(Modifier.height(10.dp))
                                Text(stringResource(page.titleRes), color = CalmTheme.colors.ink, style = CalmTheme.type.bodyStrong)
                                Text(stringResource(page.subtitleRes), color = CalmTheme.colors.inkMuted,
                                    style = CalmTheme.type.caption)
                            }
                        }
                    }
                }
            }
            state.results.isEmpty() -> {
                SectionHeader(title = stringResource(R.string.settings_search_empty_title))
                SettingNote(stringResource(R.string.settings_search_empty_hint))
            }
            else -> {
                SectionHeader(title = stringResource(R.string.settings_search_results_title))
                RowGroup {
                    state.results.forEach { entry ->
                        NavRow(
                            icon = entry.page.icon,
                            title = entry.title,
                            subtitle = stringResource(R.string.settings_search_result_path, entry.pageTitle, entry.sectionTitle),
                            onClick = { actions.onOpenPage(entry.page) },
                        )
                    }
                }
            }
        }
    }
}
