package fr.synxio.player.ui.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

@Composable
private fun SettingTexts(title: String, subtitle: String?, enabled: Boolean, modifier: Modifier) {
    val c = CalmTheme.colors
    Column(modifier) {
        Text(title, style = CalmTheme.type.bodyStrong, color = if (enabled) c.ink else c.inkFaint)
        if (subtitle != null) Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted)
    }
}

/**
 * Ligne de réglage de base : titre, sous-titre, [trailing]. Cliquable si [onClick] ; éteinte
 * (titre atténué, action annoncée indisponible) si [enabled] est faux.
 */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(enabled = enabled, role = Role.Button, onClick = onClick) else it }
            .heightIn(min = 60.dp)
            .padding(horizontal = LocalRowInset.current, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        SettingTexts(title, subtitle, enabled = enabled, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Ligne avec interrupteur ; toute la ligne bascule. */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val c = CalmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 60.dp)
            .padding(horizontal = LocalRowInset.current, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        SettingTexts(title, subtitle, enabled, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                checkedBorderColor = c.accent,
                uncheckedThumbColor = c.inkMuted,
                uncheckedTrackColor = c.surfaceSunken,
                uncheckedBorderColor = c.hairline,
                disabledCheckedThumbColor = c.inkFaint,
                disabledCheckedTrackColor = c.surfaceSunken,
                disabledCheckedBorderColor = c.hairline,
                disabledUncheckedThumbColor = c.inkFaint,
                disabledUncheckedTrackColor = c.surfaceSunken,
                disabledUncheckedBorderColor = c.hairline,
            ),
        )
    }
}

/**
 * Ligne avec curseur : titre et valeur lisible en haut, curseur dessous. TalkBack lit
 * [contentDescription] (le titre par défaut) puis [valueLabel], jamais la valeur brute.
 */
@Composable
fun SliderRow(
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueLabel: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentDescription: String = title,
) {
    val c = CalmTheme.colors
    val haptics = fr.synxio.design.haptics.LocalSynxioHaptics.current
    Column(modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Space.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = CalmTheme.type.bodyStrong, color = if (enabled) c.ink else c.inkFaint, modifier = Modifier.weight(1f))
            Text(valueLabel, style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Slider(
            modifier = Modifier.semantics {
                this.contentDescription = contentDescription
                stateDescription = valueLabel
            },
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            onValueChangeFinished = { haptics.release(); onValueChangeFinished?.invoke() },
            colors = SliderDefaults.colors(
                thumbColor = c.accent,
                activeTrackColor = c.accent,
                inactiveTrackColor = c.inkMuted.copy(alpha = 0.48f),
                activeTickColor = c.onAccent,
                inactiveTickColor = c.inkFaint,
                disabledThumbColor = c.inkFaint,
                disabledActiveTrackColor = c.inkFaint,
                disabledInactiveTrackColor = c.surfaceSunken,
            ),
        )
    }
}

/** Ligne de choix : affiche la valeur courante et ouvre le sélecteur (feuille) au clic. */
@Composable
fun ChoiceRow(
    title: String,
    selectedLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CalmTheme.colors
    SettingRow(title, modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(selectedLabel, style = CalmTheme.type.label, color = c.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = c.inkFaint, modifier = Modifier.size(24.dp))
        }
    }
}
