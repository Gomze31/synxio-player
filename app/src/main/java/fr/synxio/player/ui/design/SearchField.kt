package fr.synxio.player.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Lumen
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Champ de recherche Lumen : 48 dp, fond creusé, liseré au dégradé signature au focus, bouton d'effacement
 * nommé [clearLabel] quand [value] n'est pas vide, touche « Rechercher » du clavier → [onSearch].
 * [label] décrit le champ aux lecteurs d'écran (le [placeholder] disparaît dès la première frappe).
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    modifier: Modifier = Modifier,
    clearLabel: String = stringResource(R.string.design_search_clear),
    onSearch: () -> Unit = {},
    focusRequester: FocusRequester? = null,
) {
    val requester = focusRequester ?: remember { FocusRequester() }
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.medium)
    val signature = Lumen.signature
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Space.touchTarget)
            .padding(horizontal = Space.screen)
            .background(c.surfaceSunken, shape)
            .border(if (focused) BorderStroke(2.dp, signature.horizontal()) else BorderStroke(1.dp, c.hairline), shape)
            // Geste sans nœud d'accessibilité : TalkBack n'annonce que le champ lui-même.
            .pointerInput(requester) { detectTapGestures { requester.requestFocus() } }
            .padding(start = Space.l, end = if (value.isEmpty()) Space.s else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(20.dp))
        Box(Modifier.weight(1f).padding(horizontal = Space.m), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = CalmTheme.type.body, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = CalmTheme.type.body.copy(color = c.ink),
                cursorBrush = SolidColor(c.accent),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(requester)
                    .semantics { contentDescription = label },
            )
        }
        if (value.isNotEmpty()) {
            IconAction(Icons.Rounded.Close, clearLabel, {
                onValueChange("")
                requester.requestFocus()
            })
        }
    }
}
