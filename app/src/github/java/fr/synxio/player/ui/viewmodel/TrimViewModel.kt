package fr.synxio.player.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.repo.TrimRepository
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Découpe d'un morceau par le FFmpeg de youtubedl-android (saveur github seulement).
 *
 * Obtenu avec l'activité pour propriétaire (voir `StoreScreens`) : l'écran se ferme dès le
 * lancement, la découpe doit lui survivre.
 */
@HiltViewModel
class TrimViewModel @Inject constructor(
    private val trimRepository: TrimRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    fun trimSong(
        song: Song,
        startMs: Long,
        endMs: Long,
        onMessage: (String) -> Unit,
        onLibraryChanged: () -> Unit,
    ) = viewModelScope.launch {
        val res = AppLocale.localized(appContext)
        onMessage(res.getString(R.string.player_msg_trim_running))
        val outPath = trimRepository.trimAudio(song, startMs, endMs)
        if (outPath != null) {
            onMessage(res.getString(R.string.player_msg_trim_done, outPath))
            // Relecture de la bibliothèque : le nouveau fichier doit y apparaître.
            onLibraryChanged()
        } else {
            onMessage(res.getString(R.string.player_msg_trim_failed))
        }
    }
}
