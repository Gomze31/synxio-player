package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Saisie d'un nom de playlist (création, renommage), avec une erreur en ligne plutôt qu'un
 * bouton qui ne fait rien. Le champ prend le focus : on vient pour taper un nom.
 */
@Composable
internal fun PlaylistNameSheet(
    title: String,
    confirmLabel: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = CalmTheme.colors
    var name by rememberSaveable { mutableStateOf(initialName) }
    var showError by remember { mutableStateOf(false) }
    val invalid = name.isBlank()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    CalmSheet(onDismiss = onDismiss, title = title) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it; showError = false },
            singleLine = true,
            label = { Text(stringResource(R.string.playlist_sheet_name)) },
            isError = showError && invalid,
            supportingText = if (showError && invalid) {
                { Text(stringResource(R.string.library_playlist_name_required)) }
            } else null,
            shape = RoundedCornerShape(Radii.small),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = c.accent,
                unfocusedBorderColor = c.hairline,
                focusedLabelColor = c.accent,
                unfocusedLabelColor = c.inkMuted,
                cursorColor = c.accent,
                focusedTextColor = c.ink,
                unfocusedTextColor = c.ink,
                errorBorderColor = c.danger,
                errorLabelColor = c.danger,
                errorSupportingTextColor = c.danger,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.screen, vertical = Space.s)
                .focusRequester(focus),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
            PrimaryButton(confirmLabel, { if (invalid) showError = true else onConfirm(name.trim()) })
        }
    }
}

/** Confirmation d'une action destructive. */
@Composable
internal fun ConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    CalmSheet(onDismiss = onDismiss, title = title) {
        Text(
            message,
            style = CalmTheme.type.body,
            color = CalmTheme.colors.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
            SecondaryButton(confirmLabel, onConfirm)
        }
    }
}

/** Une option d'une [OptionsSheet]. */
internal class SheetOption(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/** Liste d'options (menu d'une playlist) ; un choix ferme la feuille. */
@Composable
internal fun OptionsSheet(title: String, options: List<SheetOption>, onDismiss: () -> Unit) {
    CalmSheet(onDismiss = onDismiss, title = title) {
        options.filter { it.enabled }.forEach { option ->
            SettingRow(title = option.label, onClick = {
                onDismiss()
                option.onClick()
            })
        }
    }
}

@Composable
private fun SheetButtons(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
