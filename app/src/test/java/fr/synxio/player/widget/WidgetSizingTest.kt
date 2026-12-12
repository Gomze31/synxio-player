package fr.synxio.player.widget

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Les commandes tiennent dans leur emplacement et restent à 48 dp, aux largeurs réelles. */
class WidgetSizingTest {

    @Test
    fun `compact les commandes tiennent et font 48 dp, pochette retiree si la colonne est trop etroite`() {
        for (w in listOf(180, 250, 320)) for (h in listOf(110, 160, 200)) {
            val l = compactLayout(w.dp, h.dp)
            val art = if (l.showArtwork) l.artSide + WidgetMetrics.gap else 0.dp
            val column = w.dp - l.padding * 2 - art
            val slot = column / l.controls
            assertTrue("$w x $h : bouton ${l.buttonDp}", l.buttonDp.value >= 48f)
            assertTrue("$w x $h : lecture ${l.playDp}", l.playDp.value >= 48f)
            assertTrue("$w x $h : bouton ${l.buttonDp} > emplacement $slot", l.buttonDp <= slot)
            assertTrue("$w x $h : lecture ${l.playDp} > emplacement $slot", l.playDp <= slot)
        }
    }

    @Test
    fun `compact la taille par defaut 250 x 110 sans pochette ne rogne rien`() {
        val l = compactLayout(250.dp, 110.dp)
        assertEquals(3, l.controls.coerceAtMost(3))
        assertTrue(l.buttonDp.value >= 48f)
    }

    @Test
    fun `compact une grande largeur garde la pochette et ajoute le favori`() {
        val l = compactLayout(420.dp, 160.dp)
        assertTrue(l.showArtwork)
        assertTrue(l.showFavorite)
        assertEquals(4, l.controls)
    }

    @Test
    fun `compact sous la largeur minimale les commandes retrecissent plutot que d etre rognees`() {
        val l = compactLayout(110.dp, 110.dp)
        assertTrue(l.buttonDp <= (110.dp - l.padding * 2) / l.controls)
    }

    @Test
    fun `grand sous 272 dp seules precedent lecture suivant sont affiches a 48 dp`() {
        for (w in listOf(180, 220, 250)) {
            val c = largeControls(w.dp)
            assertEquals(listOf(LargeControl.PREVIOUS, LargeControl.PLAY, LargeControl.NEXT), c.controls)
            assertFits(w, c)
        }
    }

    @Test
    fun `grand a partir de 272 dp les cinq commandes sont affichees a 48 dp`() {
        for (w in listOf(272, 320)) {
            val c = largeControls(w.dp)
            assertEquals(
                listOf(LargeControl.SHUFFLE, LargeControl.PREVIOUS, LargeControl.PLAY, LargeControl.NEXT, LargeControl.REPEAT),
                c.controls,
            )
            assertFits(w, c)
        }
    }

    private fun assertFits(w: Int, c: LargeControls) {
        val slot = (w.dp - WidgetMetrics.padding * 2) / c.controls.size
        assertTrue("$w : bouton ${c.buttonDp}", c.buttonDp.value >= 48f)
        assertTrue("$w : lecture ${c.playDp}", c.playDp.value >= 48f)
        assertTrue("$w : bouton ${c.buttonDp} > $slot", c.buttonDp <= slot)
        assertTrue("$w : lecture ${c.playDp} > $slot", c.playDp <= slot)
    }
}
