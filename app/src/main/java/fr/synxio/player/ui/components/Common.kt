package fr.synxio.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.design.EmptyState as CalmEmptyState

/**
 * Pochette à taille libre (la taille vient de [modifier]) pour les écrans qui ne sont pas encore
 * passés au système Calme : même rendu que `ui.design.Artwork` — icône de repli `inkFaint` sur
 * fond creusé tant que l'image n'est pas là.
 */
@Composable
fun Artwork(
    model: Any?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radii.medium),
    contentDescription: String? = null,
) {
    val c = CalmTheme.colors
    var loaded by remember(model) { mutableStateOf(false) }
    Box(
        modifier = modifier.clip(shape).background(c.surfaceSunken),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = c.inkFaint, modifier = Modifier.fillMaxSize(0.4f))
        }
        if (model != null) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Titre de section (ancienne API, écrans pas encore migrés) : surtitre facultatif en
 * `overline`, titre `title` annoncé comme en-tête, action textuelle à droite.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    eyebrow: String? = null,
) {
    val c = CalmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Space.touchTarget)
            .padding(start = Space.screen, end = Space.s, top = Space.l),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(eyebrow.uppercase(), style = CalmTheme.type.overline, color = c.inkMuted, maxLines = 1)
            }
            Text(
                title,
                style = CalmTheme.type.title,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (actionLabel != null && onAction != null) CalmTextButton(actionLabel, onAction)
    }
}

/**
 * État vide (ancienne API, écrans pas encore migrés) : délègue à `ui.design.EmptyState` et
 * occupe toute la place pour se centrer verticalement, comme avant.
 */
@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CalmEmptyState(title = title, message = subtitle, icon = icon, actionLabel = actionLabel, onAction = onAction)
    }
}
