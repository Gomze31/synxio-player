package fr.synxio.player.ui.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveColumnsTest {

    @Test
    fun `autant de cellules que la largeur en contient`() {
        assertEquals(5, adaptiveColumns(availableDp = 800f, minCellDp = 148f, spacingDp = 12f))
        assertEquals(4, adaptiveColumns(availableDp = 656f, minCellDp = 164f))
        assertEquals(3, adaptiveColumns(availableDp = 655f, minCellDp = 164f))
    }

    @Test
    fun `l'espacement ne compte qu'entre les cellules`() {
        // 2 × 100 + 1 × 20 = 220 : deux cellules tiennent tout juste.
        assertEquals(2, adaptiveColumns(availableDp = 220f, minCellDp = 100f, spacingDp = 20f))
        assertEquals(1, adaptiveColumns(availableDp = 219f, minCellDp = 100f, spacingDp = 20f))
    }

    @Test
    fun `jamais moins d'une colonne`() {
        assertEquals(1, adaptiveColumns(availableDp = 50f, minCellDp = 148f))
        assertEquals(1, adaptiveColumns(availableDp = 0f, minCellDp = 148f))
        assertEquals(1, adaptiveColumns(availableDp = 500f, minCellDp = 0f))
    }

    @Test
    fun `plus de colonnes sur le telephone, cellules plus petites sur grand ecran`() {
        assertTrue(albumMinCellDp(2) > albumMinCellDp(3))
        assertTrue(albumMinCellDp(3) > albumMinCellDp(4))
        // Réglage hors bornes : ramené dans 2..4 comme sur le téléphone.
        assertEquals(albumMinCellDp(2), albumMinCellDp(1))
        assertEquals(albumMinCellDp(4), albumMinCellDp(9))
    }
}
