package fr.synxio.player.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.media3.common.Player
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.AccentResolver
import fr.synxio.player.ui.theme.calm.CalmColors
import fr.synxio.player.ui.theme.calm.CalmPalettes
import fr.synxio.player.ui.theme.calm.LumenSignature
import fr.synxio.player.ui.theme.calm.Space

/*
 * Mappage pur, sans Glance ni contexte, de l'identité Calme vers les widgets : couleurs,
 * libellés et cotes. Glance n'a pas de rendu testable sur la JVM ; tout ce qui se décide
 * (quelle couleur, quel libellé, quelle taille) vit donc ici et se teste, la composition
 * ne fait plus que l'appliquer.
 */

/** Couleurs d'un widget pour un mode (clair, sombre ou noir). */
internal data class WidgetScheme(
    val background: Color,
    /** Titre. */
    val ink: Color,
    /** Artiste, commandes au repos. */
    val inkMuted: Color,
    /** Piste de la progression. */
    val track: Color,
    /** Fond d'une pochette absente. */
    val placeholder: Color,
    /** Bouton lecture, progression, commandes actives. */
    val accent: Color,
    /** Icône posée sur le bouton lecture (contraste >= 4,5:1). */
    val onAccent: Color,
    /** Pastille derrière une commande active. */
    val activeFill: Color,
)

internal object WidgetColors {

    /**
     * Lumen 2 : sans accent de pochette (0 en jour comme en nuit), le bouton lecture porte le
     * dégradé du logo (`widget_play_signature`) et une icône encre, lisible sur ses cinq arrêts.
     */
    fun usesSignature(accentDark: Int, accentLight: Int): Boolean = accentDark == 0 && accentLight == 0

    /** Icône posée sur le dégradé signature. */
    val onSignature: Color get() = LumenSignature.Logo.onColor

    /** Scène claire ; [accent] ARGB tiré de la pochette, 0 pour la braise Synxio. */
    fun day(accent: Int): WidgetScheme = scheme(CalmPalettes.Light, accent, track = Color(0xFFC4C0B6), // piste visible (>= 1,5:1) : surfaceSunken ne fait que 1,1:1 sur le fond
        placeholder = CalmPalettes.Light.surfaceSunken, fill = 0.14f)

    /** Scène sombre, ou noire (AMOLED) quand [black]. */
    fun night(accent: Int, black: Boolean): WidgetScheme {
        val palette = if (black) CalmPalettes.Black else CalmPalettes.Dark
        // Sur le fond sombre, la piste « enfoncée » se confond avec le fond : le filet la remplace
        // (l'encre très atténuée : le filet ne fait que 1,2:1 à 1,3:1).
        val track = palette.inkFaint
        return scheme(palette, accent, track = track, placeholder = palette.surface, fill = 0.18f)
    }

    private fun scheme(p: CalmColors, accent: Int, track: Color, placeholder: Color, fill: Float): WidgetScheme {
        val tone = if (accent != 0) Color(accent) else p.accent
        return WidgetScheme(
            background = p.background,
            ink = p.ink,
            inkMuted = p.inkMuted,
            track = track,
            placeholder = placeholder,
            accent = tone,
            onAccent = AccentResolver.onAccent(tone),
            activeFill = tone.copy(alpha = fill),
        )
    }
}

/** Libellés (ressources) des boutons et du surtitre selon l'état : ils sont lus par TalkBack. */
internal object WidgetLabels {
    fun playPause(isPlaying: Boolean): Int =
        if (isPlaying) R.string.widgets_action_pause else R.string.widgets_action_play

    fun eyebrow(s: WidgetSnapshot): Int = when {
        s.live -> R.string.widget_eyebrow_live
        s.isPlaying -> R.string.widget_eyebrow_playing
        else -> R.string.widget_eyebrow_paused
    }

    fun favorite(isFavorite: Boolean): Int =
        if (isFavorite) R.string.widgets_action_favorite_remove else R.string.widgets_action_favorite_add

    fun favoriteIcon(isFavorite: Boolean): Int =
        if (isFavorite) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border

    fun shuffle(on: Boolean): Int = if (on) R.string.widgets_shuffle_on else R.string.widgets_shuffle_off

    fun repeat(mode: Int): Int = when (mode) {
        Player.REPEAT_MODE_ONE -> R.string.widgets_repeat_one
        Player.REPEAT_MODE_ALL -> R.string.widgets_repeat_all
        else -> R.string.widgets_repeat_off
    }

    fun repeatIcon(mode: Int): Int =
        if (mode == Player.REPEAT_MODE_ONE) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat
}

/** Cotes des widgets : jetons d'espacement Calme, cibles tactiles de 48 dp au minimum. */
internal object WidgetMetrics {
    val touchTarget: Dp = Space.touchTarget
    val playButton: Dp = Space.touchTarget
    val playButtonRoomy: Dp = Space.xxxl + Space.xs
    val padding: Dp = Space.l
    val paddingTight: Dp = Space.m
    val gap: Dp = Space.m
    val progressHeight: Dp = Space.xs

    /** Rayon de la pochette cuit dans l'image, proportionnel au côté (≈ Radii.medium sur 140 dp). */
    const val ART_CORNER_FRACTION = 0.075f
}
