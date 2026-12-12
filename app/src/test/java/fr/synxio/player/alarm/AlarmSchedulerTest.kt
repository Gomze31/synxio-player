package fr.synxio.player.alarm

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import fr.synxio.player.data.db.AlarmEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

/**
 * Programmation des réveils selon l'autorisation des alarmes exactes : le récepteur doit savoir,
 * au déclenchement, si l'alarme était exacte (droit de lancer la musique depuis l'arrière-plan)
 * ou approximative (sonnerie du système, musique au toucher).
 */
@RunWith(RobolectricTestRunner::class)
class AlarmSchedulerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager = context.getSystemService(AlarmManager::class.java)

    private fun alarm(id: Long, enabled: Boolean = true) =
        AlarmEntity(id = id, hour = 7, minute = 0, days = 0, source = "FAVORITES", playlistId = null, rampSeconds = 0, enabled = enabled)

    private fun scheduled() = shadowOf(manager).scheduledAlarms

    private fun firedExact(alarm: ShadowAlarmManager.ScheduledAlarm): Boolean? {
        val intent = shadowOf(alarm.operation).savedIntent
        return if (intent.hasExtra(AlarmReceiver.EXTRA_EXACT)) intent.getBooleanExtra(AlarmReceiver.EXTRA_EXACT, false) else null
    }

    @Test
    fun avec_l_autorisation_un_vrai_reveil_marque_exact() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        AlarmScheduler(context, FakeAlarmDao()).schedule(alarm(1))

        val set = scheduled().single()
        assertNotNull("setAlarmClock attendu", set.alarmClockInfo)
        assertEquals(true, firedExact(set))
    }

    @Test
    fun sans_l_autorisation_une_alarme_approximative_marquee_comme_telle() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        AlarmScheduler(context, FakeAlarmDao()).schedule(alarm(1))

        val set = scheduled().single()
        assertNull("pas de setAlarmClock sans l'autorisation", set.alarmClockInfo)
        assertTrue(set.allowWhileIdle)
        assertEquals(false, firedExact(set))
    }

    @Test
    fun la_repetition_herite_du_mode_de_programmation() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        AlarmScheduler(context, FakeAlarmDao()).snooze(3, minutes = 10)

        assertEquals(false, firedExact(scheduled().single()))
    }

    @Test
    fun autorisation_retiree_tout_reprogrammer_remet_les_reveils_actifs() = runTest {
        // Retirer « Alarmes et rappels » efface les alarmes exactes de l'appli : rescheduleAll
        // (démarrage de l'appli, retour sur l'écran des réveils) les remet, en approximatif.
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val dao = FakeAlarmDao().apply {
            upsert(alarm(1)); upsert(alarm(2)); upsert(alarm(3, enabled = false))
        }
        AlarmScheduler(context, dao).rescheduleAll()

        val set = scheduled()
        assertEquals(2, set.size)
        assertTrue(set.all { it.alarmClockInfo == null })
        assertFalse(set.any { firedExact(it) != false })
    }
}
