package fr.synxio.player.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class UiTextTest {

    private val fake: UiTextResolver = object : UiTextResolver {
        override fun resolve(text: UiText): String = when (text) {
            is UiText.Raw -> text.text
            is UiText.Res -> "res:${text.id}(${text.args.joinToString(",")})"
            is UiText.Plural -> "plural:${text.id}:${text.quantity}"
            is UiText.Join -> text.parts.joinToString(text.separator) { resolve(it) }
            is UiText.Duration -> "${text.ms}ms"
        }
    }

    @Test
    fun `res et plural portent id et arguments`() {
        val r = res(42, "a", 3)
        assertEquals(42, (r as UiText.Res).id)
        assertEquals(listOf<Any>("a", 3), r.args)
        val p = plural(7, 2)
        assertEquals(listOf<Any>(2), (p as UiText.Plural).args)
    }

    @Test
    fun `join resout chaque partie avec le separateur`() {
        val j = UiText.Join(listOf("a".raw(), res(1), plural(2, 5), UiText.Duration(60_000L)), " · ")
        assertEquals("a · res:1() · plural:2:5 · 60000ms", fake.resolve(j))
    }

    @Test
    fun `un argument YearMonth reste une valeur jusqu'a la resolution`() {
        val t = res(9, YearMonth.of(2025, 3))
        assertEquals(YearMonth.of(2025, 3), (t as UiText.Res).args.single())
    }
}
