package fr.synxio.player.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.synxio.player.core.util.PlaceholderPalette
import fr.synxio.player.playback.pulse.AudioPulse
import kotlinx.coroutines.isActive
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ShaderBrush
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.ui.theme.shaders.AGSL_MIN_SDK
import fr.synxio.player.ui.theme.shaders.SceneUniforms
import fr.synxio.player.ui.theme.shaders.ShaderMode
import fr.synxio.player.ui.theme.shaders.ShaderSupport
import fr.synxio.player.ui.theme.shaders.fillSceneUniforms
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import fr.synxio.player.ui.theme.shaders.LocalSceneUniforms
import fr.synxio.player.ui.theme.shaders.LocalShaderSupport
import fr.synxio.player.ui.theme.calm.CalmTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Verre et lumière : le langage visuel de Synxio « Lumen ».
 *
 * Trois ingrédients, toujours les mêmes :
 *  - une aurore en fond : la base du thème éclairée par trois halos aux couleurs de la
 *    pochette en cours, qui dérivent très lentement pendant l'écoute et s'immobilisent
 *    en pause ;
 *  - des surfaces de verre translucides (mini-lecteur, navigation, barres, panneaux)
 *    avec un reflet spéculaire en haut à gauche et un liseré de lumière ;
 *  - des pochettes de remplacement générées, jamais un carré gris.
 *
 * Pas de flou en temps réel derrière les surfaces : il coûterait de la batterie à chaque
 * image et brouillerait le texte. Le verre se lit grâce à l'aurore qu'il laisse voir. Le
 * seul flou est celui de la pochette du lecteur, calculé une fois sur une image de 64 px.
 */

/** Vrai quand le thème courant est sombre (fond peu lumineux). */
val isDarkSurface: Boolean
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background.luminance() < 0.4f

/**
 * Surface de verre : voile translucide teinté par le thème, reflet spéculaire dans le
 * coin haut-gauche, liseré lumineux qui s'estompe vers le bas.
 *
 * @param strength opacité (0 = presque invisible, 1 = dense)
 * @param tint couleur infusée dans le verre (pochette en cours pour le mini-lecteur)
 */
fun Modifier.glass(
    shape: Shape,
    strength: Float = 0.6f,
    border: Boolean = true,
    tint: Color? = null,
    refract: Boolean = false,
): Modifier = composed {
    // Pont Calme (temporaire, supprimé en 6.4) : aplat `surfaceRaised` et filet `hairline`.
    if (LocalCalmBridge.current) {
        val calm = CalmTheme.colors
        return@composed this
            .background(calm.surfaceRaised, shape)
            .then(if (border) Modifier.border(1.dp, calm.hairline, shape) else Modifier)
    }
    val scheme = MaterialTheme.colorScheme
    val dark = isDarkSurface
    val raw = if (dark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest
    val base = if (tint != null) lerpColor(raw, tint, if (dark) 0.22f else 0.10f) else raw
    val k = 0.6f + 0.4f * strength
    val top = base.copy(alpha = (if (dark) 0.62f else 0.78f) * k)
    val bottom = base.copy(alpha = (if (dark) 0.46f else 0.66f) * k)
    val fill = Brush.verticalGradient(listOf(top, bottom))
    val specular = Color.White.copy(alpha = if (dark) 0.07f else 0.45f)
    val edge = Brush.verticalGradient(
        if (dark) listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.04f))
        else listOf(Color.White.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.07f))
    )
    // Verre réfracté : le champ de l'aurore, déformé, dessiné sous le voile. Compose ne
    // sait pas échantillonner le fond ; l'aurore étant procédurale, on la redessine depuis
    // les mêmes uniformes. Invalidé par les ticks du pouls ; statique hors lecture.
    val support = LocalShaderSupport.current
    val uniforms = LocalSceneUniforms.current
    val pulse = LocalScenePulse.current
    val refractShader = remember(refract, support) { if (refract) support?.glass() else null }
    val refractBrush = remember(refractShader) { (refractShader as? android.graphics.Shader)?.let { ShaderBrush(it) } }
    val origin = remember { FloatArray(2) }
    val refractModifier = if (refractBrush != null && refractShader != null && Build.VERSION.SDK_INT >= AGSL_MIN_SDK) {
        Modifier
            .clip(shape)
            .onGloballyPositioned { val p = it.positionInRoot(); origin[0] = p.x; origin[1] = p.y }
            .drawBehind {
                // Lecture du pouls : le verre suit l'aurore en lecture, image par tick.
                pulse?.value
                GlassAgsl.apply(refractShader as android.graphics.RuntimeShader, uniforms, origin)
                drawRect(refractBrush, alpha = if (dark) 0.9f else 0.6f)
            }
    } else {
        Modifier
    }
    this
        .then(refractModifier)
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
        .then(if (border) Modifier.border(1.dp, edge, shape) else Modifier)
}

