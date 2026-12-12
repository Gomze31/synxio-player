package fr.synxio.player.ui.design

import androidx.compose.foundation.clickable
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
enum class MediaCardSize(val dp: Dp) { S(120.dp), M(148.dp), L(176.dp) }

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
) {
    val c = CalmTheme.colors
    Column(
        modifier
            .width(size.dp)
            .clip(RoundedCornerShape(Radii.medium))
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        Artwork(artworkModel, size.dp, radius = Radii.medium)
        Text(
            title,
            style = if (size == MediaCardSize.S) CalmTheme.type.label else CalmTheme.type.bodyStrong,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Space.s),
        )
        if (subtitle != null) {
            Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
) {
    val c = CalmTheme.colors
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val side = maxWidth
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radii.medium))
                .clickable(role = Role.Button, onClick = onClick),
        ) {
            Artwork(artworkModel, side, radius = Radii.medium)
            Text(
                title,
                style = CalmTheme.type.bodyStrong,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Space.s),
            )
            if (subtitle != null) {
                Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
