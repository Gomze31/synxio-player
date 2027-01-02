package fr.synxio.player.ui.screens.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.repo.*
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.LocalSeason
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.label
import fr.synxio.player.ui.viewmodel.AppViewModel

@Composable
internal fun CalendarSettings(vm: AppViewModel, dismiss: () -> Unit) {
    val calendar by vm.calendar.collectAsStateWithLifecycle()
    val active = LocalSeason.current?.occasion
    var style by remember { mutableStateOf<Occasion?>(null) }
    var dates by remember { mutableStateOf(false) }
    val selected = style
    when {
        dates -> DateSettings(calendar, { dates = false }) { value ->
            vm.changeCalendar { it.copy(birthday = value.birthday, event = value.event, start = value.start, end = value.end) }
        }
        selected != null -> StyleSettings(vm, selected, calendar.styles[selected] ?: Decoration()) { style = null }
        else -> CalmSheet(dismiss, title = stringResource(R.string.a95_calendar)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.m)) {
                SwitchRow(stringResource(R.string.a95_auto), calendar.automatic,
                    { checked -> vm.changeCalendar { it.copy(automatic = checked) } },
                    subtitle = stringResource(R.string.a95_calendar_hint))
                val options = listOf(null) + Occasion.entries
                val labels = options.map { it?.label() ?: stringResource(R.string.a95_normal) }
                ChipsSetting(
                    stringResource(R.string.a95_now), labels, options.indexOf(active),
                    { index -> vm.changeCalendar { it.copy(automatic = false, manual = options[index]) } },
                )
                LinkRow(stringResource(R.string.a95_edit_dates), { dates = true }, calendar.event.ifBlank { calendar.birthday })
                SettingNote(stringResource(R.string.a95_dates_info))
                ChipsSetting(
                    stringResource(R.string.a95_style), labels.drop(1), -1,
                    { index -> style = Occasion.entries[index] },
                )
            }
        }
    }
}

@Composable
private fun DateSettings(calendar: CalendarTheme, dismiss: () -> Unit, save: (CalendarTheme) -> Unit) {
    var birthday by remember { mutableStateOf(calendar.birthday.orEmpty()) }
    var name by remember { mutableStateOf(calendar.event) }
    var start by remember { mutableStateOf(calendar.start.orEmpty()) }
    var end by remember { mutableStateOf(calendar.end.orEmpty()) }
    val valid = (birthday.isBlank() || parseDay(birthday) != null) &&
        ((name.isBlank() && start.isBlank() && end.isBlank()) ||
            (name.isNotBlank() && parseDay(start) != null && parseDay(end) != null))
    CalmSheet(dismiss, title = stringResource(R.string.a95_edit_dates)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.s)) {
            CalmTextField(birthday, { birthday = it.take(5) }, stringResource(R.string.a95_birthday_date))
            CalmTextField(name, { name = it.take(48) }, stringResource(R.string.a95_event_name))
            CalmTextField(start, { start = it.take(5) }, stringResource(R.string.a95_first))
            CalmTextField(end, { end = it.take(5) }, stringResource(R.string.a95_last))
            if (!valid) SettingNote(stringResource(R.string.a95_invalid_date))
            PrimaryButton(stringResource(R.string.common_action_save), {
                save(calendar.copy(birthday = birthday.trim().ifBlank { null }, event = name.trim(),
                    start = start.trim().ifBlank { null }, end = end.trim().ifBlank { null }))
                dismiss()
            }, Modifier.fillMaxWidth(), enabled = valid)
        }
    }
}

@Composable
private fun StyleSettings(vm: AppViewModel, occasion: Occasion, style: Decoration, dismiss: () -> Unit) {
    val context = LocalContext.current
    val error = stringResource(R.string.a95_invalid)
    fun update(change: (Decoration) -> Decoration) {
        vm.changeCalendar { calendar ->
            val old = calendar.styles[occasion] ?: Decoration()
            calendar.copy(styles = calendar.styles + (occasion to change(old)))
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                update { it.copy(image = uri.toString(), background = true) }
            } catch (_: SecurityException) {
                vm.showMessage(error)
            }
        }
    }
    val colors = fr.synxio.player.ui.theme.calm.seasonalColors
    CalmSheet(dismiss, title = occasion.label()) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.m)) {
            ChipsSetting(stringResource(R.string.a95_color), listOf(
                stringResource(R.string.a95_default), stringResource(R.string.a95_cyan),
                stringResource(R.string.a95_purple), stringResource(R.string.a95_gold),
                stringResource(R.string.a95_pink), stringResource(R.string.a95_green),
            ), colors.indexOf(style.color), { index -> update { it.copy(color = colors[index]) } })
            SwitchRow(stringResource(R.string.a95_background), style.background, { v -> update { it.copy(background = v) } })
            SwitchRow(stringResource(R.string.a95_illustration), style.illustration, { v -> update { it.copy(illustration = v) } })
            SwitchRow(stringResource(R.string.a95_motion), style.animation,
                { v -> update { it.copy(animation = v) } }, enabled = style.illustration)
            LinkRow(stringResource(R.string.a95_image), { picker.launch(arrayOf("image/*")) })
            if (style.image != null) {
                CalmTextButton(stringResource(R.string.a95_remove_image), { update { it.copy(image = null) } })
            }
        }
    }
}
