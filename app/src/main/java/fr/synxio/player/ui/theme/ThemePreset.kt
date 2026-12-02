package fr.synxio.player.ui.theme

import androidx.annotation.StringRes
import fr.synxio.player.R
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Un thème complet, pas seulement une couleur d'accent.
 *
 * Ce qui distingue vraiment deux lecteurs de musique, c'est la **tonalité de base** et
 * l'écart entre les surfaces : un thème « noir plat » façon BlackPlayer n'est pas un
 * thème sombre avec un accent différent, c'est un traitement de surfaces différent.
 *
 * @param accentDark accent utilisé sur fond sombre (plus clair pour rester lisible)
 * @param accentLight accent utilisé sur fond clair (plus saturé/foncé)
 * @param baseDark tonalité de fond en mode sombre
 * @param flat surfaces quasi indifférenciées : look minimal, sans empilement de cartes
 * @param baseLight tonalité de fond en mode clair (papier chaud, blanc pur…)
 */
enum class ThemePreset(
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    val accentDark: Color,
    val accentLight: Color,
    val baseDark: Color,
    val flat: Boolean = false,
    val baseLight: Color = Color(0xFFFBF8FF),
) {
    SYNXIO(
        labelRes = R.string.enum_themepreset_synxio,
        descriptionRes = R.string.enum_themepreset_synxio_desc,
        accentDark = Color(0xFFFF8A4C),
        accentLight = Color(0xFFC2410C),
        baseDark = Color(0xFF0C0A10),
        baseLight = Color(0xFFFAF6F1),
    ),
    NOIR(
        labelRes = R.string.enum_themepreset_noir,
        descriptionRes = R.string.enum_themepreset_noir_desc,
        accentDark = Color(0xFFF2F2F5),
        accentLight = Color(0xFF1A1A1A),
        baseDark = Color(0xFF000000),
        flat = true,
    ),
    CARBONE(
        labelRes = R.string.enum_themepreset_carbone,
        descriptionRes = R.string.enum_themepreset_carbone_desc,
        accentDark = Color(0xFFFFB74D),
        accentLight = Color(0xFFB25E00),
        baseDark = Color(0xFF121212),
        flat = true,
    ),
    NUIT(
        labelRes = R.string.enum_themepreset_nuit,
        descriptionRes = R.string.enum_themepreset_nuit_desc,
        accentDark = Color(0xFF5CE1E6),
        accentLight = Color(0xFF00707A),
        baseDark = Color(0xFF080D14),
    ),
    BRAISE(
        labelRes = R.string.enum_themepreset_braise,
        descriptionRes = R.string.enum_themepreset_braise_desc,
        accentDark = Color(0xFFFF7043),
        accentLight = Color(0xFFC1391A),
        baseDark = Color(0xFF0E0A09),
    ),
    FORET(
        labelRes = R.string.enum_themepreset_foret,
        descriptionRes = R.string.enum_themepreset_foret_desc,
        accentDark = Color(0xFF6FE39B),
        accentLight = Color(0xFF00713C),
        baseDark = Color(0xFF08110C),
    ),
    ROSE(
        labelRes = R.string.enum_themepreset_rose,
        descriptionRes = R.string.enum_themepreset_rose_desc,
        accentDark = Color(0xFFFF6BB8),
        accentLight = Color(0xFFB4275F),
        baseDark = Color(0xFF140A10),
    ),
    OR(
        labelRes = R.string.enum_themepreset_or,
        descriptionRes = R.string.enum_themepreset_or_desc,
        accentDark = Color(0xFFE3C46B),
        accentLight = Color(0xFF7A5C00),
        baseDark = Color(0xFF0F0D08),
    ),
    IRIS(
        labelRes = R.string.enum_themepreset_iris,
        descriptionRes = R.string.enum_themepreset_iris_desc,
        accentDark = Color(0xFF9B6BFF),
        accentLight = Color(0xFF6A3CD1),
        baseDark = Color(0xFF0B0B0F),
    );

    /**
     * Construit le schéma Material correspondant.
     *
     * Les surfaces sont dérivées de [baseDark] par éclaircissements successifs. En mode
     * [flat] le pas est minuscule : les cartes ne « flottent » plus, ce qui donne le
     * rendu épuré recherché.
     */
    fun scheme(dark: Boolean, amoled: Boolean): ColorScheme =
        if (dark) darkScheme(amoled) else lightScheme()

    private fun darkScheme(amoled: Boolean): ColorScheme {
        val base = if (amoled) Color.Black else baseDark
        val step = if (flat) 0.025f else 0.055f
        fun surface(level: Int) = lerpColor(base, Color.White, step * level)

        // Accent et contour garantis lisibles sur le fond : WCAG 4,5:1 pour l'accent
        // (texte), 3:1 pour le contour des champs et cartes (élément d'interface).
        val accent = accentDark.ensureContrast(base, 4.5f)
        val onAccent = accent.contrastingOn()

        return darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = lerpColor(base, accentDark, 0.28f),
            onPrimaryContainer = Color.White,
            secondary = accentDark.shift(-0.18f),
            onSecondary = onAccent,
            secondaryContainer = lerpColor(base, accentDark, 0.18f),
            onSecondaryContainer = Color.White,
            tertiary = accentDark.shift(0.25f),
            onTertiary = onAccent,
            background = base,
            onBackground = Color(0xFFE8E6EE),
            surface = base,
            onSurface = Color(0xFFE8E6EE),
            surfaceVariant = surface(3),
            onSurfaceVariant = Color(0xFFB4B1BE),
            surfaceContainerLowest = lerpColor(base, Color.Black, 0.4f),
            surfaceContainerLow = surface(1),
            surfaceContainer = surface(2),
            surfaceContainerHigh = surface(3),
            surfaceContainerHighest = surface(4),
            surfaceTint = accent,
            outline = surface(7).ensureContrast(base, 3f),
            outlineVariant = surface(4),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
        )
    }

    private fun lightScheme(): ColorScheme {
        val base = if (flat) Color(0xFFFFFFFF) else baseLight
        val step = if (flat) 0.018f else 0.035f
        fun surface(level: Int) = lerpColor(base, Color.Black, step * level)
        val accent = accentLight.ensureContrast(base, 4.5f)

        return lightColorScheme(
            primary = accent,
            onPrimary = accent.contrastingOn(),
            primaryContainer = lerpColor(base, accentLight, 0.16f),
            onPrimaryContainer = lerpColor(accentLight, Color.Black, 0.45f),
            secondary = accentLight.shift(0.15f),
            onSecondary = Color.White,
            secondaryContainer = lerpColor(base, accentLight, 0.1f),
            onSecondaryContainer = lerpColor(accentLight, Color.Black, 0.45f),
            tertiary = accentLight.shift(-0.15f),
            onTertiary = Color.White,
            background = base,
            onBackground = Color(0xFF1B1B21),
            surface = base,
            onSurface = Color(0xFF1B1B21),
            surfaceVariant = surface(3),
            onSurfaceVariant = Color(0xFF4A4650),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = surface(1),
            surfaceContainer = surface(2),
            surfaceContainerHigh = surface(3),
            surfaceContainerHighest = surface(4),
            surfaceTint = accent,
            outline = surface(10).ensureContrast(base, 3f),
            outlineVariant = surface(5),
        )
    }

    companion object {
        fun fromName(name: String?): ThemePreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYNXIO

        /** Schéma dérivé d'une couleur libre choisie par l'utilisateur, combiné avec le preset actuel. */
        fun customScheme(accent: Color, preset: ThemePreset, dark: Boolean, amoled: Boolean): ColorScheme {
            val base = preset.darkScheme(amoled)
            return if (dark) {
                val primary = accent.shift(0.1f).ensureContrast(base.surface, 4.5f)
                base.copy(
                    primary = primary,
                    onPrimary = primary.contrastingOn(),
                    secondary = accent.shift(-0.15f),
                    tertiary = accent.shift(0.3f),
                    surfaceTint = accent,
                )
            } else {
                val light = preset.lightScheme()
                val primary = accent.shift(-0.2f).ensureContrast(light.surface, 4.5f)
                light.copy(
                    primary = primary,
                    onPrimary = primary.contrastingOn(),
                    secondary = accent,
                    tertiary = accent.shift(-0.35f),
                    surfaceTint = accent,
                )
            }
        }
    }
}

/** Convertit `#RRGGBB` en [Color]. Retourne `null` si la chaîne est invalide. */
fun String.toColorOrNull(): Color? = runCatching {
    Color(android.graphics.Color.parseColor(if (startsWith("#")) this else "#$this"))
}.getOrNull()
