package fr.synxio.player.alarm

import fr.synxio.player.data.db.AlarmDao
import fr.synxio.player.data.db.AlarmEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Annulation de la suppression d'un réveil : la ligne revient avec son identifiant, reprogrammée
 * si le réveil était actif. La remise s'exécute dans [scope], celui de l'application (comme
 * `HistoryUndoStore`) : « Annuler » se touche depuis la barre de l'app, souvent après avoir quitté
 * l'écran des réveils, dont le `viewModelScope` est alors annulé.
 */
internal class AlarmUndo(
    private val dao: AlarmDao,
    private val schedule: (AlarmEntity) -> Unit,
    private val scope: CoroutineScope,
) {
    fun restore(alarm: AlarmEntity): Job = scope.launch {
        dao.upsert(alarm)
        if (alarm.enabled) schedule(alarm)
    }
}
