package fr.synxio.player.ui.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DestinationsTest {

    @Test
    fun quatre_destinations_dans_l_ordre() {
        assertEquals(listOf("home", "library", "search", "you"), TopLevel.entries.map { it.route })
    }

    @Test
    fun fromRoute_reconnait_les_destinations_seulement() {
        assertEquals(TopLevel.YOU, TopLevel.fromRoute("you"))
        assertEquals(TopLevel.HOME, TopLevel.fromRoute("home"))
        assertNull(TopLevel.fromRoute(Routes.RADIOS))
        assertNull(TopLevel.fromRoute(Routes.SETTINGS))
        assertNull(TopLevel.fromRoute(null))
    }

    @Test
    fun radios_et_reglages_sont_des_routes_secondaires_avec_barre() {
        assertEquals("radios", Routes.RADIOS)
        assertEquals("settings", Routes.SETTINGS)
        assertFalse(isFullScreenRoute(Routes.RADIOS))
        assertFalse(isFullScreenRoute(Routes.SETTINGS))
        TopLevel.entries.forEach { assertFalse(isFullScreenRoute(it.route)) }
    }

    @Test
    fun ecrans_de_detail_en_plein_ecran() {
        listOf(Routes.ALBUM, Routes.ARTIST, Routes.TAGS, Routes.TRIM, Routes.EQUALIZER, Routes.STATS, Routes.DRIVE_MODE, Routes.DOWNLOAD)
            .forEach { assertTrue(it, isFullScreenRoute(it)) }
    }
}
