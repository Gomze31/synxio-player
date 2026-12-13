package fr.synxio.player.ui.theme.calm

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import fr.synxio.player.R

/**
 * Chiffres tabulaires (durées, compteurs, BPM) : à fusionner avec un style,
 * `CalmTheme.type.caption.tabular()` ou `style.merge(TabularNumbers)`.
 */
val TabularNumbers: TextStyle = TextStyle(fontFeatureSettings = "tnum")

fun TextStyle.tabular(): TextStyle = merge(TabularNumbers)

/**
 * Police variable embarquée [res] (`res/font`, licence OFL dans `assets/licenses`), une instance par
 * graisse via l'axe `wght`. Rien à télécharger : même rendu avec ou sans services Google Play,
 * hors ligne dès le premier lancement.
 */
private fun variableFamily(@FontRes res: Int, weights: List<FontWeight>): FontFamily = FontFamily(
    weights.map { weight ->
        Font(res, weight = weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

/** Titres Lumen : Bricolage Grotesque, une grotesque à caractère. */
val BricolageGrotesque: FontFamily =
    variableFamily(R.font.bricolage_grotesque, listOf(FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold))

/** Texte Lumen : Manrope, très lisible en petit. */
val Manrope: FontFamily =
    variableFamily(R.font.manrope, listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold))

/**
 * Les neuf styles de la spec. `overline` est prévu pour du texte en majuscules : l'appelant passe
 * `texte.uppercase()` (un [TextStyle] ne transforme pas la casse).
 */
@Immutable
data class CalmTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val overline: TextStyle,
    val lyrics: TextStyle,
) {
    companion object {
        fun create(display: FontFamily = BricolageGrotesque, text: FontFamily = Manrope): CalmTypography {
            fun style(family: FontFamily, size: Int, line: Int, weight: FontWeight, tracking: TextUnit = TextUnit.Unspecified) =
                TextStyle(
                    fontFamily = family,
                    fontSize = size.sp,
                    lineHeight = line.sp,
                    fontWeight = weight,
                    letterSpacing = tracking,
                )
            return CalmTypography(
                display = style(display, 36, 40, FontWeight.Bold, (-0.8).sp),
                headline = style(display, 26, 30, FontWeight.Bold, (-0.4).sp),
                title = style(display, 19, 24, FontWeight.SemiBold, (-0.1).sp),
                body = style(text, 16, 22, FontWeight.Normal),
                bodyStrong = style(text, 16, 22, FontWeight.SemiBold),
                label = style(text, 14, 20, FontWeight.SemiBold),
                caption = style(text, 13, 18, FontWeight.Medium),
                overline = style(text, 12, 16, FontWeight.Bold, 1.2.sp),
                lyrics = style(display, 27, 34, FontWeight.Bold, (-0.3).sp),
            )
        }
    }
}
