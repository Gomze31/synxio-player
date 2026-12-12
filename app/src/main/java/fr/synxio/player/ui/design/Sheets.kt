package fr.synxio.player.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import fr.synxio.player.ui.theme.calm.Lumen
import fr.synxio.player.ui.theme.calm.lightEdge
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Feuille modale Lumen : fond `surfaceRaised` opaque (le texte reste net au-dessus du voile),
 * liseré de lumière, coins hauts `large`, poignée au dégradé signature, titre facultatif.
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
    val shape = RoundedCornerShape(topStart = Radii.large, topEnd = Radii.large)
    val signature = Lumen.signature
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.lightEdge(shape),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = shape,
        containerColor = c.surfaceRaised,
        contentColor = c.ink,
        tonalElevation = 0.dp,
        scrimColor = if (c.isDark) c.background.copy(alpha = 0.7f) else c.ink.copy(alpha = 0.32f),
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = Space.m)
                    .size(width = 36.dp, height = 4.dp)
                    .background(signature.horizontal(), CircleShape),
            )
        },
    ) {
        Column(Modifier.navigationBarsPadding()) {
            if (title != null) {
                Text(
                    title,
                    style = CalmTheme.type.title,
                    color = c.ink,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s).semantics { heading() },
                )
            }
            content()
        }
    }
}
