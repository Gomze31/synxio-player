package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/*
 * Briques communes des outils et des modes (6.3). Elles ne font qu'assembler `ui/design` :
 * aucune couleur, aucune forme propre, l'accent réservé à la progression et à l'action principale.
 */

/** Page d'outil : une seule barre Calme avec retour, puis le contenu. */
@Composable
internal fun ToolPage(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(title = title, onBack = onBack, actions = actions)
        content()
    }
}

/** Titre de section avec une action texte facultative à droite (« Remettre à plat »). */
@Composable
internal fun ToolSection(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s, top = Space.xl, bottom = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = CalmTheme.type.title,
            color = CalmTheme.colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (actionLabel != null && onAction != null) CalmTextButton(actionLabel, onAction)
    }
}

/** Paragraphe d'explication en encre atténuée, à la marge d'écran. */
@Composable
internal fun ToolNote(text: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    Text(
        text,
        style = if (strong) CalmTheme.type.body else CalmTheme.type.caption,
        color = if (strong) CalmTheme.colors.ink else CalmTheme.colors.inkMuted,
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.xs),
    )
}

/** Grand titre d'accueil d'un outil (« Un morceau, un fichier »). */
@Composable
internal fun ToolHeadline(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = CalmTheme.type.headline,
        color = CalmTheme.colors.ink,
        modifier = modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s).semantics { heading() },
    )
}

/** Ligne d'information : icône atténuée, titre, texte. */
@Composable
internal fun InfoLine(icon: ImageVector, title: String?, text: String, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Icon(icon, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            if (title != null) Text(title, style = CalmTheme.type.body, color = c.ink)
            Text(text, style = CalmTheme.type.caption, color = c.inkMuted)
        }
    }
}

/** En-tête non cliquable d'un élément (groupe de doublons, fichier à corriger) : pochette, titre, sous-titre. */
@Composable
internal fun ItemHeader(
    title: String,
    subtitle: String?,
    artworkModel: Any?,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = Space.screen,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = CalmTheme.colors
    Row(
        modifier.fillMaxWidth().padding(horizontal = horizontalPadding, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Artwork(artworkModel, 48.dp)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = CalmTheme.type.bodyStrong,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke()
    }
}

/** Puces qui passent à la ligne (choix nombreux : profils, jours, exemples). */
@Composable
internal fun ChipFlow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) { content() }
}

/**
 * Avancement d'un travail : libellé, barre accent, compteur. [fraction] null : travail sans
 * avancement connu (barre indéterminée). Annoncé « libellé, compteur » par TalkBack.
 */
@Composable
internal fun ToolProgress(label: String, fraction: Float?, modifier: Modifier = Modifier, counter: String? = null) {
    val c = CalmTheme.colors
    val spoken = listOfNotNull(label, counter).joinToString(", ")
    Column(modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)) {
        Text(label, style = CalmTheme.type.body, color = c.ink)
        Spacer(Modifier.size(Space.s))
        val barModifier = Modifier.fillMaxWidth().semantics {
            contentDescription = label
            stateDescription = spoken
        }
        if (fraction == null) {
            LinearProgressIndicator(modifier = barModifier, color = c.accent, trackColor = c.surfaceSunken)
        } else {
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = barModifier,
                color = c.accent,
                trackColor = c.surfaceSunken,
            )
        }
        if (counter != null) {
            Spacer(Modifier.size(Space.xs))
            Text(counter, style = CalmTheme.type.caption.tabular(), color = c.inkMuted)
        }
    }
}

/** Ligne à case à cocher : toute la ligne est la cible, annoncée comme case. */
@Composable
internal fun CheckRow(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    stateLabel: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val c = CalmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Space.touchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .then(if (stateLabel != null) Modifier.semantics { stateDescription = stateLabel } else Modifier)
            .padding(horizontal = Space.screen, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        content()
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = c.ink,
                uncheckedColor = c.inkMuted,
                checkmarkColor = c.background,
                disabledCheckedColor = c.inkFaint,
                disabledUncheckedColor = c.inkFaint,
            ),
        )
    }
}

/** Option d'un [PickerSheet]. */
internal class PickerOption<T>(val value: T, val label: String)

/** Choix exclusif dans une feuille : l'option courante est cochée, un choix ferme la feuille. */
@Composable
internal fun <T> PickerSheet(
    title: String,
    options: List<PickerOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = CalmTheme.colors
    CalmSheet(onDismiss = onDismiss, title = title) {
        options.forEach { option ->
            val current = option.value == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(selected = current, role = Role.RadioButton) {
                        onSelect(option.value)
                        onDismiss()
                    }
                    .padding(horizontal = Space.screen, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(option.label, style = CalmTheme.type.body, color = c.ink, modifier = Modifier.weight(1f))
                if (current) {
                    Spacer(Modifier.width(Space.m))
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = c.ink, modifier = Modifier.size(24.dp))
                }
            }
        }
        Spacer(Modifier.size(Space.m))
    }
}

/** Pied d'écran fixe : l'action principale reste à portée quelle que soit la liste. */
@Composable
internal fun ToolFooter(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen, vertical = Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s),
        content = content,
    )
}

/** Remplit l'espace restant et y centre [content] (états vides, accueils courts). */
@Composable
internal fun ColumnScope.CenteredFill(content: @Composable () -> Unit) {
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}
