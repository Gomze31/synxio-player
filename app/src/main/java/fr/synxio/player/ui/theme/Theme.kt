package fr.synxio.player.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import fr.synxio.player.data.model.AccentSource
import fr.synxio.player.data.model.ThemeMode
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode

/** Couleurs de la pochette en cours, accessibles partout (mini-lecteur, listes…). */
val LocalArtworkColors = staticCompositionLocalOf { ArtworkColors() }

/**
 * Thème de l'app (7.0) : [CalmTheme] réglé depuis les réglages existants, enveloppé dans le
 * pont Lumen temporaire ([LumenBridge]) pour les écrans pas encore refaits.
 *
 * Correspondance ([LegacyThemeMapping]) : AMOLED → noir, les autres modes à l'identique ;
 * accent de la pochette, de Material You (Android 12+), vermillon Synxio ou teinte choisie.
 * « Réduire les animations » : le réglage ou les animations coupées dans le système.
 * [textScale] multiplie l'échelle de police du système (réglage « Taille du texte »).
 */
@Composable
fun SynxioAppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentSource: AccentSource = AccentSource.ARTWORK,
    artworkColors: ArtworkColors = ArtworkColors(),
    customAccent: String = "",
    reduceAnimations: Boolean = false,
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val mode = LegacyThemeMapping.mode(themeMode)
    val wallpaper = if (accentSource == AccentSource.WALLPAPER) rememberWallpaperAccent(mode) else null
    val reduceMotion = reduceAnimations || rememberSystemAnimationsDisabled()
    CalmTheme(
        mode = mode,
        accentSeed = LegacyThemeMapping.accentSeed(accentSource, artworkColors, wallpaper, customAccent),
        reduceMotion = reduceMotion,
    ) {
        LumenBridge(artworkColors = artworkColors, textScale = textScale, content = content)
    }
}

/** Réglages d'apparence existants (enums gardés) → paramètres du thème Calme. Fonctions pures. */
object LegacyThemeMapping {
    fun mode(themeMode: ThemeMode): CalmThemeMode = when (themeMode) {
        ThemeMode.SYSTEM -> CalmThemeMode.SYSTEM
        ThemeMode.LIGHT -> CalmThemeMode.LIGHT
        ThemeMode.DARK -> CalmThemeMode.DARK
        ThemeMode.AMOLED -> CalmThemeMode.BLACK
    }

    /**
     * Graine d'accent, ramenée ensuite au contraste voulu par `CalmTheme`. Nulle : vermillon
     * Synxio. [wallpaper] : couleur Material You du système, nulle avant Android 12.
     */
    fun accentSeed(source: AccentSource, artwork: ArtworkColors, wallpaper: Color?, customHex: String?): Color? =
        when (source) {
            AccentSource.ARTWORK -> artwork.seed ?: artwork.dominant
            AccentSource.WALLPAPER -> wallpaper
            AccentSource.SYNXIO -> null
            AccentSource.CUSTOM -> customHex?.toColorOrNull()
        }
}

/** Couleur principale Material You du système pour l'apparence [mode], nulle avant Android 12. */
@Composable
private fun rememberWallpaperAccent(mode: CalmThemeMode): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val context = LocalContext.current
    val dark = when (mode) {
        CalmThemeMode.LIGHT -> false
        CalmThemeMode.SYSTEM -> isSystemInDarkTheme()
        CalmThemeMode.DARK, CalmThemeMode.BLACK -> true
    }
    // Pas de `remember` : un changement de fond d'écran ne change aucune clé, la couleur doit suivre.
    return if (dark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
}
