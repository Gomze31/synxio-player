package fr.synxio.player.playback.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class DeckPositionTest {
    @Test
    fun replacingBookWithPlaylistKeepsOutgoingPosition() {
        var live = 535_828L
        val book = CrossfadePlayer.DeckPosition { live }
        assertEquals(535_828L, book.get())
        live = 0L // ExoPlayer has moved before SimpleBasePlayer reads its previous state.
        book.freeze(714_632L)
        val music = CrossfadePlayer.DeckPosition { live }
        live = 1_755L
        book.freeze(0L)
        assertEquals(714_632L, book.get())
        assertEquals(1_755L, music.get())
    }

    @Test
    fun explicitSeekToStartIsNotDiscarded() {
        val old = CrossfadePlayer.DeckPosition { 535_828L }
        old.freeze(0L)
        assertEquals(0L, old.get())
    }
}
