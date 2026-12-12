package fr.synxio.player.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme

/*
 * Pochette partagée mini-lecteur → lecteur : la pochette du mini-lecteur grandit jusqu'à sa
 * place dans le lecteur plein écran, et l'inverse à la fermeture (spec 1.4, mouvement conservé).
 *
 * Deux portées, fournies par la coquille (`MainShell`) :
 *  - [LocalSharedTransitionScope] : la couche commune où voyage la pochette ;
 *  - [LocalPlayerAnimatedScope] : l'apparition du mini-lecteur.
 *
 * Sans l'une d'elles (aperçu, test) ou avec « Réduire les animations », le modificateur ne fait
 * rien : la pochette s'affiche normalement.
 */

val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
val LocalPlayerAnimatedScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** Clés partagées : un seul endroit pour que les deux bouts s'accordent. */
object SharedKeys {
    fun playerArt(songId: Long) = "player-art-$songId"
}

/** Trajectoire de la pochette : durée d'ouverture du lecteur, courbe d'espace, sans rebond. */
private val SharedBounds = BoundsTransform { _: Rect, _: Rect ->
    CalmMotion.spatial(CalmMotion.EMPHASIS)
}

/** Fait voyager cet élément entre le mini-lecteur et le lecteur plein écran ([key] commune). */
@Composable
fun Modifier.sharedPlayerElement(key: Any, shape: Shape? = null): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val scope = LocalPlayerAnimatedScope.current ?: return this
    if (CalmTheme.reduceMotion) return this
    return with(shared) {
        val state = rememberSharedContentState(key)
        if (shape != null) {
            this@sharedPlayerElement.sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = scope,
                boundsTransform = SharedBounds,
                clipInOverlayDuringTransition = OverlayClip(shape),
            )
        } else {
            this@sharedPlayerElement.sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = scope,
                boundsTransform = SharedBounds,
            )
        }
    }
}
