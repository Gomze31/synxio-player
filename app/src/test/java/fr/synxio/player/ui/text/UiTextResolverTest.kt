package fr.synxio.player.ui.text

import fr.synxio.player.data.model.res
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth
import java.util.Locale

class UiTextResolverTest {

    @Test
    fun `formatArgs - YearMonth devient un nom de mois dans la locale, le reste passe`() {
        val fr = formatArgs(listOf(YearMonth.of(2025, 3), 4, "x"), Locale.FRENCH) { "nested" }
        assertEquals(listOf<Any>("mars", 4, "x"), fr)
        val en = formatArgs(listOf(YearMonth.of(2025, 3)), Locale.ENGLISH) { "nested" }
        assertEquals(listOf<Any>("March"), en)
    }

    @Test
    fun `formatArgs - un UiText imbrique est resolu par le rappel`() {
        assertEquals(listOf<Any>("nested"), formatArgs(listOf(res(1)), Locale.FRENCH) { "nested" })
    }
}
