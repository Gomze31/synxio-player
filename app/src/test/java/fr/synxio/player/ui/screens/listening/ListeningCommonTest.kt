package fr.synxio.player.ui.screens.listening

import org.junit.Assert.assertEquals
import org.junit.Test

class ListeningCommonTest {
    @Test
    fun minutes_en_heures_et_minutes() {
        assertEquals("0 min", formatMinutes(0))
        assertEquals("48 min", formatMinutes(48))
        assertEquals("3 h 05", formatMinutes(185))
        assertEquals("3 h 05", formatListening(185 * 60_000L))
    }

    @Test
    fun paliers_de_heatmap_par_quarts_du_maximum() {
        assertEquals(0, heatLevel(0, 100))
        assertEquals(0, heatLevel(10, 0))
        assertEquals(1, heatLevel(1, 100))
        assertEquals(1, heatLevel(25, 100))
        assertEquals(2, heatLevel(26, 100))
        assertEquals(4, heatLevel(100, 100))
    }
}
