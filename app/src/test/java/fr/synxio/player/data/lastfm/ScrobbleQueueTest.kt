package fr.synxio.player.data.lastfm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrobbleQueueTest {

    private fun entry(ts: Long, track: String = "T$ts") = PendingScrobble(ts, "Artiste", track, "Album", 200)

    @Test
    fun `aller-retour texte`() {
        val entries = listOf(entry(10), PendingScrobble(20, "A\tB", "Titre\nsur deux lignes", "", 31))
        val decoded = ScrobbleQueue.decode(ScrobbleQueue.encode(entries))
        assertEquals(2, decoded.size)
        assertEquals(entry(10), decoded[0])
        assertEquals(PendingScrobble(20, "A B", "Titre sur deux lignes", "", 31), decoded[1])
    }

    @Test
    fun `une ligne abimee est ignoree`() {
        val decoded = ScrobbleQueue.decode("n'importe quoi\n10\tA\tT\tAl\t200\nx\tA\tT\tAl\t200\n")
        assertEquals(listOf(PendingScrobble(10, "A", "T", "Al", 200)), decoded)
    }

    @Test
    fun `les ecoutes de plus de deux semaines sont ecartees`() {
        val now = 100L + ScrobbleQueue.MAX_AGE_SEC
        val kept = ScrobbleQueue.prune(listOf(entry(99), entry(100), entry(now)), now)
        assertEquals(listOf(100L, now), kept.map { it.timestampSec })
    }

    @Test
    fun `doublons retires, ordre chronologique, plafond`() {
        val many = (1..ScrobbleQueue.MAX_PENDING + 20L).map { entry(it) }
        val kept = ScrobbleQueue.prune(many.reversed() + entry(5), nowSec = 1000)
        assertEquals(ScrobbleQueue.MAX_PENDING, kept.size)
        assertEquals(21L, kept.first().timestampSec)
        assertTrue(kept.zipWithNext().all { (a, b) -> a.timestampSec < b.timestampSec })
    }

    @Test
    fun `parametres d'envoi groupe`() {
        val params = ScrobbleQueue.batchParams(listOf(entry(10), PendingScrobble(20, "A", "T", "", 31)))
        assertEquals("Artiste", params["artist[0]"])
        assertEquals("10", params["timestamp[0]"])
        assertEquals("T", params["track[1]"])
        assertEquals("31", params["duration[1]"])
        assertTrue("album[1]" !in params)
    }
}