/**
 * Lueur colorée sous un élément (pochette, bouton lecture) : une ombre portée teintée,
 * comme si l'objet éclairait la scène. Désactivée avec les effets lumineux.
 *
 * Les ombres colorées existent depuis Android 9 ; avant, l'ombre reste neutre.
 */
fun Modifier.glowShadow(
    shape: Shape,
    color: Color,
    elevation: Dp = 28.dp,
): Modifier = composed {
    if (!LocalGlowEffects.current) {
        this.shadow(elevation / 3, shape, clip = false)
    } else {
        this.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = color.copy(alpha = 0.55f),
            spotColor = color,
        )
    }
}

/**
 * Fond de l'application : l'aurore Lumen.
 *
 * Trois halos aux couleurs de la pochette en cours (ou de l'accent sans pochette) sur
 * la base du thème. Les couleurs glissent en douceur d'un morceau à l'autre.
 *
 * [drifting] fait orbiter lentement les halos (un tour toutes les 40 s) : vrai pendant
 * la lecture. La phase est lue uniquement au dessin, donc aucune recomposition ; et
 * l'horloge d'images s'arrête d'elle-même quand l'app n'est plus visible.
 *
 * [pulse], quand il est fourni, module les halos (échelle, luminosité, scintillement,
 * éclair) ; il n'est lu que dans le dessin. Sans pouls, le rendu est celui de repos.
 */
