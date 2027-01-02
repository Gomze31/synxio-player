package fr.synxio.player.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.core.util.AppLanguageChoice
import fr.synxio.player.data.model.TextSize
import fr.synxio.player.ui.design.LocalRowInset
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.screens.home.HomeLayoutSheet
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.theme.calm.AccentSource
import fr.synxio.player.ui.theme.calm.CalmPalettes
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.ui.theme.calm.Space

/** Page Apparence : thème, accent, fond du lecteur, affichage, animations, langue, widgets. */
@Immutable
data class AppearanceSettingsState(
    val settings: Settings,
    /** Android 12 ou plus : l'accent Material You (fond d'écran) est proposé. */
    val materialYouAvailable: Boolean = true,
    val language: AppLanguageChoice = AppLanguageChoice.SYSTEM,
    val accelerometerAvailable: Boolean = false,
)

/** Actions de la page Apparence ; chacune ne fait rien par défaut. */
interface AppearanceSettingsActions {
    fun openCalendar() {}
    fun onBack() {}
    fun setThemeMode(value: CalmThemeMode) {}
    fun setAccentSource(value: AccentSource) {}
    fun setAccentFixed(index: Int) {}
    fun setPlayerTint(value: Boolean) {}
    fun setTextSize(value: TextSize) {}
    fun setHomeLayout(value: String) {}
    fun setCompactRows(value: Boolean) {}
    fun setQuickPlaylist(value: Boolean) {}
    fun setAlbumColumns(value: Int) {}
    fun setKeepScreenOn(value: Boolean) {}
    fun setShakeToSkip(value: Boolean) {}
    fun setReduceAnimations(value: Boolean) {}
    fun setSpectrum(value: Boolean) {}
    fun setGlowEffects(value: Boolean) {}
    fun setHaptics(value: Boolean) {}
    fun setLanguage(choice: AppLanguageChoice) {}
    fun pinWidget(large: Boolean) {}
}

/** Noms des douze teintes fixes, dans l'ordre de [CalmPalettes.FixedAccents]. */
private val FixedAccentNames = listOf(
    R.string.settings_accent_color_vermillon,
    R.string.settings_accent_color_amber,
    R.string.settings_accent_color_green,
    R.string.settings_accent_color_teal,
    R.string.settings_accent_color_blue,
    R.string.settings_accent_color_indigo,
    R.string.settings_accent_color_magenta,
    R.string.settings_accent_color_graphite,
    R.string.accent_coral,
    R.string.accent_saffron,
    R.string.accent_lagoon,
    R.string.accent_orchid,
)

