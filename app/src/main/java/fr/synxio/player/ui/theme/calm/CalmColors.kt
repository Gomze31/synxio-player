package fr.synxio.player.ui.theme.calm

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Mode d'apparence choisi dans les réglages ; `SYSTEM` suit le thème du téléphone. */
enum class CalmThemeMode { SYSTEM, LIGHT, DARK, BLACK }

/** Origine de la couleur d'accent : pochette (défaut), Material You (Android 12+) ou teinte fixe. */
enum class AccentSource { ARTWORK, MATERIAL_YOU, FIXED }

/**
 * Palette Aurora : une scène (fond encre ou papier chaud), trois niveaux de surface, trois niveaux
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
    /** Accent Synxio, clair : assombrie pour que du blanc posé dessus tienne 4,5:1. */
    val EmberLight = Fluid.LightAccent
    /** Accent Synxio, sombre et noir : la couleur centrale du logo. */
    val EmberDark = Fluid.Cyan

    val Light = CalmColors(
        background = Color(0xFFF6F7FC),
        surface = Color(0xFFFFFFFF),
        surfaceRaised = Color(0xFFFFFFFF),
        surfaceSunken = Color(0xFFEAEAF8),
        ink = Color(0xFF131426),
        inkMuted = Color(0xFF585970),
        inkFaint = Color(0xFF68697D),
        hairline = Color(0xFFDEDFF0),
        danger = Color(0xFFC2341B),
        accent = EmberLight,
        onAccent = AccentResolver.onAccent(EmberLight),
        isDark = false,
    )

    val Dark = CalmColors(
        background = fr.synxio.design.Signature.Night,
        surface = Fluid.Graphite,
        surfaceRaised = Color(0xFF202333),
        surfaceSunken = Color(0xFF10121C),
        ink = fr.synxio.design.Signature.Pearl,
        inkMuted = Color(0xFFBABED1),
        inkFaint = Color(0xFF969BB2),
        hairline = Color(0xFF303344),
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
     * Douze teintes proposées pour l'accent fixe, en paires (clair, sombre). La signature Synxio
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
        Color(0xFFA2333D) to Color(0xFFFF9791), // corail
        Color(0xFF675800) to Color(0xFFF4D65E), // safran
        Color(0xFF00658B) to Color(0xFF79D4FF), // lagon
        Color(0xFF7739A8) to Color(0xFFDAB0FF), // orchidée
    )
}
