package fr.synxio.player.ui.screens.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.os.Looper
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit
import fr.synxio.player.playback.pulse.AudioPulse
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.ui.theme.calm.LocalGlowEffects
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37])
class FluidAndroid17Test {
    @Test
    fun spectrumStopsObservingOnPauseReducedMotionAndEffectsOff() {
        // API 37 : piloter le cycle de vie directement, sans injection d'événements Espresso.
        val controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val audio = MutableStateFlow(AudioPulse.SILENT)
        val playing = mutableStateOf(true)
        val reduced = mutableStateOf(false)
        val effects = mutableStateOf(true)
        controller.get().setContent {
            CalmTheme(CalmThemeMode.BLACK, null, reduced.value) {
                CompositionLocalProvider(LocalSpectrum provides audio, LocalGlowEffects provides effects.value) {
                    FluidSpectrum(playing.value, Modifier)
                }
            }
        }
        fun checkCount(expected: Int) {
            shadowOf(Looper.getMainLooper()).idleFor(120, TimeUnit.MILLISECONDS)
            assertEquals(expected, audio.subscriptionCount.value)
        }
        try {
            checkCount(1)
            playing.value = false
            checkCount(0)
            playing.value = true
            checkCount(1)
            reduced.value = true
            checkCount(0)
            reduced.value = false
            effects.value = false
            checkCount(0)
            effects.value = true
            checkCount(1)
            controller.pause().stop()
            checkCount(0)
        } finally {
            controller.destroy()
        }
    }
}
