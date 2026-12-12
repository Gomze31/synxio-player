package fr.synxio.player.core.prefs

import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.ui.screens.library.LibraryChip
import org.junit.Assert.assertEquals
import org.junit.Test

/** L'onglet par défaut des Réglages reste respecté une fois une puce choisie. */
class DefaultTabTest {
    private val lastChip = stringPreferencesKey("library_last_chip")
    private val defaultTab = stringPreferencesKey("default_tab")

    @Test
    fun choisir_l_onglet_par_defaut_remplace_la_puce_memorisee() {
        val prefs = mutablePreferencesOf(lastChip to "RADIOS")
        SettingsRepository.applyDefaultTab(prefs, LibraryTab.ALBUMS)
        assertEquals("ALBUMS", prefs[defaultTab])
        assertEquals(LibraryChip.ALBUMS, LibraryChip.restore(prefs[lastChip], LibraryTab.ALBUMS))
    }

    @Test
    fun chaque_onglet_donne_sa_puce_a_l_ouverture() {
        LibraryTab.entries.forEach { tab ->
            val prefs = mutablePreferencesOf(lastChip to "SONGS")
            SettingsRepository.applyDefaultTab(prefs, tab)
            // La puce d'ouverture ne dépend plus que de la clé réécrite.
            assertEquals(LibraryChip.fromTab(tab), LibraryChip.restore(prefs[lastChip], LibraryTab.SONGS))
        }
        val prefs = mutablePreferencesOf()
        SettingsRepository.applyDefaultTab(prefs, LibraryTab.PODCASTS)
        assertEquals(LibraryChip.AUDIOBOOKS, LibraryChip.restore(prefs[lastChip], LibraryTab.SONGS))
    }
}
