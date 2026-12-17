package fr.synxio.player.ui.theme.calm

import org.junit.Assert.assertTrue
import org.junit.Test

/** Contrastes WCAG des trois palettes Calme : le texte doit rester lisible, l'accent visible. */
class CalmContrastTest {
    private val palettes = mapOf(
        "Light" to CalmPalettes.Light,
        "Dark" to CalmPalettes.Dark,
        "Black" to CalmPalettes.Black,
    )

    @Test
    fun ink_sur_fond_atteint_4_5() = palettes.forEach { (name, p) ->
        val c = AccentResolver.contrast(p.ink, p.background)
        assertTrue("$name ink/background = $c", c >= 4.5)
    }

    @Test
    fun inkMuted_sur_fond_atteint_4_5() = palettes.forEach { (name, p) ->
        val c = AccentResolver.contrast(p.inkMuted, p.background)
        assertTrue("$name inkMuted/background = $c", c >= 4.5)
    }

    @Test
    fun encres_sur_toutes_les_surfaces_atteignent_4_5() = palettes.forEach { (name, p) ->
        for ((sn, surface) in listOf("background" to p.background, "surface" to p.surface, "surfaceRaised" to p.surfaceRaised, "surfaceSunken" to p.surfaceSunken)) {
            for ((inkName, ink) in listOf("ink" to p.ink, "inkMuted" to p.inkMuted)) {
                val c = AccentResolver.contrast(ink, surface)
                assertTrue("$name $inkName/$sn = $c", c >= 4.5)
            }
        }
    }

    @Test
    fun accent_sur_fond_atteint_3() = palettes.forEach { (name, p) ->
        val c = AccentResolver.contrast(p.accent, p.background)
        assertTrue("$name accent/background = $c", c >= 3.0)
    }

    @Test
    fun onAccent_sur_accent_atteint_4_5() = palettes.forEach { (name, p) ->
        val c = AccentResolver.contrast(p.onAccent, p.accent)
        assertTrue("$name onAccent/accent = $c", c >= 4.5)
    }

    @Test
    fun danger_sur_fond_atteint_3() = palettes.forEach { (name, p) ->
        val c = AccentResolver.contrast(p.danger, p.background)
        assertTrue("$name danger/background = $c", c >= 3.0)
    }

    @Test
    fun indicateur_sombre_correspond_a_la_palette() {
        assertTrue(!CalmPalettes.Light.isDark)
        assertTrue(CalmPalettes.Dark.isDark)
        assertTrue(CalmPalettes.Black.isDark)
    }

    @Test
    fun douze_accents_fixes_tous_lisibles_dans_leur_palette() {
        assertTrue(CalmPalettes.FixedAccents.size == 12)
        CalmPalettes.FixedAccents.forEachIndexed { i, (light, dark) ->
            val cl = AccentResolver.contrast(light, CalmPalettes.Light.background)
            val cd = AccentResolver.contrast(dark, CalmPalettes.Dark.background)
            val cb = AccentResolver.contrast(dark, CalmPalettes.Black.background)
            assertTrue("accent $i clair = $cl", cl >= 3.0)
            assertTrue("accent $i sombre = $cd", cd >= 3.0)
            assertTrue("accent $i noir = $cb", cb >= 3.0)
        }
    }
}
