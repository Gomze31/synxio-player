package fr.synxio.player.ui.theme.calm

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CalmThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var colors: CalmColors? = null
    private var reduce: Boolean? = null
    private var materialPrimary: Color? = null
    private var materialBackground: Color? = null

    @Composable
    private fun Probe() {
        colors = CalmTheme.colors
        reduce = CalmTheme.reduceMotion
        materialPrimary = MaterialTheme.colorScheme.primary
        materialBackground = MaterialTheme.colorScheme.background
        assertNotNull(CalmTheme.type.body)
    }

    private fun render(mode: CalmThemeMode, seed: Color? = null, reduceMotion: Boolean = false) {
        composeRule.setContent { CalmTheme(mode, seed, reduceMotion) { Probe() } }
        composeRule.mainClock.advanceTimeBy(CalmMotion.ACCENT_FADE + 100L)
        composeRule.waitForIdle()
    }

    @Test
    fun mode_clair_expose_la_palette_claire() {
        render(CalmThemeMode.LIGHT)
        assertEquals(CalmPalettes.Light, colors)
        assertFalse(colors!!.isDark)
    }

    @Test
    fun mode_sombre_expose_la_palette_sombre() {
        render(CalmThemeMode.DARK)
        assertEquals(CalmPalettes.Dark, colors)
    }

    @Test
    fun mode_noir_expose_la_palette_amoled() {
        render(CalmThemeMode.BLACK)
        assertEquals(CalmPalettes.Black, colors)
        assertEquals(Color(0xFF000000), colors!!.background)
    }

    @Test
    fun mode_systeme_suit_le_theme_du_systeme_clair_par_defaut() {
        render(CalmThemeMode.SYSTEM)
        assertEquals(CalmPalettes.Light, colors)
    }

    @Test
    fun sans_graine_l_accent_est_celui_de_la_palette() {
        render(CalmThemeMode.DARK, seed = null)
        assertEquals(CalmPalettes.Dark.accent, colors!!.accent)
    }

    private fun assertSeedAccentIsReadable(mode: CalmThemeMode) {
        render(mode, seed = Color(0xFFFFF59D))
        val c = colors!!
        assertTrue(AccentResolver.contrast(c.accent, c.background) >= 3.0)
        assertTrue(AccentResolver.contrast(c.onAccent, c.accent) >= 4.5)
    }

    @Test
    fun une_graine_claire_donne_un_accent_contraste_en_mode_clair() = assertSeedAccentIsReadable(CalmThemeMode.LIGHT)

    @Test
    fun une_graine_claire_donne_un_accent_contraste_en_mode_sombre() = assertSeedAccentIsReadable(CalmThemeMode.DARK)

    @Test
    fun une_graine_claire_donne_un_accent_contraste_en_mode_noir() = assertSeedAccentIsReadable(CalmThemeMode.BLACK)

    @Test
    fun material_theme_est_derive_des_couleurs_calme() {
        render(CalmThemeMode.LIGHT)
        assertEquals(colors!!.accent, materialPrimary)
        assertEquals(colors!!.background, materialBackground)
    }

    @Test
    fun reduceMotion_est_expose() {
        render(CalmThemeMode.LIGHT, reduceMotion = true)
        assertEquals(true, reduce)
    }

    @Test
    fun le_changement_de_graine_se_fond_sur_400_ms() {
        val seed = mutableStateOf<Color?>(null)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { CalmTheme(CalmThemeMode.LIGHT, seed.value, false) { Probe() } }
        composeRule.mainClock.advanceTimeByFrame()
        val avant = colors!!.accent
        composeRule.runOnIdle { seed.value = Color(0xFF1D5FD1) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(CalmMotion.ACCENT_FADE / 2L)
        val milieu = colors!!.accent
        composeRule.mainClock.advanceTimeBy(CalmMotion.ACCENT_FADE.toLong())
        val fin = colors!!.accent
        assertTrue(milieu != avant && milieu != fin)
        assertEquals(AccentResolver.resolve(Color(0xFF1D5FD1), CalmPalettes.Light.background), fin)
    }

    @Test
    fun reduceMotion_coupe_le_fondu_d_accent() {
        val seed = mutableStateOf<Color?>(null)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { CalmTheme(CalmThemeMode.LIGHT, seed.value, true) { Probe() } }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.runOnIdle { seed.value = Color(0xFF1D5FD1) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(AccentResolver.resolve(Color(0xFF1D5FD1), CalmPalettes.Light.background), colors!!.accent)
    }

    @Test
    fun jetons_d_espacement_et_rayons() {
        assertEquals(4.dp, Space.xs)
        assertEquals(48.dp, Space.xxxl)
        assertEquals(20.dp, Space.screen)
        assertEquals(32.dp, Space.screenWide)
        assertEquals(20.dp, Space.screenFor(400.dp))
        assertEquals(32.dp, Space.screenFor(600.dp))
        assertEquals(6.dp, Radii.small)
        assertEquals(16.dp, Radii.large)
    }
}