@Composable
fun AppearanceSettingsScreen(state: AppearanceSettingsState, actions: AppearanceSettingsActions, modifier: Modifier = Modifier) {
    val s = state.settings
    val page = SettingsPage.APPEARANCE
    val editingHome = rememberSaveable { mutableStateOf(false) }
    if (editingHome.value) {
        HomeLayoutSheet(s.homeLayout, { editingHome.value = false }, actions::setHomeLayout)
    }
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        SettingsSection(page, "theme") {
            LinkRow(
                title = stringResource(R.string.a95_calendar),
                subtitle = fr.synxio.player.ui.theme.calm.LocalSeason.current?.title ?: stringResource(R.string.a95_normal),
                onClick = actions::openCalendar,
            )
            val modes = CalmThemeMode.entries
            ChipsSetting(
                title = stringResource(R.string.settings_theme_mode_title),
                options = modes.map { it.label() },
                selectedIndex = modes.indexOf(s.themeMode),
                onSelect = { actions.setThemeMode(modes[it]) },
            )
            val sources = AccentSource.entries.filter { it != AccentSource.MATERIAL_YOU || state.materialYouAvailable }
            ChipsSetting(
                title = stringResource(R.string.settings_accent_title),
                options = sources.map { it.label() },
                selectedIndex = sources.indexOf(s.accentSource),
                onSelect = { actions.setAccentSource(sources[it]) },
            )
            if (s.accentSource == AccentSource.FIXED) {
                FixedAccentPicker(selected = s.accentFixed, onSelect = actions::setAccentFixed)
            }
        }

        SettingsSection(page, "display") {
            LinkRow(
                title = stringResource(R.string.layout_home),
                subtitle = stringResource(R.string.layout_hint),
                onClick = { editingHome.value = true },
            )
            SwitchRow(
                title = stringResource(R.string.rows_compact),
                subtitle = stringResource(R.string.rows_compact_help),
                checked = s.compactRows,
                onCheckedChange = actions::setCompactRows,
            )
            SwitchRow(
                title = stringResource(R.string.pick_quick),
                subtitle = stringResource(R.string.pick_quick_help),
                checked = s.quickPlaylist,
                onCheckedChange = actions::setQuickPlaylist,
            )
            SliderRow(
                title = stringResource(R.string.settings_album_columns_title),
                value = s.albumGridColumns.toFloat(),
                onValueChange = { actions.setAlbumColumns(it.toInt()) },
                valueLabel = pluralStringResource(R.plurals.settings_album_columns_count, s.albumGridColumns, s.albumGridColumns),
                valueRange = 2f..4f,
                steps = 1,
            )
            SettingNote(stringResource(R.string.settings_album_columns_subtitle))
        }

        SettingsSection(page, "motion") {
            SwitchRow(
                title = stringResource(R.string.settings_glow_effects_title),
                subtitle = stringResource(R.string.settings_glow_effects_subtitle),
                checked = s.glowEffects,
                onCheckedChange = actions::setGlowEffects,
            )
        }

        SettingsSection(page, "player") {
            SwitchRow(
                title = stringResource(R.string.settings_player_tint_title),
                subtitle = stringResource(R.string.settings_player_tint_subtitle),
                checked = s.playerTint,
                onCheckedChange = actions::setPlayerTint,
            )
            SwitchRow(
                title = stringResource(R.string.fluid_spectrum),
                subtitle = stringResource(R.string.fluid_spectrum_hint),
                checked = s.spectrumEnabled,
                enabled = s.glowEffects && !CalmTheme.reduceMotion,
                onCheckedChange = actions::setSpectrum,
            )
            SwitchRow(
                title = stringResource(R.string.settings_keep_screen_on_title),
                subtitle = stringResource(R.string.settings_keep_screen_on_subtitle),
                checked = s.keepScreenOnNowPlaying,
                onCheckedChange = actions::setKeepScreenOn,
            )
            if (state.accelerometerAvailable) {
                SwitchRow(
                    title = stringResource(R.string.settings_center_gesture),
                    subtitle = stringResource(R.string.settings_center_gesture_desc),
                    checked = s.shakeToSkip,
                    onCheckedChange = actions::setShakeToSkip,
                )
            }
        }

        SettingsSection(page, "accessibility") {
            val sizes = TextSize.entries
            ChipsSetting(
                title = stringResource(R.string.settings_text_size_title),
                options = sizes.map { it.label() },
                selectedIndex = sizes.indexOfFirst { it.name == s.textSize }.takeIf { it >= 0 } ?: sizes.indexOf(TextSize.NORMAL),
                onSelect = { actions.setTextSize(sizes[it]) },
            )
            SwitchRow(
                title = stringResource(R.string.settings_reduce_animations_title),
                subtitle = stringResource(R.string.settings_reduce_animations_subtitle),
                checked = s.reduceAnimations,
                onCheckedChange = actions::setReduceAnimations,
            )
            SwitchRow(
                title = stringResource(R.string.settings_haptics_title),
                subtitle = stringResource(R.string.settings_haptics_subtitle),
                checked = s.hapticsEnabled,
                onCheckedChange = actions::setHaptics,
            )
        }

        SettingsSection(page, "language") {
            val languages = AppLanguageChoice.entries
            ChipsSetting(
                title = stringResource(R.string.settings_language_title),
                subtitle = stringResource(languageDescription(state.language)),
                options = languages.map { stringResource(languageLabel(it)) },
                selectedIndex = languages.indexOf(state.language),
                onSelect = { actions.setLanguage(languages[it]) },
            )
        }

        SettingsSection(page, "widgets") {
            LinkRow(
                title = stringResource(R.string.settings_widget_compact_title),
                subtitle = stringResource(R.string.settings_widget_compact_subtitle),
                onClick = { actions.pinWidget(large = false) },
            )
            LinkRow(
                title = stringResource(R.string.settings_widget_large_title),
                subtitle = stringResource(R.string.settings_widget_large_subtitle),
                onClick = { actions.pinWidget(large = true) },
            )
        }
    }
}

@StringRes
private fun languageLabel(choice: AppLanguageChoice): Int = when (choice) {
    AppLanguageChoice.SYSTEM -> R.string.settings_language_system
    AppLanguageChoice.FRENCH -> R.string.settings_language_french
    AppLanguageChoice.ENGLISH -> R.string.settings_language_english
}

@StringRes
private fun languageDescription(choice: AppLanguageChoice): Int = when (choice) {
    AppLanguageChoice.SYSTEM -> R.string.settings_language_system_description
    AppLanguageChoice.FRENCH -> R.string.settings_language_french_description
    AppLanguageChoice.ENGLISH -> R.string.settings_language_english_description
}

/** Les douze teintes fixes en pastilles ; la choisie porte une coche. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FixedAccentPicker(selected: Int, onSelect: (Int) -> Unit) {
    val c = CalmTheme.colors
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = LocalRowInset.current, vertical = Space.s)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        CalmPalettes.FixedAccents.forEachIndexed { index, (light, dark) ->
            val color = if (c.isDark) dark else light
            val name = stringResource(FixedAccentNames[index])
            val isSelected = index == selected
            Box(
                Modifier
                    .size(Space.touchTarget)
                    .semantics { contentDescription = name }
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .background(color, CircleShape)
                        .then(if (isSelected) Modifier.border(2.dp, c.ink, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (color.luminance() > 0.179f) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
