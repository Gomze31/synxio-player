package fr.synxio.player

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import okio.Path.Companion.toOkioPath
import dagger.hilt.android.HiltAndroidApp
import fr.synxio.player.alarm.AlarmResync
import fr.synxio.player.core.diag.Diagnostics
import javax.inject.Inject

/**
 * YoutubeDL et FFmpeg ne sont pas initialisés ici : au premier lancement, leur `init`
 * extrait Python et FFmpeg sur le stockage, ce qui bloquait le thread principal au
 * démarrage. `DownloadRepository` (saveur github) les initialise à la demande, sur IO.
 */
@HiltAndroidApp
class SynxioApp : Application(), SingletonImageLoader.Factory, Configuration.Provider {

    @Inject lateinit var diagnostics: Diagnostics
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var alarmResync: AlarmResync

    /** WorkManager à la demande (l'initialiseur du manifeste est retiré) : les Workers sont injectés par Hilt. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Avant tout le reste : un crash d'initialisation doit déjà laisser un rapport.
        diagnostics.installCrashHandler()
        // La commande vocale (5.2 à 5.4) téléchargeait un modèle de 42 Mo : on libère la place.
        Thread {
            runCatching { filesDir.resolve("voice").deleteRecursively() }
                .onFailure { diagnostics.log("SynxioApp", Diagnostics.Level.W, "Suppression du modèle vocal impossible", it) }
        }.start()
        // Autorisation « Alarmes et rappels » retirée : Android a arrêté l'appli et effacé ses
        // réveils exacts sans prévenir. Reprogrammés ici, hors du thread principal.
        alarmResync.onAppStart()
    }

    /**
     * Les pochettes viennent toutes de MediaStore : un cache disque généreux évite
     * de re-décoder les mêmes JPEG à chaque scroll de la bibliothèque.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, 0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("artwork").toOkioPath())
                .maxSizeBytes(150L * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .build()
}
