package fr.synxio.player.ui.layout

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/** Où vit la navigation principale. */
enum class NavPlacement { BAR, RAIL }

/** Nombre de volets de contenu. */
enum class PaneCount { ONE, TWO }

/**
 * Mise en page décidée une fois pour la fenêtre. Les écrans la lisent par [LocalSynxioLayout] et
 * ne consultent jamais la fenêtre eux-mêmes.
 */
@Immutable
data class SynxioLayout(
    val nav: NavPlacement,
    val panes: PaneCount,
    /** Lecteur étendu en deux colonnes (pochette et commandes | paroles et file). */
    val playerSplit: Boolean,
) {
    val isWide: Boolean get() = nav == NavPlacement.RAIL

    companion object {
        /** Téléphone en portrait : la mise en page d'origine. */
        val Compact = SynxioLayout(NavPlacement.BAR, PaneCount.ONE, playerSplit = false)
    }
}

/** Politique pure : largeur et hauteur de fenêtre en dp → mise en page. */
object WindowLayoutPolicy {

    const val MEDIUM_WIDTH_DP = fr.synxio.design.AdaptiveLayout.rail
    const val EXPANDED_WIDTH_DP = fr.synxio.design.AdaptiveLayout.split
    const val COMPACT_HEIGHT_DP = fr.synxio.design.AdaptiveLayout.short

    operator fun invoke(widthDp: Int, heightDp: Int): SynxioLayout = when {
        widthDp >= EXPANDED_WIDTH_DP -> SynxioLayout(NavPlacement.RAIL, PaneCount.TWO, playerSplit = true)
        widthDp >= MEDIUM_WIDTH_DP -> SynxioLayout(NavPlacement.RAIL, PaneCount.ONE, playerSplit = true)
        // Téléphone couché : la barre reste, mais le lecteur n'a plus la hauteur d'une colonne.
        else -> SynxioLayout(NavPlacement.BAR, PaneCount.ONE, playerSplit = heightDp < COMPACT_HEIGHT_DP)
    }
}

val LocalSynxioLayout = staticCompositionLocalOf { SynxioLayout.Compact }
