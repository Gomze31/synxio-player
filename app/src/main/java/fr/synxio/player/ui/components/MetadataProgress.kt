package fr.synxio.player.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.data.meta.EnrichPhase
import fr.synxio.player.data.meta.EnrichProgress
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * Récupération d'infos en cours, posée au-dessus du mini-lecteur : carte `surfaceRaised`
 * cernée d'un filet, étape, cible, compte et filet de progression accent. La progression
 * glisse en effet court ; rien ne tourne en boucle.
 */
@Composable
fun MetadataProgressPill(progress: EnrichProgress, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.medium)
    val shown by animateFloatAsState(
        targetValue = progress.overallFraction(),
        animationSpec = tween(CalmMotion.effective(CalmMotion.STANDARD, CalmTheme.reduceMotion), easing = CalmMotion.Spatial),
        label = "metadata-progress",
    )
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.m, vertical = Space.xs)
            .clip(shape)
            .background(c.surfaceRaised)
            .border(1.dp, c.hairline, shape)
            .padding(horizontal = Space.m, vertical = Space.s)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Icon(Icons.Rounded.ImageSearch, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(
                (progress.phase.labelRes?.let { stringResource(it) } ?: "").uppercase(),
                style = CalmTheme.type.overline,
                color = c.inkMuted,
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    progress.label.orEmpty(),
                    style = CalmTheme.type.body,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (progress.total > 1) {
                    Text("${progress.done}/${progress.total}", style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
                }
            }
            Box(
                Modifier
                    .padding(top = Space.xs)
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(c.surfaceSunken),
            ) {
                Box(Modifier.fillMaxWidth(shown.coerceIn(0f, 1f)).fillMaxHeight().background(c.accent))
            }
        }
    }
}

/**
 * Avancement global : la lecture locale compte pour un tiers, la recherche en ligne, bien
 * plus lente (une requête par seconde), pour le reste.
 */
internal fun EnrichProgress.overallFraction(): Float = when (phase) {
    EnrichPhase.IDLE -> 0f
    EnrichPhase.LOCAL -> fraction / 3f
    EnrichPhase.ONLINE -> 1f / 3f + fraction * 2f / 3f
}
