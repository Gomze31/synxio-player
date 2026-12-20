package fr.synxio.player.ui.screens.library

import fr.synxio.player.ui.theme.calm.AuroraPalette
import androidx.compose.foundation.layout.PaddingValues
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.design.ArtworkMosaic
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
            FavoritesCard(
                subtitle = if (favorites.isEmpty()) {
                    stringResource(R.string.library_favorites_empty_hint)
                } else {
                    "${songsCount(favorites.size)} · ${favorites.sumOf { it.durationMs }.asDuration()}"
                },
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
                leading = { ArtworkMosaic(playlist.artworkUris, 48.dp) },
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
            item(key = "smart-shelf", contentType = "shelf") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = Space.screen),
                    horizontalArrangement = Arrangement.spacedBy(Space.m),
                ) {
                    items(state.smartPlaylists, key = { it.id.name }, contentType = { "smart" }) { smart ->
                        SmartCard(
                            title = smart.title.resolve(),
                            subtitle = "${songsCount(smart.songCount)} · ${smart.description.resolve()}",
                            artwork = smart.artworkUris,
                            onClick = { actions.onOpenSmartPlaylist(smart.id) },
                        )
                    }
                }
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

/**
 * Favoris en carte de tête : conteneur primaire de la palette, cœur sur disque plein. Toucher lance
 * les favoris (comme l'ancienne ligne).
 */
@Composable
private fun FavoritesCard(subtitle: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = fr.synxio.design.Signature.Fold
    Row(
        Modifier
            .padding(horizontal = Space.m, vertical = Space.xs)
            .fillMaxWidth()
            .clip(shape)
            .background(AuroraPalette.Favorites, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Space.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Box(
            Modifier.size(56.dp).background(scheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(28.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.library_favorites_title),
                style = CalmTheme.type.title,
                color = androidx.compose.ui.graphics.Color.White,
                maxLines = 1,
            )
            Text(
                subtitle,
                style = CalmTheme.type.caption,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Sélection calculée par Synxio, en carte d'étagère : mosaïque de pochettes, titre, description. */
@Composable
private fun SmartCard(title: String, subtitle: String, artwork: List<Any?>, onClick: () -> Unit) {
    val c = CalmTheme.colors
    Column(
        Modifier
            .width(SmartCardWidth)
            .clip(RoundedCornerShape(Radii.medium))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        ArtworkMosaic(artwork, SmartCardWidth, radius = Radii.medium)
        Text(
            title,
            style = CalmTheme.type.bodyStrong,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Space.s),
        )
        Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private val SmartCardWidth = 148.dp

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
