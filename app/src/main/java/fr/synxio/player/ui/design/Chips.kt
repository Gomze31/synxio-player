package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.auroraAction
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/**
 * Puce de filtre ou de choix, en pilule. Onde : sélection pleine (`secondaryContainer`, texte
 * `onSecondaryContainer`, sans liseré), repos au simple liseré sur la scène. La zone tactile fait
 * 48 dp, la puce visible 36 dp. [role] : RadioButton (choix unique, défaut) ou Checkbox (multiple).
 */
@Composable
fun CalmChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
) {
    val c = CalmTheme.colors
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(fr.synxio.player.ui.theme.calm.seasonalRadius(12))

    Box(
        modifier
            .heightIn(min = Space.touchTarget)
            .clip(shape)
            .clickable(role = role, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .defaultMinSize(minHeight = 36.dp)
                .then(if (selected) Modifier.background(auroraAction(), shape) else Modifier.background(c.surface, shape))
                .border(BorderStroke(1.dp, if (selected) c.accent.copy(.38f) else Color.Transparent), shape)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = CalmTheme.type.label,
                color = if (selected) Color.White else c.inkMuted,
                maxLines = 1,
            )
        }
    }
}

/** Rangée de puces défilante, avec la marge d'écran de chaque côté. */
@Composable
fun ChipRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Space.screen),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
