package fr.synxio.player.ui.theme

import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.test.junit4.createComposeRule
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmPalettes
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LegacyBridgeTest {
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
    fun pont_fournit_des_locaux_lumen_derives_de_calme() {
        var lumen: SynxioColors? = null
        var glow: Boolean? = null
        var reduce: Boolean? = null
        var bridge: Boolean? = null
        var accent: Color? = null
        rule.setContent {
            CalmTheme(CalmThemeMode.LIGHT, null, reduceMotion = true) {
                LumenBridge(artworkColors = ArtworkColors(), textScale = 1f) {
                    lumen = SynxioTheme.colors
                    glow = LocalGlowEffects.current
                    reduce = LocalReduceMotion.current
                    bridge = LocalCalmBridge.current
                    accent = CalmTheme.colors.accent
                    Text("x")
                }
            }
        }
        rule.waitForIdle()
        assertEquals(CalmPalettes.VermillonClair, accent)
        assertEquals(accent, lumen!!.brandStart)
        assertEquals(accent, lumen!!.brandEnd)
        assertTrue(lumen!!.brandBrush is SolidColor)
        assertFalse(glow!!)
        assertTrue(reduce!!)
        assertTrue(bridge!!)
    }
}
