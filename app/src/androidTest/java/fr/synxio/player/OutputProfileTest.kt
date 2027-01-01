package fr.synxio.player

import android.content.Context
import android.content.ContextWrapper
import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import fr.synxio.player.core.diag.Diagnostics
import fr.synxio.player.core.prefs.SecretStore
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.playback.AudioOutput
import fr.synxio.player.playback.AudioOutputKind
import fr.synxio.player.playback.AudioOutputMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OutputProfileTest {
    @Test
    fun audio_output_monitor_starts_on_collection_and_keeps_system_queries_off_main() = runBlocking {
        val calls = java.util.concurrent.ConcurrentLinkedQueue<Boolean>()
        val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
            override fun getSystemService(name: String): Any? {
                if (name == Context.AUDIO_SERVICE) calls.add(Looper.myLooper() == Looper.getMainLooper())
                return super.getSystemService(name)
            }
        }
        val scope = CoroutineScope(Dispatchers.Default)
        try {
            withContext(Dispatchers.Main) {
                val monitor = AudioOutputMonitor(context, scope)
                assertTrue(calls.isEmpty())
                val first = withTimeout(15_000) { monitor.output.first() }
                assertEquals(first, withTimeout(15_000) { monitor.output.first() })
                assertTrue(calls.isNotEmpty())
                assertFalse(calls.contains(true))
            }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun les_profils_suivent_la_sortie_et_preservent_les_reglages_generaux() = runBlocking {
        // Le contexte de l'instrumentation partage l'application Android avec la cible.
        // Un fichier dédié garantit que le test ne modifie aucun réglage réel.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val diagnostics = Diagnostics(context)
        val headphones = AudioOutput(AudioOutputKind.BLUETOOTH, "Casque test")
        val speaker = AudioOutput(AudioOutputKind.BLUETOOTH, "Enceinte test")
        val output = MutableStateFlow(AudioOutput.Speaker)
        val scope = CoroutineScope(Dispatchers.IO)
        val file = java.io.File.createTempFile("profiles", ".preferences_pb", context.cacheDir.apply { mkdirs() })
        try {
            val store = PreferenceDataStoreFactory.create(scope = scope) { file }
            val repository = SettingsRepository(store, SecretStore(context, diagnostics), output, diagnostics, scope)
            withTimeout(15_000) {
                repository.setOutputProfile(headphones, false)
                repository.setOutputProfile(speaker, false)
                repository.setCrossfadeMs(1000)
                repository.setNormalizeVolume(false)
                repository.setEqualizerEnabled(false)
                output.value = headphones
                repository.setOutputProfile(headphones, true)
                repository.setCrossfadeMs(3000)
                repository.setNormalizeVolume(true)
                repository.setNormalizeTargetDbfs(-18f)
                repository.setEqualizerEnabled(true)
                repository.setEqualizerBands(listOf(100, 0, -100))
                output.value = speaker
                assertFalse(repository.settings.first().outputProfile)
                repository.setOutputProfile(speaker, true)
                repository.setCrossfadeMs(6000)
                assertEquals(6000, repository.settings.first().crossfadeMs)
                output.value = headphones
                val restored = repository.settings.first()
                assertTrue(restored.outputProfile)
                assertEquals(3000, restored.crossfadeMs)
                assertEquals(-18f, restored.normalizeTargetDbfs, 0f)
                assertTrue(restored.normalizeVolume)
                assertTrue(restored.equalizerEnabled)
                assertEquals("100,0,-100", restored.equalizerBands)
                output.value = AudioOutput.Speaker
                val general = repository.settings.first()
                assertFalse(general.outputProfile)
                assertEquals(1000, general.crossfadeMs)
                assertFalse(general.normalizeVolume)
                assertFalse(general.equalizerEnabled)
                repository.setOutputProfile(headphones, false)
                repository.setOutputProfile(speaker, false)
                output.value = headphones
                assertFalse(repository.settings.first().outputProfile)
            }
        } finally {
            scope.cancel()
            file.delete()
        }
    }
}
