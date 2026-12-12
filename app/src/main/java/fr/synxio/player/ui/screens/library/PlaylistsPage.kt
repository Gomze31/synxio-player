package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.repo.RulePlaylist
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.design.NameSheet
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.OptionsSheet
import fr.synxio.player.ui.design.SheetOption

/**
 * Page Playlists, en trois familles dans un ordre stable : les playlists de l'utilisateur
 * (Favoris en tête), ses playlists à règles, puis les sélections calculées par Synxio. Chaque
 * section garde son titre même vide : on sait où se rangera ce qu'on crée.
 */
@Composable
internal fun PlaylistsPage(state: LibraryState, actions: LibraryActions, modifier: Modifier) {
    var menuFor by remember { mutableStateOf<Playlist?>(null) }
    var renaming by remember { mutableStateOf<Playlist?>(null) }
    var deleting by remember { mutableStateOf<Playlist?>(null) }
    var ruleMenuFor by remember { mutableStateOf<RulePlaylist?>(null) }
    var deletingRule by remember { mutableStateOf<RulePlaylist?>(null) }

    LazyColumn(modifier.testTag(LIBRARY_LIST_TAG), contentPadding = PaddingValues(bottom = Space.xxl)) {
        item(key = "mine-title") { SectionHeader(stringResource(R.string.library_playlists_mine_title)) }
        item(key = "favorites") {
            val favorites = state.favorites
            TrackRow(
                title = stringResource(R.string.library_favorites_title),
                subtitle = if (favorites.isEmpty()) {
                    stringResource(R.string.library_favorites_empty_hint)
                } else {
                    "${songsCount(favorites.size)} · ${favorites.sumOf { it.durationMs }.asDuration()}"
                },
                artworkModel = favorites.firstOrNull()?.artworkUri,
                onClick = actions.onPlayFavorites,
            )
        }
        if (state.playlists.isEmpty()) {
            item(key = "mine-empty") { InlineHint(stringResource(R.string.library_playlists_empty_text)) }
        }
        items(state.playlists, key = { "playlist-${it.id}" }, contentType = { "row" }) { playlist ->
            TrackRow(
                title = playlist.name,
                subtitle = "${songsCount(playlist.songCount)} · ${playlist.durationMs.asDuration()}",
                artworkModel = playlist.artworkUris.firstOrNull(),
                onClick = { actions.onOpenPlaylist(playlist.id) },
                trailing = { OptionsButton(playlist.name) { menuFor = playlist } },
            )
        }
        item(key = "import") {
            NavRow(Icons.Rounded.FileUpload, stringResource(R.string.library_playlists_import_m3u), actions.onImportPlaylist)
        }

        item(key = "rules-title") { SectionHeader(stringResource(R.string.library_rules_title)) }
        if (state.rulePlaylists.isEmpty()) {
            item(key = "rules-empty") { InlineHint(stringResource(R.string.library_rules_empty_text)) }
        }
        items(state.rulePlaylists, key = { "rule-${it.id}" }, contentType = { "row" }) { rule ->
            val criteria = rule.rules.rules.size
            TrackRow(
                title = rule.name,
                subtitle = "${songsCount(rule.songCount)} · ${pluralStringResource(R.plurals.library_rule_criteria_count, criteria, criteria)}",
                artworkModel = rule.songs.firstOrNull()?.artworkUri,
                onClick = { actions.onOpenRulePlaylist(rule.id) },
                trailing = { OptionsButton(rule.name) { ruleMenuFor = rule } },
            )
        }
        item(key = "rules-new") {
            NavRow(Icons.Rounded.FilterAlt, stringResource(R.string.library_rules_new_rule), actions.onCreateRulePlaylist)
        }
        item(key = "rules-sentence") {
            NavRow(Icons.Rounded.AutoAwesome, stringResource(R.string.library_rules_new_from_sentence), actions.onDescribePlaylist)
        }

        if (state.smartPlaylists.isNotEmpty()) {
            item(key = "smart-title") { SectionHeader(stringResource(R.string.library_smart_section_title)) }
            items(state.smartPlaylists, key = { "smart-${it.id.name}" }, contentType = { "row" }) { smart ->
                TrackRow(
                    title = smart.title.resolve(),
                    subtitle = "${songsCount(smart.songCount)} · ${smart.description.resolve()}",
                    artworkModel = smart.artworkUris.firstOrNull(),
                    onClick = { actions.onOpenSmartPlaylist(smart.id) },
                )
            }
        }
    }

    menuFor?.let { playlist ->
        val hasSongs = playlist.songs.isNotEmpty()
        OptionsSheet(
            title = playlist.name,
            options = listOf(
                SheetOption(stringResource(R.string.common_action_play), hasSongs) { actions.onPlay(playlist.songs) },
                SheetOption(stringResource(R.string.song_sheet_add_to_queue), hasSongs) { actions.onAddToQueue(playlist.songs) },
                SheetOption(stringResource(R.string.library_playlist_rename)) { renaming = playlist },
                SheetOption(stringResource(R.string.library_playlists_export_m3u)) { actions.onExportPlaylist(playlist) },
                SheetOption(stringResource(R.string.library_playlist_delete)) { deleting = playlist },
            ),
            onDismiss = { menuFor = null },
        )
    }
    ruleMenuFor?.let { rule ->
        OptionsSheet(
            title = rule.name,
            options = listOf(
                SheetOption(stringResource(R.string.library_action_edit)) { actions.onEditRulePlaylist(rule.id) },
                SheetOption(stringResource(R.string.common_action_delete)) { deletingRule = rule },
            ),
            onDismiss = { ruleMenuFor = null },
        )
    }
    renaming?.let { playlist ->
        NameSheet(
            title = stringResource(R.string.library_playlist_rename_title),
            confirmLabel = stringResource(R.string.library_playlist_rename),
            initialName = playlist.name,
            onDismiss = { renaming = null },
            onConfirm = { name ->
                actions.onRenamePlaylist(playlist, name)
                renaming = null
            },
        )
    }
    deleting?.let { playlist ->
        ConfirmSheet(
            title = stringResource(R.string.library_playlist_delete_title, playlist.name),
            message = stringResource(R.string.library_playlist_delete_message),
            confirmLabel = stringResource(R.string.common_action_delete),
            destructive = true,
            onDismiss = { deleting = null },
            onConfirm = {
                actions.onDeletePlaylist(playlist)
                deleting = null
            },
        )
    }
    deletingRule?.let { rule ->
        ConfirmSheet(
            title = stringResource(R.string.library_playlist_delete_title, rule.name),
            message = stringResource(R.string.library_rule_delete_message),
            confirmLabel = stringResource(R.string.common_action_delete),
            destructive = true,
            onDismiss = { deletingRule = null },
            onConfirm = {
                actions.onDeleteRulePlaylist(rule)
                deletingRule = null
            },
        )
    }
}

/** Phrase d'aide sous une section vide. */
@Composable
private fun InlineHint(text: String) {
    Text(
        text,
        style = CalmTheme.type.caption,
        color = CalmTheme.colors.inkMuted,
        modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
    )
}
