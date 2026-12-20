package fr.synxio.player.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii

/**
 * Pochette carrée, seule image forte de l'interface. Charge [model] via Coil ; tant que l'image
 * n'est pas là (ou si elle échoue, ou si [model] est nul) on voit un paysage Aurora stable.
 * [contentDescription] nul = décorative.
 */
@Composable
fun Artwork(
    model: Any?,
    size: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = Radii.small,
    contentDescription: String? = null,
    seed: String = model?.toString().orEmpty(),
) {
    val colors = CalmTheme.colors
    val shape = RoundedCornerShape(radius)
    var loaded by remember(model) { mutableStateOf(false) }
    val described = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Box(
        modifier
            .size(size)
            .then(described)
            .clip(shape)
            .background(colors.surfaceSunken),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            val cover = when (seed.hashCode() and 3) {
                1 -> fr.synxio.player.R.drawable.aurora_cover_1
                2 -> fr.synxio.player.R.drawable.aurora_cover_2
                3 -> fr.synxio.player.R.drawable.aurora_cover_3
                else -> fr.synxio.player.R.drawable.aurora_cover_0
            }
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(cover), null,
                modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier.size(size),
            )
        }
    }
}

/**
 * Mosaïque 2×2 (playlists, genres, playlists à règles) dans un carré [size]. Moins de deux
 * pochettes : une pochette simple. Les cases manquantes reprennent les premières.
 */
@Composable
fun ArtworkMosaic(
    models: List<Any?>,
    size: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = Radii.small,
    contentDescription: String? = null,
) {
    if (models.size < 2) {
        Artwork(models.firstOrNull(), size, modifier, radius, contentDescription)
        return
    }
    val described = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    val cell = size / 2
    Column(modifier.size(size).then(described).clip(RoundedCornerShape(radius))) {
        Row {
            Artwork(models[0], cell, radius = 0.dp)
            Artwork(models[1], cell, radius = 0.dp)
        }
        Row {
            Artwork(models.getOrNull(2) ?: models[0], cell, radius = 0.dp)
            Artwork(models.getOrNull(3) ?: models[1], cell, radius = 0.dp)
        }
    }
}
