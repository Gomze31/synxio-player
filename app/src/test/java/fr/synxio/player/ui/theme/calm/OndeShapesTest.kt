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

/** Les rayons du bouton Flux suivent le ressort sans changer la cible tactile. */
@RunWith(RobolectricTestRunner::class)
class OndeShapesTest {

    private fun bounds(progress: Float) =
        (fluxPlayShape(progress).createOutline(Size(100f, 100f), LayoutDirection.Ltr, Density(1f)) as Outline.Rounded)
            .roundRect

    @Test
    fun les_quatre_angles_arrondis_deviennent_un_cercle_en_lecture() {
        assertEquals(42f, bounds(0f).topLeftCornerRadius.x, 0.01f)
        assertEquals(42f, bounds(0f).topRightCornerRadius.x, 0.01f)
        assertEquals(50f, bounds(1f).topLeftCornerRadius.x, 0.01f)
    }

    @Test
    fun le_cercle_remplit_la_boite() {
        val b = bounds(1f)
        assertEquals(100f, b.width, 2f)
        assertEquals(100f, b.height, 2f)
        assertEquals(0f, b.left, 1f)
        assertEquals(0f, b.top, 1f)
    }

    @Test
    fun le_ressort_ne_sort_pas_de_la_boite() {
        listOf(-0.2f, 0f, 0.5f, 1f, 1.2f).forEach { p ->
            val b = bounds(p)
            assertTrue("progression $p : $b", b.left >= -1f && b.top >= -1f && b.right <= 101f && b.bottom <= 101f)
            assertTrue("progression $p : trop petit ($b)", b.width >= 90f && b.height >= 90f)
        }
    }
}
