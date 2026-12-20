package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.auroraPanel
import fr.synxio.player.ui.theme.calm.Fluid
import androidx.compose.foundation.clickable
import fr.synxio.player.ui.theme.calm.rememberNamedTone
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/** Largeur (= côté de la pochette) d'une [MediaCard]. */
enum class MediaCardSize(val dp: Dp) { S(112.dp), M(136.dp), L(164.dp) }

/** Pochette `medium` carrée, titre, sous-titre. Sans fond ni ombre : c'est la pochette qui porte. */
@Composable
fun MediaCard(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkModel: Any? = null,
    size: MediaCardSize = MediaCardSize.M,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    round: Boolean = false,
) {
    val c = CalmTheme.colors
    Column(
        modifier
            .width(size.dp)
            .auroraPanel()
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        Artwork(artworkModel, size.dp, radius = if (round) size.dp / 2 else 0.dp, seed = title)
        Text(
            title,
            style = if (size == MediaCardSize.S) CalmTheme.type.label else CalmTheme.type.bodyStrong,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = Space.s, bottom = if (subtitle == null) Space.s else 0.dp),
        )
        if (subtitle != null) {
            Text(subtitle, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 9.dp), style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Variante de [MediaCard] qui prend toute la largeur de sa cellule (grilles de la Bibliothèque) :
 * pochette carrée à la largeur disponible, titre, sous-titre.
 */
@Composable
fun MediaTile(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkModel: Any? = null,
    /** Visuel rond et texte centré : la convention des artistes (une personne, pas un disque). */
    circle: Boolean = false,
) {
    val c = CalmTheme.colors
    val align = if (circle) TextAlign.Center else TextAlign.Start
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val side = maxWidth
        Column(
            Modifier
                .fillMaxWidth()
                .auroraPanel()
                .clickable(role = Role.Button, onClick = onClick),
            horizontalAlignment = if (circle) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            Artwork(artworkModel, side, radius = if (circle) side / 2 else 0.dp, seed = title)
            Text(
                title,
                style = CalmTheme.type.bodyStrong,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = align,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = CalmTheme.type.caption,
                    color = c.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = align,
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                )
            }
        }
    }
}

/**
 * Tuile de couleur nommée (genres) : teinte stable tirée du nom ([rememberNamedTone]), texte au
 * contraste garanti, sous-titre facultatif. Recherche au repos et page Genres.
 */
@Composable
fun ToneTile(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    height: Dp = 72.dp,
) {
    val (container, content) = rememberNamedTone(title)
    val shape = Fluid.Control
    Column(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(container, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.l, vertical = Space.m),
        verticalArrangement = Arrangement.Bottom,
    ) {
        Text(title, style = CalmTheme.type.title, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) {
            Text(subtitle, style = CalmTheme.type.caption, color = content.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}
