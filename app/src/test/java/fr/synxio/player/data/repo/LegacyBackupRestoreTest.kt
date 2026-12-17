package fr.synxio.player.data.repo

import fr.synxio.player.core.prefs.AppearanceMigration
import fr.synxio.player.data.model.BackupSettings
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sauvegarde écrite par la 6.1.0 (format repris de `BackupRepository.exportToFile` au tag v6.1.0 :
 * `Json { prettyPrint; ignoreUnknownKeys }`, valeurs par défaut omises, réglages d'apparence
 * d'alors : thème AMOLED, accent CUSTOM, skin du lecteur, couleurs). La restauration 7.0 la relit
 * par le même chemin que `importFromFile` ([BackupRepository.decode], [BackupRepository.appearanceOf]).
 */
class LegacyBackupRestoreTest {

    private fun fixture(): String =
        requireNotNull(javaClass.getResource("backup-6.1.0.json")) { "backup-6.1.0.json introuvable" }.readText()

    @Test
    fun preferences_de_bibliotheque_conservees_apres_export() {
        val backup = BackupRepository.decode(fixture())
        val old = requireNotNull(backup.settings)
        assertEquals(null, old.quickPlaylist)
        val prefs = old.copy(homeLayout = "BOOK,-FLOW", compactRows = true, quickPlaylist = false, albumGridColumns = 3)
        val json = BackupRepository.encode(backup.copy(settings = prefs))
        assertEquals(prefs, BackupRepository.decode(json).settings)
    }

    @Test
    fun une_sauvegarde_6_1_se_relit_entierement() {
        val backup = BackupRepository.decode(fixture())

        assertEquals(listOf("Matin"), backup.playlists.map { it.name })
        assertEquals(listOf(101L, 102L), backup.playlists.single().songs.map { it.songId })
        assertEquals(1, backup.favorites.size)
        assertEquals(12, backup.stats.single().playCount)
        assertEquals(1, backup.history.size)
        assertEquals(5, backup.ratings.single().stars)
        assertEquals(3_600_000L, backup.positions.single().positionMs)
        assertTrue(backup.bookmarks.isEmpty())
    }

    @Test
    fun les_reglages_d_apparence_6_1_sont_convertis() {
        val settings = requireNotNull(BackupRepository.decode(fixture()).settings)
        val appearance = BackupRepository.appearanceOf(settings)

        // AMOLED → Noir ; couleur personnalisée bleue → teinte fixe la plus proche ; le skin est ignoré.
        assertEquals(CalmThemeMode.BLACK, appearance.themeMode)
        assertEquals(AccentSource.FIXED, appearance.accentSource)
        assertEquals(AppearanceMigration.nearestFixed("#2196F3"), appearance.accentFixed)
        assertEquals(4, appearance.accentFixed)
        assertTrue(appearance.playerTint)
    }

    @Test
    fun les_autres_accents_6_x_sont_convertis_sans_erreur() {
        fun of(theme: String, accent: String) =
            BackupRepository.appearanceOf(BackupSettings(themeMode = theme, accentSource = accent, nowPlayingSkin = "CARD"))

        assertEquals(AccentSource.MATERIAL_YOU, of("SYSTEM", "WALLPAPER").accentSource)
        assertEquals(AccentSource.ARTWORK, of("LIGHT", "ARTWORK").accentSource)
        assertEquals(CalmThemeMode.LIGHT, of("LIGHT", "ARTWORK").themeMode)
        val synxio = of("DARK", "SYNXIO")
        assertEquals(AccentSource.FIXED, synxio.accentSource)
        assertEquals(0, synxio.accentFixed)
        assertEquals(CalmThemeMode.DARK, synxio.themeMode)
    }

    @Test
    fun reecrite_par_la_7_0_puis_relue_elle_ne_perd_rien() {
        val written = BackupRepository.encode(BackupRepository.decode(fixture()))
        assertEquals(BackupRepository.decode(fixture()), BackupRepository.decode(written))
    }
}
