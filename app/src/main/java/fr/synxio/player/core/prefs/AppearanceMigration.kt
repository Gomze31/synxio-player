package fr.synxio.player.core.prefs

import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Valeurs d'apparence telles qu'enregistrées, anciennes clés comprises, sans interprétation.
 *
 * @param themeMode clé `theme_mode` : `SYSTEM`, `LIGHT`, `DARK`, `BLACK` (7.0) ou `AMOLED` (avant).
 * @param accentSource clé `accent_source` : `ARTWORK`, `MATERIAL_YOU`, `FIXED` (7.0) ou `WALLPAPER`,
 *   `SYNXIO`, `CUSTOM` (avant).
 * @param accentFixed clé `accent_fixed` (7.0) : indice dans les douze teintes fixes.
 * @param themePreset ancienne clé `theme_preset` (presets de l'ancienne identité 5.x/6.x), lue seulement pour la migration.
 * @param primaryColor ancienne clé `primary_color` (couleur personnalisée `#RRGGBB`).
 * @param blurBackground ancienne clé `blur_background` (flou du lecteur).
 * @param playerTint clé `player_tint` (7.0) : fond du lecteur teinté par la pochette.
 */
data class StoredAppearance(
    val themeMode: String? = null,
    val accentSource: String? = null,
    val accentFixed: Int? = null,
    val themePreset: String? = null,
    val primaryColor: String? = null,
    val blurBackground: Boolean? = null,
    val playerTint: Boolean? = null,
)

/** Apparence 7.0, telle que l'interface Calme l'utilise. Valeurs par défaut : celles de la spec. */
data class Appearance(
    val themeMode: CalmThemeMode = CalmThemeMode.SYSTEM,
    val accentSource: AccentSource = AccentSource.ARTWORK,
    /** Teinte retenue pour l'accent fixe, indice dans `CalmPalettes.FixedAccents` (0 : vermillon). */
    val accentFixed: Int = 0,
    val playerTint: Boolean = true,
) {
    /** Forme enregistrée sous les clés 7.0 ; [AppearanceMigration.migrate] la relit à l'identique. */
    fun stored(): StoredAppearance =
        StoredAppearance(themeMode.name, accentSource.name, accentFixed, playerTint = playerTint)
}

/**
 * Conversion pure des réglages d'apparence d'avant la 7.0 vers [Appearance].
 *
 * Appliquée à chaque lecture des préférences (et à la restauration d'une sauvegarde) : les
 * anciennes clés restent dans le fichier, ignorées dès qu'une clé 7.0 existe, et une sauvegarde
 * ancienne se restaure sans conversion préalable. Idempotente.
 *
 * - `AMOLED` → *Noir* ; le preset « Noir » (vrai noir) en mode sombre → *Noir*.
 * - `WALLPAPER` → *Material You*.
 * - `SYNXIO` (accent du preset) → teinte fixe proche de l'accent du preset ; le skin du lecteur et
 *   le reste du preset sont ignorés.
 * - `CUSTOM` → teinte fixe la plus proche de la couleur choisie (par la teinte ; gris → graphite).
 * - Le flou coupé (`blur_background = false`) donne un fond de lecteur sans teinte.
 */
object AppearanceMigration {

    /** Nombre de teintes fixes ; doit suivre `CalmPalettes.FixedAccents` (vérifié par test). */
    const val FIXED_COUNT = 12

    /** Indice de la teinte graphite, l'achromatique de la palette. */
    private const val GRAPHITE = 7

    /**
     * Migration historique stable : teinte (HSV, degrés) des sept premières teintes chromatiques, version claire, dans l'ordre de
     * `CalmPalettes.FixedAccents` : vermillon, ambre, vert, sarcelle, bleu, indigo, magenta.
     */
    private val FIXED_HUES = floatArrayOf(10f, 26f, 123f, 175f, 218f, 248f, 324f)

    /** Saturation sous laquelle une couleur est lue comme un gris. */
    private const val GREY_SATURATION = 0.2f

    /** Accent des anciens presets (5.x/6.x) → teinte fixe la plus proche (lue sur la palette, à l'œil). */
    private val PRESET_ACCENT = mapOf(
        "SYNXIO" to 0, "BRAISE" to 0, "CARBONE" to 1, "OR" to 1, "FORET" to 2,
        "NUIT" to 3, "IRIS" to 5, "ROSE" to 6, "NOIR" to GRAPHITE,
    )

    fun migrate(stored: StoredAppearance): Appearance {
        val fixed = stored.accentFixed?.takeIf { it in 0 until FIXED_COUNT }
        val source: AccentSource
        val accentFixed: Int
        when (stored.accentSource) {
            "MATERIAL_YOU", "WALLPAPER" -> { source = AccentSource.MATERIAL_YOU; accentFixed = fixed ?: 0 }
            "FIXED" -> { source = AccentSource.FIXED; accentFixed = fixed ?: 0 }
            "SYNXIO" -> { source = AccentSource.FIXED; accentFixed = fixed ?: PRESET_ACCENT[stored.themePreset] ?: 0 }
            "CUSTOM" -> { source = AccentSource.FIXED; accentFixed = fixed ?: nearestFixed(stored.primaryColor) }
            else -> { source = AccentSource.ARTWORK; accentFixed = fixed ?: 0 }
        }
        return Appearance(
            themeMode = themeMode(stored.themeMode, stored.themePreset),
            accentSource = source,
            accentFixed = accentFixed,
            playerTint = stored.playerTint ?: stored.blurBackground ?: true,
        )
    }

    private fun themeMode(raw: String?, preset: String?): CalmThemeMode = when (raw) {
        "LIGHT" -> CalmThemeMode.LIGHT
        "DARK" -> if (preset == "NOIR") CalmThemeMode.BLACK else CalmThemeMode.DARK
        "AMOLED", "BLACK" -> CalmThemeMode.BLACK
        else -> CalmThemeMode.SYSTEM
    }

    /** Teinte fixe la plus proche de [hex] (`#RRGGBB`) ; 0 (vermillon) si illisible. */
    internal fun nearestFixed(hex: String?): Int {
        val rgb = hex?.removePrefix("#")?.takeIf { it.length == 6 }?.toLongOrNull(16) ?: return 0
        val r = ((rgb shr 16) and 0xFF) / 255f
        val g = ((rgb shr 8) and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f
        val mx = max(r, max(g, b))
        val d = mx - min(r, min(g, b))
        if (mx == 0f || d / mx < GREY_SATURATION) return GRAPHITE
        val hue = when (mx) {
            r -> ((g - b) / d).mod(6f)
            g -> (b - r) / d + 2f
            else -> (r - g) / d + 4f
        } * 60f
        return FIXED_HUES.indices.minBy { i ->
            val delta = abs(FIXED_HUES[i] - hue)
            min(delta, 360f - delta)
        }
    }
}
