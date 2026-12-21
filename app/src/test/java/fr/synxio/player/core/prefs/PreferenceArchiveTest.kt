package fr.synxio.player.core.prefs

import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.*
import org.junit.Test

class PreferenceArchiveTest {
    @Test fun archiveRoundTripPreservesValuesAndRejectsFutureFormats() {
        val values = mapOf("crossfade_ms" to "4000", "remember_queue" to "false")
        assertEquals(values, PreferenceArchiveCodec.decode(PreferenceArchiveCodec.encode(values)))
        assertTrue(runCatching { PreferenceArchiveCodec.decode("""{"version":2,"values":{"x":"true"}}""") }.isFailure)
        assertTrue(runCatching { PreferenceArchiveCodec.decode("x".repeat(PreferenceArchiveCodec.MAX_BYTES + 1)) }.isFailure)
    }

    @Test fun typedRulesValidateBeforeAssigning() {
        val key = intPreferencesKey("crossfade_ms")
        val enabled = booleanPreferencesKey("remember_queue")
        val prefs = mutablePreferencesOf(key to 4000, enabled to true)
        val fade = portableInt(key, 0, 0..12000)
        val queue = portableBool(enabled, true)
        assertEquals("4000", fade.export(prefs))
        assertTrue(runCatching { fade.apply(prefs, "12001") }.isFailure)
        assertTrue(runCatching { fade.apply(prefs, "1.5") }.isFailure)
        assertTrue(runCatching { queue.apply(prefs, "yes") }.isFailure)
        assertEquals(4000, prefs[key])
        assertEquals(true, prefs[enabled])
        fade.apply(prefs, "8000")
        assertEquals(8000, prefs[key])
        assertEquals(true, prefs[enabled])
    }
}
