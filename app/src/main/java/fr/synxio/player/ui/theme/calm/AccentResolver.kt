package fr.synxio.player.ui.theme.calm

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Rend une couleur quelconque (typiquement la teinte dominante d'une pochette) utilisable comme
 * accent : fonction pure, sans état. Contrastes WCAG 2.x.
 */
object AccentResolver {
    /** Contraste minimal d'un élément d'interface (WCAG 1.4.11). */
    const val MIN_UI_CONTRAST = 3.0

    /** Contraste minimal d'un texte (WCAG 1.4.3). */
    const val MIN_TEXT_CONTRAST = 4.5

    private val Ink = Color(0xFF1A1918)
    private const val STEP = 0.005f

    /** Rapport de contraste WCAG 2.x entre deux couleurs opaques, de 1 à 21. */
    fun contrast(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    /**
     * Ajuste la luminosité (HSL) de [seed], teinte et saturation conservées, jusqu'à ce que
     * `contrast(résultat, background) >= 3.0`. La luminosité s'éloigne du fond : vers le noir sur
     * un fond clair, vers le blanc sur un fond sombre. [seed] est rendue telle quelle si elle passe déjà.
     */
    fun resolve(seed: Color, background: Color): Color {
        val opaque = seed.copy(alpha = 1f)
        if (contrast(opaque, background) >= MIN_UI_CONTRAST) return opaque
        val (h, s, l) = toHsl(opaque)
        val towardsLight = contrast(Color.White, background) > contrast(Color.Black, background)
        val direction = if (towardsLight) 1f else -1f
        var lightness = l
        while (true) {
            lightness = (lightness + direction * STEP).coerceIn(0f, 1f)
            val candidate = fromHsl(h, s, lightness)
            if (contrast(candidate, background) >= MIN_UI_CONTRAST) return candidate
            if (lightness <= 0f || lightness >= 1f) return candidate
        }
    }

    /**
     * Couleur du texte ou de l'icône posé sur [accent] : blanc ou encre `#1A1918`, le plus contrasté.
     * Quand aucun des deux n'atteint 4,5:1 (teintes moyennes, dont le vermillon clair), noir pur,
     * qui l'atteint toujours à cette luminosité.
     */
    fun onAccent(accent: Color): Color {
        val onWhite = contrast(Color.White, accent)
        val onInk = contrast(Ink, accent)
        val best = if (onWhite >= onInk) Color.White else Ink
        return if (max(onWhite, onInk) >= MIN_TEXT_CONTRAST) best else Color.Black
    }

    private fun toHsl(c: Color): Triple<Float, Float, Float> {
        val r = c.red
        val g = c.green
        val b = c.blue
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) / 2f
        val d = mx - mn
        if (d == 0f) return Triple(0f, 0f, l)
        val s = d / (1f - abs(2f * l - 1f))
        val h = when (mx) {
            r -> ((g - b) / d).mod(6f)
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } * 60f
        return Triple(h, s.coerceIn(0f, 1f), l)
    }

    private fun fromHsl(h: Float, s: Float, l: Float): Color {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f).mod(2f) - 1f))
        val m = l - c / 2f
        val (r, g, b) = when ((h / 60f).toInt().coerceIn(0, 5)) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color((r + m).coerceIn(0f, 1f), (g + m).coerceIn(0f, 1f), (b + m).coerceIn(0f, 1f))
    }
}
