package fr.synxio.player.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmPalettes
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode

/** Couleurs de la pochette en cours, accessibles partout (mini-lecteur, listes…). */
val LocalArtworkColors = staticCompositionLocalOf { ArtworkColors() }

/**
 * Thème de l'app (7.0) : [CalmTheme] réglé depuis les réglages d'apparence, enveloppé dans le
 * pont Lumen temporaire ([LumenBridge]) pour les écrans pas encore refaits.
 *
 * Accent ([ThemeMapping]) : pochette, Material You (Android 12+) ou une des huit teintes fixes.
 * « Réduire les animations » : le réglage ou les animations coupées dans le système.
 * [textScale] multiplie l'échelle de police du système (réglage « Taille du texte »).
 */
@Composable
fun SynxioAppTheme(
    themeMode: CalmThemeMode = CalmThemeMode.SYSTEM,
    accentSource: AccentSource = AccentSource.ARTWORK,
    accentFixed: Int = 0,
    artworkColors: ArtworkColors = ArtworkColors(),
    reduceAnimations: Boolean = false,
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val dark = ThemeMapping.isDark(themeMode, isSystemInDarkTheme())
    val wallpaper = if (accentSource == AccentSource.MATERIAL_YOU) rememberWallpaperAccent(dark) else null
    val reduceMotion = reduceAnimations || rememberSystemAnimationsDisabled()
    CalmTheme(
        mode = themeMode,
        accentSeed = ThemeMapping.accentSeed(accentSource, artworkColors, wallpaper, accentFixed, dark),
        reduceMotion = reduceMotion,
    ) {
        LumenBridge(artworkColors = artworkColors, textScale = textScale, content = content)
    }
}

/** Réglages d'apparence → paramètres du thème Calme. Fonctions pures. */
object ThemeMapping {
    fun isDark(mode: CalmThemeMode, systemDark: Boolean): Boolean = when (mode) {
        CalmThemeMode.LIGHT -> false
        CalmThemeMode.SYSTEM -> systemDark
        CalmThemeMode.DARK, CalmThemeMode.BLACK -> true
    }

    /**
     * Graine d'accent, ramenée ensuite au contraste voulu par `CalmTheme`. Nulle : vermillon
     * Synxio, l'accent de la palette. [wallpaper] : couleur Material You du système, nulle avant
     * Android 12. [fixed] : indice dans [CalmPalettes.FixedAccents], version claire ou sombre selon [dark].
     */
    fun accentSeed(source: AccentSource, artwork: ArtworkColors, wallpaper: Color?, fixed: Int, dark: Boolean): Color? =
        when (source) {
            AccentSource.ARTWORK -> artwork.seed
            AccentSource.MATERIAL_YOU -> wallpaper
            AccentSource.FIXED -> if (fixed <= 0) null else CalmPalettes.FixedAccents.getOrNull(fixed)?.let { if (dark) it.second else it.first }
        }
}

/** Couleur principale Material You du système, claire ou sombre, nulle avant Android 12. */
@Composable
private fun rememberWallpaperAccent(dark: Boolean): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val context = LocalContext.current
    // Pas de `remember` : un changement de fond d'écran ne change aucune clé, la couleur doit suivre.
    return if (dark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
}
