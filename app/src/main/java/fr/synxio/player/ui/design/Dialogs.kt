package fr.synxio.player.ui.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Ligne d'action de feuille (menu d'un titre, « Plus » d'un écran) : 56 dp, icône `inkMuted`,
 * libellé et sous-titre facultatif. Destructrice : icône et libellé en `danger`.
 */
@Composable
fun MenuRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val c = CalmTheme.colors
    val ink = when {
        !enabled -> c.inkFaint
        destructive -> c.danger
        else -> c.ink
    }
    Row(
        modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.screen, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (destructive && enabled) c.danger else if (enabled) c.inkMuted else c.inkFaint,
            modifier = Modifier.size(24.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(label, style = CalmTheme.type.body, color = ink)
            if (subtitle != null) Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2)
        }
    }
}

/** Champ de saisie : contour `hairline`, accent au focus, erreur en ligne en `danger`. */
@Composable
fun CalmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    error: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = CalmTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        maxLines = maxLines,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { message -> { Text(message) } },
        textStyle = CalmTheme.type.body,
        keyboardOptions = keyboardOptions,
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
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Saisie d'un nom (création, renommage de playlist) dans une feuille, avec une erreur en ligne
 * plutôt qu'un bouton qui ne fait rien. Le champ prend le focus : on vient pour taper un nom.
 */
@Composable
fun NameSheet(
    title: String,
    confirmLabel: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    label: String = stringResource(R.string.playlist_sheet_name),
    emptyError: String = stringResource(R.string.library_playlist_name_required),
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var showError by remember { mutableStateOf(false) }
    val invalid = name.isBlank()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    CalmSheet(onDismiss = onDismiss, title = title) {
        CalmTextField(
            value = name,
            onValueChange = { name = it; showError = false },
            label = label,
            error = emptyError.takeIf { showError && invalid },
            modifier = Modifier
                .padding(horizontal = Space.screen, vertical = Space.s)
                .focusRequester(focus),
        )
        SheetButtons {
            CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
            PrimaryButton(confirmLabel, { if (invalid) showError = true else onConfirm(name.trim()) })
        }
    }
}

/**
 * Confirmation d'une action qu'on ne peut pas annuler après coup. [destructive] (suppression
 * d'une playlist, d'un fichier) : le bouton de confirmation passe en couleur danger.
 */
@Composable
fun ConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    destructive: Boolean = false,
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
            if (destructive) DangerButton(confirmLabel, onConfirm) else SecondaryButton(confirmLabel, onConfirm)
        }
    }
}

/** Une option d'une [OptionsSheet] ; désactivée, elle n'est pas proposée. */
class SheetOption(val label: String, val enabled: Boolean = true, val onClick: () -> Unit)

/** Liste d'options textuelles (menu d'une playlist) ; un choix ferme la feuille. */
@Composable
fun OptionsSheet(title: String, options: List<SheetOption>, onDismiss: () -> Unit) {
    CalmSheet(onDismiss = onDismiss, title = title) {
        options.filter { it.enabled }.forEach { option ->
            SettingRow(title = option.label, onClick = {
                onDismiss()
                option.onClick()
            })
        }
    }
}

/** Rangée de boutons en pied de feuille, alignée à droite. */
@Composable
fun SheetButtons(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
        horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
