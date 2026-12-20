package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.auroraAction
import fr.synxio.player.ui.theme.calm.auroraPanel
import fr.synxio.design.auroraLight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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

/** Une largeur réduite réserve les cibles de 48 dp aux actions de la destination. */
@Composable
fun DestinationHeader(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val width = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize.width
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val compact = width < 390.dp || scale > 1.15f
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = Space.screen, end = if (compact) Space.xs else Space.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!compact || title.length < 9) fr.synxio.design.SignatureMark(
            Modifier.padding(end = Space.m).size(32.dp),
            CalmTheme.colors.accent,
        )
        Text(
            title,
            style = if (compact) CalmTheme.type.title else CalmTheme.type.headline,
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
    fallbackName: String = title,
    meta: String? = null,
    onSubtitleClick: (() -> Unit)? = null,
    subtitleClickLabel: String? = null,
    playLabel: String = stringResource(R.string.design_play),
    playEnabled: Boolean = true,
) {
    val c = CalmTheme.colors
    Column(
        modifier.fillMaxWidth().auroraLight(c.accent).padding(horizontal = Space.screen),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier.fillMaxWidth().auroraPanel(20.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val side = minOf(artworkSize, 116.dp)
            if (artworkModel is List<*> && artworkModel.filterNotNull().distinct().size > 1) {
                ArtworkMosaic(artworkModel.filterNotNull(), side, radius = Radii.medium)
            } else {
                val model = if (artworkModel is List<*>) artworkModel.filterNotNull().firstOrNull() else artworkModel
                Artwork(model, side, radius = Radii.medium, seed = fallbackName)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(
                    title,
                    style = CalmTheme.type.title,
                    color = c.ink,
                    textAlign = TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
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
                        color = if (onSubtitleClick != null) c.accent else c.inkMuted,
                        textAlign = TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = clickable,
                    )
                }
                if (meta != null) {
                    Text(meta, style = CalmTheme.type.caption.tabular(), color = c.inkMuted, textAlign = TextAlign.Start)
                }
            }
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(top = Space.m),
            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.Start),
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
        modifier.fillMaxWidth().auroraLight(CalmTheme.colors.accent, .065f).heightIn(min = 60.dp).padding(horizontal = if (onBack != null) Space.xs else Space.screen),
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
        modifier.fillMaxWidth().padding(top = Space.s).heightIn(min = Space.touchTarget).padding(horizontal = Space.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Box(Modifier.padding(end = 9.dp).size(5.dp, 19.dp)
            .background(auroraAction(), RoundedCornerShape(3.dp)))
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
