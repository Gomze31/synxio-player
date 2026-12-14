package fr.synxio.player.ui.theme.calm

import androidx.core.graphics.createBitmap
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil3.asDrawable
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Couleurs extraites de la pochette en cours. [seed] : graine d'accent (« Couleur d'accent :
 * Pochette »), nulle pour une pochette trop grise ; [dominant] : teinte du fond du lecteur.
 */
data class ArtworkColors(
    val seed: Color? = null,
    val dominant: Color? = null,
)

/** Couleurs de la pochette en cours, fournies par [SynxioCalmTheme] (fond teinté du lecteur). */
val LocalArtworkPalette = staticCompositionLocalOf { ArtworkColors() }

/**
 * Extrait les couleurs de [uri] via Palette.
 *
 * L'image est décodée en petit (128 px) et en logiciel : Palette ne sait pas lire
 * un bitmap matériel, et 128 px suffisent largement pour une moyenne de couleurs.
 */
@Composable
fun rememberArtworkColors(uri: Uri?): State<ArtworkColors> {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val state = remember { mutableStateOf(ArtworkColors()) }

    LaunchedEffect(uri, resources) {
        if (uri == null) {
            state.value = ArtworkColors()
            return@LaunchedEffect
        }

        val colors = withContext(Dispatchers.IO) {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .size(128)
                .scale(Scale.FILL)
                .allowHardware(false)
                .build()

            val drawable = context.imageLoader.execute(request).image?.asDrawable(resources)
                ?: return@withContext null
            val bitmap = runCatching {
                (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                    ?: createBitmap(128, 128, Bitmap.Config.ARGB_8888).also { bmp ->
                        val canvas = android.graphics.Canvas(bmp)
                        drawable.setBounds(0, 0, canvas.width, canvas.height)
                        drawable.draw(canvas)
                    }
            }.getOrNull() ?: return@withContext null

            runCatching { Palette.from(bitmap).clearFilters().maximumColorCount(24).generate() }
                .getOrNull()
                ?.toArtworkColors()
        }

        state.value = colors ?: ArtworkColors()
    }

    return state
}

/** Saturation HSL du swatch, 0 = gris pur. */
private val Palette.Swatch.saturation: Float get() = hsl[1]

private fun Palette.toArtworkColors(): ArtworkColors {
    // Le seed doit être à la fois lisible (luminance moyenne) et réellement coloré.
    // Une pochette en noir et blanc renvoyait un gris qui repeignait toute l'app en
    // terne : dans ce cas on garde l'accent Synxio (seed = null).
    val seedSwatch = listOfNotNull(
        vibrantSwatch,
        lightVibrantSwatch,
        darkVibrantSwatch,
        mutedSwatch,
        dominantSwatch,
    ).firstOrNull { swatch ->
        val color = Color(swatch.rgb)
        swatch.saturation >= MIN_SEED_SATURATION && color.luminance() in 0.05f..0.85f
    }

    return ArtworkColors(
        seed = seedSwatch?.rgb?.let(::Color),
        dominant = dominantSwatch?.rgb?.let(::Color),
    )
}

/**
 * En dessous de ce seuil, la couleur est trop proche du gris pour servir d'accent.
 * 0,25 laisse passer les pochettes pastel sans laisser passer le noir et blanc.
 */
private const val MIN_SEED_SATURATION = 0.25f
