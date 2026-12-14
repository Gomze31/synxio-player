package fr.synxio.player.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Test

class FluidSpectrumTest {
    @Test
    fun onlyActiveWhenVisiblePlayingAndEnabled() {
        for (mask in 0..15) {
            assertEquals("mask=$mask", mask == 7, spectrumEnabled(
                optedIn = (mask and 1) != 0,
                playing = (mask and 2) != 0,
                effects = (mask and 4) != 0,
                reduced = (mask and 8) != 0,
            ))
        }
    }
}
