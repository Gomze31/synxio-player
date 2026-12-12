package fr.synxio.player.ui.theme

import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.test.junit4.createComposeRule
import fr.synxio.player.data.model.AccentSource
import fr.synxio.player.data.model.ThemeMode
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
    fun modes_amoled_devient_noir_les_autres_a_l_identique() {
        assertEquals(CalmThemeMode.SYSTEM, LegacyThemeMapping.mode(ThemeMode.SYSTEM))
        assertEquals(CalmThemeMode.LIGHT, LegacyThemeMapping.mode(ThemeMode.LIGHT))
        assertEquals(CalmThemeMode.DARK, LegacyThemeMapping.mode(ThemeMode.DARK))
        assertEquals(CalmThemeMode.BLACK, LegacyThemeMapping.mode(ThemeMode.AMOLED))
    }

    @Test
    fun graine_d_accent_selon_la_source() {
        assertEquals(art.seed, LegacyThemeMapping.accentSeed(AccentSource.ARTWORK, art, null, ""))
        assertNull(LegacyThemeMapping.accentSeed(AccentSource.ARTWORK, ArtworkColors(), null, ""))
        // Pochette terne : pas de graine, donc vermillon ; jamais de repli sur la couleur dominante.
        assertNull(LegacyThemeMapping.accentSeed(AccentSource.ARTWORK, ArtworkColors(seed = null, dominant = Color(0xFF113355)), null, ""))
        assertEquals(Color.Green, LegacyThemeMapping.accentSeed(AccentSource.WALLPAPER, art, Color.Green, ""))
        assertNull(LegacyThemeMapping.accentSeed(AccentSource.WALLPAPER, art, null, ""))
        assertNull(LegacyThemeMapping.accentSeed(AccentSource.SYNXIO, art, Color.Green, "#FF0000"))
        assertEquals(Color(0xFF00FF00), LegacyThemeMapping.accentSeed(AccentSource.CUSTOM, art, null, "#00FF00"))
        assertNull(LegacyThemeMapping.accentSeed(AccentSource.CUSTOM, art, null, "pas une couleur"))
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
