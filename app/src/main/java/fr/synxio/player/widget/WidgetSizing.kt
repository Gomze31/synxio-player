package fr.synxio.player.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Tailles des commandes en fonction de la place réelle. Fonctions pures : chaque commande
 * garde au moins 48 dp et tient dans son emplacement ; quand la largeur manque, on retire
 * des éléments (pochette, commandes secondaires) au lieu de rogner les boutons.
 */

/** Disposition du widget compact (hors version très basse). */
internal data class CompactLayout(
    val padding: Dp,
    val showArtwork: Boolean,
    val artSide: Dp,
    /** Précédent, suivant, favori. */
    val buttonDp: Dp,
    val playDp: Dp,
    val showFavorite: Boolean,
) {
    /** Nombre de commandes, donc d'emplacements égaux sur la rangée. */
    val controls: Int get() = if (showFavorite) 4 else 3
}

internal fun compactLayout(width: Dp, height: Dp): CompactLayout {
    val pad = if (height < CRAMPED) WidgetMetrics.paddingTight else WidgetMetrics.padding
    val touch = WidgetMetrics.touchTarget
    val candidate = minOf(height - pad * 2, width * 0.38f, 140.dp).coerceAtLeast(56.dp)
    val withArt = width - pad * 2 - candidate - WidgetMetrics.gap
    val showArt = withArt / 3 >= touch
    val column = if (showArt) withArt else width - pad * 2
    val showFavorite = column / 4 >= touch
    val slot = column / if (showFavorite) 4 else 3
    val roomy = height >= ROOMY && slot >= WidgetMetrics.playButtonRoomy
    return CompactLayout(
        padding = pad,
        showArtwork = showArt,
        artSide = if (showArt) candidate else 0.dp,
        buttonDp = minOf(touch, slot),
        playDp = if (roomy) WidgetMetrics.playButtonRoomy else minOf(WidgetMetrics.playButton, slot),
        showFavorite = showFavorite,
    )
}

internal enum class LargeControl { SHUFFLE, PREVIOUS, PLAY, NEXT, REPEAT }

internal data class LargeControls(val controls: List<LargeControl>, val buttonDp: Dp, val playDp: Dp)

/** Cinq commandes à 48 dp demandent 5 × 48 + 2 × 16 = 272 dp ; en dessous, précédent, lecture, suivant. */
internal fun largeControls(width: Dp): LargeControls {
    val all = width >= WidgetMetrics.touchTarget * 5 + WidgetMetrics.padding * 2
    val controls = if (all) {
        listOf(LargeControl.SHUFFLE, LargeControl.PREVIOUS, LargeControl.PLAY, LargeControl.NEXT, LargeControl.REPEAT)
    } else {
        listOf(LargeControl.PREVIOUS, LargeControl.PLAY, LargeControl.NEXT)
    }
    val slot = (width - WidgetMetrics.padding * 2) / controls.size
    return LargeControls(controls, buttonDp = minOf(WidgetMetrics.touchTarget, slot), playDp = minOf(60.dp, slot))
}

/** En dessous : pas de barre de progression, marges resserrées. */
private val CRAMPED = 130.dp
/** À partir de là : bouton lecture de 52 dp si la place le permet. */
private val ROOMY = 150.dp
