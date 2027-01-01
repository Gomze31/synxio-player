package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.ui.components.ReorderSongsSheet
import fr.synxio.player.ui.components.TrackPicker
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.NameSheet
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Distingue « pas encore reçu » de « reçu, mais la playlist n'existe pas ». */
private class Loaded<T>(val value: T)

/**
 * Playlist : mosaïque des pochettes, retrait d'un titre depuis son menu avec « Annuler », et dans
 * « Plus » : réorganiser (deux titres au moins), renommer, supprimer (confirmé : la suppression
 * d'une playlist ne s'annule pas).
 */
@Composable
fun PlaylistDetailRoute(viewModel: AppViewModel, playlistId: Long, nav: DetailNav) {
    val loaded by produceState<Loaded<Playlist?>?>(initialValue = null, playlistId) {
        viewModel.observePlaylist(playlistId).collect { value = Loaded(it) }
    }
    val missing by remember(playlistId) { viewModel.missingTracks(playlistId) }.collectAsStateWithLifecycle(emptyList())
    var history by rememberSaveable(playlistId) { mutableStateOf(false) }
    var repairing by rememberSaveable(playlistId) { mutableStateOf(false) }
    var trip by rememberSaveable(playlistId) { mutableStateOf(false) }
    var adding by rememberSaveable(playlistId) { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var reordering by rememberSaveable { mutableStateOf(false) }
    val renamedMessage = stringResource(R.string.library_playlist_renamed)

    val playlist = loaded?.value
    if (playlist == null) {
        DetailHost(
            viewModel, nav,
            DetailState(
                status = if (loaded == null) DetailStatus.LOADING else DetailStatus.MISSING,
                title = stringResource(R.string.library_playlist_label),
                missingTitle = stringResource(R.string.library_playlist_missing_title),
                missingMessage = stringResource(R.string.library_playlist_missing_subtitle),
            ),
        )
        return
    }

    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            title = playlist.name,
            subtitle = stringResource(R.string.library_playlist_label),
            meta = songsMeta(playlist.songs),
            artwork = playlist.artworkUris,
            songs = playlist.songs,
            emptyMessage = stringResource(R.string.pick_empty_hint),
        ),
        extraOptions = listOf(
            DetailOption(Icons.Rounded.SwapVert, stringResource(R.string.library_playlist_reorder), enabled = playlist.songs.size > 1) {
                reordering = true
            },
            DetailOption(Icons.Rounded.History, stringResource(R.string.history_title)) { history = true },
            DetailOption(Icons.Rounded.Edit, stringResource(R.string.library_playlist_rename)) { renaming = true },
            DetailOption(Icons.Rounded.Delete, stringResource(R.string.library_playlist_delete), destructive = true) { confirmDelete = true },
        ),
        headerExtras = {
            if (missing.isNotEmpty()) {
                SecondaryButton(stringResource(R.string.aurora_missing, missing.size), { repairing = true },
                    Modifier.fillMaxWidth())
            }
            if (playlist.songs.any { it.durationMs > 0L }) {
                SecondaryButton(stringResource(R.string.aurora_trip), { trip = true }, Modifier.fillMaxWidth())
            }
            SecondaryButton(stringResource(R.string.pick_tracks), { adding = true }, Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd)
        },
        onRemoveSong = { viewModel.removeFromPlaylistWithUndo(playlist.id, it) },
    )

    if (history) PlaylistHistorySheet(viewModel, playlistId) { history = false }
    if (repairing && missing.isNotEmpty()) {
        RepairPlaylistSheet(viewModel, missing) { repairing = false }
    }
    if (trip) {
        TripSheet(viewModel, playlist.songs) { trip = false }
    }
    if (adding) {
        val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
        TrackPicker(playlist, songs, { adding = false }) {
            viewModel.addToPlaylist(playlist.id, it)
            adding = false
        }
    }
    if (reordering) {
        ReorderSongsSheet(
            title = stringResource(R.string.library_playlist_reorder),
            songs = playlist.songs,
            onMove = { from, to -> viewModel.moveInPlaylist(playlist.id, from, to) },
            onDismiss = { reordering = false },
        )
    }
    if (renaming) {
        NameSheet(
            title = stringResource(R.string.library_playlist_rename_title),
            confirmLabel = stringResource(R.string.library_playlist_rename),
            initialName = playlist.name,
            onDismiss = { renaming = false },
            onConfirm = { name ->
                viewModel.renamePlaylist(playlist.id, name)
                viewModel.showMessage(renamedMessage)
                renaming = false
            },
        )
    }
    if (confirmDelete) {
        ConfirmSheet(
            title = stringResource(R.string.library_playlist_delete_title, playlist.name),
            message = stringResource(R.string.library_playlist_delete_message),
            confirmLabel = stringResource(R.string.common_action_delete),
            destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                // Le ViewModel affiche lui-même la confirmation de suppression.
                viewModel.deletePlaylist(playlist)
                nav.onBack()
            },
        )
    }
}

/**
 * Playlist à règles : ses titres, et dans « Plus » l'éditeur de règles et la suppression
 * (confirmée).
 */
@Composable
fun RuleDetailRoute(viewModel: AppViewModel, ruleId: Long, nav: DetailNav, onEditRules: (Long) -> Unit) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val rulePlaylists by viewModel.rulePlaylists.collectAsStateWithLifecycle()
    val rule = rulePlaylists.firstOrNull { it.id == ruleId }
    var deleting by rememberSaveable { mutableStateOf(false) }
    val songs = rule?.songs.orEmpty()

    DetailHost(
        viewModel = viewModel,
        nav = nav,
        state = DetailState(
            status = statusOf(found = rule != null, scanned = library.hasScanned),
            title = rule?.name ?: stringResource(R.string.home_rule_fallback_title),
            subtitle = stringResource(R.string.home_rule_playlist),
            meta = songsMeta(songs),
            artwork = songs.distinctBy { it.albumId }.take(4).map { it.artworkUri },
            songs = songs,
            missingTitle = stringResource(R.string.library_detail_empty_title),
            missingMessage = stringResource(R.string.library_detail_empty_subtitle),
        ),
        extraOptions = listOf(
            DetailOption(Icons.Rounded.Tune, stringResource(R.string.home_action_edit)) { onEditRules(ruleId) },
            DetailOption(Icons.Rounded.Delete, stringResource(R.string.common_action_delete), destructive = true, enabled = rule != null) {
                deleting = true
            },
        ),
    )

    if (deleting && rule != null) {
        ConfirmSheet(
            title = stringResource(R.string.home_rule_delete_title),
            message = stringResource(R.string.home_rule_delete_message, rule.name),
            confirmLabel = stringResource(R.string.common_action_delete),
            destructive = true,
            onDismiss = { deleting = false },
            onConfirm = {
                deleting = false
                viewModel.deleteRulePlaylist(rule)
                nav.onBack()
            },
        )
    }
}
