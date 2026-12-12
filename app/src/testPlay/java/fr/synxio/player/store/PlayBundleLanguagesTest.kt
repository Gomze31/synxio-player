package fr.synxio.player.store

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * L'appli change de langue elle-même (AppLocale) : l'AAB Play ne doit pas découper les
 * ressources par langue, sinon un utilisateur ne verrait jamais l'autre langue.
 */
class PlayBundleLanguagesTest {

    @Test
    fun `le bundle garde toutes les langues dans la base`() {
        val script = File("build.gradle.kts").readText()
        val bundle = Regex("""bundle\s*\{\s*(?://[^\n]*\s*)*language\s*\{\s*enableSplit\s*=\s*false""")
        assertTrue("app/build.gradle.kts doit déclarer bundle { language { enableSplit = false } }", bundle.containsMatchIn(script))
    }
}
