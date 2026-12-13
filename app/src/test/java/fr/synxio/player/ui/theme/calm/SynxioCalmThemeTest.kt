package fr.synxio.player.ui.theme.calm

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SynxioCalmThemeTest {
    @get:Rule
    val rule = createComposeRule()

    private val art = ArtworkColors(seed = Color(0xFF2266AA), dominant = Color(0xFF113355))

    @Test
    fun sombre_selon_le_mode_et_le_systeme() {
        assertFalse(ThemeMapping.isDark(CalmThemeMode.LIGHT, systemDark = true))
        assertTrue(ThemeMapping.isDark(CalmThemeMode.SYSTEM, systemDark = true))
        assertFalse(ThemeMapping.isDark(CalmThemeMode.SYSTEM, systemDark = false))
        assertTrue(ThemeMapping.isDark(CalmThemeMode.DARK, systemDark = false))
        assertTrue(ThemeMapping.isDark(CalmThemeMode.BLACK, systemDark = false))
    }

    @Test
    fun graine_d_accent_selon_la_source() {
        assertEquals(art.seed, ThemeMapping.accentSeed(AccentSource.ARTWORK, art, null, 0, dark = false))
        assertNull(ThemeMapping.accentSeed(AccentSource.ARTWORK, ArtworkColors(), null, 0, dark = false))
        // Pochette terne : pas de graine, donc vermillon ; jamais de repli sur la couleur dominante.
        assertNull(ThemeMapping.accentSeed(AccentSource.ARTWORK, ArtworkColors(seed = null, dominant = Color(0xFF113355)), null, 0, dark = false))
        assertEquals(Color.Green, ThemeMapping.accentSeed(AccentSource.MATERIAL_YOU, art, Color.Green, 0, dark = false))
        assertNull(ThemeMapping.accentSeed(AccentSource.MATERIAL_YOU, art, null, 0, dark = false))
        // Teinte fixe 0 : le vermillon de la palette (graine nulle) ; les autres selon clair ou sombre.
        assertNull(ThemeMapping.accentSeed(AccentSource.FIXED, art, Color.Green, 0, dark = false))
        assertEquals(CalmPalettes.FixedAccents[4].first, ThemeMapping.accentSeed(AccentSource.FIXED, art, null, 4, dark = false))
        assertEquals(CalmPalettes.FixedAccents[4].second, ThemeMapping.accentSeed(AccentSource.FIXED, art, null, 4, dark = true))
        assertNull(ThemeMapping.accentSeed(AccentSource.FIXED, art, null, 42, dark = true))
    }

    @Test
    fun theme_de_l_app_fournit_pochette_encre_echelle_et_animations() {
        var palette: ArtworkColors? = null
        var content: Color? = null
        var ink: Color? = null
        var reduce: Boolean? = null
        var fontScale = 0f
        var baseScale = 0f
        rule.setContent {
            baseScale = LocalDensity.current.fontScale
            SynxioCalmTheme(
                themeMode = CalmThemeMode.LIGHT,
                accentSource = AccentSource.FIXED,
                artworkColors = art,
                reduceAnimations = true,
                textScale = 1.3f,
            ) {
                palette = LocalArtworkPalette.current
                content = LocalContentColor.current
                ink = CalmTheme.colors.ink
                reduce = CalmTheme.reduceMotion
                fontScale = LocalDensity.current.fontScale
                Text("x")
            }
        }
        rule.waitForIdle()
        assertEquals(art, palette)
        assertEquals(OndeScheme.of(OndeSeed, dark = false).onSurface, ink)
        assertEquals(ink, content)
        assertTrue(reduce!!)
        assertEquals(baseScale * 1.3f, fontScale, 0.001f)
    }

    @Test
    fun graine_de_l_ecran_sombre_impose_vient_de_la_pochette() {
        var seed: Color? = Color.Unspecified
        rule.setContent {
            SynxioCalmTheme(themeMode = CalmThemeMode.LIGHT, artworkColors = art) {
                seed = rememberAccentSeed(AccentSource.ARTWORK, fixed = 0, dark = true)
            }
        }
        rule.waitForIdle()
        assertEquals(art.seed, seed)
    }
}
