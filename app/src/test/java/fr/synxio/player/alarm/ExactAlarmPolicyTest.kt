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
