package fr.synxio.player.ui.viewmodel

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.synxio.player.R
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.plural
import fr.synxio.player.data.model.res
import fr.synxio.player.data.repo.DuplicateGroup
import fr.synxio.player.data.repo.DuplicateRepository
import fr.synxio.player.data.repo.MusicRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DuplicatesUiState(
    val scanning: Boolean = false,
    val scanned: Boolean = false,
    val groups: List<DuplicateGroup> = emptyList(),
    val deleteRequest: IntentSender? = null,
    val message: UiText? = null,
) {
    val selectedSongs: List<Song>
        get() = groups.flatMap { group -> group.all.filter { it.id in group.selectedIds } }

    val selectedCount: Int get() = selectedSongs.size
    val reclaimedBytes: Long get() = groups.sumOf { it.reclaimedBytes }
}

@HiltViewModel
class DuplicatesViewModel @Inject constructor(
    private val duplicates: DuplicateRepository,
    private val music: MusicRepository,
    private val playlists: fr.synxio.player.data.repo.PlaylistRepository,
    private val levels: fr.synxio.player.data.repo.LoudnessRepository,
    private val analyzer: fr.synxio.player.data.media.LoudnessAnalyzer,
    private val player: fr.synxio.player.playback.PlayerConnection,
) : ViewModel() {

    private val _state = MutableStateFlow(DuplicatesUiState())
    val state: StateFlow<DuplicatesUiState> = _state.asStateFlow()

    private var job: Job? = null

    suspend fun measure(song: Song): Float? {
        val cached = levels.levels.value[song.path]
        return cached?.takeIf { it.isFinite() && it in -100f..0f }
            ?: analyzer.analyse(song.path)?.takeIf { it.isFinite() && it in -100f..0f }
    }

    fun pauseMusic(): Boolean {
        val playing = player.state.value.isPlaying
        if (playing) player.pause()
        return playing
    }

    fun resumeMusic() {
        if (!player.state.value.isPlaying) player.resume()
    }

    fun replaceInPlaylists(source: Song, target: Song) = viewModelScope.launch {
        val count = runCatching { playlists.replaceEverywhere(source, target) }.getOrNull()
        val message = if (count == null) res(R.string.aurora_failed) else res(R.string.aurora_replaced, count)
        _state.value = _state.value.copy(message = message)
    }

    fun scan() {
        job?.cancel()
        _state.value = DuplicatesUiState(scanning = true)
        job = viewModelScope.launch {
            val groups = duplicates.findDuplicates(music.library.value.songs)
            _state.value = DuplicatesUiState(scanned = true, groups = groups)
        }
    }

    /**
     * Coche ou décoche une copie.
     *
     * On refuse de tout décocher *et* de tout cocher dans un même groupe : supprimer
     * l'intégralité d'un groupe ferait disparaître le morceau de la bibliothèque, ce qui
     * n'est jamais l'intention quand on fait la chasse aux doublons.
     */
    fun toggle(group: DuplicateGroup, song: Song) {
        _state.value = _state.value.copy(
            groups = _state.value.groups.map { candidate ->
                if (candidate.keeper.id != group.keeper.id) return@map candidate
                val next = if (song.id in candidate.selectedIds) {
                    candidate.selectedIds - song.id
                } else {
                    candidate.selectedIds + song.id
                }
                if (next.size == candidate.all.size) candidate else candidate.copy(selectedIds = next)
            }
        )
    }

    fun requestDelete() {
        val songs = _state.value.selectedSongs
        if (songs.isEmpty()) return
        val sender = duplicates.deleteRequestFor(songs)
        if (sender != null) {
            _state.value = _state.value.copy(deleteRequest = sender)
        } else {
            _state.value = _state.value.copy(
                message = res(R.string.tools_duplicates_bulk_delete_unavailable)
            )
        }
    }

    fun onDeleteResult(granted: Boolean) {
        _state.value = _state.value.copy(deleteRequest = null)
        if (!granted) {
            _state.value = _state.value.copy(message = res(R.string.tools_duplicates_delete_cancelled))
            return
        }
        val count = _state.value.selectedCount
        viewModelScope.launch {
            music.refresh()
            _state.value = DuplicatesUiState(
                message = plural(R.plurals.tools_duplicates_trashed, count),
            )
        }
    }

    fun consumeMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
