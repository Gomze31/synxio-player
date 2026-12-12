package fr.synxio.player.ui.theme.calm

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Non statique : la valeur change à chaque image pendant le fondu d'accent, seuls les lecteurs recomposent.
private val LocalCalmColors = compositionLocalOf { CalmPalettes.Light }
private val LocalCalmType = staticCompositionLocalOf { CalmTypography.create() }
private val LocalReduceMotion = staticCompositionLocalOf { false }

/** Accès aux jetons Calme depuis n'importe quel composable : `CalmTheme.colors.ink`. */
object CalmTheme {
    val colors: CalmColors
        @Composable get() = LocalCalmColors.current
    val type: CalmTypography
        @Composable get() = LocalCalmType.current
    val reduceMotion: Boolean
        @Composable get() = LocalReduceMotion.current
}

/**
 * Thème Calme. [accentSeed] null : accent par défaut de la palette (vermillon) ; sinon la graine est
 * ramenée à un contraste >= 3:1 sur le fond ([AccentResolver.resolve]). Le changement d'accent est
 * fondu sur [CalmMotion.ACCENT_FADE], coupé si [reduceMotion]. Fournit aussi un `MaterialTheme`
 * dérivé pour les composants Material encore présents, et l'encre comme couleur de contenu par défaut.
 */
@Composable
fun CalmTheme(
    mode: CalmThemeMode,
    accentSeed: Color?,
    reduceMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = when (mode) {
        CalmThemeMode.LIGHT -> CalmPalettes.Light
        CalmThemeMode.DARK -> CalmPalettes.Dark
        CalmThemeMode.BLACK -> CalmPalettes.Black
        CalmThemeMode.SYSTEM -> if (isSystemInDarkTheme()) CalmPalettes.Dark else CalmPalettes.Light
    }
    val targetAccent = if (accentSeed == null) palette.accent else AccentResolver.resolve(accentSeed, palette.background)
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = if (reduceMotion) snap() else tween(CalmMotion.ACCENT_FADE, easing = CalmMotion.Fade),
        label = "calmAccent",
    )
    // onAccent vient de la cible : la couleur du texte ne bascule pas au milieu du fondu.
    val onAccent = remember(targetAccent) { AccentResolver.onAccent(targetAccent) }
    val colors = remember(palette, accent, onAccent) { palette.copy(accent = accent, onAccent = onAccent) }
    // Signature : le logo tant que l'accent est celui de Synxio, sinon dérivée de l'accent choisi.
    val signature = remember(accentSeed, targetAccent) {
        if (accentSeed == null) LumenSignature.Logo else LumenSignature.from(targetAccent)
    }
    val type = remember { CalmTypography.create() }
    val materialColors = remember(colors) { colors.toMaterial() }
    val materialType = remember(type) { type.toMaterial() }

    CompositionLocalProvider(
        LocalCalmColors provides colors,
        LocalCalmType provides type,
        LocalReduceMotion provides reduceMotion,
        LocalSignature provides signature,
        LocalContentColor provides colors.ink,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = materialType,
            content = content,
        )
    }
}

private fun CalmColors.toMaterial(): ColorScheme {
    val onDanger = AccentResolver.onAccent(danger)
    return if (isDark) {
        darkColorScheme(
            primary = accent, onPrimary = onAccent,
            secondary = accent, onSecondary = onAccent,
            background = background, onBackground = ink,
            surface = surface, onSurface = ink,
            surfaceVariant = surfaceSunken, onSurfaceVariant = inkMuted,
            outline = inkFaint, outlineVariant = hairline,
            error = danger, onError = onDanger,
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = onAccent,
            secondary = accent, onSecondary = onAccent,
            background = background, onBackground = ink,
            surface = surface, onSurface = ink,
            surfaceVariant = surfaceSunken, onSurfaceVariant = inkMuted,
            outline = inkFaint, outlineVariant = hairline,
            error = danger, onError = onDanger,
        )
    }.copy(
        surfaceContainerLowest = surfaceSunken,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceRaised,
        surfaceContainerHighest = surfaceRaised,
        surfaceBright = surfaceRaised,
        surfaceDim = surfaceSunken,
        surfaceTint = Color.Transparent,
        // Conteneurs : une touche d'accent sur la surface relevée, encre dessus. Sans eux, les
        // composants Material (puces, boutons tonaux, indicateurs) gardaient le violet par défaut.
        primaryContainer = lerp(surfaceRaised, accent, 0.18f),
        onPrimaryContainer = ink,
        secondaryContainer = lerp(surfaceRaised, accent, 0.12f),
        onSecondaryContainer = ink,
        tertiary = accent,
        onTertiary = onAccent,
        tertiaryContainer = lerp(surfaceRaised, accent, 0.18f),
        onTertiaryContainer = ink,
        errorContainer = lerp(surfaceRaised, danger, 0.18f),
        onErrorContainer = ink,
        inverseSurface = ink,
        inverseOnSurface = background,
        inversePrimary = accent,
    )
}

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
