package fr.synxio.player.ui.screens.settings

import androidx.compose.foundation.layout.Column
import fr.synxio.player.ui.design.LocalRowInset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import fr.synxio.player.R
import fr.synxio.player.buds.BudsConnectSource
import fr.synxio.player.buds.BudsState
import fr.synxio.player.buds.BudsTapAction
import fr.synxio.player.buds.SpatialStatus
import fr.synxio.player.core.car.CarPlaySource
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/**
 * Voiture connectée et appareils appairés à cocher. Sans BLUETOOTH_CONNECT, la première
 * ligne demande la permission, comme celle des Galaxy Buds.
 */
@Composable
internal fun CarsSettings(state: ConnectionsSettingsState, actions: ConnectionsSettingsActions) {
    val status = state.car?.let { stringResource(R.string.settings_car_connected, it.name) }
        ?: stringResource(R.string.settings_car_none)
    if (!state.bluetoothPermitted) {
        SettingRow(title = status, subtitle = stringResource(R.string.settings_car_permission_hint), onClick = actions::requestBluetooth)
        return
    }
    SettingRow(title = status, subtitle = stringResource(R.string.settings_car_devices_hint), onClick = actions::refreshBonded)
    for (device in state.bonded) {
        SwitchRow(
            title = device.name,
            subtitle = device.address,
            checked = device.address in state.settings.carAddresses,
            onCheckedChange = { actions.setCarChosen(device.address, it) },
        )
    }
    if (state.bonded.isEmpty()) {
        val noBonded = stringResource(R.string.settings_car_no_bonded_title)
        SettingRow(title = noBonded, subtitle = stringResource(R.string.settings_car_no_bonded_subtitle))
    }
}

/** À la connexion de la voiture : proposer le mode, lancer la lecture (et quoi), ouvrir le mode. */
@Composable
internal fun CarConnectSettings(state: ConnectionsSettingsState, actions: ConnectionsSettingsActions) {
    val s = state.settings
    SwitchRow(
        title = stringResource(R.string.settings_car_notify_title),
        subtitle = stringResource(R.string.settings_car_notify_subtitle),
        checked = s.carNotify,
        onCheckedChange = actions::setCarNotify,
    )
    SwitchRow(
        title = stringResource(R.string.settings_car_autoplay_title),
        subtitle = stringResource(R.string.settings_car_autoplay_subtitle),
        checked = s.carAutoPlay,
        onCheckedChange = actions::setCarAutoPlay,
    )
    if (s.carAutoPlay) {
        val sources = CarPlaySource.entries
        ChipsSetting(
            title = stringResource(R.string.settings_car_source_title),
            options = sources.map { stringResource(it.labelRes) },
            selectedIndex = sources.indexOf(s.carPlaySource),
            onSelect = { actions.setCarPlaySource(sources[it]) },
        )
        if (s.carPlaySource == CarPlaySource.PLAYLIST) {
            val choices = state.playlists.filter { it.songs.isNotEmpty() }.take(12)
            if (choices.isEmpty()) {
                val none = stringResource(R.string.settings_car_no_playlist_title)
                SettingRow(title = none, subtitle = stringResource(R.string.settings_car_no_playlist_subtitle))
            } else {
                ChipsSetting(
                    title = stringResource(R.string.settings_catalog_car_playlist),
                    options = choices.map { it.name },
                    selectedIndex = choices.indexOfFirst { it.id == s.carPlaylistId }.coerceAtLeast(0),
                    onSelect = { actions.setCarPlaylistId(choices[it].id) },
                )
            }
        }
    }
    SwitchRow(
        title = stringResource(R.string.settings_car_open_drive_title),
        subtitle = stringResource(R.string.settings_car_open_drive_subtitle),
        checked = s.carOpenDriveMode,
        onCheckedChange = actions::setCarOpenDriveMode,
    )
}

