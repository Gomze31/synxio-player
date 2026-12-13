package fr.synxio.player.ui.theme.calm

import android.os.Build
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/*
 * Onde (8.0) : les effets du style, en un seul endroit. Voir docs/DESIGN_ONDE.md.
 *
 * - l'environnement : la pochette en cours, agrandie et floutée, derrière l'Accueil et le Lecteur ;
 * - le verre : flou réel de ce qui défile sous les surfaces flottantes (Haze, Android 12+) ;
 * - l'onde : la progression ondule pendant la lecture et retombe à plat en pause ;
 * - le bouton lecture qui passe du « cookie » au cercle (formes Material 3 Expressive).
 *
 * Réglage « Effets visuels » ([LocalGlowEffects], clé historique glow_effects) coupé : ni flou ni
 * environnement d'image, surfaces tonales opaques. « Réduire les animations » : onde à plat, pas de dérive.
 */

/** Réglage « Effets visuels » : flou de verre et environnement de pochette. */
val LocalGlowEffects = staticCompositionLocalOf { true }

/** Ce que le verre floute : le contenu de la coquille. Null hors coquille (aperçus, tests unitaires). */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

/** Le flou réel exige `RenderEffect` (Android 12). Avant : surfaces opaques. */
val GlassBlurSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Marque le contenu que le verre floute (le contenu qui défile sous la navigation et le mini-lecteur). */
fun Modifier.glassSource(): Modifier = composed {
    val state = LocalHazeState.current
    if (state != null && LocalGlowEffects.current && GlassBlurSupported) Modifier.hazeSource(state) else Modifier
}

/**
 * Verre : flou réel du contenu dessous (28 dp), voile de la surface du thème teintée par [tint]
 * (la pochette pour le mini-lecteur), grain léger, liseré de lumière. [strength] 0..1 : plus fort =
 * voile plus transparent. Sans flou possible : surface tonale opaque. Jamais d'ombre colorée dessous.
 */
fun Modifier.glass(
    shape: Shape,
    tint: Color? = null,
    strength: Float = 1f,
    border: Boolean = true,
): Modifier = composed {
    val colors = CalmTheme.colors
    val scheme = MaterialTheme.colorScheme
    val state = LocalHazeState.current
    val dark = colors.isDark
    val base = scheme.surfaceContainer
    val tinted = if (tint != null) lerp(base, tint, if (dark) 0.22f else 0.10f) else base
    val blurring = state != null && LocalGlowEffects.current && GlassBlurSupported
    val veil = (if (dark) 0.70f else 0.76f) - 0.16f * strength.coerceIn(0f, 1f)
    val clipped = this.clip(shape)
    val filled = if (blurring) {
        val style = remember(tinted, veil) {
            HazeBlurStyle {
                blurRadius(28.dp)
                backgroundColor(tinted)
                colorEffects(listOf(HazeColorEffect.tint(tinted.copy(alpha = veil))))
                noiseFactor(0.05f)
            }
        }
        clipped.hazeBlur(HazeInput.Sources(state!!), style)
    } else {
        clipped.background(tinted)
    }
    if (border) filled.lightEdge(shape) else filled
}

/**
 * Liseré de lumière : 1 dp, vif en haut, qui s'éteint vers le bas, comme le bord d'une vitre.
 * [glass] le pose déjà ; pour les surfaces opaques qui flottent (feuilles). Effets coupés : filet.
 */
fun Modifier.lightEdge(shape: Shape): Modifier = composed {
    val colors = CalmTheme.colors
    if (!LocalGlowEffects.current) return@composed this.border(1.dp, colors.hairline, shape)
    val dark = colors.isDark
    val edge = remember(dark) {
        Brush.verticalGradient(
            if (dark) listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.03f))
            else listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.06f))
        )
    }
    this.border(1.dp, edge, shape)
}

/**
 * Bords fondus d'une liste qui défile (paroles, file) : le contenu s'efface sur [top] en haut et
 * [bottom] en bas au lieu d'être coupé net. Calque hors écran, masque en dégradé (DstIn).
 */
fun Modifier.fadeEdges(top: Dp = 32.dp, bottom: Dp = 56.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val h = size.height
        if (h <= 0f) return@drawWithContent
        val t = (top.toPx() / h).coerceIn(0f, 0.5f)
        val b = (bottom.toPx() / h).coerceIn(0f, 0.5f)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent,
                t to Color.Black,
                1f - b to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * Couleurs d'une tuile qui porte un nom (genre, humeur) : une teinte stable tirée du nom, passée
 * dans le même moteur que la palette ([OndeScheme]) pour garder le contraste du texte posé dessus.
 * Renvoie le conteneur et la couleur du texte.
 */
@Composable
fun rememberNamedTone(name: String): Pair<Color, Color> {
    val dark = CalmTheme.colors.isDark
    return remember(name, dark) {
        val hue = ((name.lowercase().hashCode() % 360) + 360) % 360
        val scheme = OndeScheme.of(Color.hsv(hue.toFloat(), 0.45f, 0.75f), dark) // graine douce : pas de vert fluo
        scheme.primaryContainer to scheme.onPrimaryContainer
    }
}

/** Saturation renforcée de l'image d'environnement : la pochette floutée garde ses couleurs. */
private val Saturated = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.5f) })

