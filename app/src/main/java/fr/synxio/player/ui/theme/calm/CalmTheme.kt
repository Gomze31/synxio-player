package fr.synxio.player.ui.theme.calm

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

// Non statique : la valeur change à chaque image pendant le fondu d'accent, seuls les lecteurs recomposent.
private val LocalCalmColors = compositionLocalOf { CalmPalettes.Light }
private val LocalCalmType = staticCompositionLocalOf { CalmTypography.create() }
private val LocalReduceMotion = staticCompositionLocalOf { false }

/** Accès aux jetons (Onde, nom historique Calme) depuis n'importe quel composable : `CalmTheme.colors.ink`. */
object CalmTheme {
    val colors: CalmColors
        @Composable get() = LocalCalmColors.current
    val type: CalmTypography
        @Composable get() = LocalCalmType.current
    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current
}

/** Graine Synxio sans pochette ni teinte choisie : le cyan du logo. */
val OndeSeed = Fluid.Cyan

/**
 * Thème Flux. Les accents Material 3 sont générés depuis [accentSeed] (couleur de la pochette,
 * de Material You ou teinte fixe ; null : [OndeSeed]) par MaterialKolor, style « Vibrant », puis
 * fondue sur [CalmMotion.SCHEME_FADE] quand la graine change (coupé si [reduceMotion]). Les jetons
 * Calme ([CalmColors]) en sont dérivés, pour les écrans qui les lisent encore. Noir AMOLED : surfaces noires.
 */
@Composable
fun CalmTheme(
    mode: CalmThemeMode,
    accentSeed: Color?,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        CalmThemeMode.LIGHT -> false
        CalmThemeMode.DARK, CalmThemeMode.BLACK -> true
        CalmThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val amoled = mode == CalmThemeMode.BLACK
    val seed = accentSeed ?: OndeSeed
    val season = LocalSeason.current
    val skin = season?.occasion?.skin
    val target = remember(seed, dark, amoled, skin) {
        val standard = OndeScheme.of(seed, dark, amoled)
        skin?.apply(standard, seed, dark, amoled) ?: standard
    }
    val scheme = animateScheme(target, reduceMotion)
    val colors = remember(scheme, dark) { scheme.toCalm(dark) }
    val type = remember { CalmTypography.create() }
    val materialType = remember(type) { type.toMaterial() }

    CompositionLocalProvider(
        LocalCalmColors provides colors,
        LocalCalmType provides type,
        LocalReduceMotion provides reduceMotion,
        LocalContentColor provides colors.ink,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = materialType,
            shapes = skin?.shapes ?: OndeShapes,
            content = content,
        )
    }
}

/** Génération de la palette Onde, fonction pure (testée). */
object OndeScheme {
    fun of(seed: Color, dark: Boolean, amoled: Boolean = false): ColorScheme {
        val dynamic = dynamicColorScheme(seedColor = seed, isDark = dark, isAmoled = amoled, style = PaletteStyle.Vibrant)
        val base = when {
            amoled -> CalmPalettes.Black
            dark -> CalmPalettes.Dark
            else -> CalmPalettes.Light
        }
        // La pochette pilote les commandes. Les surfaces gardent la teinte encre de Synxio.
        return dynamic.copy(
            primary = if (seed == OndeSeed) base.accent else dynamic.primary,
            onPrimary = if (seed == OndeSeed) base.onAccent else dynamic.onPrimary,
            surface = base.background, background = base.background,
            onSurface = base.ink, onBackground = base.ink, onSurfaceVariant = base.inkMuted,
            surfaceContainerLowest = base.surfaceSunken, surfaceContainerLow = base.background,
            surfaceContainer = base.surface, surfaceContainerHigh = base.surfaceRaised,
            surfaceContainerHighest = lerp(base.surfaceRaised, base.ink, 0.06f),
            outline = base.inkFaint, outlineVariant = base.hairline,
            secondaryContainer = if (dark) Color(0xFF30284D) else Color(0xFFE9E0FF),
            onSecondaryContainer = if (dark) Color(0xFFEDE5FF) else Color(0xFF382060),
        )
    }
}

