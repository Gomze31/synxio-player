package fr.synxio.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun `lrc standard, balises multiples et metadonnees`() {
        val lyrics = LrcParser.parse("[ar:Artiste]\n[00:12.00][01:45.5]Refrain\n[00:20.123]Couplet", "test")
        assertTrue(lyrics.synced)
        assertEquals(listOf(12_000L, 20_123L, 105_500L), lyrics.lines.map { it.timeMs })
        assertEquals(listOf("Refrain", "Couplet", "Refrain"), lyrics.lines.map { it.text })
        assertTrue(lyrics.lines.all { it.words.isEmpty() })
    }

    @Test
    fun `texte sans horodatage`() {
        val lyrics = LrcParser.parse("Bonjour\n\nle monde", "test")
        assertFalse(lyrics.synced)
        assertEquals(listOf("Bonjour", "le monde"), lyrics.lines.map { it.text })
    }

    @Test
    fun `lrc enrichi, les balises de mots sortent du texte`() {
        val line = LrcParser.parse("[00:12.00] <00:12.00>Hello <00:12.50>big <00:13.00>world<00:13.40>", "test").lines.single()
        assertEquals("Hello big world", line.text)
        assertEquals(listOf(12_000L, 12_500L, 13_000L, 13_400L), line.words.map { it.timeMs })
        assertEquals(listOf(0, 6, 10, 15), line.words.map { it.start })
    }

    @Test
    fun `caracteres chantes selon la position`() {
        val line = LrcParser.parse("[00:12.00]<00:12.00>Hello <00:12.50>big <00:13.00>world<00:13.40>", "test").lines.single()
        assertEquals(0, line.sungChars(11_000))
        assertEquals(6, line.sungChars(12_100))
        assertEquals(10, line.sungChars(12_500))
        assertEquals(15, line.sungChars(13_200))
        assertEquals(15, line.sungChars(20_000))
    }

    @Test
    fun `sans mots, pas de progression`() {
        val line = LrcParser.parse("[00:12.00]Hello", "test").lines.single()
        assertEquals(-1, line.sungChars(12_500))
    }

    @Test
    fun `ligne repetee, les mots absolus ne sont pas recopies`() {
        val lyrics = LrcParser.parse("[00:10.00][00:50.00]<00:10.00>Oh <00:10.40>yeah", "test")
        assertEquals(listOf("Oh yeah", "Oh yeah"), lyrics.lines.map { it.text })
        assertTrue(lyrics.lines.all { it.words.isEmpty() })
    }
}
