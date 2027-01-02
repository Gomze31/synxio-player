package fr.synxio.player.ui.theme.calm

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat

/**
 * Thème de l'app : [CalmTheme] réglé depuis les réglages d'apparence.
 *
 * Accent ([ThemeMapping]) : pochette ([artworkColors]), Material You (Android 12+) ou une des
 * douze teintes fixes. « Réduire les animations » : le réglage ou les animations coupées dans le
 * système. [textScale] multiplie l'échelle de police du système (réglage « Taille du texte »).
 * Les icônes des barres système suivent le thème choisi ([CalmSystemBars]).
 */
@Composable
fun SynxioCalmTheme(
    themeMode: CalmThemeMode = CalmThemeMode.SYSTEM,
    accentSource: AccentSource = AccentSource.ARTWORK,
    accentFixed: Int = 0,
    artworkColors: ArtworkColors = ArtworkColors(),
    reduceAnimations: Boolean = false,
    glowEffects: Boolean = true,
    compactRows: Boolean = false,
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val dark = ThemeMapping.isDark(themeMode, isSystemInDarkTheme())
    val wallpaper = if (accentSource == AccentSource.MATERIAL_YOU) rememberWallpaperAccent(dark) else null
    val reduceMotion = reduceAnimations || rememberSystemAnimationsDisabled()

    // « Taille du texte » des réglages : multiplie l'échelle de police système au lieu
    // de la remplacer, pour que le réglage d'accessibilité d'Android reste respecté.
    val density = LocalDensity.current
    val scaledDensity = remember(density, textScale) {
        if (textScale == 1f) density else Density(density.density, density.fontScale * textScale)
    }

    CompositionLocalProvider(
        LocalArtworkPalette provides artworkColors,
        LocalCompactRows provides compactRows,
        LocalGlowEffects provides glowEffects,
        LocalDensity provides scaledDensity,
    ) {
        CalmTheme(
            mode = themeMode,
            accentSeed = LocalSeason.current?.seed ?: ThemeMapping.accentSeed(accentSource, artworkColors, wallpaper, accentFixed, dark),
            reduceMotion = reduceMotion,
        ) {
            CalmSystemBars(dark = CalmTheme.colors.isDark)
            content()
        }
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

/**
 * Graine d'accent de l'app pour un thème clair ou sombre ([dark]), depuis la pochette en cours
 * ([LocalArtworkPalette]). Sert aux écrans qui imposent le sombre (Voiture, Course) :
 * `CalmTheme(CalmThemeMode.DARK, rememberAccentSeed(…, dark = true), …)`.
 */
@Composable
fun rememberAccentSeed(source: AccentSource, fixed: Int, dark: Boolean): Color? {
    val wallpaper = if (source == AccentSource.MATERIAL_YOU) rememberWallpaperAccent(dark) else null
    return ThemeMapping.accentSeed(source, LocalArtworkPalette.current, wallpaper, fixed, dark)
}

/**
 * Icônes des barres système accordées au thème affiché ([dark]) et non à celui du système :
 * en clair forcé sur un téléphone sombre, elles devenaient invisibles. L'apparence précédente
 * est rendue en sortie : quitter le mode Voiture (sombre imposé) rend celle de l'app.
 */
@Composable
fun CalmSystemBars(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view, dark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousStatus = controller?.isAppearanceLightStatusBars
        val previousNavigation = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = !dark
        controller?.isAppearanceLightNavigationBars = !dark
        onDispose {
            if (controller != null && previousStatus != null && previousNavigation != null) {
                controller.isAppearanceLightStatusBars = previousStatus
                controller.isAppearanceLightNavigationBars = previousNavigation
            }
        }
    }
}

/** Vrai quand les animations sont coupées dans les options du système (facteur 0). */
@Composable
fun rememberSystemAnimationsDisabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal val LocalCompactRows = androidx.compose.runtime.compositionLocalOf { false }
