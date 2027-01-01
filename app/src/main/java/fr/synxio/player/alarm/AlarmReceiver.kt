package fr.synxio.player.alarm

import fr.synxio.player.core.util.AppLocale
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.AndroidEntryPoint
import fr.synxio.player.MainActivity
import fr.synxio.player.R
import fr.synxio.player.data.db.AlarmDao
import fr.synxio.player.data.db.AlarmEntity
import fr.synxio.player.data.db.AlarmSource
import fr.synxio.player.data.model.DailyMixKind
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.repo.DailyMixRepository
import fr.synxio.player.data.repo.MusicRepository
import fr.synxio.player.data.repo.PlaylistRepository
import fr.synxio.player.di.ApplicationScope
import fr.synxio.player.playback.PlayerConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import android.media.RingtoneManager
import android.media.AudioAttributes

/**
 * Fait sonner un réveil : lance la musique sur le flux alarme, avec montée du volume
 * (voir `PlaybackService.enterAlarmMode`), affiche la notification
 * « Arrêter / Répéter », puis programme la prochaine occurrence.
 *
 * Alarme approximative (saveur play sans « Alarmes et rappels ») et appli en arrière-plan : le
 * service de lecture n'a pas le droit de démarrer ([chooseAlarmRing]). La notification sonne
 * alors avec l'alarme du système, en boucle, et propose « Lancer la musique » : ce toucher, lui,
 * autorise le démarrage.
 */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var dao: AlarmDao
    @Inject lateinit var scheduler: AlarmScheduler
    @Inject lateinit var music: MusicRepository
    @Inject lateinit var mixes: DailyMixRepository
    @Inject lateinit var playlists: PlaylistRepository
    @Inject lateinit var player: PlayerConnection
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val pending = goAsync()
        scope.launch {
            try {
                when (intent.action) {
                    ACTION_FIRE -> fire(
                        context, alarmId,
                        snooze = intent.getBooleanExtra(EXTRA_SNOOZE, false),
                        // Intention d'avant 7.0 (sans le mode) : l'autorisation actuelle en décide.
                        firedExact = intent.getBooleanExtra(
                            EXTRA_EXACT,
                            chooseAlarmMode(Build.VERSION.SDK_INT, scheduler.canScheduleExact()) == AlarmMode.EXACT,
                        ),
                    )
                    ACTION_PLAY_MUSIC -> playMusic(context, alarmId)
                    ACTION_STOP -> stop(context)
                    ACTION_SNOOZE -> {
                        stop(context)
                        scheduler.snooze(alarmId, SNOOZE_MINUTES)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Réveil $alarmId : action ${intent.action} impossible", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun fire(context: Context, alarmId: Long, snooze: Boolean, firedExact: Boolean) {
        val alarm = dao.get(alarmId) ?: return
        // Une répétition reste due même si le réveil a été coupé entre-temps : l'utilisateur
        // l'a demandée explicitement depuis la notification.
        if (!alarm.enabled && !snooze) return
        if (!snooze) {
            if (alarm.days == 0) dao.setEnabled(alarm.id, false) else scheduler.schedule(alarm)
        }

        val notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (chooseAlarmRing(firedExact, appInForeground(), notificationsAllowed) == AlarmRing.SYSTEM_SOUND) {
            Log.i(TAG, "Réveil $alarmId approximatif, appli en arrière-plan : sonnerie du système")
            notify(context, alarm, audible = true, offerMusic = true)
            return
        }
        notify(context, alarm)
        val songs = songsFor(alarm)
        if (songs.isEmpty()) {
            // Bibliothèque vide ou illisible (permission retirée, carte SD absente) : le réveil
            // sonne quand même, avec la sonnerie d'alarme du système, jouée par Android.
            Log.w(TAG, "Réveil $alarmId : aucun titre à jouer, sonnerie du système")
            notify(context, alarm, audible = true)
            return
        }
        withContext(Dispatchers.Main) { player.playAlarm(songs, alarm.rampSeconds) }
    }

    /**
     * « Lancer la musique » sur la sonnerie du système : le toucher d'une action de notification
     * autorise le service de lecture à démarrer. Sans titre à jouer, la sonnerie continue.
     */
    private suspend fun playMusic(context: Context, alarmId: Long) {
        val alarm = dao.get(alarmId) ?: return
        val songs = songsFor(alarm)
        if (songs.isEmpty()) return
        // Coupe la sonnerie qui boucle, puis la notification habituelle « Arrêter / Répéter ».
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        notify(context, alarm)
        withContext(Dispatchers.Main) { player.playAlarm(songs, alarm.rampSeconds) }
    }

    /** Activité visible ou service de lecture déjà au premier plan : la musique peut démarrer. */
    private fun appInForeground(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE
    }

    /** La pause suffit : le service quitte alors le mode alarme et rend le flux musique. */
    private suspend fun stop(context: Context) {
        withContext(Dispatchers.Main) { player.pause() }
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    /**
     * Les titres du réveil. Appli fermée, la bibliothèque se charge à peine : on l'attend
     * un peu, et une source vide (playlist supprimée, aucun favori) retombe sur l'aléatoire
     * plutôt que de laisser le réveil muet.
     */
    private suspend fun songsFor(alarm: AlarmEntity): List<Song> {
        val library = withTimeoutOrNull(LIBRARY_WAIT_MS) {
            music.library.first { it.songs.isNotEmpty() }
        }?.songs.orEmpty()
        if (library.isEmpty()) return emptyList()

        val chosen = when (alarm.sourceKind) {
            // Flux de Room encore à froid si l'appli était fermée : on laisse aux favoris
            // le temps d'arriver plutôt que de lire une valeur initiale vide.
            AlarmSource.FAVORITES -> {
                val ids = withTimeoutOrNull(FAVORITES_WAIT_MS) {
                    music.favoriteIds.first { it.isNotEmpty() }
                }.orEmpty()
                library.filter { it.id in ids }.shuffled()
            }
            AlarmSource.DAILY_MIX -> withTimeoutOrNull(MIX_WAIT_MS) {
                mixes.mixes.first { it.isNotEmpty() }
            }?.firstOrNull { it.kind == DailyMixKind.DAILY }?.songs.orEmpty()
            AlarmSource.PLAYLIST -> alarm.playlistId
                ?.let { playlists.observePlaylist(it).first() }?.songs.orEmpty()
            AlarmSource.SHUFFLE -> emptyList()
        }
        return chosen.ifEmpty { music.withoutDisliked(library).shuffled().take(SHUFFLE_SIZE) }
    }

    private fun notify(context: Context, alarm: AlarmEntity, audible: Boolean = false, offerMusic: Boolean = false) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val localized = AppLocale.localized(context)
        ensureChannels(context, audible)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, if (audible) FALLBACK_CHANNEL_ID else CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_alarm)
            .setContentTitle(
                localized.getString(R.string.playback_alarm_notification_title, "%02d:%02d".format(alarm.hour, alarm.minute))
            )
            .setContentText(AppLocale.localized(context).getString(alarm.sourceKind.labelRes))
            .setContentIntent(open)
            .addAction(0, localized.getString(R.string.playback_action_stop), action(context, ACTION_STOP, alarm.id))
            .addAction(
                0,
                localized.getString(R.string.playback_alarm_action_snooze, SNOOZE_MINUTES),
                action(context, ACTION_SNOOZE, alarm.id),
            )
            .apply {
                if (offerMusic) {
                    addAction(0, localized.getString(R.string.playback_alarm_action_music), action(context, ACTION_PLAY_MUSIC, alarm.id))
                }
            }
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setTimeoutAfter(NOTIFICATION_TIMEOUT_MS)
            .build()
            // La sonnerie de secours boucle jusqu'à « Arrêter » ou « Répéter ».
            .apply { if (audible) flags = flags or android.app.Notification.FLAG_INSISTENT }
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
            .onFailure { Log.w(TAG, "Notification de réveil refusée", it) }
    }

    private fun action(context: Context, action: String, alarmId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, AlarmReceiver::class.java).setAction(action).putExtra(EXTRA_ALARM_ID, alarmId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        const val ACTION_FIRE = "fr.synxio.player.alarm.FIRE"
        const val ACTION_STOP = "fr.synxio.player.alarm.STOP"
        const val ACTION_SNOOZE = "fr.synxio.player.alarm.SNOOZE"
        const val ACTION_PLAY_MUSIC = "fr.synxio.player.alarm.PLAY_MUSIC"
        const val EXTRA_ALARM_ID = "alarmId"
        const val EXTRA_SNOOZE = "snooze"
        /** Vrai si l'alarme a été programmée exacte (`setAlarmClock`) : voir [chooseAlarmRing]. */
        const val EXTRA_EXACT = "exact"

        /**
         * Crée les canaux de réveil, ou rafraîchit leur nom et leur description s'ils existent déjà
         * (changement de langue, texte modifié par une mise à jour). Android ne garde de l'appel que
         * le nom et la description pour un canal existant : le son et l'importance choisis par
         * l'utilisateur ne bougent pas.
         */
        internal fun ensureChannels(context: Context, audible: Boolean) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val localized = AppLocale.localized(context)
            if (audible) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        FALLBACK_CHANNEL_ID,
                        localized.getString(R.string.alarm_fallback_channel_name),
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = localized.getString(R.string.alarm_fallback_channel_description)
                        setSound(
                            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build(),
                        )
                        enableVibration(true)
                    }
                )
            }
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    localized.getString(R.string.playback_alarm_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = localized.getString(R.string.playback_alarm_channel_description)
                    setSound(null, null)
                }
            )
        }

        private const val TAG = "AlarmReceiver"
        internal const val CHANNEL_ID = "alarms"
        internal const val FALLBACK_CHANNEL_ID = "alarms_fallback"
        /** Retirée aussi par le service de lecture quand le réveil est mis en pause ailleurs. */
        const val NOTIFICATION_ID = 0x5A2
        private const val SNOOZE_MINUTES = 10
        private const val SHUFFLE_SIZE = 100
        private const val LIBRARY_WAIT_MS = 5_000L
        private const val MIX_WAIT_MS = 2_000L
        private const val FAVORITES_WAIT_MS = 1_500L
        private const val NOTIFICATION_TIMEOUT_MS = 30 * 60_000L
    }
}

/** Reprogramme les réveils quand Android les a oubliés : redémarrage, changement d'heure, mise à jour. */
@AndroidEntryPoint
class AlarmBootReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: javax.inject.Provider<AlarmScheduler>
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        // Récepteur exporté : n'importe quelle appli peut lui envoyer une intention explicite.
        if (!shouldReschedule(intent.action)) return
        val pending = goAsync()
        scope.launch {
            try {
                scheduler.get().rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Les actions du filtre déclaré dans le manifeste (`AlarmBootReceiverTest` les compare). */
        val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )

        fun shouldReschedule(action: String?): Boolean = action in RESCHEDULE_ACTIONS
    }
}
