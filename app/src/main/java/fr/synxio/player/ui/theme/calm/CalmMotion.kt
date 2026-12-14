package fr.synxio.player.ui.theme.calm

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mouvement fonctionnel : rien ne bouge sans action de l'utilisateur ou changement d'état.
 * « Réduire les animations » : tout devient fondu de 120 ms au plus (voir [effective]).
 */
object CalmMotion {
    /** Pression, changement d'état. */
    const val QUICK = fr.synxio.design.SynxioMotion.quick

    /** Apparition, onglet. */
    const val STANDARD = fr.synxio.design.SynxioMotion.standard

    /** Ouverture du lecteur. */
    const val EMPHASIS = fr.synxio.design.SynxioMotion.emphasis

    /** Fondu de la couleur d'accent au changement de piste. */
    const val ACCENT_FADE = 400

    /** Fondu de toute la palette quand la pochette change. */
    const val SCHEME_FADE = 700

    /** Courbe de l'espace (déplacement, taille). */
    val Spatial: Easing = FastOutSlowInEasing

    /** Courbe de l'opacité. */
    val Fade: Easing = LinearEasing

    /** Durée de sortie : 70 % de celle d'entrée. */
    fun exit(enterMillis: Int): Int = (enterMillis * 0.7f).roundToInt()

    /** Durée à utiliser : plafonnée à [QUICK] quand [reduceMotion]. */
    fun effective(millis: Int, reduceMotion: Boolean): Int = if (reduceMotion) min(millis, QUICK) else millis

    /** Fondu (opacité, couleur) de [millis], linéaire ; plafonné à [QUICK] quand [reduceMotion]. */
    fun <T> fade(millis: Int, reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        tween(effective(millis, reduceMotion), easing = Fade)

    /** Mouvement d'espace (position, taille) de [millis] ; plafonné à [QUICK] quand [reduceMotion]. */
    fun <T> spatial(millis: Int, reduceMotion: Boolean = false): FiniteAnimationSpec<T> =
        tween(effective(millis, reduceMotion), easing = Spatial)
}
