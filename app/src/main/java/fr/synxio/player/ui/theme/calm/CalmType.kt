package fr.synxio.player.ui.theme.calm

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GoogleFontFont
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import fr.synxio.player.R

/**
 * Chiffres tabulaires (durées, compteurs, BPM) : à fusionner avec un style,
 * `CalmTheme.type.caption.tabular()` ou `style.merge(TabularNumbers)`.
 */
val TabularNumbers: TextStyle = TextStyle(fontFeatureSettings = "tnum")

fun TextStyle.tabular(): TextStyle = merge(TabularNumbers)

private val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

/**
 * Instrument Sans via le fournisseur Google Fonts (rien dans l'APK). Sans services Play ou avant
 * le premier téléchargement, Compose retombe sur la police système `sans-serif`.
 */
val InstrumentSans: FontFamily = run {
    val font = GoogleFont("Instrument Sans")
    val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold)
    FontFamily(
        weights.map { GoogleFontFont(googleFont = font, fontProvider = provider, weight = it) } +
            weights.map { Font(DeviceFontFamilyName(FontFamily.SansSerif.name), weight = it) },
    )
}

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
        fun create(family: FontFamily = InstrumentSans): CalmTypography {
            fun style(size: Int, line: Int, weight: FontWeight, tracking: TextUnit = TextUnit.Unspecified) =
                TextStyle(
                    fontFamily = family,
                    fontSize = size.sp,
                    lineHeight = line.sp,
                    fontWeight = weight,
                    letterSpacing = tracking,
                )
            return CalmTypography(
                display = style(34, 40, FontWeight.SemiBold, (-0.5).sp),
                headline = style(24, 30, FontWeight.SemiBold, (-0.3).sp),
                title = style(18, 24, FontWeight.SemiBold),
                body = style(16, 22, FontWeight.Normal),
                bodyStrong = style(16, 22, FontWeight.Medium),
                label = style(14, 20, FontWeight.Medium),
                caption = style(13, 18, FontWeight.Normal),
                overline = style(12, 16, FontWeight.Medium, 0.6.sp),
                lyrics = style(26, 34, FontWeight.SemiBold),
            )
        }
    }
}