/**
 * Environnement : la pochette [artwork] agrandie, floutée et saturée, qui remplit la pièce ; dessous,
 * un champ de couleur tiré de la palette (seul visible sans pochette, sans flou ou effets coupés) ;
 * dessus, un voile de la scène de [veilTop] (haut) à [veilBottom] (bas) pour la lisibilité.
 * [drifting] : la pochette respire lentement (lecture en cours, animations permises).
 */
@Composable
fun Ambience(
    artwork: Any?,
    modifier: Modifier = Modifier,
    drifting: Boolean = false,
    veilTop: Float = 0.30f,
    veilBottom: Float = 1f,
) {
    val colors = CalmTheme.colors
    val scheme = MaterialTheme.colorScheme
    val effects = LocalGlowEffects.current
    val reduce = CalmTheme.reduceMotion
    val dark = colors.isDark
    Box(modifier.background(colors.background).clipToBounds()) {
        val warm = scheme.primaryContainer.copy(alpha = if (dark) 0.85f else 0.60f)
        val cool = scheme.tertiaryContainer.copy(alpha = if (dark) 0.70f else 0.50f)
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.radialGradient(listOf(warm, Color.Transparent), Offset(size.width * 0.15f, size.height * 0.08f), size.maxDimension * 0.85f))
            drawRect(Brush.radialGradient(listOf(cool, Color.Transparent), Offset(size.width * 0.95f, size.height * 0.55f), size.maxDimension * 0.70f))
        }
        if (effects && artwork != null && GlassBlurSupported) {
            val scale = breathing(drifting && !reduce)
            Crossfade(artwork, animationSpec = tween(if (reduce) 0 else 900), label = "ambience") { model ->
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = Saturated,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            alpha = if (dark) 0.80f else 0.55f
                        }
                        .blur(72.dp, BlurredEdgeTreatment.Rectangle),
                )
            }
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to colors.background.copy(alpha = veilTop),
                    0.55f to colors.background.copy(alpha = (veilTop + veilBottom) / 2f),
                    1f to colors.background.copy(alpha = veilBottom),
                )
            )
        )
    }
}

/** Échelle de la pochette d'environnement : 1,3 au repos, respiration lente jusqu'à 1,45 en lecture. */
@Composable
private fun breathing(active: Boolean): State<Float> {
    if (!active) return remember { mutableFloatStateOf(1.3f) }
    return rememberInfiniteTransition(label = "breathing").animateFloat(
        initialValue = 1.3f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathingScale",
    )
}

/**
 * Mouvement de l'onde : [amplitude] 0..1 (ressort : monte en lecture, retombe à plat en pause) et
 * [phase] en radians (défile pendant la lecture). Lus au dessin seulement : rien ne recompose.
 */
@Stable
class WaveMotion internal constructor(val amplitude: State<Float>, val phase: State<Float>)

@Composable
fun rememberWaveMotion(playing: Boolean): WaveMotion {
    val active = playing && !CalmTheme.reduceMotion
    val amplitude = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 90f),
        label = "waveAmplitude",
    )
    val phase = if (active) {
        rememberInfiniteTransition(label = "wave").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1_600, easing = LinearEasing)),
            label = "wavePhase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    return remember(amplitude, phase) { WaveMotion(amplitude, phase) }
}

/**
 * Dessine l'onde de [from] à [to] (px) autour de [centerY] : sinusoïde d'amplitude [amplitude] px et de
 * longueur d'onde [wavelength] px, décalée de [phase]. Amplitude nulle : trait droit.
 */
fun DrawScope.drawWave(
    from: Float,
    to: Float,
    centerY: Float,
    amplitude: Float,
    wavelength: Float,
    phase: Float,
    color: Color,
    strokeWidth: Float,
) {
    if (to - from < 0.5f) return
    if (amplitude < 0.05f) {
        drawLine(color, Offset(from, centerY), Offset(to, centerY), strokeWidth, StrokeCap.Round)
        return
    }
    val k = (2 * PI / wavelength).toFloat()
    val path = Path()
    var x = from
    path.moveTo(x, centerY + amplitude * sin(x * k - phase))
    while (x < to) {
        x = min(x + 2f, to)
        path.lineTo(x, centerY + amplitude * sin(x * k - phase))
    }
    drawPath(path, color, style = Stroke(strokeWidth, cap = StrokeCap.Round))
}

// Bouton lecture : « cookie » à neuf lobes à l'arrêt, cercle en lecture (même nombre de sommets).
private val Cookie = RoundedPolygon.star(
    numVerticesPerRadius = 9,
    innerRadius = 0.84f,
    rounding = CornerRounding(0.32f),
    innerRounding = CornerRounding(0.32f),
).normalized()
private val Round = RoundedPolygon.circle(numVertices = 18).normalized()
internal val PlayMorph = Morph(Cookie, Round)

/** Forme intermédiaire d'un [Morph] à [progress] (0 : départ, 1 : arrivée), tournée de [rotation] degrés. */
class MorphShape(private val morph: Morph, private val progress: Float, private val rotation: Float = 0f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = morph.toPath(progress).asComposePath()
        val m = Matrix()
        m.translate(size.width / 2f, size.height / 2f)
        m.rotateZ(rotation)
        m.translate(-size.width / 2f, -size.height / 2f)
        m.scale(size.width, size.height)
        path.transform(m)
        return Outline.Generic(path)
    }
}
