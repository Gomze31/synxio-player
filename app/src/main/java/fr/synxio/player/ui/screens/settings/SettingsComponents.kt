package fr.synxio.player.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import fr.synxio.player.ui.theme.calm.auroraPanel
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import fr.synxio.player.ui.design.IconAction
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.design.LocalRowInset
import fr.synxio.player.ui.design.RowGroup
import fr.synxio.player.ui.theme.calm.tabular

internal data class SettingsPageScope(val destination: SettingsDestination, val onReset: (() -> Unit)? = null)
internal val LocalSettingsPageScope = compositionLocalOf<SettingsPageScope?> { null }

@Composable
internal fun showsSettingsSection(page: SettingsPage, key: String): Boolean =
    LocalSettingsPageScope.current?.destination?.let { it.page == page && key in it.sections } ?: true
/**
 * Cadre d'une page des Réglages (et du hub) : barre Calme avec retour, puis contenu défilant.
 * Les pages sont des routes secondaires : la barre de navigation reste visible.
 */
@Composable
internal fun SettingsPageScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = LocalSettingsPageScope.current
    val actualTitle = scope?.destination?.title?.let { stringResource(it) } ?: title
    var reset by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        CalmTopBar(title = actualTitle, onBack = onBack) {
            if (scope?.onReset != null) IconAction(Icons.Rounded.RestartAlt, stringResource(R.string.settings_center_reset), { reset = true })
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = if (wide) 1120.dp else 760.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (scope != null) SettingNote(stringResource(scope.destination.description))
                content()
                Spacer(Modifier.height(Space.xxl))
            }
        }
    }
    if (reset) {
        AlertDialog(
            onDismissRequest = { reset = false },
            title = { Text(stringResource(R.string.settings_center_reset_title)) },
            text = { Text(stringResource(R.string.settings_center_reset_message)) },
            confirmButton = { TextButton(onClick = { reset = false; scope?.onReset?.invoke() }) {
                Text(stringResource(R.string.settings_center_reset_confirm))
            } },
            dismissButton = { TextButton(onClick = { reset = false }) { Text(stringResource(R.string.settings_center_cancel)) } },
        )
    }
}
/**
 * Section de [page] : titre tiré du catalogue (la recherche affiche le même), puis ses lignes
 * rassemblées dans une carte tonale ([RowGroup]).
 */
@Composable
internal fun SettingsSection(page: SettingsPage, key: String, content: @Composable ColumnScope.() -> Unit) {
    if (!showsSettingsSection(page, key)) return
    val sectionTitle = stringResource(SettingsCatalog.sectionTitleRes(page, key))
    val destinationTitle = LocalSettingsPageScope.current?.destination?.title?.let { stringResource(it) }
    if (sectionTitle != destinationTitle) CenterHeading(sectionTitle) else Spacer(Modifier.height(Space.s))
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.m).auroraPanel(16.dp, .12f).padding(vertical = Space.xs)) {
        CompositionLocalProvider(LocalRowInset provides Space.l) { content() }
    }
}

/** Ligne qui mène ailleurs (écran, feuille) : titre, sous-titre, chevron. */
@Composable
internal fun LinkRow(title: String, onClick: () -> Unit, subtitle: String? = null) {
    SettingRow(title, subtitle = subtitle, onClick = onClick) {
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = CalmTheme.colors.inkFaint,
            modifier = Modifier.size(24.dp),
        )
    }
}

/** Choix court (deux à huit options) : titre, puis les puces. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChipsSetting(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    subtitle: String? = null,
) {
    val c = CalmTheme.colors
    Column(Modifier.fillMaxWidth().padding(vertical = Space.s)) {
        Text(title, style = CalmTheme.type.body, color = c.ink, modifier = Modifier.padding(horizontal = LocalRowInset.current))
        if (subtitle != null) {
            Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, modifier = Modifier.padding(horizontal = LocalRowInset.current))
        }
        Spacer(Modifier.height(Space.xs))
        // Toutes les options visibles, sur plusieurs lignes au besoin : pas de rangée défilante
        // dans une page qui défile déjà.
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            options.forEachIndexed { index, label ->
                CalmChip(label = label, selected = index == selectedIndex, onClick = { onSelect(index) })
            }
        }
    }
}

/** Texte d'aide sous une section. */
@Composable
internal fun SettingNote(text: String) {
    Text(
        text,
        style = CalmTheme.type.caption,
        color = CalmTheme.colors.inkMuted,
        modifier = Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Space.xs),
    )
}

/**
 * Avancement d'un travail (analyse, téléchargement) : libellé, barre, action d'arrêt.
 * Aussi utilisé par la section des mises à jour de la version GitHub.
 */
@Composable
internal fun ProgressRow(label: String, fraction: Float, actionLabel: String, onAction: () -> Unit) {
    val c = CalmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Space.s)) {
        Text(label, style = CalmTheme.type.body.tabular(), color = c.ink)
        Spacer(Modifier.height(Space.s))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().semantics { stateDescription = label },
            color = c.accent,
            trackColor = c.surfaceSunken,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            CalmTextButton(actionLabel, onAction)
        }
    }
}

/** Étape d'un travail à faire une fois : en cours, à faire, fait. */
internal enum class WorkStage { RUNNING, PENDING, DONE }

internal fun workStage(running: Boolean, pending: Int): WorkStage = when {
    running -> WorkStage.RUNNING
    pending > 0 -> WorkStage.PENDING
    else -> WorkStage.DONE
}

/**
 * Feuille de saisie d'une valeur (jeton, URL) : aide, champ, mise en garde, Annuler / Enregistrer.
 * [secret] masque la saisie comme un mot de passe. [isValid] refuse l'enregistrement d'une valeur
 * malformée, signalée par [errorText]. La valeur enregistrée est rognée.
 */
@Composable
internal fun ValueEntrySheet(
    title: String,
    help: String,
    label: String,
    warning: String,
    initial: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    secret: Boolean = false,
    isValid: (String) -> Boolean = { true },
    errorText: String? = null,
    trailing: (@Composable (setValue: (String) -> Unit) -> Unit)? = null,
) {
    val c = CalmTheme.colors
    var draft by remember { mutableStateOf(initial) }
    val invalid = !isValid(draft)
    CalmSheet(onDismiss = onDismiss, title = title) {
        Column(Modifier.padding(horizontal = LocalRowInset.current)) {
            Text(help, style = CalmTheme.type.caption, color = c.inkMuted)
            Spacer(Modifier.height(Space.l))
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text(label) },
                singleLine = true,
                isError = invalid,
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = if (secret) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
                trailingIcon = trailing?.let { { it { value -> draft = value } } },
                supportingText = if (invalid && errorText != null) {
                    { Text(errorText) }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.hairline,
                    focusedTextColor = c.ink,
                    unfocusedTextColor = c.ink,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Space.s))
            Text(warning, style = CalmTheme.type.caption, color = c.inkMuted)
            Spacer(Modifier.height(Space.l))
            Row(
                Modifier.fillMaxWidth().padding(bottom = Space.l),
                horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalmTextButton(stringResource(R.string.common_action_cancel), onDismiss)
                PrimaryButton(
                    stringResource(R.string.common_action_save),
                    onClick = { onSave(draft.trim()) },
                    enabled = !invalid,
                )
            }
        }
    }
}
