package fr.synxio.player.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Message bref (snackbar) : bandeau en encre inversée (fond `ink`, texte `background`), coins
 * `medium`, ni ombre ni accent. L'action facultative (« Annuler ») est une cible de 48 dp.
 */
@Composable
fun CalmSnackbar(data: SnackbarData, modifier: Modifier = Modifier) {
    CalmSnackbar(
        message = data.visuals.message,
        actionLabel = data.visuals.actionLabel,
        onAction = data::performAction,
        modifier = modifier,
    )
}

/** Variante sans état, pour les tests et les aperçus. */
@Composable
fun CalmSnackbar(message: String, actionLabel: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.medium)
    Row(
        modifier
            .padding(horizontal = Space.m, vertical = Space.xs)
            .fillMaxWidth()
            .heightIn(min = Space.touchTarget)
            .clip(shape)
            .background(c.ink, shape)
            .padding(start = Space.l, end = if (actionLabel != null) Space.xs else Space.l)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            message,
            style = CalmTheme.type.body,
            color = c.background,
            modifier = Modifier.weight(1f).padding(vertical = Space.m),
        )
        if (actionLabel != null) {
            Box(
                Modifier
                    .defaultMinSize(minWidth = Space.touchTarget, minHeight = Space.touchTarget)
                    .clip(shape)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Space.m),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionLabel, style = CalmTheme.type.label, color = c.background)
            }
        }
    }
}