@Composable
fun AmbientBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    drifting: Boolean = false,
    pulse: State<AudioPulse>? = null,
    uniforms: SceneUniforms? = null,
    shaders: ShaderSupport? = null,
) {
    // Pont Calme (temporaire, supprimé en 6.4) : plus d'aurore, un aplat `background`.
    if (LocalCalmBridge.current) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    val scheme = MaterialTheme.colorScheme
    val art = LocalArtworkColors.current
    val dark = isDarkSurface
    val reduce = LocalReduceMotion.current
    val glow = LocalGlowEffects.current
    val spec = tween<Color>(if (reduce) 0 else Motion.PALETTE, easing = Motion.Standard)

    val glowA by animateColorAsState(art.vibrant ?: art.seed ?: scheme.primary, spec, label = "glowA")
    val glowB by animateColorAsState(art.darkMuted ?: art.dominant ?: scheme.tertiary, spec, label = "glowB")
    val glowC by animateColorAsState(art.dominant ?: SynxioColors().favorite, spec, label = "glowC")
    val base = scheme.background
    val k = intensity * if (glow) 1f else 0.55f
    val alphaA = (if (dark) 0.36f else 0.22f) * k
    val alphaB = (if (dark) 0.28f else 0.15f) * k
    val alphaC = (if (dark) 0.16f else 0.10f) * k

    // Chemin de rendu : AGSL si le support le dit (API 33+, pas de drapeau), sinon Canvas.
    // Le shader est gardé à part : `ShaderBrush` n'expose pas le sien.
    val mode by (shaders?.mode ?: remember { MutableStateFlow(ShaderMode.CANVAS) }).collectAsStateWithLifecycle()
    val auroraShader = remember(mode, shaders) { if (mode == ShaderMode.AGSL) shaders?.aurora() else null }
    val auroraBrush = remember(auroraShader) { (auroraShader as? android.graphics.Shader)?.let { ShaderBrush(it) } }
    val local = uniforms ?: remember { SceneUniforms() }
    // Couleurs en tableaux pour `fillSceneUniforms`, recalculées quand la palette change.
    val colorsRgba = remember(glowA, glowB, glowC) {
        floatArrayOf(glowA.red, glowA.green, glowA.blue, 1f, glowB.red, glowB.green, glowB.blue, 1f, glowC.red, glowC.green, glowC.blue, 1f)
    }
    val alphas = remember(alphaA, alphaB, alphaC) { floatArrayOf(alphaA, alphaB, alphaC) }
    val baseRgba = remember(base) { floatArrayOf(base.red, base.green, base.blue, 1f) }
    val startNanos = remember { System.nanoTime() }

    val phase = remember { Animatable(0f) }
    val animate = drifting && glow && !reduce
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        while (isActive) {
            phase.animateTo(phase.value + 1f, tween(DRIFT_PERIOD_MS, easing = LinearEasing))
        }
    }

    // Lu et écrit dans la phase de dessin seulement : un tick du pouls invalide le
    // dessin, jamais la composition.
    val scene = remember { SceneHolder() }
    // Image de retour au repos : sans pouls, rien d'autre n'invaliderait le dessin.
    val settleFrame = remember { mutableIntStateOf(0) }
    LaunchedEffect(pulse == null) {
        if (pulse != null) return@LaunchedEffect
        scene.lastLoudNanos = 0L
        while (isActive && !scene.params.nearRest()) {
            withFrameNanos { settleFrame.intValue++ }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .drawBehind {
                // Lecture de l'image de repos : chaque image de retour invalide le dessin.
                settleFrame.intValue
                val current = pulse?.value
                val now = System.nanoTime()
                if (current != null) {
                    if (current.rms >= 0.02f) scene.lastLoudNanos = now
                    // Lissage calé sur le rythme du pouls (30 Hz), pas sur celui de l'écran.
                    if (current !== scene.lastPulse) {
                        val silentFor = if (scene.lastLoudNanos == 0L) 0L else (now - scene.lastLoudNanos) / 1_000_000
                        scene.params = mapScene(current, silentFor, scene.params)
                        scene.lastPulse = current
                    }
                } else {
                    scene.lastPulse = null
                    if (scene.params !== SceneParams.REST) {
                        scene.params = if (scene.params.nearRest()) {
                            SceneParams.REST
                        } else {
                            mapScene(AudioPulse.SILENT, 0L, scene.params)
                        }
                    }
                }
                val p = scene.params
                // Phase en tours : figée, elle accumule le retard pour que la dérive
                // reprenne là où elle s'était arrêtée, sans saut.
                val liveTurns = phase.value
                if (p.frozen) scene.offsetTurns += liveTurns - scene.lastLiveTurns
                scene.lastLiveTurns = liveTurns
                val t = ((((liveTurns - scene.offsetTurns) % 1f) + 1f) % 1f) * 2f * PI.toFloat()
                // Scintillement à 4 Hz ; la phase est prise sur les millisecondes modulo 250
                // pour rester dans la précision d'un Float.
                val shimmerPhase = ((now / 1_000_000L) % 250L) / 250f * 2f * PI.toFloat()
                val shimmer = 1f - 0.3f * p.shimmer * (0.5f + 0.5f * sin(shimmerPhase))
                // Une seule géométrie pour les deux chemins : les uniformes servent au shader
                // comme aux dégradés radiaux, et le verre réfracté les relit dans sa phase.
                val timeSeconds = ((now - startNanos) / 1_000_000L % 1_000_000L) / 1_000f
                fillSceneUniforms(local, size.width, size.height, t, p, colorsRgba, alphas, baseRgba, timeSeconds, shimmer)
                if (auroraBrush != null && auroraShader != null && Build.VERSION.SDK_INT >= AGSL_MIN_SDK) {
                    AgslUniforms.applyAurora(auroraShader as android.graphics.RuntimeShader, local)
                    drawRect(auroraBrush)
                } else {
                    drawRect(base)
                    for (i in 0 until 3) {
                        val c = Color(local.colors[4 * i], local.colors[4 * i + 1], local.colors[4 * i + 2], local.colors[4 * i + 3])
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(c, Color.Transparent),
                                center = Offset(local.centers[2 * i], local.centers[2 * i + 1]),
                                radius = local.radii[i],
                            )
                        )
                    }
                }
                if (p.flash > 0.01f) drawRect(Color.White.copy(alpha = 0.06f * p.flash))
            }
    )
}

/** Mémoire de la scène entre deux images : lissage, dernier pouls, chrono de silence, retard de phase. */
private class SceneHolder {
    var params: SceneParams = SceneParams.REST
    var lastPulse: AudioPulse? = null
    var lastLoudNanos: Long = 0L
    var offsetTurns: Float = 0f
    var lastLiveTurns: Float = 0f
}

