package fr.synxio.player.ui.viewmodel

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.alarm.AlarmResync
import fr.synxio.player.alarm.AlarmScheduler
import fr.synxio.player.alarm.AlarmUndo
import fr.synxio.player.data.db.AlarmDao
import fr.synxio.player.data.db.AlarmEntity
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.repo.PlaylistRepository
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmsViewModel @Inject constructor(
    private val dao: AlarmDao,
    private val scheduler: AlarmScheduler,
    private val resync: AlarmResync,
    playlistRepository: PlaylistRepository,
    @ApplicationContext private val appContext: Context,
    @ApplicationScope appScope: CoroutineScope,
) : ViewModel() {

    private val undo = AlarmUndo(dao, scheduler::schedule, appScope)

    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocale.localized(appContext).getString(id, *args)

    val alarms: StateFlow<List<AlarmEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = playlistRepository.playlists

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun save(alarm: AlarmEntity) = viewModelScope.launch {
        val enabled = alarm.copy(enabled = true)
        val rowId = dao.upsert(enabled)
        // Upsert rend l'identifiant d'une insertion, -1 pour une mise à jour.
        val saved = if (enabled.id == 0L) enabled.copy(id = rowId) else enabled
        scheduler.schedule(saved)
        _messages.emit(str(R.string.player_alarm_msg_set, untilLabel(saved)))
    }

    fun setEnabled(alarm: AlarmEntity, enabled: Boolean) = viewModelScope.launch {
        dao.setEnabled(alarm.id, enabled)
        val updated = alarm.copy(enabled = enabled)
        scheduler.schedule(updated)
        if (enabled) _messages.emit(str(R.string.player_alarm_msg_set, untilLabel(updated)))
    }

    fun delete(alarm: AlarmEntity) = viewModelScope.launch {
        scheduler.cancel(alarm.id)
        dao.delete(alarm.id)
    }

    /**
     * Annule une suppression : le réveil revient avec son identifiant, reprogrammé s'il était actif.
     * Dans le scope de l'application ([AlarmUndo]) : « Annuler » reste valable après avoir quitté l'écran.
     */
    fun restore(alarm: AlarmEntity) = undo.restore(alarm)

    /**
     * Retour sur l'écran : l'autorisation « Alarmes et rappels » a pu être accordée ou retirée
     * dans les réglages ; tous les réveils sont reprogrammés dans le mode qu'elle permet.
     */
    fun onScreenResumed() {
        resync.resync()
    }

    /** Faux si les réveils ne peuvent sonner qu'approximativement (autorisation refusée). */
    fun canScheduleExact(): Boolean = scheduler.canScheduleExact()

    /** Fait sonner le réveil dans une minute, pour l'essayer sans attendre demain matin. */
    fun tryNow(alarm: AlarmEntity) {
        scheduler.snooze(alarm.id, minutes = 1)
        _messages.tryEmit(str(R.string.player_alarm_msg_try_now))
    }

    /** « dans 7 h 12 min » jusqu'au prochain déclenchement. */
    fun untilLabel(alarm: AlarmEntity): String {
        val minutes = (scheduler.nextTriggerMillis(alarm) - System.currentTimeMillis()).coerceAtLeast(0) / 60_000 + 1
        val hours = minutes / 60
        val rest = minutes % 60
        return when {
            hours >= 24 -> str(R.string.player_alarm_until_days, hours / 24, hours % 24)
            hours > 0 -> str(R.string.player_alarm_until_hours, hours, rest.toString().padStart(2, '0'))
            else -> str(R.string.player_alarm_until_minutes, rest)
        }
    }
}
