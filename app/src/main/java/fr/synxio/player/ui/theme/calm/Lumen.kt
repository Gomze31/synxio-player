package fr.synxio.player.ui.theme.calm

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Lumen 2 : la lumière de Synxio, posée sur la structure de la 7.0.
 *
 * Trois ingrédients, toujours les mêmes, toujours d'ici (jamais redessinés dans un écran) :
 *  - l'aurore ([Aurora]) : trois halos aux couleurs de la pochette, derrière l'en-tête de l'Accueil
 *    et derrière le lecteur seulement ;
 *  - le verre ([glass]) : voile translucide, reflet en haut à gauche, liseré de lumière, sur les
 *    surfaces flottantes (mini-lecteur, navigation, feuilles, cartes de l'Accueil) ;
 *  - la signature ([LumenSignature]) : le dégradé braise → magenta du logo, ou dérivé de la pochette,
 *    réservé aux gestes importants (lecture, progression, onglet actif, action principale).
 *
 * Aucun flou en temps réel : le verre se lit grâce à la scène qu'il laisse voir.
 * « Effets lumineux » coupé ([LocalGlowEffects]) : plus d'aurore ni de lueur, le verre devient opaque.
 */

/** Réglage « Effets lumineux » : vrai par défaut. */
val LocalGlowEffects = staticCompositionLocalOf { true }

/** Dégradé signature courant, fourni par [CalmTheme]. */
internal val LocalSignature = staticCompositionLocalOf { LumenSignature.Logo }

/**
 * Le dégradé signature et la couleur du texte ou de l'icône posé dessus ([onColor], contraste
 * >= 4,5:1 sur chaque arrêt).
 */
@Immutable
data class LumenSignature(val stops: List<Color>, val onColor: Color) {
    /** Dégradé diagonal, de haut-gauche à bas-droite. */
    fun brush(): Brush = Brush.linearGradient(stops)

    /** Dégradé horizontal (barres de progression). */
    fun horizontal(): Brush = Brush.horizontalGradient(stops)

    /** Couleur moyenne, pour les lueurs et les éléments trop petits pour un dégradé. */
    val center: Color get() = stops[stops.size / 2]

    companion object {
        /** Encre posée sur la signature : passe sur les cinq arrêts du logo. */
        private val SignatureInk = Color(0xFF15111A)

        /** Le logo : braise → magenta. */
        val Logo = LumenSignature(
            stops = listOf(
                Color(0xFFFFB05C), Color(0xFFFF8A4C), Color(0xFFFF6A5E), Color(0xFFFF5873), Color(0xFFFF4F8B),
            ),
            onColor = SignatureInk,
        )

        /**
         * Signature dérivée d'un accent (pochette, Material You, teinte fixe) : la même teinte, plus
         * chaude et plus claire d'un côté, plus rosée de l'autre. [onColor] : blanc ou encre, celui
         * dont le plus mauvais contraste sur les arrêts est le meilleur.
         */
        fun from(accent: Color): LumenSignature {
            val warm = lerp(accent, Color(0xFFFFB05C), 0.35f)
            val cool = lerp(accent, Color(0xFFFF4F8B), 0.30f)
            val stops = listOf(warm, accent, cool)
            fun worst(c: Color) = stops.minOf { AccentResolver.contrast(c, it) }
            val on = listOf(Color.White, SignatureInk).maxBy(::worst)
            return LumenSignature(stops, on)
        }
    }
}

/**
 * Surface de verre : voile translucide teinté par le thème (et par [tint], la pochette pour le
 * mini-lecteur), reflet spéculaire en haut à gauche, liseré lumineux qui s'estompe vers le bas.
 * Effets lumineux coupés : surface opaque légèrement teintée, liseré simple.
 */
fun Modifier.glass(
    shape: Shape,
    tint: Color? = null,
    strength: Float = 0.6f,
    border: Boolean = true,
): Modifier = composed {
    val colors = CalmTheme.colors
    val glow = LocalGlowEffects.current
    val dark = colors.isDark
    val raw = colors.surfaceRaised
    val base = if (tint != null) lerp(raw, tint, if (dark) 0.24f else 0.10f) else raw
    if (!glow) {
        return@composed this
            .background(base, shape)
            .then(if (border) Modifier.border(1.dp, colors.hairline, shape) else Modifier)
    }
    val k = 0.6f + 0.4f * strength
    val fill = remember(base, k, dark) {
        Brush.verticalGradient(
            listOf(
                base.copy(alpha = (if (dark) 0.70f else 0.82f) * k + (1 - k) * 0.5f),
                base.copy(alpha = (if (dark) 0.54f else 0.70f) * k + (1 - k) * 0.4f),
            )
        )
    }
    val specular = Color.White.copy(alpha = if (dark) 0.08f else 0.50f)
    this
        .background(fill, shape)
        .drawBehind {
            // Reflet : une tache de lumière douce, comme une fenêtre sur une vitre.
            drawRect(
                Brush.radialGradient(
                    colors = listOf(specular, Color.Transparent),
                    center = Offset(size.width * 0.18f, 0f),
                    radius = size.maxDimension * 0.55f,
                )
            )
        }
        .then(if (border) Modifier.lightEdge(shape) else Modifier)
}

/**
 * Liseré de lumière : 1 dp, vif en haut, qui s'éteint vers le bas, comme le bord d'une vitre.
 * Pour les surfaces opaques qui flottent (feuilles) ; [glass] le pose déjà. Effets coupés : filet.
 */
fun Modifier.lightEdge(shape: Shape): Modifier = composed {
    val colors = CalmTheme.colors
    if (!LocalGlowEffects.current) return@composed this.border(1.dp, colors.hairline, shape)
    val dark = colors.isDark
    val edge = remember(dark) {
        Brush.verticalGradient(
            if (dark) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
            else listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.08f))
        )
    }
    this.border(1.dp, edge, shape)
}

