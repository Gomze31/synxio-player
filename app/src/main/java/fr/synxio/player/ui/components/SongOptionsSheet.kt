package fr.synxio.player.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.ArtworkMosaic
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.MenuRow
import fr.synxio.player.ui.design.NameSheet
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.SongInsights
import fr.synxio.player.ui.viewmodel.SongInsightsViewModel

/** Actions proposées sur un titre, appelées depuis les listes et le lecteur. */
data class SongActions(
    val onPlayNext: () -> Unit,
    val onAddToQueue: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onAddToPlaylist: () -> Unit,
    val onOpenAlbum: (() -> Unit)? = null,
    val onOpenArtist: (() -> Unit)? = null,
    val onEditTags: (() -> Unit)? = null,
    val onRefetchMetadata: (() -> Unit)? = null,
    val onShare: (() -> Unit)? = null,
    val onStartRadio: (() -> Unit)? = null,
    val onRemoveFromPlaylist: (() -> Unit)? = null,
    val onDelete: (() -> Unit)? = null,
    /** Podcasts et livres audio seulement : bascule l'état lu / non lu. */
    val onTogglePlayed: (() -> Unit)? = null,
    val isPlayed: Boolean = false,
)

/**
 * Menu unique d'un titre (spec §3), utilisé par toutes les listes. Trois groupes séparés par
 * un espace (lecture, collection, fichier) ; la suppression, seule action destructrice, ferme
 * la liste en `danger`. Chaque action ferme la feuille.
 */
@Composable
fun SongOptionsSheet(
    song: Song,
    isFavorite: Boolean,
    actions: SongActions,
    onDismiss: () -> Unit,
) {
    val c = CalmTheme.colors
    var showDetails by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun run(action: () -> Unit) { action(); onDismiss() }

    CalmSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Space.m)) {
            Row(
                Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Artwork(song.artworkUri, 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(
                        song.title,
                        style = CalmTheme.type.title,
                        color = c.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        "${song.displayArtist} · ${song.displayAlbum}",
                        style = CalmTheme.type.caption,
                        color = c.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            GroupSpacer()

            // Lecture
            MenuRow(Icons.Rounded.SkipNext, stringResource(R.string.song_sheet_play_next)) { run(actions.onPlayNext) }
            MenuRow(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.song_sheet_add_to_queue)) { run(actions.onAddToQueue) }
            actions.onStartRadio?.let { MenuRow(Icons.Rounded.Radio, stringResource(R.string.song_sheet_start_radio)) { run(it) } }
            actions.onTogglePlayed?.let {
                MenuRow(
                    if (actions.isPlayed) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
                    stringResource(if (actions.isPlayed) R.string.song_sheet_mark_unplayed else R.string.song_sheet_mark_played),
                ) { run(it) }
            }
            GroupSpacer()

            // Collection
            MenuRow(
                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                stringResource(if (isFavorite) R.string.song_sheet_remove_favorite else R.string.song_sheet_add_favorite),
            ) { run(actions.onToggleFavorite) }
            MenuRow(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.song_sheet_add_to_playlist)) { run(actions.onAddToPlaylist) }
            actions.onRemoveFromPlaylist?.let {
                MenuRow(Icons.Rounded.PlaylistRemove, stringResource(R.string.song_sheet_remove_from_playlist)) { run(it) }
            }
            actions.onOpenAlbum?.let { MenuRow(Icons.Rounded.Album, stringResource(R.string.song_sheet_go_to_album)) { run(it) } }
            actions.onOpenArtist?.let { MenuRow(Icons.Rounded.Person, stringResource(R.string.song_sheet_go_to_artist)) { run(it) } }
            GroupSpacer()

            // Fichier
            actions.onEditTags?.let { MenuRow(Icons.Rounded.Edit, stringResource(R.string.song_sheet_edit_tags)) { run(it) } }
            actions.onRefetchMetadata?.let { MenuRow(Icons.Rounded.ImageSearch, stringResource(R.string.song_sheet_fetch_info)) { run(it) } }
            actions.onShare?.let { MenuRow(Icons.Rounded.Share, stringResource(R.string.song_sheet_share_file)) { run(it) } }
            MenuRow(Icons.Rounded.Info, stringResource(R.string.song_sheet_file_details)) { showDetails = true }
            actions.onDelete?.let { delete ->
                MenuRow(Icons.Rounded.Delete, stringResource(R.string.song_sheet_delete_from_device), destructive = true) {
                    // Android 11+ affiche sa propre confirmation (corbeille système) ; avant, la
                    // suppression est directe et définitive : on confirme.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) run(delete) else confirmDelete = true
                }
            }
        }
    }

    if (showDetails) SongDetailsHost(song) { showDetails = false }

    if (confirmDelete) {
        ConfirmSheet(
            title = stringResource(R.string.song_sheet_delete_title),
            message = stringResource(R.string.song_sheet_delete_message, song.title),
            confirmLabel = stringResource(R.string.common_action_delete),
            destructive = true,
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                actions.onDelete?.invoke()
                onDismiss()
            },
        )
    }
}

