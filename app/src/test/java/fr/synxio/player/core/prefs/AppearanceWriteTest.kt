package fr.synxio.player.core.prefs

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Un choix d'apparence réécrit les clés 7.0 depuis l'apparence migrée. */
class AppearanceWriteTest {
    private val themeMode = stringPreferencesKey("theme_mode")
    private val accentSource = stringPreferencesKey("accent_source")
    private val accentFixed = intPreferencesKey("accent_fixed")
    private val playerTint = booleanPreferencesKey("player_tint")
    private val preset = stringPreferencesKey("theme_preset")
    private val blur = booleanPreferencesKey("blur_background")

    @Test
    fun sombre_choisi_apres_le_preset_noir_reste_sombre() {
        val prefs = mutablePreferencesOf(themeMode to "DARK", preset to "NOIR")
        SettingsRepository.applyAppearance(prefs) { it.copy(themeMode = CalmThemeMode.DARK) }
        assertEquals("DARK", prefs[themeMode])
        // Sans le preset, « DARK » ne peut plus être relu « Noir ».
        assertNull(prefs[preset])
    }

    @Test
    fun passer_en_fixe_garde_la_teinte_du_preset() {
        val prefs = mutablePreferencesOf(accentSource to "SYNXIO", preset to "IRIS")
        SettingsRepository.applyAppearance(prefs) { it.copy(accentSource = AccentSource.FIXED) }
        assertEquals("FIXED", prefs[accentSource])
        assertEquals(5, prefs[accentFixed])
    }

    @Test
    fun le_premier_choix_convertit_aussi_le_reste() {
        val prefs = mutablePreferencesOf(themeMode to "AMOLED", accentSource to "WALLPAPER", blur to false)
        SettingsRepository.applyAppearance(prefs) { it.copy(accentFixed = 4) }
        assertEquals("BLACK", prefs[themeMode])
        assertEquals("MATERIAL_YOU", prefs[accentSource])
        assertEquals(4, prefs[accentFixed])
        assertEquals(false, prefs[playerTint])
    }
}
