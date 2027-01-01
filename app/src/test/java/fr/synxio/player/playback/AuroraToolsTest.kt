package fr.synxio.player.playback

import fr.synxio.player.data.repo.SyncDocument
import fr.synxio.player.data.repo.SyncPosition
import fr.synxio.player.data.repo.SyncTrack
import fr.synxio.player.song
import fr.synxio.player.ui.screens.tools.comparisonGains
import org.junit.Assert.*
import org.junit.Test

class AuroraToolsTest {
    private val a = song(id = 1, durationMs = 62_000)
    private val b = song(id = 2, durationMs = 62_000)

    @Test
    fun le_fondu_permet_de_garder_deux_titres_verrouilles() {
        val plan = planTrip(listOf(a, b), setOf(0, 1), 2, 4000, false, 1f) { null }
        assertTrue(plan.fits)
        assertEquals(120_000L, plan.durationMs)
        assertFalse(planTrip(listOf(a, b), setOf(0, 1), 2, 0, false, 1f) { null }.fits)
    }

    @Test
    fun les_occurrences_repetées_sont_independantes() {
        val plan = planTrip(listOf(a, a, b), setOf(1), 2, 0, false, 1f) { null }
        assertEquals(setOf(1), plan.indices)
        assertEquals(listOf(a), plan.songs)
    }

    @Test
    fun les_niveaux_ne_sont_jamais_amplifies() {
        val gains = comparisonGains(listOf(-10f, -30f))
        assertEquals(0.1f, gains[0], 0.001f)
        assertEquals(1f, gains[1], 0f)
        assertEquals(listOf(1f, 1f), comparisonGains(listOf(null, -20f)))
    }

    @Test
    fun les_positions_dupliquees_sont_refusees() {
        val position = SyncPosition(SyncTrack(a), 999L, 123L)
        val data = SyncDocument(1, "test", emptyList(), emptyList(), listOf(position, position))
        assertThrows(IllegalArgumentException::class.java) { data.validate() }
    }
}
