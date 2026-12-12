package fr.synxio.player.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/** Titre `display` d'une destination + actions à droite (2 icônes au plus). */
@Composable
fun DestinationHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = Space.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = CalmTheme.type.display,
            color = CalmTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}

/** Grande pochette, titre, sous-titre, rangée d'actions : Lecture (accent), Aléatoire, Plus. */
@Composable
fun DetailHeader(
    title: String,
    subtitle: String?,
    artworkModel: Any?,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    artworkSize: Dp = 240.dp,
) {
    val c = CalmTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Artwork(artworkModel, artworkSize, radius = Radii.large)
        Text(
            title,
            style = CalmTheme.type.headline,
            color = c.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Space.l).semantics { heading() },
        )
        if (subtitle != null) {
            Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(
            Modifier.padding(top = Space.l),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PrimaryButton(stringResource(R.string.design_play), onPlay, icon = Icons.Rounded.PlayArrow)
            SecondaryButton(stringResource(R.string.design_shuffle), onShuffle, icon = Icons.Rounded.Shuffle)
            IconAction(Icons.Rounded.MoreVert, stringResource(R.string.design_more), onMore)
        }
    }
}

/** Barre haute : retour (si [onBack]), titre `title`, actions. */
@Composable
fun CalmTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = if (onBack != null) Space.xs else Space.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconAction(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.design_back), onBack)
        }
        Text(
            title,
            style = CalmTheme.type.title,
            color = CalmTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = Space.s).semantics { heading() },
        )
        actions()
    }
}

/** Titre de section `title` + lien « Tout voir » facultatif. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onSeeAll: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = Space.touchTarget).padding(horizontal = Space.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = CalmTheme.type.title,
            color = CalmTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (onSeeAll != null) CalmTextButton(stringResource(R.string.design_see_all), onSeeAll)
    }
}
