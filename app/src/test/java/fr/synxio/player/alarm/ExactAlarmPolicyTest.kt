package fr.synxio.player.alarm

import org.junit.Assert.assertEquals
import org.junit.Test

class ExactAlarmPolicyTest {

    @Test
    fun `avant Android 12 l alarme exacte ne demande aucune autorisation`() {
        assertEquals(AlarmMode.EXACT, chooseAlarmMode(sdk = 30, canScheduleExact = false))
    }

    @Test
    fun `Android 12 et plus sans autorisation - repli inexact`() {
        assertEquals(AlarmMode.INEXACT, chooseAlarmMode(sdk = 33, canScheduleExact = false))
    }

    @Test
    fun `Android 12 et plus avec autorisation - exact`() {
        assertEquals(AlarmMode.EXACT, chooseAlarmMode(sdk = 33, canScheduleExact = true))
    }

    @Test
    fun `Android 12 tout juste - l autorisation decide`() {
        assertEquals(AlarmMode.INEXACT, chooseAlarmMode(sdk = 31, canScheduleExact = false))
        assertEquals(AlarmMode.EXACT, chooseAlarmMode(sdk = 31, canScheduleExact = true))
    }
}

class AlarmRingPolicyTest {

    @Test
    fun `alarme exacte - la musique se lance depuis l arriere-plan`() {
        assertEquals(AlarmRing.MUSIC, chooseAlarmRing(firedExact = true, appInForeground = false))
    }

    @Test
    fun `alarme approximative appli fermee - sonnerie du systeme, musique au toucher`() {
        assertEquals(AlarmRing.SYSTEM_SOUND, chooseAlarmRing(firedExact = false, appInForeground = false))
    }

    @Test
    fun `alarme approximative appli au premier plan - la musique peut se lancer`() {
        assertEquals(AlarmRing.MUSIC, chooseAlarmRing(firedExact = false, appInForeground = true))
    }
}

class AlarmRingWithoutNotificationsTest {

    @Test
    fun `notifications refusees - on tente la musique plutot qu une sonnerie invisible`() {
        assertEquals(
            AlarmRing.MUSIC,
            chooseAlarmRing(firedExact = false, appInForeground = false, notificationsAllowed = false),
        )
    }
}
