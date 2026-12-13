package fr.synxio.player.ui.theme.calm

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Forme du bouton lecture Onde : le cookie et le cercle tiennent dans la boîte du bouton. */
@RunWith(RobolectricTestRunner::class)
class OndeShapesTest {

    private fun bounds(progress: Float, rotation: Float = 0f) =
        (MorphShape(PlayMorph, progress, rotation).createOutline(Size(100f, 100f), LayoutDirection.Ltr, Density(1f)) as Outline.Generic)
            .path.getBounds()

    @Test
    fun le_cercle_remplit_la_boite() {
        val b = bounds(1f)
        assertEquals(100f, b.width, 2f)
        assertEquals(100f, b.height, 2f)
        assertEquals(0f, b.left, 1f)
        assertEquals(0f, b.top, 1f)
    }

    @Test
    fun le_cookie_tourne_sans_sortir_de_la_boite() {
        listOf(0f, 0.5f, 1f).forEach { p ->
            val b = bounds(p, rotation = 20f * (1f - p))
            assertTrue("progression $p : $b", b.left >= -1f && b.top >= -1f && b.right <= 101f && b.bottom <= 101f)
            assertTrue("progression $p : trop petit ($b)", b.width >= 90f && b.height >= 90f)
        }
    }
}
