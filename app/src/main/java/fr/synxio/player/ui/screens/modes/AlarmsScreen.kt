package fr.synxio.player.ui.screens.modes

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.alarm.AlarmSchedule
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.db.AlarmEntity
import fr.synxio.player.data.db.AlarmSource
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SheetButtons
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.screens.tools.CenteredFill
import fr.synxio.player.ui.screens.tools.ChipFlow
import fr.synxio.player.ui.screens.tools.ToolFooter
import fr.synxio.player.ui.screens.tools.ToolNote
import fr.synxio.player.ui.screens.tools.ToolPage
import fr.synxio.player.ui.screens.tools.ToolSection
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.AlarmsViewModel
import fr.synxio.player.ui.viewmodel.AppViewModel
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlin.math.roundToInt

/** Réveil proposé à la création : 7 h, jours de semaine, favoris, montée d'une minute. */
internal val NEW_ALARM = AlarmEntity(
    hour = 7,
    minute = 0,
    days = AlarmSchedule.WEEKDAYS,
    source = AlarmSource.FAVORITES.name,
    playlistId = null,
    rampSeconds = 60,
    enabled = true,
)

/** Réglages en cours d'un réveil, le temps de la feuille. */
data class AlarmDraft(
    val hour: Int,
    val minute: Int,
    val days: Int,
    val source: AlarmSource,
    val playlistId: Long?,
    val rampSeconds: Int,
) {
    /** Une playlist doit être choisie quand elle est la source. */
    val canSave: Boolean get() = source != AlarmSource.PLAYLIST || playlistId != null

    fun applyTo(initial: AlarmEntity): AlarmEntity = initial.copy(
        hour = hour,
        minute = minute,
        days = days,
        source = source.name,
        playlistId = if (source == AlarmSource.PLAYLIST) playlistId else null,
        rampSeconds = rampSeconds,
    )

    companion object {
        fun from(alarm: AlarmEntity, playlists: List<Playlist>) = AlarmDraft(
            hour = alarm.hour,
            minute = alarm.minute,
            days = alarm.days,
            source = alarm.sourceKind,
            playlistId = alarm.playlistId ?: playlists.firstOrNull()?.id,
            rampSeconds = alarm.rampSeconds,
        )
    }
}

data class AlarmsState(
    val alarms: List<AlarmEntity> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val exactAllowed: Boolean = true,
    /** « dans 7 h 12 min » par réveil actif : la question qu'on se pose en le réglant. */
    val until: Map<Long, String> = emptyMap(),
)

class AlarmsActions(
    val onBack: () -> Unit = {},
    val onToggle: (AlarmEntity, Boolean) -> Unit = { _, _ -> },
    val onSave: (AlarmEntity) -> Unit = {},
    val onDelete: (AlarmEntity) -> Unit = {},
    val onTry: (AlarmEntity) -> Unit = {},
    val onAllowExact: () -> Unit = {},
)

