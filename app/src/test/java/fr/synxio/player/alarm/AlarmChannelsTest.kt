package fr.synxio.player.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import fr.synxio.player.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Un canal créé par une version précédente garde son ancien texte tant qu'on ne le recrée pas :
 * `ensureChannels` le recrée à chaque fois, Android n'en retient que le nom et la description.
 */
@RunWith(RobolectricTestRunner::class)
class AlarmChannelsTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun un_canal_de_repli_existant_prend_la_nouvelle_description() {
        manager.createNotificationChannel(
            NotificationChannel(AlarmReceiver.FALLBACK_CHANNEL_ID, "ancien nom", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "ancienne description" }
        )

        AlarmReceiver.ensureChannels(context, audible = true)

        val channel = manager.getNotificationChannel(AlarmReceiver.FALLBACK_CHANNEL_ID)
        assertEquals(context.getString(R.string.alarm_fallback_channel_name), channel.name.toString())
        assertEquals(context.getString(R.string.alarm_fallback_channel_description), channel.description)
    }

    @Test
    fun le_canal_des_reveils_existant_prend_la_nouvelle_description() {
        manager.createNotificationChannel(
            NotificationChannel(AlarmReceiver.CHANNEL_ID, "ancien nom", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "ancienne description" }
        )

        AlarmReceiver.ensureChannels(context, audible = false)

        val channel = manager.getNotificationChannel(AlarmReceiver.CHANNEL_ID)
        assertEquals(context.getString(R.string.playback_alarm_channel_description), channel.description)
    }

    @Test
    fun sans_repli_le_canal_sonore_n_est_pas_cree() {
        AlarmReceiver.ensureChannels(context, audible = false)

        assertNull(manager.getNotificationChannel(AlarmReceiver.FALLBACK_CHANNEL_ID))
    }
}
