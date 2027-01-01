package fr.synxio.player.alarm

import android.util.Log
import fr.synxio.player.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reprogramme les réveils hors redémarrage du téléphone. Retirer l'autorisation « Alarmes et
 * rappels » (saveur play) arrête l'appli et efface ses alarmes exactes, sans aucune diffusion
 * pour le signaler : on reprogramme donc au démarrage de l'appli (une fois par processus) et à
 * chaque retour sur l'écran des réveils. Hors du thread principal, dans le scope de l'application.
 */
@Singleton
class AlarmResync internal constructor(
    private val reschedule: suspend () -> Unit,
    private val scope: CoroutineScope,
) {
    @Inject constructor(scheduler: javax.inject.Provider<AlarmScheduler>, @ApplicationScope scope: CoroutineScope) :
        this({ scheduler.get().rescheduleAll() }, scope)

    private val started = AtomicBoolean(false)

    /** Démarrage de l'appli : une seule fois par processus. */
    fun onAppStart() {
        if (started.compareAndSet(false, true)) resync()
    }

    /** Retour sur l'écran des réveils : l'autorisation a pu changer dans les réglages. */
    fun resync(): Job = scope.launch {
        runCatching { reschedule() }
            .onFailure { Log.w(TAG, "Reprogrammation des réveils impossible", it) }
    }

    private companion object {
        const val TAG = "AlarmResync"
    }
}