/** Réveils en musique : la liste, et une feuille pour en régler un. Supprimer s'annule depuis la barre de messages. */
@Composable
fun AlarmsScreen(state: AlarmsState, actions: AlarmsActions, modifier: Modifier = Modifier) {
    var editing by remember { mutableStateOf<AlarmEntity?>(null) }
    ToolPage(stringResource(R.string.player_alarms_title), actions.onBack, modifier) {
        if (state.alarms.isEmpty()) {
            CenteredFill {
                EmptyState(
                    title = stringResource(R.string.player_alarms_empty_title),
                    message = stringResource(R.string.player_alarms_empty_subtitle),
                    icon = Icons.Rounded.Alarm,
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(state.alarms, key = { it.id }) { alarm ->
                    AlarmRow(
                        alarm = alarm,
                        playlistName = state.playlists.firstOrNull { it.id == alarm.playlistId }?.name,
                        until = state.until[alarm.id].takeIf { alarm.enabled },
                        onToggle = { actions.onToggle(alarm, it) },
                        onOpen = { editing = alarm },
                    )
                    HorizontalDivider(color = CalmTheme.colors.hairline)
                }
            }
        }
        if (!state.exactAllowed) {
            ToolNote(stringResource(R.string.player_alarms_inexact_body))
            CalmTextButton(stringResource(R.string.player_alarms_inexact_action), actions.onAllowExact, Modifier.padding(horizontal = Space.s))
        }
        ToolFooter {
            PrimaryButton(stringResource(R.string.player_alarms_new), { editing = NEW_ALARM }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
        }
    }
    editing?.let { alarm ->
        AlarmEditorSheet(
            initial = alarm,
            playlists = state.playlists,
            onDismiss = { editing = null },
            onSave = { actions.onSave(it); editing = null },
            onDelete = { actions.onDelete(alarm); editing = null },
            onTry = { actions.onTry(alarm); editing = null },
        )
    }
}

@Composable
private fun AlarmRow(alarm: AlarmEntity, playlistName: String?, until: String?, onToggle: (Boolean) -> Unit, onOpen: () -> Unit) {
    val c = CalmTheme.colors
    val ink = if (alarm.enabled) c.ink else c.inkFaint
    val time = "%02d:%02d".format(alarm.hour, alarm.minute)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(horizontal = Space.screen, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(time, style = CalmTheme.type.display.tabular(), color = ink)
            Text(AlarmSchedule.daysText(alarm.days, AppLocale.current()).resolve(), style = CalmTheme.type.bodyStrong, color = ink)
            Text(sourceLabel(alarm, playlistName), style = CalmTheme.type.body, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (until != null) Text(stringResource(R.string.player_alarms_rings, until), style = CalmTheme.type.caption, color = c.inkMuted)
        }
        Switch(
            checked = alarm.enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.semantics { contentDescription = time },
            colors = SwitchDefaults.colors(
                checkedThumbColor = c.onAccent,
                checkedTrackColor = c.accent,
                uncheckedThumbColor = c.inkMuted,
                uncheckedTrackColor = c.surfaceSunken,
                uncheckedBorderColor = c.hairline,
            ),
        )
    }
}

@Composable
private fun sourceLabel(alarm: AlarmEntity, playlistName: String?): String =
    if (alarm.sourceKind == AlarmSource.PLAYLIST && playlistName != null) stringResource(R.string.player_alarms_source_playlist, playlistName)
    else stringResource(alarm.sourceKind.labelRes)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorSheet(
    initial: AlarmEntity,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDelete: () -> Unit,
    onTry: () -> Unit,
) {
    val c = CalmTheme.colors
    val time = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    var draft by remember { mutableStateOf(AlarmDraft.from(initial, playlists)) }
    val isNew = initial.id == 0L
    val locale = AppLocale.current()
    CalmSheet(onDismiss = onDismiss, title = stringResource(if (isNew) R.string.player_alarms_new else R.string.player_alarms_edit)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = time,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = c.surfaceSunken,
                        selectorColor = c.accent,
                        containerColor = c.surface,
                        clockDialSelectedContentColor = c.onAccent,
                        clockDialUnselectedContentColor = c.ink,
                        timeSelectorSelectedContainerColor = c.accent,
                        timeSelectorUnselectedContainerColor = c.surfaceSunken,
                        timeSelectorSelectedContentColor = c.onAccent,
                        timeSelectorUnselectedContentColor = c.ink,
                    ),
                )
            }
            ToolSection(stringResource(R.string.player_alarms_days))
            ChipFlow {
                DayOfWeek.entries.forEach { day ->
                    CalmChip(
                        label = day.getDisplayName(TextStyle.SHORT, locale).removeSuffix("."),
                        selected = AlarmSchedule.has(draft.days, day),
                        onClick = { draft = draft.copy(days = draft.days xor AlarmSchedule.bit(day)) },
                        role = Role.Checkbox,
                    )
                }
            }
            ToolNote(
                if (draft.days == 0) stringResource(R.string.player_alarms_no_day)
                else AlarmSchedule.daysText(draft.days, locale).resolve(),
            )
            ToolSection(stringResource(R.string.player_alarms_music))
            ChipFlow {
                AlarmSource.entries.filter { it != AlarmSource.PLAYLIST || playlists.isNotEmpty() }.forEach { option ->
                    CalmChip(stringResource(option.labelRes), draft.source == option, { draft = draft.copy(source = option) })
                }
            }
            if (draft.source == AlarmSource.PLAYLIST) {
                Column(Modifier.selectableGroup()) {
                    playlists.forEach { playlist ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = Space.touchTarget)
                                .selectable(selected = draft.playlistId == playlist.id, role = Role.RadioButton) {
                                    draft = draft.copy(playlistId = playlist.id)
                                }
                                .padding(horizontal = Space.screen),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.m),
                        ) {
                            RadioButton(
                                selected = draft.playlistId == playlist.id,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(selectedColor = c.accent, unselectedColor = c.inkMuted),
                            )
                            Text(playlist.name, style = CalmTheme.type.body, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            val seconds = draft.rampSeconds
            SliderRow(
                title = stringResource(R.string.player_alarms_ramp),
                value = seconds.toFloat(),
                onValueChange = { draft = draft.copy(rampSeconds = it.roundToInt()) },
                valueLabel = if (seconds == 0) stringResource(R.string.player_alarms_ramp_none)
                else stringResource(R.string.player_alarms_ramp_seconds, seconds),
                valueRange = 0f..120f,
                steps = 7,
            )
            SheetButtons {
                if (!isNew) {
                    CalmTextButton(stringResource(R.string.common_action_delete), onDelete)
                    CalmTextButton(stringResource(R.string.player_alarms_try), onTry)
                }
                Spacer(Modifier.weight(1f))
                PrimaryButton(
                    stringResource(R.string.common_action_save),
                    { onSave(draft.copy(hour = time.hour, minute = time.minute).applyTo(initial)) },
                    enabled = draft.canSave,
                )
            }
            Spacer(Modifier.height(Space.l))
        }
    }
}

/**
 * Route des réveils : messages relayés à la barre de l'app, suppression annulable (le réveil
 * revient avec son identifiant et sa programmation), autorisation des réveils exacts relue au retour
 * et réveils reprogrammés selon elle.
 */
@Composable
fun AlarmsRoute(appViewModel: AppViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel: AlarmsViewModel = hiltViewModel()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var exactAllowed by remember { mutableStateOf(viewModel.canScheduleExact()) }
    LifecycleResumeEffect(Unit) {
        exactAllowed = viewModel.canScheduleExact()
        viewModel.onScreenResumed()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) { viewModel.messages.collect { appViewModel.showMessage(it) } }
    val deleted = stringResource(R.string.player_alarm_msg_deleted)
    AlarmsScreen(
        state = AlarmsState(
            alarms = alarms,
            playlists = playlists,
            exactAllowed = exactAllowed,
            until = alarms.filter { it.enabled }.associate { it.id to viewModel.untilLabel(it) },
        ),
        actions = AlarmsActions(
            onBack = onBack,
            onToggle = viewModel::setEnabled,
            onSave = { viewModel.save(it) },
            onDelete = { alarm ->
                viewModel.delete(alarm)
                appViewModel.showUndo(deleted) { viewModel.restore(alarm) }
            },
            onTry = viewModel::tryNow,
            onAllowExact = {
                // Réglage système « Alarmes et rappels » : Android 12+, seul cas où la mention apparaît.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null)),
                        )
                    }
                }
            },
        ),
        modifier = modifier,
    )
}