/** Séparation entre deux groupes d'actions : un espace, pas un trait. */
@Composable
private fun GroupSpacer() = Spacer(Modifier.height(Space.s))

/** Calcule les écoutes du titre (ViewModel Hilt) puis affiche [SongDetailsSheet]. */
@Composable
private fun SongDetailsHost(song: Song, onDismiss: () -> Unit) {
    val insightsViewModel: SongInsightsViewModel = hiltViewModel()
    // Lectures de maps en mémoire : inutile de les refaire à chaque recomposition.
    val insights = remember(song.id) { insightsViewModel.insightsFor(song) }
    SongDetailsSheet(song, insights, onDismiss)
}

/** Détails d'un fichier : les écoutes d'abord (introuvables ailleurs), puis tags et fichier. */
@Composable
fun SongDetailsSheet(song: Song, insights: SongInsights, onDismiss: () -> Unit) {
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.song_sheet_details_title)) {
        Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
            if (insights.hasHistory) {
                DetailLine(
                    stringResource(R.string.song_sheet_detail_plays),
                    buildString {
                        append(pluralStringResource(R.plurals.song_sheet_detail_play_count, insights.playCount, insights.playCount))
                        if (insights.skipCount > 0) {
                            append(" · ")
                            append(pluralStringResource(R.plurals.song_sheet_detail_skip_count, insights.skipCount, insights.skipCount))
                        }
                    },
                )
                insights.completionLabel?.let { DetailLine(stringResource(R.string.song_sheet_detail_completion), it) }
                insights.lastPlayedLabel?.let { DetailLine(stringResource(R.string.song_sheet_detail_last_played), it) }
            }
            insights.loudnessLabel?.let { DetailLine(stringResource(R.string.song_sheet_detail_loudness), it) }
            insights.bpmLabel?.let { DetailLine(stringResource(R.string.song_sheet_detail_tempo), it) }
            insights.keyLabel?.let { DetailLine(stringResource(R.string.song_sheet_detail_key), it) }
            insights.energyLabel?.let { DetailLine(stringResource(R.string.song_sheet_detail_energy), it) }

            DetailLine(stringResource(R.string.song_sheet_detail_title), song.title)
            DetailLine(stringResource(R.string.song_sheet_detail_artist), song.displayArtist)
            DetailLine(stringResource(R.string.song_sheet_detail_album), song.displayAlbum)
            song.albumArtist?.takeIf { it.isNotBlank() }?.let { DetailLine(stringResource(R.string.song_sheet_detail_album_artist), it) }
            song.genre?.takeIf { it.isNotBlank() }?.let { DetailLine(stringResource(R.string.song_sheet_detail_genre), it) }
            if (song.year > 0) DetailLine(stringResource(R.string.song_sheet_detail_year), song.year.toString())
            if (song.track > 0) DetailLine(stringResource(R.string.song_sheet_detail_track), "${song.disc}-${song.track}")
            DetailLine(stringResource(R.string.song_sheet_detail_duration), song.durationMs.asDuration())
            DetailLine(stringResource(R.string.song_sheet_detail_format), song.extension.ifBlank { song.mimeType })
            DetailLine(stringResource(R.string.song_sheet_detail_bitrate), "~${song.approxBitrateKbps} kb/s")
            DetailLine(stringResource(R.string.song_sheet_detail_size), fileSize(song.sizeBytes))
            DetailLine(stringResource(R.string.song_sheet_detail_path), song.path)
        }
        SheetButtons { CalmTextButton(stringResource(R.string.common_action_close), onDismiss) }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val c = CalmTheme.colors
    Column(Modifier.padding(vertical = Space.xs).semantics(mergeDescendants = true) {}) {
        Text(label.uppercase(), style = CalmTheme.type.overline, color = c.inkMuted)
        Text(value, style = CalmTheme.type.body.tabular(), color = c.ink)
    }
}

/** Choix d'une playlist existante, avec création à la volée (nom prérempli). */
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onSelect: (Playlist) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var creating by remember { mutableStateOf(false) }

    if (!creating) {
        CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.song_sheet_add_to_playlist)) {
            MenuRow(Icons.Rounded.Add, stringResource(R.string.playlist_sheet_new_ellipsis)) { creating = true }
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    TrackRow(
                        title = playlist.name,
                        subtitle = "${songsCount(playlist.songCount)} · ${playlist.durationMs.asDuration()}",
                        onClick = { onSelect(playlist); onDismiss() },
                        leading = { ArtworkMosaic(playlist.artworkUris, 48.dp) },
                    )
                }
            }
        }
    } else {
        NameSheet(
            title = stringResource(R.string.playlist_sheet_new_title),
            confirmLabel = stringResource(R.string.common_action_create),
            initialName = stringResource(R.string.playlist_sheet_new_title),
            onDismiss = { creating = false },
            onConfirm = { name -> onCreate(name); creating = false; onDismiss() },
        )
    }
}
