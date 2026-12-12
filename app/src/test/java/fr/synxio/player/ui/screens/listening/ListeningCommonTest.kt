package fr.synxio.player.ui.screens.listening

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class ListeningCommonTest {
    @Test
    fun minutes_en_heures_et_minutes() {
        val context = RuntimeEnvironment.getApplication()
        assertEquals("0 min", formatMinutes(context, 0))
        assertEquals("48 min", formatMinutes(context, 48))
        assertEquals("3 h 05", formatMinutes(context, 185))
    }

    @Test
    fun formats_suivent_la_langue_via_les_ressources() {
        fun inLocale(tag: String): Context {
            val config = Configuration(RuntimeEnvironment.getApplication().resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            return RuntimeEnvironment.getApplication().createConfigurationContext(config)
        }
        assertEquals("3 h 05", formatMinutes(inLocale("fr"), 185))
        assertEquals("3 h 05", formatMinutes(inLocale("en"), 185))
        assertEquals("12 min", formatMinutes(inLocale("en"), 12))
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
