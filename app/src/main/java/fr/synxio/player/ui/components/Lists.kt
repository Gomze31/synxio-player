package fr.synxio.player.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Ligne de titre (ancienne API, gardée pour les écrans pas encore migrés) : une `TrackRow`
 * Calme. Sous-titre « artiste · durée », cœur discret si favori, numéro de piste à la place de
 * la pochette si [showArtwork] est faux, bouton d'options si [onMenuClick]. Le titre en cours
 * passe en accent et est annoncé par la ligne ([isPlaying] n'est plus distingué).
 */
@Composable
fun SongRow(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    @Suppress("UNUSED_PARAMETER") isPlaying: Boolean = false,
    isFavorite: Boolean = false,
    showArtwork: Boolean = true,
    trackNumber: Int? = null,
    onLongClick: (() -> Unit)? = null,
    onMenuClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = CalmTheme.colors
    TrackRow(
        title = song.title,
        subtitle = "${song.displayArtist} · ${song.durationMs.asDuration()}",
        onClick = onClick,
        modifier = modifier,
        artworkModel = song.artworkUri,
        isCurrent = isCurrent,
        onLongClick = onLongClick,
        leading = if (showArtwork) null else {
            { if (trackNumber != null) Text(trackNumber.toString(), style = CalmTheme.type.caption.tabular(), color = c.inkMuted) }
        },
        trailing = if (!isFavorite && trailing == null && onMenuClick == null) null else {
            {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                    if (isFavorite) {
                        Icon(
                            Icons.Rounded.Favorite,
                            contentDescription = stringResource(R.string.lists_favorite),
                            tint = c.inkMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    trailing?.invoke()
                    if (onMenuClick != null) {
                        IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, song.title), onMenuClick)
                    }
                }
            }
        },
    )
}
