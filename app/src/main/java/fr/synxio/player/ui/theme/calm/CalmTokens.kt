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
    val screen = fr.synxio.design.Signature.Inset

    /** Marge d'écran, largeur >= 600 dp. */
    val screenWide = fr.synxio.design.Signature.WideInset

    /** Taille minimale d'une cible tactile. */
    val touchTarget = fr.synxio.design.Signature.Target

    fun screenFor(width: Dp): Dp = if (width >= 600.dp) screenWide else screen
}

/** Rayons Material 3 Expressive : Aurora. */
object Radii {
    val xsmall = 8.dp
    val small = 10.dp
    val medium = 14.dp
    val large = 21.dp
    val xlarge = 28.dp
}