/**
 * Lueur colorée sous un élément (pochette, bouton lecture) : une ombre portée teintée, comme si
 * l'objet éclairait la scène. Effets lumineux coupés : ombre neutre légère. Jamais sous du verre :
 * l'ombre se verrait à travers le voile translucide.
 */
fun Modifier.glow(shape: Shape, color: Color, elevation: Dp = 24.dp): Modifier = composed {
    if (!LocalGlowEffects.current) {
        this.shadow(elevation / 4, shape, clip = false)
    } else {
        this.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = color.copy(alpha = 0.5f),
            spotColor = color,
        )
    }
}

/**
 * Halo : une tache de lumière [color] qui déborde de l'élément ([spread] fois sa taille), dessinée
 * derrière lui. Sert au projecteur de la pochette du lecteur. Rien quand les effets sont coupés.
 */
fun Modifier.halo(color: Color, spread: Float = 0.9f, alpha: Float = 0.55f): Modifier = composed {
    if (!LocalGlowEffects.current) return@composed this
    this.drawBehind {
        val radius = size.maxDimension * spread
        drawCircle(
            Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
    }
}

/** Durée d'un tour complet de la dérive de l'aurore. */
private const val DRIFT_PERIOD_MS = 40_000

/**
 * L'aurore Lumen : la scène éclairée par trois halos aux couleurs de la pochette en cours
 * ([LocalArtworkPalette]), ou de l'accent sans pochette. Les couleurs glissent d'un morceau à l'autre
 * en 900 ms. [drifting] (lecture en cours) fait orbiter les halos, un tour en 40 s ; la phase n'est
 * lue qu'au dessin, sans recomposition. Figée en pause, avec « Réduire les animations » ou les
 * effets coupés. Effets coupés : la scène seule, une touche de la teinte dominante.
 *
 * [intensity] module la force des halos (1 = lecteur, moins pour un en-tête). [base] remplace la
 * scène comme fond (le lecteur y mêle déjà la teinte de la pochette). [veil] : fraction de la hauteur
 * à partir de laquelle l'aurore s'efface dans la scène (l'en-tête de l'Accueil), nul pour aucun voile.
 */
@Composable
fun Aurora(
    modifier: Modifier = Modifier,
    drifting: Boolean = false,
    intensity: Float = 1f,
    base: Color? = null,
    veil: Float? = null,
) {
    val colors = CalmTheme.colors
    val art = LocalArtworkPalette.current
    val glow = LocalGlowEffects.current
    val reduce = CalmTheme.reduceMotion
    val signature = LocalSignature.current
    val dark = colors.isDark

    val spec = if (reduce) snap() else tween<Color>(900, easing = CalmMotion.Spatial)
    val a by animateColorAsState(art.seed ?: colors.accent, spec, label = "auroraA")
    val b by animateColorAsState(art.dominant ?: signature.stops.first(), spec, label = "auroraB")
    val c by animateColorAsState(
        art.seed?.let { lerp(it, Color(0xFFFF4F8B), 0.45f) } ?: signature.stops.last(), spec, label = "auroraC",
    )
    val ground = base ?: colors.background
    val k = intensity
    val alphaA = (if (dark) 0.42f else 0.26f) * k
    val alphaB = (if (dark) 0.34f else 0.20f) * k
    val alphaC = (if (dark) 0.24f else 0.16f) * k

    val phase = remember { Animatable(0f) }
    val animate = drifting && glow && !reduce
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        while (isActive) {
            phase.animateTo(phase.value + 1f, tween(DRIFT_PERIOD_MS, easing = LinearEasing))
        }
    }

    Box(
        modifier.drawBehind {
            drawRect(ground)
            if (!glow) {
                if (base == null) drawRect(lerp(ground, b, if (dark) 0.10f else 0.06f).copy(alpha = 1f))
                return@drawBehind
            }
            val t = (phase.value % 1f) * 2f * PI.toFloat()
            val w = size.width
            val h = size.height
            val r = max(w, h)
            val m = min(w, h)
            // Trois halos sur des orbites décalées : jamais alignés, jamais au même rythme.
            val centers = listOf(
                Offset(w * (0.22f + 0.10f * cos(t)), h * (0.18f + 0.06f * sin(t))),
                Offset(w * (0.86f + 0.08f * cos(t + 2.1f)), h * (0.36f + 0.08f * sin(t + 2.1f))),
                Offset(w * (0.42f + 0.12f * cos(t * 2f + 4.2f)), h * (0.70f + 0.06f * sin(t * 2f + 4.2f))),
            )
            val radii = listOf(r * 0.62f, r * 0.55f, m * 0.95f)
            val halos = listOf(a.copy(alpha = alphaA), b.copy(alpha = alphaB), c.copy(alpha = alphaC))
            for (i in 0 until 3) {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(halos[i], halos[i].copy(alpha = halos[i].alpha * 0.4f), Color.Transparent),
                        center = centers[i],
                        radius = radii[i],
                    )
                )
            }
            if (veil != null) {
                drawRect(Brush.verticalGradient(veil to Color.Transparent, 1f to colors.background))
            }
        }
    )
}

