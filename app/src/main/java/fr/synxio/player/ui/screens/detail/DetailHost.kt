package fr.synxio.player.ui.screens.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.components.AddToPlaylistHost
import fr.synxio.player.ui.components.SongMenuHost
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.viewmodel.AppViewModel

/** Navigation commune des écrans de détail. */
class DetailNav(
    val onBack: () -> Unit,
    val onOpenAlbum: (Long) -> Unit,
    val onOpenArtist: (String) -> Unit,
    val onEditTags: (Long) -> Unit,
)

/**
 * Ce que toutes les routes de détail partagent : titre en cours, menu du titre (appui long ou ⋮),
 * sélecteur « Ajouter à une playlist », et le début de la feuille « Plus » — Lire ensuite,
 * Ajouter à la file, Ajouter à une playlist — suivi des [extraOptions] propres à l'écran.
 *
 * [playSongs] : ce que Lecture, Aléatoire et la file reçoivent (tous les titres d'un artiste,
 * quand l'écran n'en montre que les récents). [onRemoveSong] ajoute « Retirer de la playlist »
 * au menu du titre. [songMenuAlbum] / [songMenuArtist] : faux sur l'écran de cet album ou de
 * cet artiste, où le lien ramènerait au même endroit.
 */
@Composable
internal fun DetailHost(
    viewModel: AppViewModel,
    nav: DetailNav,
    state: DetailState,
    playSongs: List<Song> = state.songs,
    extraOptions: List<DetailOption> = emptyList(),
    onPlay: (() -> Unit)? = null,
    onPlaySong: ((Song, List<Song>) -> Unit)? = null,
    onSubtitleClick: (() -> Unit)? = null,
    onRemoveSong: ((Song) -> Unit)? = null,
    songMenuAlbum: Boolean = true,
    songMenuArtist: Boolean = true,
    headerExtras: @Composable () -> Unit = {},
) {
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    var menuSong by remember { mutableStateOf<Song?>(null) }
    var pickerSongs by remember { mutableStateOf<List<Song>?>(null) }
    val hasSongs = playSongs.isNotEmpty()

    val options = listOf(
        DetailOption(Icons.Rounded.SkipNext, stringResource(R.string.album_play_next), enabled = hasSongs) { viewModel.playNext(playSongs) },
        DetailOption(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.album_add_to_queue), enabled = hasSongs) { viewModel.addToQueue(playSongs) },
        DetailOption(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.song_sheet_add_to_playlist), enabled = hasSongs) { pickerSongs = playSongs },
    ) + extraOptions

    DetailScreen(
        state = state.copy(currentSongId = currentSongId),
        actions = DetailActions(
            onBack = nav.onBack,
            onPlay = onPlay ?: { viewModel.play(playSongs) },
            onShuffle = { viewModel.shufflePlay(playSongs) },
            onPlaySong = onPlaySong ?: { song, queue -> viewModel.playSong(song, queue) },
            onSongMenu = { menuSong = it },
            onSubtitleClick = onSubtitleClick,
            onOpenAlbum = nav.onOpenAlbum,
            options = options,
        ),
        headerExtras = headerExtras,
    )

    val selected = menuSong
    SongMenuHost(
        viewModel = viewModel,
        song = selected,
        onDismiss = { menuSong = null },
        onOpenAlbum = nav.onOpenAlbum.takeIf { songMenuAlbum },
        onOpenArtist = nav.onOpenArtist.takeIf { songMenuArtist },
        onEditTags = nav.onEditTags,
        onRemoveFromPlaylist = if (onRemoveSong != null && selected != null) ({ onRemoveSong(selected) }) else null,
    )
    AddToPlaylistHost(viewModel, pickerSongs) { pickerSongs = null }
}

/** Méta par défaut : « 12 titres · 48 min ». */
@Composable
internal fun songsMeta(songs: List<Song>, vararg prefix: String?): String =
    (prefix.toList() + songsCount(songs.size) + longDuration(songs.sumOf { it.durationMs })).filterNotNull().joinToString(" · ")
