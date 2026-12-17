package fr.synxio.player.ui.screens.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLayoutTest {
    @Test
    fun customOrderKeepsHiddenSlotsAndIgnoresUnknownKeys() {
        val sections = homeSections("BOOK,-MIXES,OLD,BOOK")
        assertEquals(SectionChoice(HomeSection.BOOK), sections.first())
        assertEquals(SectionChoice(HomeSection.MIXES, false), sections[1])
        assertEquals(HomeSection.entries.size, sections.size)
        assertEquals(sections, homeSections(sections.encodedLayout()))
        assertEquals("", homeSections("").encodedLayout())
    }
}