/**
 * Pose les uniformes sur les shaders. Isolé pour ne référencer `RuntimeShader` qu'en
 * API 33+. `applyField` : le champ commun (aurore et verre) ; `applyAurora` ajoute ce que
 * seule l'aurore déclare. Un `setFloatUniform` sur un nom absent du shader lève une
 * exception : chaque fonction ne pose que les uniformes déclarés par sa source.
 */
@RequiresApi(AGSL_MIN_SDK)
internal object AgslUniforms {
    fun applyAurora(shader: android.graphics.RuntimeShader, u: SceneUniforms) {
        applyField(shader, u)
        shader.setFloatUniform("resolution", u.width, u.height)
        shader.setFloatUniform("grain", 0.015f)
    }

    fun applyField(shader: android.graphics.RuntimeShader, u: SceneUniforms) {
        shader.setFloatUniform("c0", u.centers[0], u.centers[1])
        shader.setFloatUniform("c1", u.centers[2], u.centers[3])
        shader.setFloatUniform("c2", u.centers[4], u.centers[5])
        shader.setFloatUniform("r0", u.radii[0])
        shader.setFloatUniform("r1", u.radii[1])
        shader.setFloatUniform("r2", u.radii[2])
        shader.setFloatUniform("col0", u.colors[0], u.colors[1], u.colors[2], u.colors[3])
        shader.setFloatUniform("col1", u.colors[4], u.colors[5], u.colors[6], u.colors[7])
        shader.setFloatUniform("col2", u.colors[8], u.colors[9], u.colors[10], u.colors[11])
        shader.setFloatUniform("base", u.base[0], u.base[1], u.base[2], u.base[3])
        shader.setFloatUniform("dispersion", 1f)
        shader.setFloatUniform("time", u.time)
    }
}

/** Uniformes du verre : le champ commun, plus la position de la surface et l'ondulation. */
@RequiresApi(AGSL_MIN_SDK)
private object GlassAgsl {
    fun apply(shader: android.graphics.RuntimeShader, u: SceneUniforms, origin: FloatArray) {
        AgslUniforms.applyField(shader, u)
        shader.setFloatUniform("origin", origin[0], origin[1])
        shader.setFloatUniform("wobble", 2f)
    }
}

/** Vrai quand les paramètres sont assez proches du repos pour s'y poser exactement. */
private fun SceneParams.nearRest(): Boolean =
    haloScale.all { abs(it - 1f) < 0.005f } &&
        abs(brightness - 0.85f) < 0.005f &&
        shimmer < 0.005f &&
        flash < 0.005f

/** Un tour complet de l'aurore : assez lent pour ne jamais attirer l'œil. */
private const val DRIFT_PERIOD_MS = 40_000

/**
 * Barres du haut transparentes sur le fond ambiant, qui deviennent verre (voile dense)
 * dès que le contenu défile dessous.
 */
@Composable
fun synxioTopBarColors(): TopAppBarColors {
    val scheme = MaterialTheme.colorScheme
    return TopAppBarDefaults.topAppBarColors(
        containerColor = Color.Transparent,
        scrolledContainerColor = scheme.surfaceContainer.copy(alpha = if (isDarkSurface) 0.90f else 0.94f),
    )
}

/**
 * Voile de lisibilité en bas d'une image (texte posé sur une pochette) : le haut de
 * l'image reste intact, le bas s'assombrit progressivement.
 */
fun Modifier.bottomScrim(color: Color = Color.Black, strength: Float = 0.7f): Modifier =
    drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(
                0.35f to Color.Transparent,
                1f to color.copy(alpha = strength),
            )
        )
    }

/**
 * Dégradé de remplacement pour une pochette absente, stable pour un même modèle :
 * un album sans image garde toujours les mêmes couleurs, et deux albums voisins se
 * distinguent au premier coup d'œil.
 */
fun placeholderBrush(seed: Any?, dark: Boolean): Brush {
    val (start, end) = PlaceholderPalette.pairFor(seed)
    val alpha = if (dark) 1f else 0.85f
    return Brush.linearGradient(listOf(Color(start).copy(alpha = alpha), Color(end).copy(alpha = alpha)))
}

/** Ombre portée douce sous les éléments flottants. */
val FloatingElevation: Dp = 10.dp
