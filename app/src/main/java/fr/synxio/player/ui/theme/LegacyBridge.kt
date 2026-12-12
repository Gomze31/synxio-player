package fr.synxio.player.ui.theme

/*
 * PONT DE COMPATIBILITÉ LUMEN — TEMPORAIRE, SUPPRIMÉ EN 6.4.
 *
 * Depuis la 7.0 toute l'app est sous `CalmTheme`. Les écrans pas encore refaits lisent toujours
 * les jetons Lumen (`SynxioTheme.colors`, `LocalReduceMotion`, `LocalGlowEffects`, `brandBrush`,
 * `glass()`, `AmbientBackdrop`…). Plutôt que de les casser, on continue à les fournir, dérivés
 * de la palette Calme :
 *  - fond, surfaces et textes : `CalmTheme.colors` (via le `MaterialTheme` dérivé de Calme) ;
 *  - signature `brandBrush` : un aplat de l'accent (`SolidColor`), plus de dégradé ;
 *  - lueurs coupées (`LocalGlowEffects = false`) ;
 *  - `AmbientBackdrop` ne dessine qu'un aplat `background`, `glass()` un fond `surfaceRaised`
 *    bordé d'un filet `hairline`, sans reflet ni réfraction (voir [LocalCalmBridge]).
 * Chaque écran refait abandonne ces jetons ; en 6.4, ce fichier et les branches
 * `LocalCalmBridge` de `Glass.kt` disparaissent.
 */

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import fr.synxio.player.ui.theme.calm.CalmColors
import fr.synxio.player.ui.theme.calm.CalmTheme

/**
 * Vrai sous [LumenBridge] : `glass()` et `AmbientBackdrop` dessinent alors la version Calme
 * (aplats, filet) au lieu du verre et de l'aurore Lumen. Temporaire, supprimé en 6.4.
 */
val LocalCalmBridge = staticCompositionLocalOf { false }

/**
 * Fournit les locaux Lumen dérivés du `CalmTheme` englobant (à appeler à l'intérieur), plus
 * l'échelle de texte de l'app et l'apparence des barres système. Temporaire, supprimé en 6.4.
 */
@Composable
fun LumenBridge(
    artworkColors: ArtworkColors,
    textScale: Float,
    content: @Composable () -> Unit,
) {
    val calm = CalmTheme.colors
    val lumen = remember(calm) { calm.toLumen() }

    // « Taille du texte » des réglages : multiplie l'échelle de police système au lieu
    // de la remplacer, pour que le réglage d'accessibilité d'Android reste respecté.
    val density = LocalDensity.current
    val scaledDensity = remember(density, textScale) {
        if (textScale == 1f) density else Density(density.density, density.fontScale * textScale)
    }

    // Icônes des barres système accordées au thème choisi dans Synxio, et non à celui du
    // système : en thème clair forcé sur un téléphone sombre, elles devenaient invisibles.
    val view = LocalView.current
    if (!view.isInEditMode) {
        val dark = calm.isDark
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    CompositionLocalProvider(
        LocalCalmBridge provides true,
        LocalArtworkColors provides artworkColors,
        LocalReduceMotion provides CalmTheme.reduceMotion,
        LocalSynxioColors provides lumen,
        LocalGlowEffects provides false,
        LocalContentColor provides calm.ink,
        LocalDensity provides scaledDensity,
        content = content,
    )
}

/** Couleurs Lumen hors Material, ramenées à l'accent unique de Calme. */
private fun CalmColors.toLumen(): SynxioColors {
    val defaults = SynxioColors()
    return defaults.copy(
        favorite = accent,
        brandStart = accent,
        brandEnd = accent,
        onBrand = onAccent,
        // Sur fond clair, le vert et l'ambre Lumen tombent sous 3:1 : versions foncées (≥ 5:1).
        success = if (isDark) defaults.success else Color(0xFF00713C),
        warning = if (isDark) defaults.warning else Color(0xFF8A5A00),
    )
}

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
