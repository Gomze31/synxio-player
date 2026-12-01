package fr.synxio.player.core.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLocaleResolverTest {

    @Test
    fun `systeme - vide suit la locale par defaut`() {
        assertEquals(Locale.GERMANY, AppLocaleResolver.resolve("", Locale.GERMANY))
        assertEquals(AppLanguageChoice.SYSTEM, AppLocaleResolver.choice(""))
    }

    @Test
    fun `fr et en - la balise choisie l'emporte sur le systeme`() {
        assertEquals("fr", AppLocaleResolver.resolve("fr", Locale.US).language)
        assertEquals("en", AppLocaleResolver.resolve("en", Locale.FRANCE).language)
        assertEquals(AppLanguageChoice.FRENCH, AppLocaleResolver.choice("fr"))
        assertEquals(AppLanguageChoice.ENGLISH, AppLocaleResolver.choice("en"))
    }

    @Test
    fun `balise regionale ou liste - premiere langue reconnue`() {
        assertEquals(AppLanguageChoice.ENGLISH, AppLocaleResolver.choice("en-GB,fr"))
        assertEquals(AppLanguageChoice.FRENCH, AppLocaleResolver.choice("fr-CA"))
        assertEquals(AppLanguageChoice.SYSTEM, AppLocaleResolver.choice("de"))
    }

    @Test
    fun `ml kit - anglais seulement si la langue est en, sinon francais`() {
        assertEquals("en", AppLocaleResolver.mlKitLanguage(Locale.UK))
        assertEquals("fr", AppLocaleResolver.mlKitLanguage(Locale.FRANCE))
        assertEquals("fr", AppLocaleResolver.mlKitLanguage(Locale.GERMANY))
    }
}
