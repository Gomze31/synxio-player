package fr.synxio.player.data.model

import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistSplitTest {

    @Test
    fun `feat separe le principal des invites`() {
        assertEquals("Damso" to listOf("Angèle", "Orelsan"), splitFeaturing("Damso feat. Angèle & Orelsan"))
        assertEquals("A" to listOf("B", "C"), splitFeaturing("A ft B, C"))
        assertEquals("A" to listOf("B"), splitFeaturing("A (featuring B)"))
    }

    @Test
    fun `sans feat, rien ne bouge`() {
        assertEquals("Earth, Wind & Fire" to emptyList<String>(), splitFeaturing("Earth, Wind & Fire"))
        assertEquals("AC/DC" to emptyList<String>(), splitFeaturing("AC/DC"))
        assertEquals("Daft Punk" to emptyList<String>(), splitFeaturing("Daft Punk"))
    }

    @Test
    fun `l'artiste d'album prime sur les invites`() {
        val s = song(artist = "A feat. B", albumArtist = "A")
        assertEquals(listOf("A"), primaryArtists(s))
        assertEquals(listOf("B"), featuredArtists(s))
    }

    @Test
    fun `sans artiste d'album, le principal perd son invite`() {
        val s = song(artist = "A feat. B")
        assertEquals(listOf("A"), primaryArtists(s))
    }
}
