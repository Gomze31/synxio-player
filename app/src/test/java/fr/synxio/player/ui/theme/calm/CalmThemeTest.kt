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
        composeRule.mainClock.advanceTimeBy(CalmMotion.SCHEME_FADE + 100L)
        composeRule.waitForIdle()
    }

    private fun expected(seed: Color = OndeSeed, dark: Boolean, amoled: Boolean = false) =
        OndeScheme.of(seed, dark, amoled).toCalm(dark)

    @Test
    fun mode_clair_expose_le_schema_clair() {
        render(CalmThemeMode.LIGHT)
        assertEquals(expected(dark = false), colors)
        assertFalse(colors!!.isDark)
    }

    @Test
    fun mode_sombre_expose_le_schema_sombre() {
        render(CalmThemeMode.DARK)
        assertEquals(expected(dark = true), colors)
        assertTrue(colors!!.isDark)
    }

    @Test
    fun mode_noir_pose_la_scene_sur_le_noir() {
        render(CalmThemeMode.BLACK)
        assertEquals(expected(dark = true, amoled = true), colors)
        assertTrue(AccentResolver.contrast(colors!!.background, Color.Black) < 1.1)
    }

    @Test
    fun mode_systeme_suit_le_theme_du_systeme_clair_par_defaut() {
        render(CalmThemeMode.SYSTEM)
        assertEquals(expected(dark = false), colors)
    }

    @Test
    fun sans_graine_l_accent_vient_de_la_braise_synxio() {
        render(CalmThemeMode.DARK, seed = null)
        assertEquals(OndeScheme.of(OndeSeed, dark = true).primary, colors!!.accent)
    }

    private fun assertSchemeIsReadable(mode: CalmThemeMode, seed: Color) {
        render(mode, seed = seed)
        val c = colors!!
        assertTrue("accent/scène", AccentResolver.contrast(c.accent, c.background) >= 3.0)
        assertTrue("texte sur accent", AccentResolver.contrast(c.onAccent, c.accent) >= 4.5)
        assertTrue("encre/scène", AccentResolver.contrast(c.ink, c.background) >= 7.0)
        assertTrue("encre secondaire/scène", AccentResolver.contrast(c.inkMuted, c.background) >= 4.5)
        assertTrue("encre/surface", AccentResolver.contrast(c.ink, c.surfaceRaised) >= 4.5)
    }

    @Test
    fun une_graine_claire_reste_lisible_en_mode_clair() = assertSchemeIsReadable(CalmThemeMode.LIGHT, Color(0xFFFFF59D))

    @Test
    fun une_graine_claire_reste_lisible_en_mode_sombre() = assertSchemeIsReadable(CalmThemeMode.DARK, Color(0xFFFFF59D))

    @Test
    fun une_graine_claire_reste_lisible_en_mode_noir() = assertSchemeIsReadable(CalmThemeMode.BLACK, Color(0xFFFFF59D))

    @Test
    fun une_graine_sombre_reste_lisible_en_mode_sombre() = assertSchemeIsReadable(CalmThemeMode.DARK, Color(0xFF0B1A3A))

    @Test
    fun une_graine_grise_reste_lisible_en_mode_clair() = assertSchemeIsReadable(CalmThemeMode.LIGHT, Color(0xFF808080))

    @Test
    fun material_theme_et_couleurs_calme_viennent_du_meme_schema() {
        render(CalmThemeMode.LIGHT)
        assertEquals(colors!!.accent, materialPrimary)
        assertEquals(OndeScheme.of(OndeSeed, dark = false).background, materialBackground)
    }

    @Test
    fun reduceMotion_est_expose() {
        render(CalmThemeMode.LIGHT, reduceMotion = true)
        assertEquals(true, reduce)
    }

    @Test
    fun le_changement_de_graine_se_fond() {
        val seed = mutableStateOf<Color?>(null)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { CalmTheme(CalmThemeMode.LIGHT, seed.value, false) { Probe() } }
        composeRule.mainClock.advanceTimeByFrame()
        val avant = colors!!.accent
        composeRule.runOnIdle { seed.value = Color(0xFF1D5FD1) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(CalmMotion.SCHEME_FADE / 2L)
        val milieu = colors!!.accent
        composeRule.mainClock.advanceTimeBy(CalmMotion.SCHEME_FADE.toLong())
        val fin = colors!!.accent
        assertTrue(milieu != avant && milieu != fin)
        assertEquals(OndeScheme.of(Color(0xFF1D5FD1), dark = false).primary, fin)
    }

    @Test
    fun reduceMotion_coupe_le_fondu() {
        val seed = mutableStateOf<Color?>(null)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { CalmTheme(CalmThemeMode.LIGHT, seed.value, true) { Probe() } }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.runOnIdle { seed.value = Color(0xFF1D5FD1) }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals(OndeScheme.of(Color(0xFF1D5FD1), dark = false).primary, colors!!.accent)
    }

    @Test
    fun lerpScheme_va_d_un_schema_a_l_autre() {
        val a = OndeScheme.of(OndeSeed, dark = true)
        val b = OndeScheme.of(Color(0xFF1D5FD1), dark = true)
        assertEquals(a.primary, lerpScheme(a, b, 0f).primary)
        assertEquals(b.primary, lerpScheme(a, b, 1f).primary)
        assertEquals(b.surface, lerpScheme(a, b, 1f).surface)
    }

    @Test
    fun jetons_d_espacement_et_rayons() {
        assertEquals(4.dp, Space.xs)
        assertEquals(48.dp, Space.xxxl)
        assertEquals(20.dp, Space.screen)
        assertEquals(32.dp, Space.screenWide)
        assertEquals(20.dp, Space.screenFor(400.dp))
        assertEquals(32.dp, Space.screenFor(600.dp))
        assertEquals(8.dp, Radii.xsmall)
        assertEquals(12.dp, Radii.small)
        assertEquals(20.dp, Radii.medium)
        assertEquals(28.dp, Radii.large)
        assertEquals(36.dp, Radii.xlarge)
    }
}
