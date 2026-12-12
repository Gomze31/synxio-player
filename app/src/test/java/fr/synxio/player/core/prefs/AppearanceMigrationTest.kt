package fr.synxio.player.core.prefs

import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmPalettes
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceMigrationTest {

    private fun migrate(
        themeMode: String? = null,
        accentSource: String? = null,
        accentFixed: Int? = null,
        themePreset: String? = null,
        primaryColor: String? = null,
        blurBackground: Boolean? = null,
        playerTint: Boolean? = null,
    ) = AppearanceMigration.migrate(
        StoredAppearance(themeMode, accentSource, accentFixed, themePreset, primaryColor, blurBackground, playerTint),
    )

    @Test
    fun `rien d'enregistre - valeurs par defaut de la spec`() {
        assertEquals(Appearance(CalmThemeMode.SYSTEM, AccentSource.ARTWORK, 0, playerTint = true), migrate())
    }

    @Test
    fun `mode de theme - AMOLED devient Noir, valeur inconnue devient Systeme`() {
        assertEquals(CalmThemeMode.SYSTEM, migrate(themeMode = "SYSTEM").themeMode)
        assertEquals(CalmThemeMode.LIGHT, migrate(themeMode = "LIGHT").themeMode)
        assertEquals(CalmThemeMode.DARK, migrate(themeMode = "DARK").themeMode)
        assertEquals(CalmThemeMode.BLACK, migrate(themeMode = "AMOLED").themeMode)
        assertEquals(CalmThemeMode.BLACK, migrate(themeMode = "BLACK").themeMode)
        assertEquals(CalmThemeMode.SYSTEM, migrate(themeMode = "PASTEL").themeMode)
    }

    @Test
    fun `vrai noir - le preset Noir en sombre devient le theme Noir`() {
        assertEquals(CalmThemeMode.BLACK, migrate(themeMode = "DARK", themePreset = "NOIR").themeMode)
        assertEquals(CalmThemeMode.LIGHT, migrate(themeMode = "LIGHT", themePreset = "NOIR").themeMode)
        assertEquals(CalmThemeMode.DARK, migrate(themeMode = "DARK", themePreset = "NUIT").themeMode)
    }

    @Test
    fun `source d'accent - pochette et fond d'ecran gardes, Synxio et personnalise deviennent fixes`() {
        assertEquals(AccentSource.ARTWORK, migrate(accentSource = "ARTWORK").accentSource)
        assertEquals(AccentSource.MATERIAL_YOU, migrate(accentSource = "WALLPAPER").accentSource)
        assertEquals(AccentSource.MATERIAL_YOU, migrate(accentSource = "MATERIAL_YOU").accentSource)
        assertEquals(Appearance(accentSource = AccentSource.FIXED, accentFixed = 0), migrate(accentSource = "SYNXIO"))
        assertEquals(AccentSource.ARTWORK, migrate(accentSource = "???").accentSource)
    }

    @Test
    fun `preset choisi - son accent devient la teinte fixe la plus proche, le skin est ignore`() {
        fun fixedFor(preset: String) = migrate(accentSource = "SYNXIO", themePreset = preset).accentFixed
        assertEquals(0, fixedFor("SYNXIO"))
        assertEquals(0, fixedFor("BRAISE"))
        assertEquals(1, fixedFor("CARBONE"))
        assertEquals(1, fixedFor("OR"))
        assertEquals(2, fixedFor("FORET"))
        assertEquals(3, fixedFor("NUIT"))
        assertEquals(5, fixedFor("IRIS"))
        assertEquals(6, fixedFor("ROSE"))
        assertEquals(7, fixedFor("NOIR"))
        assertEquals(0, fixedFor("INCONNU"))
        // Un preset sans la source Synxio ne commandait pas l'accent : la pochette reste.
        assertEquals(AccentSource.ARTWORK, migrate(accentSource = "ARTWORK", themePreset = "FORET").accentSource)
    }

    @Test
    fun `couleur personnalisee - teinte fixe la plus proche par la teinte, gris vers graphite`() {
        fun fixedFor(hex: String?) = migrate(accentSource = "CUSTOM", primaryColor = hex).let {
            assertEquals(AccentSource.FIXED, it.accentSource)
            it.accentFixed
        }
        assertEquals(0, fixedFor("#F44336")) // rouge
        assertEquals(1, fixedFor("#FFC107")) // ambre
        assertEquals(2, fixedFor("#4CAF50")) // vert
        assertEquals(3, fixedFor("#00BCD4")) // cyan
        assertEquals(4, fixedFor("#2196F3")) // bleu
        assertEquals(5, fixedFor("#673AB7")) // violet profond (ancien défaut)
        assertEquals(6, fixedFor("#E91E63")) // rose
        assertEquals(7, fixedFor("#9E9E9E")) // gris
        assertEquals(7, fixedFor("#000000"))
        assertEquals(0, fixedFor("pas une couleur"))
        assertEquals(0, fixedFor(null))
    }

    @Test
    fun `accent fixe enregistre - il prime, borne aux huit teintes`() {
        assertEquals(5, migrate(accentSource = "FIXED", accentFixed = 5).accentFixed)
        assertEquals(4, migrate(accentSource = "CUSTOM", accentFixed = 4, primaryColor = "#F44336").accentFixed)
        assertEquals(0, migrate(accentSource = "FIXED", accentFixed = 42).accentFixed)
        assertEquals(0, migrate(accentSource = "FIXED", accentFixed = -1).accentFixed)
        assertEquals(CalmPalettes.FixedAccents.size, AppearanceMigration.FIXED_COUNT)
    }

    @Test
    fun `fond teinte - repris du flou s'il n'a jamais ete regle`() {
        assertEquals(true, migrate(blurBackground = true).playerTint)
        assertEquals(false, migrate(blurBackground = false).playerTint)
        assertEquals(true, migrate(blurBackground = false, playerTint = true).playerTint)
        assertEquals(false, migrate(playerTint = false).playerTint)
    }

    @Test
    fun `idempotente - relire ce qui a ete reecrit donne le meme resultat`() {
        val cases = listOf(
            migrate(),
            migrate(themeMode = "AMOLED", accentSource = "CUSTOM", primaryColor = "#2196F3", blurBackground = false),
            migrate(themeMode = "DARK", themePreset = "NOIR", accentSource = "SYNXIO"),
            migrate(themeMode = "LIGHT", accentSource = "WALLPAPER"),
        )
        cases.forEach { once -> assertEquals(once, AppearanceMigration.migrate(once.stored())) }
    }
}
