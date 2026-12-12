package fr.synxio.player.ui.theme.calm

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contrastes de la signature Lumen 2 et de la scène. */
class LumenSignatureTest {

    @Test
    fun le_logo_va_de_la_braise_au_magenta() {
        val stops = LumenSignature.Logo.stops
        assertEquals(Color(0xFFFFB05C), stops.first())
        assertEquals(Color(0xFFFF6A5E), LumenSignature.Logo.center)
        assertEquals(Color(0xFFFF4F8B), stops.last())
    }

    @Test
    fun l_icone_sur_le_logo_tient_4_5_sur_chaque_arret() {
        val logo = LumenSignature.Logo
        logo.stops.forEach { stop ->
            val ratio = AccentResolver.contrast(logo.onColor, stop)
            assertTrue("${logo.onColor} sur $stop : $ratio", ratio >= 4.5)
        }
    }

    @Test
    fun la_signature_derivee_choisit_le_meilleur_texte() {
        CalmPalettes.FixedAccents.flatMap { listOf(it.first, it.second) }.forEach { accent ->
            val sig = LumenSignature.from(accent)
            val worst = sig.stops.minOf { AccentResolver.contrast(sig.onColor, it) }
            val other = if (sig.onColor == Color.White) Color(0xFF15111A) else Color.White
            val otherWorst = sig.stops.minOf { AccentResolver.contrast(other, it) }
            assertTrue("$accent : $worst < $otherWorst", worst >= otherWorst)
            // Grosse icône pleine (lecture, onglet) : 3:1 suffit (WCAG 1.4.11).
            assertTrue("$accent : icône à $worst", worst >= 3.0)
        }
    }

    @Test
    fun la_signature_derivee_garde_l_accent_au_centre() {
        val accent = Color(0xFF2F6BD8)
        assertEquals(accent, LumenSignature.from(accent).center)
    }

    @Test
    fun la_scene_lumen() {
        assertEquals(Color(0xFF0C0A10), CalmPalettes.Dark.background)
        assertEquals(Color(0xFFFAF6F1), CalmPalettes.Light.background)
        assertEquals(Color(0xFFFF6A5E), CalmPalettes.Dark.accent)
        // La braise claire porte du blanc lisible.
        assertTrue(AccentResolver.contrast(Color.White, CalmPalettes.EmberLight) >= 4.5)
        // La ligne de paroles au dégradé, en sombre : chaque arrêt lisible sur la scène.
        LumenSignature.Logo.stops.forEach {
            assertTrue(AccentResolver.contrast(it, CalmPalettes.Dark.background) >= 4.5)
            assertTrue(AccentResolver.contrast(it, CalmPalettes.Black.background) >= 4.5)
        }
    }
}
