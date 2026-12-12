package fr.synxio.player.ui.theme.calm

import androidx.compose.animation.core.TweenSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class CalmMotionTest {
    @Test
    fun durees_de_la_spec() {
        assertEquals(120, CalmMotion.QUICK)
        assertEquals(220, CalmMotion.STANDARD)
        assertEquals(320, CalmMotion.EMPHASIS)
        assertEquals(400, CalmMotion.ACCENT_FADE)
    }

    @Test
    fun sortie_vaut_70_pour_cent_de_l_entree() {
        assertEquals(154, CalmMotion.exit(CalmMotion.STANDARD))
        assertEquals(224, CalmMotion.exit(CalmMotion.EMPHASIS))
    }

    @Test
    fun reduire_les_animations_plafonne_a_120_ms() {
        assertEquals(CalmMotion.STANDARD, CalmMotion.effective(CalmMotion.STANDARD, reduceMotion = false))
        assertEquals(CalmMotion.QUICK, CalmMotion.effective(CalmMotion.STANDARD, reduceMotion = true))
        assertEquals(80, CalmMotion.effective(80, reduceMotion = true))
    }

    @Test
    fun specs_de_fondu_et_d_espace() {
        val fade = CalmMotion.fade<Float>(CalmMotion.STANDARD) as TweenSpec<Float>
        assertEquals(CalmMotion.STANDARD, fade.durationMillis)
        assertEquals(CalmMotion.Fade, fade.easing)
        val spatial = CalmMotion.spatial<Float>(CalmMotion.EMPHASIS) as TweenSpec<Float>
        assertEquals(CalmMotion.EMPHASIS, spatial.durationMillis)
        assertEquals(CalmMotion.Spatial, spatial.easing)
        assertEquals(CalmMotion.QUICK, (CalmMotion.spatial<Float>(CalmMotion.EMPHASIS, reduceMotion = true) as TweenSpec<Float>).durationMillis)
        assertEquals(CalmMotion.QUICK, (CalmMotion.fade<Float>(CalmMotion.STANDARD, reduceMotion = true) as TweenSpec<Float>).durationMillis)
    }
}
