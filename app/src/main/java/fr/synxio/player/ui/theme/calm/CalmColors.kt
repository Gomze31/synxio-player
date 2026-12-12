package fr.synxio.player.ui.theme.calm

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Mode d'apparence choisi dans les réglages ; `SYSTEM` suit le thème du téléphone. */
enum class CalmThemeMode { SYSTEM, LIGHT, DARK, BLACK }

/** Origine de la couleur d'accent : pochette (défaut), Material You (Android 12+) ou teinte fixe. */
enum class AccentSource { ARTWORK, MATERIAL_YOU, FIXED }

/**
 * Palette « Calme » : un fond, trois niveaux de surface, trois niveaux d'encre, un accent unique.
 * `accent` et `onAccent` sont ceux de la palette tant qu'aucune graine n'est appliquée ;
 * [CalmTheme] les remplace par l'accent résolu (voir [AccentResolver]).
 */
@Immutable
data class CalmColors(
    val background: Color,
    /** Cartes, listes. */
    val surface: Color,
    /** Feuilles et mini-lecteur. */
    val surfaceRaised: Color,
    /** Champs de saisie, pistes de curseur. */
    val surfaceSunken: Color,
    /** Texte principal. */
    val ink: Color,
    /** Texte secondaire. */
    val inkMuted: Color,
    /** Désactivé, aide. */
    val inkFaint: Color,
    /** Séparateurs, contours. */
    val hairline: Color,
    val danger: Color,
    val accent: Color,
    /** Texte ou icône posé sur [accent] (contraste >= 4,5:1). */
    val onAccent: Color,
    val isDark: Boolean,
)

object CalmPalettes {
    /** Vermillon Synxio, clair : spec #D9482B ajusté pour le contraste (blanc dessus >= 4,5:1). */
    val VermillonClair = Color(0xFFD54326)
    private val VermillonSombre = Color(0xFFFF7452)

    val Light = CalmColors(
        background = Color(0xFFF6F5F2),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFFFFFFF),
        surfaceSunken = Color(0xFFECEAE5),
        ink = Color(0xFF1A1918),
        inkMuted = Color(0xFF66635D),
        inkFaint = Color(0xFF9C988F),
        hairline = Color(0xFFE2DFD8),
        danger = Color(0xFFC2341B),
        accent = VermillonClair,
        onAccent = AccentResolver.onAccent(VermillonClair),
        isDark = false,
    )

    val Dark = CalmColors(
        background = Color(0xFF121212),
        surface = Color(0xFF1B1B1B),
        surfaceRaised = Color(0xFF232323),
        surfaceSunken = Color(0xFF0C0C0C),
        ink = Color(0xFFF2F1EE),
        inkMuted = Color(0xFFA19E97),
        inkFaint = Color(0xFF6E6B65),
        hairline = Color(0xFF2C2C2C),
        danger = Color(0xFFFF7A66),
        accent = VermillonSombre,
        onAccent = AccentResolver.onAccent(VermillonSombre),
        isDark = true,
    )

    /** Variante AMOLED : fond noir pur, surfaces à peine relevées. */
    val Black = Dark.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF0E0E0E),
        surfaceRaised = Color(0xFF161616),
        surfaceSunken = Color(0xFF000000),
        hairline = Color(0xFF222222),
    )

    /**
     * Huit teintes proposées pour l'accent fixe, en paires (clair, sombre). Le vermillon Synxio
     * est en premier. Chaque teinte passe 3:1 sur les trois fonds.
     */
    val FixedAccents: List<Pair<Color, Color>> = listOf(
        VermillonClair to VermillonSombre,
        Color(0xFFB45309) to Color(0xFFFBBF24), // ambre
        Color(0xFF2E7D32) to Color(0xFF66BB6A), // vert
        Color(0xFF0F766E) to Color(0xFF2DD4BF), // sarcelle
        Color(0xFF1D5FD1) to Color(0xFF6EA8FF), // bleu
        Color(0xFF5B47D6) to Color(0xFF9D8CFF), // indigo
        Color(0xFFB02A7A) to Color(0xFFFF7DC0), // magenta
        Color(0xFF3F3D39) to Color(0xFFD6D3CC), // graphite
    )
}
