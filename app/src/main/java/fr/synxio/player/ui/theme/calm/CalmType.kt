package fr.synxio.player.ui.theme.calm

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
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
 * Google Sans Flex embarquée (`res/font`, police variable OFL de Material 3 Expressive, non modifiée ;
 * licence et marques dans `assets/licenses`). Une instance par graisse, avec les axes fixés par
 * famille : largeur (`wdth`), rondeur (`ROND`) et taille optique (`opsz`). Rien à télécharger.
 */
private fun sansFlex(weights: List<FontWeight>, width: Float, round: Float, opticalSize: Float): FontFamily =
    FontFamily(
        weights.map { weight ->
            Font(
                R.font.google_sans_flex,
                weight = weight,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(weight.weight),
                    FontVariation.width(width),
                    FontVariation.Setting("ROND", round),
                    FontVariation.Setting("opsz", opticalSize),
                ),
            )
        },
    )

/** Titres Onde : Google Sans Flex large et arrondie, taille optique d'affichage. */
val OndeDisplay: FontFamily = sansFlex(
    listOf(FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold),
    width = 112f, round = 100f, opticalSize = 40f,
)

/** Texte Onde : Google Sans Flex droite, taille optique de lecture. */
val OndeText: FontFamily = sansFlex(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold),
    width = 100f, round = 0f, opticalSize = 14f,
)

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
        fun create(display: FontFamily = OndeDisplay, text: FontFamily = OndeText): CalmTypography {
            fun style(family: FontFamily, size: Int, line: Int, weight: FontWeight, tracking: TextUnit = TextUnit.Unspecified) =
                TextStyle(
                    fontFamily = family,
                    fontSize = size.sp,
                    lineHeight = line.sp,
                    fontWeight = weight,
                    letterSpacing = tracking,
                )
            return CalmTypography(
                display = style(display, 40, 44, FontWeight.ExtraBold, (-1.0).sp),
                headline = style(display, 28, 34, FontWeight.Bold, (-0.5).sp),
                title = style(display, 20, 26, FontWeight.SemiBold, (-0.2).sp),
                body = style(text, 16, 24, FontWeight.Normal),
                bodyStrong = style(text, 16, 24, FontWeight.SemiBold),
                label = style(text, 14, 20, FontWeight.Medium, 0.1.sp),
                caption = style(text, 12, 16, FontWeight.Medium, 0.2.sp),
                overline = style(text, 11, 16, FontWeight.Bold, 1.0.sp),
                lyrics = style(display, 28, 36, FontWeight.Bold, (-0.4).sp),
            )
        }
    }
}
