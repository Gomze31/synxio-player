package fr.synxio.player.ui.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Ligne de piste : pochette 48 dp, titre, sous-titre, durée ou [trailing] (menu). État « en
 * cours » : titre en accent + `stateDescription` pour les lecteurs d'écran. [onLongClick] :
 * appui long facultatif (sélection multiple). [leading] remplace la pochette (numéro de piste d'un
 * album, où la même pochette répétée n'apprend rien).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artworkModel: Any? = null,
    isCurrent: Boolean = false,
    duration: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val c = CalmTheme.colors
    val nowPlaying = stringResource(R.string.design_now_playing)
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (onLongClick != null) Modifier.combinedClickable(role = Role.Button, onLongClick = onLongClick, onClick = onClick)
                else Modifier.clickable(role = Role.Button, onClick = onClick)
            )
            .semantics { if (isCurrent) stateDescription = nowPlaying }
            .heightIn(min = 64.dp)
            .padding(horizontal = Space.screen, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        if (leading != null) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { leading() }
        } else {
            Artwork(artworkModel, 48.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = if (isCurrent) CalmTheme.type.bodyStrong else CalmTheme.type.body,
                color = if (isCurrent) c.accent else c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (duration != null) {
            Text(duration, style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 1)
        }
    }
}

/** Ligne de navigation : icône, titre, sous-titre facultatif, chevron. */
@Composable
fun NavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val c = CalmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.screen, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Icon(icon, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = CalmTheme.type.body, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(24.dp))
    }
}