/** Galaxy Buds : état, correction, gestes, connexion, batterie, son 360, réduction de bruit. */
@Composable
internal fun BudsSettings(state: ConnectionsSettingsState, actions: ConnectionsSettingsActions) {
    val s = state.settings
    val permitted = state.bluetoothPermitted
    BudsStatus(state.buds, permitted, actions::requestBluetooth)
    SwitchRow(
        title = stringResource(R.string.settings_buds_auto_eq_title),
        subtitle = stringResource(R.string.settings_buds_auto_eq_subtitle),
        checked = s.budsAutoEq,
        onCheckedChange = actions::setBudsAutoEq,
    )
    TapActionSetting(
        title = stringResource(R.string.settings_buds_double_tap_title),
        defaultLabel = stringResource(R.string.settings_buds_double_tap_default),
        selected = s.budsDoubleTap,
        onSelect = actions::setBudsDoubleTap,
    )
    TapActionSetting(
        title = stringResource(R.string.settings_buds_triple_tap_title),
        defaultLabel = stringResource(R.string.settings_buds_triple_tap_default),
        selected = s.budsTripleTap,
        onSelect = actions::setBudsTripleTap,
    )
    val connectSources = BudsConnectSource.entries
    ChipsSetting(
        title = stringResource(R.string.settings_buds_connect_title),
        options = connectSources.map { stringResource(it.labelRes) },
        selectedIndex = connectSources.indexOf(s.budsConnectSource),
        onSelect = { actions.setBudsConnectSource(connectSources[it]) },
    )
    SwitchRow(
        title = stringResource(R.string.settings_buds_battery_alert_title),
        subtitle = stringResource(
            if (permitted) R.string.settings_buds_battery_alert_subtitle else R.string.settings_buds_battery_alert_permission,
        ),
        checked = s.budsBatteryAlert && permitted,
        onCheckedChange = { on ->
            if (on && !permitted) actions.requestBluetooth()
            actions.setBudsBatteryAlert(on)
        },
    )
    SwitchRow(
        title = stringResource(R.string.settings_buds_spatial_title),
        subtitle = state.spatial.describe(),
        checked = s.spatialAudio,
        onCheckedChange = actions::setSpatialAudio,
    )
    LinkRow(
        title = stringResource(R.string.settings_buds_anc_title),
        subtitle = stringResource(if (state.wearableInstalled) R.string.settings_buds_anc_subtitle else R.string.settings_buds_anc_install),
        onClick = actions::openWearable,
    )
}

/** Écouteurs connectés, batterie et codec ; sans permission, la ligne la demande. */
@Composable
private fun BudsStatus(buds: BudsState?, permitted: Boolean, onAskPermission: () -> Unit) {
    val heading = buds?.model?.displayName ?: stringResource(R.string.settings_buds_none)
    val details = buds?.let { b ->
        listOfNotNull(
            b.batteryPercent?.let { stringResource(R.string.settings_buds_battery, it) },
            b.codec?.let { stringResource(R.string.settings_buds_codec, it) },
        ).joinToString(" · ").ifEmpty {
            if (permitted) stringResource(R.string.settings_buds_details_pending) else null
        }
    }
    val summary = if (permitted) details ?: stringResource(R.string.settings_buds_connect_hint)
    else listOfNotNull(details, stringResource(R.string.settings_buds_permission_hint)).joinToString(" · ")
    if (!permitted) {
        SettingRow(title = heading, subtitle = summary, onClick = onAskPermission)
    } else {
        val c = CalmTheme.colors
        Column(Modifier.fillMaxWidth().padding(horizontal = LocalRowInset.current, vertical = Space.m).semantics(mergeDescendants = true) {}) {
            Text(heading, style = CalmTheme.type.body, color = c.ink)
            Text(summary, style = CalmTheme.type.caption, color = c.inkMuted)
        }
    }
}

/** Action d'un toucher ; « par défaut » porte le nom de ce que fait le firmware. */
@Composable
private fun TapActionSetting(title: String, defaultLabel: String, selected: BudsTapAction, onSelect: (BudsTapAction) -> Unit) {
    val actions = BudsTapAction.entries
    ChipsSetting(
        title = title,
        options = actions.map { if (it == BudsTapAction.DEFAULT) defaultLabel else stringResource(it.labelRes) },
        selectedIndex = actions.indexOf(selected),
        onSelect = { onSelect(actions[it]) },
    )
}

@Composable
private fun SpatialStatus.describe(): String = stringResource(
    when {
        !supported -> R.string.settings_spatial_unsupported
        !available -> R.string.settings_spatial_unavailable
        !enabled -> R.string.settings_spatial_disabled
        headTracking -> R.string.settings_spatial_head_tracking
        else -> R.string.settings_spatial_active
    },
)
