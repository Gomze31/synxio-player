package fr.synxio.player.ui.theme.calm

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Grille de 4 dp. */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp

    /** Marge d'écran, téléphone. */
    val screen = 20.dp

    /** Marge d'écran, largeur >= 600 dp. */
    val screenWide = 32.dp

    /** Taille minimale d'une cible tactile. */
    val touchTarget = 48.dp

    fun screenFor(width: Dp): Dp = if (width >= 600.dp) screenWide else screen
}

/** Rayons : puces et petites pochettes, cartes et pochettes de grille, feuilles et grande pochette. */
object Radii {
    val small = 6.dp
    val medium = 10.dp
    val large = 16.dp
}
