package fr.synxio.player.widget

import androidx.core.graphics.createBitmap
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.synxio.player.core.util.PlaceholderPalette
import fr.synxio.player.playback.art.ArtBitmaps
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import fr.synxio.player.ui.theme.calm.AccentResolver
import fr.synxio.player.ui.theme.calm.CalmPalettes
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prépare les images des widgets : pochette arrondie et accents.
 *
 * Tout passe par un `RemoteViews`, dont la transaction Binder plafonne autour du
 * mégaoctet : une pochette 1000×1000 décodée en ARGB pèse quatre mégaoctets et ferait
 * disparaître le widget sans erreur. L'image est donc réduite ici, une seule fois par
 * pochette, et écrite en fichier que chaque widget relit.
 *
 * Rien ici ne dépend du thème : le widget suit le mode sombre du système sans être
 * republié (couleurs jour/nuit résolues par le lanceur), l'accent est donc calculé pour
 * les deux fonds Calme avec [AccentResolver].
 */
@Singleton
class WidgetArtRenderer @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /**
     * [accentDark] se lit sur le fond sombre, [accentLight] sur le fond clair ; 0 quand la
     * pochette est trop terne pour donner un accent (le widget garde alors le vermillon Synxio).
     */
    data class Prepared(
        val artPath: String,
        val accentDark: Int,
        val accentLight: Int,
    )

    private val dir: File get() = File(context.filesDir, "widget").apply { mkdirs() }

    /**
     * Prépare l'image pour [artworkUri], ou une pochette générée sans image.
     * [key] identifie la pochette : on ne refait rien si elle a déjà été préparée.
     */
    fun prepare(artworkUri: Uri?, key: String): Prepared {
        val safeKey = key.hashCode().toUInt().toString(16) + VERSION
        val art = File(dir, "art_$safeKey.png")
        val accentFile = File(dir, "accent_$safeKey")
        if (art.exists() && accentFile.exists()) {
            val (dark, light) = accentFile.readText().split(',').map { it.toIntOrNull() ?: 0 }
                .let { (it.getOrNull(0) ?: 0) to (it.getOrNull(1) ?: 0) }
            return Prepared(art.path, dark, light)
        }

        // Sans pochette : un aplat neutre et une note, plutôt qu'un carré gris.
        val source = artworkUri?.let { ArtBitmaps.decode(context, it, ART_PIXELS) }
            ?: placeholder(artworkUri ?: key)

        return runCatching {
            val square = ArtBitmaps.centerCrop(source, ART_PIXELS)
            val palette = Palette.from(square).maximumColorCount(16).generate()

            // Coins arrondis cuits dans l'image : `cornerRadius` n'agit qu'à partir
            // d'Android 12, et la pochette s'affiche toujours carrée, donc sans déformation.
            val rounded = roundCorners(square)
            art.outputStream().use { rounded.compress(Bitmap.CompressFormat.PNG, 100, it) }

            val seed = accentSeed(palette)
            val dark = accentFor(seed, CalmPalettes.Dark.background)
            val light = accentFor(seed, CalmPalettes.Light.background)
            accentFile.writeText("$dark,$light")

            if (square !== source) square.recycle()
            source.recycle()
            rounded.recycle()
            cleanup(keep = setOf(art.name, accentFile.name))
            Prepared(art.path, dark, light)
        }.getOrElse {
            android.util.Log.w(TAG, "Pochette du widget non préparée", it)
            Prepared("", 0, 0)
        }
    }

    /** Pochette générée : aplat de [PlaceholderPalette] et une note discrète. */
    private fun placeholder(seed: Any): Bitmap {
        val (base, _) = PlaceholderPalette.pairFor(seed)
        val side = ART_PIXELS
        val bitmap = createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawRect(0f, 0f, side.toFloat(), side.toFloat(), Paint().apply { color = base })
        val note = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(0xFFFFFFFF.toInt(), 140)
            textSize = side * 0.42f
            textAlign = Paint.Align.CENTER
        }
        val y = side / 2f - (note.descent() + note.ascent()) / 2f
        canvas.drawText("♪", side / 2f, y, note)
        return bitmap
    }

    /** Rayon proportionnel au côté : la pochette garde la même silhouette à toute taille. */
    private fun roundCorners(square: Bitmap): Bitmap {
        val side = square.width.toFloat()
        val out = createBitmap(square.width, square.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = side * WidgetMetrics.ART_CORNER_FRACTION
        Canvas(out).drawRoundRect(RectF(0f, 0f, side, square.height.toFloat()), radius, radius, paint)
        return out
    }

    /**
     * Teinte de la pochette, nulle quand elle est trop terne (noir et blanc) : le widget
     * garde alors le vermillon Synxio.
     */
    private fun accentSeed(palette: Palette): Int? {
        val swatch = palette.vibrantSwatch ?: palette.lightVibrantSwatch ?: palette.darkVibrantSwatch
            ?: palette.mutedSwatch ?: palette.dominantSwatch ?: return null
        return if (swatch.hsl[1] >= MIN_SATURATION) swatch.rgb else null
    }

    /** Accent lisible sur [background] (contraste >= 3:1 de [AccentResolver]), 0 sans teinte. */
    private fun accentFor(seed: Int?, background: Color): Int =
        seed?.let { AccentResolver.resolve(Color(it), background).toArgb() } ?: 0

    private fun cleanup(keep: Set<String>) {
        dir.listFiles()?.forEach { if (it.name !in keep) it.delete() }
    }

    internal companion object {
        const val TAG = "WidgetArt"
        /** Change quand le rendu change : les anciens fichiers ne sont pas réutilisés. */
        const val VERSION = "c1"
        const val ART_PIXELS = 300
        const val MIN_SATURATION = 0.18f

        /** Vrai si [path] est un rendu de la version actuelle (les anciens sont refaits). */
        fun isCurrent(path: String): Boolean = path.endsWith("$VERSION.png")
    }
}