/** Formes partagées Aurora. */
val OndeShapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.xsmall),
    small = RoundedCornerShape(Radii.small),
    medium = RoundedCornerShape(Radii.medium),
    large = RoundedCornerShape(Radii.large),
    extraLarge = RoundedCornerShape(Radii.xlarge),
)

/** Fondu d'une palette à l'autre : une seule animation de 0 à 1, toutes les couleurs interpolées. */
@Composable
private fun animateScheme(target: ColorScheme, reduceMotion: Boolean): ColorScheme {
    var from by remember { mutableStateOf(target) }
    var to by remember { mutableStateOf(target) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target, reduceMotion) {
        if (target == to) return@LaunchedEffect
        from = lerpScheme(from, to, progress.value)
        to = target
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(CalmMotion.SCHEME_FADE, easing = CalmMotion.Spatial))
        }
    }
    val t = progress.value
    return if (t >= 1f) to else lerpScheme(from, to, t)
}

internal fun lerpScheme(a: ColorScheme, b: ColorScheme, t: Float): ColorScheme {
    if (t <= 0f) return a
    if (t >= 1f) return b
    fun l(x: Color, y: Color) = lerp(x, y, t)
    return b.copy(
        primary = l(a.primary, b.primary), onPrimary = l(a.onPrimary, b.onPrimary),
        primaryContainer = l(a.primaryContainer, b.primaryContainer),
        onPrimaryContainer = l(a.onPrimaryContainer, b.onPrimaryContainer),
        inversePrimary = l(a.inversePrimary, b.inversePrimary),
        secondary = l(a.secondary, b.secondary), onSecondary = l(a.onSecondary, b.onSecondary),
        secondaryContainer = l(a.secondaryContainer, b.secondaryContainer),
        onSecondaryContainer = l(a.onSecondaryContainer, b.onSecondaryContainer),
        tertiary = l(a.tertiary, b.tertiary), onTertiary = l(a.onTertiary, b.onTertiary),
        tertiaryContainer = l(a.tertiaryContainer, b.tertiaryContainer),
        onTertiaryContainer = l(a.onTertiaryContainer, b.onTertiaryContainer),
        background = l(a.background, b.background), onBackground = l(a.onBackground, b.onBackground),
        surface = l(a.surface, b.surface), onSurface = l(a.onSurface, b.onSurface),
        surfaceVariant = l(a.surfaceVariant, b.surfaceVariant),
        onSurfaceVariant = l(a.onSurfaceVariant, b.onSurfaceVariant),
        surfaceTint = l(a.surfaceTint, b.surfaceTint),
        inverseSurface = l(a.inverseSurface, b.inverseSurface),
        inverseOnSurface = l(a.inverseOnSurface, b.inverseOnSurface),
        outline = l(a.outline, b.outline), outlineVariant = l(a.outlineVariant, b.outlineVariant),
        surfaceBright = l(a.surfaceBright, b.surfaceBright), surfaceDim = l(a.surfaceDim, b.surfaceDim),
        surfaceContainer = l(a.surfaceContainer, b.surfaceContainer),
        surfaceContainerHigh = l(a.surfaceContainerHigh, b.surfaceContainerHigh),
        surfaceContainerHighest = l(a.surfaceContainerHighest, b.surfaceContainerHighest),
        surfaceContainerLow = l(a.surfaceContainerLow, b.surfaceContainerLow),
        surfaceContainerLowest = l(a.surfaceContainerLowest, b.surfaceContainerLowest),
    )
}

/** Jetons Calme lus dans la palette Material : la scène, les surfaces tonales, l'encre et l'accent. */
internal fun ColorScheme.toCalm(dark: Boolean): CalmColors = CalmColors(
    background = surface,
    surface = surfaceContainer,
    surfaceRaised = surfaceContainerHigh,
    surfaceSunken = surfaceContainerLowest,
    ink = onSurface,
    inkMuted = onSurfaceVariant,
    inkFaint = outline,
    hairline = outlineVariant,
    danger = error,
    accent = primary,
    onAccent = onPrimary,
    isDark = dark,
)

private fun CalmTypography.toMaterial(): Typography = Typography(
    displayLarge = display,
    headlineLarge = display,
    headlineMedium = headline,
    headlineSmall = title,
    titleLarge = title,
    titleMedium = bodyStrong,
    titleSmall = label,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = label,
    labelSmall = caption,
)