/** Accès aux effets Lumen depuis un composable : `Lumen.signature.brush()`. */
object Lumen {
    val signature: LumenSignature
        @Composable get() = LocalSignature.current
    val glowEffects: Boolean
        @Composable get() = LocalGlowEffects.current

    /**
     * Pinceau de texte au dégradé signature, pour un grand titre de marque ou la ligne chantée :
     * seulement en sombre (les arrêts clairs tombent sous 3:1 sur le papier) et effets allumés.
     * Nul sinon : le texte garde sa couleur. Passer alors `color = Color.Unspecified` à `Text`,
     * sinon la couleur remplace le pinceau.
     */
    val textBrush: Brush?
        @Composable get() = if (CalmTheme.colors.isDark && LocalGlowEffects.current) LocalSignature.current.horizontal() else null
}

/**
 * Étincelles : six points qui jaillissent du centre quand [burst] passe à vrai (un cœur qu'on
 * allume), aux couleurs de la signature, en 520 ms. Rien avec « Réduire les animations » ou les
 * effets coupés. À poser par-dessus l'icône, même taille.
 */
@Composable
fun Sparks(burst: Boolean, modifier: Modifier = Modifier) {
    val reduce = CalmTheme.reduceMotion
    val glow = LocalGlowEffects.current
    val signature = LocalSignature.current
    val progress = remember { Animatable(1f) }
    val previous = remember { androidx.compose.runtime.mutableStateOf(burst) }
    LaunchedEffect(burst) {
        val lit = burst && !previous.value
        previous.value = burst
        if (lit && !reduce && glow) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(520, easing = CalmMotion.Spatial))
        }
    }
    Box(
        modifier.drawBehind {
            val p = progress.value
            if (p >= 1f) return@drawBehind
            val reach = size.minDimension * (0.35f + 0.55f * p)
            val dot = size.minDimension * 0.07f * (1f - p)
            for (i in 0 until 6) {
                val a = (i / 6f) * 2f * PI.toFloat() - PI.toFloat() / 2f
                drawCircle(
                    color = signature.stops[i % signature.stops.size].copy(alpha = 1f - p),
                    radius = dot,
                    center = Offset(center.x + cos(a) * reach, center.y + sin(a) * reach),
                )
            }
        }
    )
}
