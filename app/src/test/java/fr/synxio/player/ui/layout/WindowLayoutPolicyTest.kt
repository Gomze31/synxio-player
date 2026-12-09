package fr.synxio.player.ui.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowLayoutPolicyTest {

    @Test
    fun `telephone en portrait garde la mise en page d'origine`() {
        assertEquals(SynxioLayout.Compact, WindowLayoutPolicy(360, 800))
        assertEquals(SynxioLayout.Compact, WindowLayoutPolicy(599, 480))
    }

    @Test
    fun `telephone couche passe le lecteur en deux colonnes sans rail`() {
        val layout = WindowLayoutPolicy(599, 360)
        assertEquals(NavPlacement.BAR, layout.nav)
        assertEquals(PaneCount.ONE, layout.panes)
        assertEquals(true, layout.playerSplit)
    }

    @Test
    fun `largeur moyenne prend le rail, un seul volet`() {
        val layout = WindowLayoutPolicy(600, 900)
        assertEquals(SynxioLayout(NavPlacement.RAIL, PaneCount.ONE, playerSplit = true), layout)
        assertEquals(layout, WindowLayoutPolicy(839, 400))
    }

    @Test
    fun `grande largeur prend le rail et deux volets`() {
        assertEquals(SynxioLayout(NavPlacement.RAIL, PaneCount.TWO, playerSplit = true), WindowLayoutPolicy(840, 600))
        assertEquals(PaneCount.TWO, WindowLayoutPolicy(1280, 800).panes)
    }
}
