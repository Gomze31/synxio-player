package fr.synxio.design

import org.junit.Assert.*
import org.junit.Test

class SignatureTest {
    @Test fun glass() {
        for (dark in listOf(true, false)) {
            assertEquals(1f, FluidGlass.opacity(dark, 1f, true, true), 0f)
            assertEquals(1f, FluidGlass.opacity(dark, 1f, false, false), 0f)
            assertTrue(FluidGlass.opacity(dark, Float.NaN, false, true) >= 0.79f)
            assertTrue(FluidGlass.opacity(dark, 1f, false, true) < FluidGlass.opacity(dark, 0f, false, true))
        }
    }

    @Test fun brightCoversUseLessLight() {
        assertTrue(AmbientEngine.exposure(true, 1f, false) < AmbientEngine.exposure(true, 0f, false))
        assertTrue(AmbientEngine.exposure(true, 0f, true) < AmbientEngine.exposure(true, 0f, false))
    }

    @Test fun motion() {
        assertEquals(0f, SynxioMotion.offset(0.7f, true), 0f)
        assertEquals(-1f, SynxioMotion.offset(-3f, false), 0f)
    }

    @Test fun adaptive() {
        assertEquals(1, AdaptiveLayout.columns(0f, 90f, 8f))
        assertEquals(5, AdaptiveLayout.columns(900f, 160f, 12f))
        assertTrue(AdaptiveLayout.compact(480f, 1.8f))
        assertTrue(AdaptiveLayout.leadFraction(1240f) < AdaptiveLayout.leadFraction(740f))
    }

    @Test fun samplesAreBoundedAndPeaksArePreserved() {
        val values = floatArrayOf(0.2f, Float.NaN, 0.7f, 2f, -0.5f)
        assertEquals(0.2f, Pulse.peak(values, 0, 2), 0f)
        assertEquals(1f, Pulse.peak(values, 1, 2), 0f)
        assertEquals(0f, Pulse.peak(values, 2, 2), 0f)
        assertEquals(0f, Pulse.peak(floatArrayOf(), 0, 1), 0f)
    }
}
