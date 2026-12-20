package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.Fluid
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

@Composable
private fun CenteredState(
    icon: ImageVector,
    title: String,
    message: String?,
    modifier: Modifier,
    action: @Composable () -> Unit,
) {
    val c = CalmTheme.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = Space.xxl, vertical = Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterVertically),
    ) {
        Box(
            Modifier.size(92.dp).background(c.accent.copy(.07f), androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(68.dp).background(c.accent.copy(.10f), androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = if (icon == Icons.Rounded.ErrorOutline) c.danger else c.accent,
                    modifier = Modifier.size(36.dp))
            }
        }
        Text(title, style = CalmTheme.type.headline, color = c.ink, textAlign = TextAlign.Center)
        if (message != null) {
            Text(message, style = CalmTheme.type.body, color = c.inkMuted, textAlign = TextAlign.Center)
        }
        action()
    }
}

/** État vide : icône, titre, message et action facultatifs. */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.MusicNote,
    message: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    CenteredState(icon, title, message, modifier) {
        if (actionLabel != null && onAction != null) SecondaryButton(actionLabel, onAction)
    }
}

/** Erreur avec action « Réessayer ». */
@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.design_error_title),
) {
    CenteredState(Icons.Rounded.ErrorOutline, title, message, modifier) {
        SecondaryButton(stringResource(R.string.design_retry), onRetry)
    }
}

/** Squelette statique (pas de shimmer) : [rows] lignes de piste. Annoncé « Chargement ». */
@Composable
fun LoadingList(
    modifier: Modifier = Modifier,
    rows: Int = 6,
) {
    val c = CalmTheme.colors
    val label = stringResource(R.string.design_loading)
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
    ) {
        repeat(rows) {
            Row(
                Modifier.fillMaxWidth().height(60.dp).padding(horizontal = Space.screen, vertical = Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Box(Modifier.size(48.dp).background(c.surfaceRaised, Fluid.Control))
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Box(Modifier.fillMaxWidth(if (it % 2 == 0) 0.68f else 0.52f).height(12.dp).background(c.hairline, RoundedCornerShape(Radii.small)))
                    Box(Modifier.fillMaxWidth(0.35f).height(10.dp).background(c.hairline, RoundedCornerShape(Radii.small)))
                }
            }
        }
    }
}
