package fr.synxio.player.ui.components

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.data.model.EpisodeState
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.episodeState
import fr.synxio.player.ui.viewmodel.AppViewModel
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R

/**
 * Menu contextuel d'un titre, factorisé : chaque écran n'a qu'à mémoriser le morceau
 * sélectionné et à appeler ce composable une fois.
 */
@Composable
fun SongMenuHost(
    viewModel: AppViewModel,
    song: Song?,
    onDismiss: () -> Unit,
    onOpenAlbum: ((Long) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    onEditTags: ((Long) -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
) {
    if (song == null) return

    val context = LocalContext.current
    val shareChooserTitle = stringResource(R.string.song_sheet_share_chooser, song.title)
    val favorites by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val positions by viewModel.listeningPositions.collectAsStateWithLifecycle()
    val tracksProgress = song.isPodcast || song.isAudiobook
    val isPlayed = tracksProgress &&
        episodeState(positions[song.id], song.durationMs) == EpisodeState.PLAYED
    // Réinitialisés à chaque nouveau titre ouvert.
    var showOptions by remember(song.id) { mutableStateOf(true) }
    var showPlaylistPicker by remember(song.id) { mutableStateOf(false) }

    // « Ajouter à une playlist » ferme la feuille d'options puis ouvre le sélecteur :
    // si l'on prévenait l'écran à ce moment-là, il oublierait le titre sélectionné et
    // le sélecteur disparaîtrait avant d'avoir été vu. On ne relâche donc l'écran
    // qu'une fois les deux feuilles fermées.
    if (showOptions) SongOptionsSheet(
        song = song,
        isFavorite = song.id in favorites,
        actions = SongActions(
            onPlayNext = { viewModel.playNext(listOf(song)) },
            onAddToQueue = { viewModel.addToQueue(listOf(song)) },
            onStartRadio = { viewModel.startRadio(song) },
            onToggleFavorite = { viewModel.toggleFavorite(song) },
            onAddToPlaylist = { showPlaylistPicker = true },
            onOpenAlbum = onOpenAlbum?.let { { it(song.albumId) } },
            onOpenArtist = onOpenArtist?.let { { it(song.displayArtist) } },
            onEditTags = onEditTags?.let { { it(song.id) } },
            onRefetchMetadata = { viewModel.refetchMetadata(listOf(song), song.title) },
            onShare = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = song.mimeType.ifBlank { "audio/*" }
                    putExtra(Intent.EXTRA_STREAM, song.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, shareChooserTitle))
            },
            onRemoveFromPlaylist = onRemoveFromPlaylist,
            onDelete = { viewModel.deleteSong(song) },
            onTogglePlayed = if (tracksProgress) {
                { viewModel.setPlayed(listOf(song), played = !isPlayed, label = song.title) }
            } else null,
            isPlayed = isPlayed,
        ),
        onDismiss = {
            showOptions = false
            if (!showPlaylistPicker) onDismiss()
        },
    )

    if (showPlaylistPicker) {
        AddToPlaylistHost(viewModel, listOf(song)) { showPlaylistPicker = false; onDismiss() }
    }
}

/**
 * Sélecteur « Ajouter à une playlist » pour une liste de titres (un titre, une sélection,
 * un album, un artiste…). Rien n'est affiché tant que [songs] est vide ou nul.
 */
@Composable
fun AddToPlaylistHost(
    viewModel: AppViewModel,
    songs: List<Song>?,
    onDismiss: () -> Unit,
) {
    if (songs.isNullOrEmpty()) return
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    AddToPlaylistSheet(
        playlists = playlists,
        pinned = settings.pinnedPlaylists,
        onPin = { viewModel.togglePlaylistPin(it) },
        songs = songs,
        onBatch = { viewModel.addToPlaylists(it, songs) },
        onSelect = { viewModel.addToPlaylist(it.id, songs) },
        onCreate = { viewModel.createPlaylist(it, songs) },
        onDismiss = onDismiss,
    )
}
