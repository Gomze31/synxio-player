package fr.synxio.player.ui.theme.calm

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Mode d'apparence choisi dans les réglages ; `SYSTEM` suit le thème du téléphone. */
enum class CalmThemeMode { SYSTEM, LIGHT, DARK, BLACK }

/** Origine de la couleur d'accent : pochette (défaut), Material You (Android 12+) ou teinte fixe. */
enum class AccentSource { ARTWORK, MATERIAL_YOU, FIXED }

/**
 * Palette Lumen 2 : une scène (fond encre ou papier chaud), trois niveaux de surface, trois niveaux
 * d'encre, un accent. `accent` et `onAccent` sont ceux de la palette tant qu'aucune graine n'est
 * appliquée ; [CalmTheme] les remplace par l'accent résolu (voir [AccentResolver]).
 */
@Immutable
data class CalmColors(
    /** La scène : encre en sombre, papier chaud en clair. */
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
    /** Braise Synxio, clair : assombrie pour que du blanc posé dessus tienne 4,5:1. */
    val EmberLight = Color(0xFFD23F37)
    /** Braise Synxio, sombre et noir : la couleur centrale du logo. */
    val EmberDark = Color(0xFFFF6A5E)

    val Light = CalmColors(
        background = Color(0xFFFAF6F1),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFFFFFFF),
        surfaceSunken = Color(0xFFF0E9E1),
        ink = Color(0xFF1B1720),
        inkMuted = Color(0xFF625B6B),
        inkFaint = Color(0xFF9A929F),
        hairline = Color(0xFFE8E1D8),
        danger = Color(0xFFC2341B),
        accent = EmberLight,
        onAccent = AccentResolver.onAccent(EmberLight),
        isDark = false,
    )

    val Dark = CalmColors(
        background = Color(0xFF0C0A10),
        surface = Color(0xFF16131C),
        surfaceRaised = Color(0xFF1E1A26),
        surfaceSunken = Color(0xFF08070B),
        ink = Color(0xFFF4F1F8),
        inkMuted = Color(0xFFB3ADBE),
        inkFaint = Color(0xFF7A7385),
        hairline = Color(0xFF2A2533),
        danger = Color(0xFFFF7A66),
        accent = EmberDark,
        onAccent = AccentResolver.onAccent(EmberDark),
        isDark = true,
    )

    /** Variante AMOLED : scène noire pure, surfaces à peine relevées. */
    val Black = Dark.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF0B0A0E),
        surfaceRaised = Color(0xFF141219),
        surfaceSunken = Color(0xFF000000),
        hairline = Color(0xFF211D28),
    )

    /**
     * Huit teintes proposées pour l'accent fixe, en paires (clair, sombre). La braise Synxio
     * est en premier. Chaque teinte passe 3:1 sur les trois fonds.
     */
    val FixedAccents: List<Pair<Color, Color>> = listOf(
        EmberLight to EmberDark,
        Color(0xFFB45309) to Color(0xFFFBBF24), // ambre
        Color(0xFF2E7D32) to Color(0xFF66BB6A), // vert
        Color(0xFF0F766E) to Color(0xFF2DD4BF), // sarcelle
        Color(0xFF1D5FD1) to Color(0xFF6EA8FF), // bleu
        Color(0xFF5B47D6) to Color(0xFF9D8CFF), // indigo
        Color(0xFFB02A7A) to Color(0xFFFF7DC0), // magenta
        Color(0xFF3F3D39) to Color(0xFFD6D3CC), // graphite
    )
}
