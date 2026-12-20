package fr.synxio.player.ui.design

import fr.synxio.player.ui.theme.calm.Fluid
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.lightEdge
import fr.synxio.player.ui.theme.calm.Space

/**
 * Feuille modale Onde : fond `surfaceRaised` opaque (le texte reste net au-dessus du voile),
 * liseré de lumière, coins hauts `large`, poignée tonale, titre facultatif.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalmSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = CalmTheme.colors
    val shape = Fluid.Sheet
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.lightEdge(shape),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = shape,
        containerColor = c.surfaceRaised,
        contentColor = c.ink,
        tonalElevation = Fluid.Depth.Rest,
        scrimColor = if (c.isDark) c.background.copy(alpha = 0.7f) else c.ink.copy(alpha = 0.32f),
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = Space.m)
                    .size(width = 42.dp, height = 4.dp)
                    .background(c.inkMuted.copy(.46f), CircleShape),
            )
        },
    ) {
        Column(Modifier.navigationBarsPadding()) {
            if (title != null) {
                Text(
                    title,
                    style = CalmTheme.type.headline,
                    color = c.ink,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s).semantics { heading() },
                )
            }
            content()
        }
    }
}
