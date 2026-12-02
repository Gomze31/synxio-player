package fr.synxio.player.playback.engine

import androidx.annotation.StringRes
import fr.synxio.player.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Forme du fondu entre deux morceaux. */
enum class CrossfadeCurve(@StringRes val labelRes: Int, @StringRes val descriptionRes: Int) {
    /** `cos` / `sin` : la puissance totale reste constante, pas de creux au milieu. */
    EQUAL_POWER(R.string.enum_crossfade_equal_power, R.string.enum_crossfade_equal_power_desc),
    /** Gains complémentaires en ligne droite : léger creux au milieu. */
    LINEAR(R.string.enum_crossfade_linear, R.string.enum_crossfade_linear_desc),
    /** Equal-power au carré : départ et arrivée très doux, somme des gains constante. */
    SMOOTH(R.string.enum_crossfade_smooth, R.string.enum_crossfade_smooth_desc);

    companion object {
        fun fromName(name: String?): CrossfadeCurve = entries.firstOrNull { it.name == name } ?: EQUAL_POWER
    }
}

/**
 * Enveloppe du fondu : gain du morceau qui s'éteint et de celui qui démarre, pour une
 * progression `p` de 0 (début du chevauchement) à 1 (bascule). Pur, sans Android.
 */
object CrossfadeEnvelope {

    fun fadeOut(progress: Float, curve: CrossfadeCurve): Float {
        val p = progress.coerceIn(0f, 1f)
        return when (curve) {
            CrossfadeCurve.EQUAL_POWER -> cos(p * HALF_PI).toFloat()
            CrossfadeCurve.LINEAR -> 1f - p
            CrossfadeCurve.SMOOTH -> cos(p * HALF_PI).let { (it * it).toFloat() }
        }.coerceIn(0f, 1f)
    }

    fun fadeIn(progress: Float, curve: CrossfadeCurve): Float {
        val p = progress.coerceIn(0f, 1f)
        return when (curve) {
            CrossfadeCurve.EQUAL_POWER -> sin(p * HALF_PI).toFloat()
            CrossfadeCurve.LINEAR -> p
            CrossfadeCurve.SMOOTH -> sin(p * HALF_PI).let { (it * it).toFloat() }
        }.coerceIn(0f, 1f)
    }

    private const val HALF_PI = PI / 2
}
