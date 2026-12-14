package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.Fluid
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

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
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.padding(end = Space.s).size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Fluid.Graphite),
        )
        Text(
            title,
            style = CalmTheme.type.display,
            color = CalmTheme.colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}

/**
 * Grande pochette (mosaïque si [artworkModel] est une liste), titre, sous-titre, méta (chiffres
 * tabulaires), puis la rangée d'actions : Lecture (accent), Aléatoire, Plus. [onSubtitleClick]
 * rend le sous-titre actionnable (album → artiste). La rangée passe à la ligne si la police est
 * très grande plutôt que de déborder. [playEnabled] faux (rien à jouer) grise Lecture et Aléatoire.
 */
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
    meta: String? = null,
    onSubtitleClick: (() -> Unit)? = null,
    subtitleClickLabel: String? = null,
    playLabel: String = stringResource(R.string.design_play),
    playEnabled: Boolean = true,
) {
    val c = CalmTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        // Onde : la pochette flotte au-dessus de son environnement, sur une ombre neutre.
        val lifted = Modifier.shadow(Fluid.Depth.Focus, RoundedCornerShape(Radii.large), clip = false)
        if (artworkModel is List<*>) {
            ArtworkMosaic(artworkModel, artworkSize, radius = Radii.large, modifier = lifted)
        } else {
            Artwork(artworkModel, artworkSize, radius = Radii.large, modifier = lifted)
        }
        Text(
            title,
            style = CalmTheme.type.headline,
            color = c.ink,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Space.l).semantics { heading() },
        )
        if (subtitle != null) {
            val clickable = if (onSubtitleClick != null) {
                Modifier
                    .clip(RoundedCornerShape(Radii.small))
                    .clickable(onClickLabel = subtitleClickLabel, role = Role.Button, onClick = onSubtitleClick)
                    .heightIn(min = Space.touchTarget)
                    .padding(horizontal = Space.s)
                    .wrapContentHeight(Alignment.CenterVertically)
            } else Modifier
            Text(
                subtitle,
                style = if (onSubtitleClick != null) CalmTheme.type.label else CalmTheme.type.caption,
                color = if (onSubtitleClick != null) c.ink else c.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = clickable,
            )
        }
        if (meta != null) {
            Text(meta, style = CalmTheme.type.caption.tabular(), color = c.inkMuted, textAlign = TextAlign.Center)
        }
        FlowRow(
            Modifier.padding(top = Space.l),
            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Space.s),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            PrimaryButton(playLabel, onPlay, enabled = playEnabled, icon = Icons.Rounded.PlayArrow)
            SecondaryButton(stringResource(R.string.design_shuffle), onShuffle, enabled = playEnabled, icon = Icons.Rounded.Shuffle)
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
        androidx.compose.foundation.layout.Spacer(
            Modifier.padding(end = Space.s).size(5.dp, 18.dp)
                .background(Fluid.Signature, RoundedCornerShape(3.dp)),
        )
        Text(
            title,
            style = CalmTheme.type.title,
            color = CalmTheme.colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (onSeeAll != null) CalmTextButton(stringResource(R.string.design_see_all), onSeeAll)
    }
}
