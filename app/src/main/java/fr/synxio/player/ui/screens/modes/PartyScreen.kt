package fr.synxio.player.ui.screens.modes

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.QRCodeHelper
import fr.synxio.player.playback.PartyControls
import fr.synxio.player.playback.PartyServer
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.screens.tools.ToolHeadline
import fr.synxio.player.ui.screens.tools.ToolNote
import fr.synxio.player.ui.screens.tools.ToolPage
import fr.synxio.player.ui.screens.tools.ToolSection
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.delay

private val QrSize = 232.dp

/** Étape du serveur de soirée. */
enum class PartyPhase { Off, Starting, Live }

internal fun partyPhase(enabled: Boolean, url: String?, hasQr: Boolean): PartyPhase = when {
    !enabled -> PartyPhase.Off
    url == null || !hasQr -> PartyPhase.Starting
    else -> PartyPhase.Live
}

data class PartyState(
    val enabled: Boolean = false,
    val startFailed: Boolean = false,
    val url: String? = null,
    val qr: ImageBitmap? = null,
    val guests: Int = 0,
    val controls: PartyControls = PartyControls(),
)

class PartyActions(
    val onBack: () -> Unit = {},
    val onToggle: () -> Unit = {},
    val onCopy: () -> Unit = {},
    val onOpen: () -> Unit = {},
    val onControls: ((PartyControls) -> PartyControls) -> Unit = {},
)

/**
 * Synxio Party : les invités rejoignent la soirée en scannant un QR code et pilotent la file
 * depuis leur navigateur ; l'hôte garde la main sur ce qu'ils peuvent faire.
 */
@Composable
fun PartyScreen(state: PartyState, actions: PartyActions, modifier: Modifier = Modifier) {
    val phase = partyPhase(state.enabled, state.url, state.qr != null)
    ToolPage(stringResource(R.string.player_party_title), actions.onBack, modifier) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            ToolHeadline(stringResource(R.string.player_party_headline))
            ToolNote(stringResource(R.string.player_party_intro))
            SwitchRow(
                title = stringResource(R.string.player_party_enable),
                checked = state.enabled,
                onCheckedChange = { actions.onToggle() },
            )
            StatusDot(phase, state.startFailed)
            when (phase) {
                PartyPhase.Off -> Box(Modifier.fillMaxWidth().padding(vertical = Space.xl), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.player_party_off_title),
                        message = stringResource(R.string.player_party_off_subtitle),
                        icon = Icons.Rounded.Celebration,
                    )
                }
                PartyPhase.Starting -> {
                    LoadingList(rows = 2)
                    ToolNote(stringResource(R.string.player_party_starting_hint))
                }
                PartyPhase.Live -> {
                    val url = state.url
                    val qr = state.qr
                    if (url != null && qr != null) LivePane(url, qr, actions)
                    Jukebox(state.guests, state.controls, actions.onControls)
                }
            }
            Spacer(Modifier.height(Space.xxl))
        }
    }
}

@Composable
private fun statusLabel(phase: PartyPhase, startFailed: Boolean): String = when (phase) {
    PartyPhase.Off -> stringResource(R.string.player_party_status_off)
    PartyPhase.Starting -> stringResource(if (startFailed) R.string.party_start_failed else R.string.player_party_status_starting)
    PartyPhase.Live -> stringResource(R.string.player_party_status_live)
}

/** Pastille d'état fixe : éteinte, en attente (ou en échec), en ligne. */
@Composable
private fun StatusDot(phase: PartyPhase, startFailed: Boolean) {
    val c = CalmTheme.colors
    val color = when (phase) {
        PartyPhase.Off -> c.inkFaint
        PartyPhase.Starting -> if (startFailed) c.danger else c.inkMuted
        PartyPhase.Live -> c.accent
    }
    val label = statusLabel(phase, startFailed)
    Row(
        Modifier.padding(horizontal = Space.screen).semantics {
            stateDescription = label
            liveRegion = LiveRegionMode.Polite
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(Space.s))
        Text(label, style = CalmTheme.type.caption, color = c.inkMuted)
    }
}

@Composable
private fun LivePane(url: String, qr: ImageBitmap, actions: PartyActions) {
    val c = CalmTheme.colors
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }
    ToolSection(stringResource(R.string.player_party_scan))
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Le QR reste sur fond blanc : c'est ce qu'attendent les lecteurs de codes.
        Box(
            Modifier.size(QrSize).clip(RoundedCornerShape(Radii.medium)).background(Color.White).padding(Space.m),
            contentAlignment = Alignment.Center,
        ) {
            Image(qr, contentDescription = stringResource(R.string.player_party_qr_description), modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(Space.l))
        Text(stringResource(R.string.player_party_or_share), style = CalmTheme.type.body, color = c.inkMuted)
        Text(url, style = CalmTheme.type.bodyStrong, color = c.ink, textAlign = TextAlign.Center, modifier = Modifier.padding(Space.s))
        Row(Modifier.padding(horizontal = Space.screen), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            PrimaryButton(
                stringResource(if (copied) R.string.player_party_link_copied else R.string.player_party_copy_link),
                { actions.onCopy(); copied = true },
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
            )
            SecondaryButton(stringResource(R.string.player_action_open), actions.onOpen, icon = Icons.Rounded.OpenInBrowser)
        }
    }
}

/** Ce que les invités peuvent faire ; le verrou coupe tout d'un coup. */
@Composable
private fun Jukebox(guests: Int, controls: PartyControls, onControls: ((PartyControls) -> PartyControls) -> Unit) {
    ToolSection(stringResource(R.string.party_jukebox_title))
    ToolNote(stringResource(R.string.party_guests_connected, guests), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    SwitchRow(
        title = stringResource(R.string.party_guests_add_title),
        subtitle = stringResource(R.string.party_guests_add_subtitle),
        checked = controls.guestsCanAdd,
        enabled = !controls.locked,
        onCheckedChange = { v -> onControls { it.copy(guestsCanAdd = v) } },
    )
    SwitchRow(
        title = stringResource(R.string.party_guests_vote_title),
        subtitle = stringResource(R.string.party_guests_vote_subtitle),
        checked = controls.guestsCanVote,
        enabled = !controls.locked,
        onCheckedChange = { v -> onControls { it.copy(guestsCanVote = v) } },
    )
    SwitchRow(
        title = stringResource(R.string.party_lock_title),
        subtitle = stringResource(R.string.party_lock_subtitle),
        checked = controls.locked,
        onCheckedChange = { v -> onControls { it.copy(locked = v) } },
    )
}

/** Route de la soirée : serveur, QR code, presse-papiers et navigateur ; invités relus toutes les 2 s. */
@Composable
fun PartyRoute(viewModel: AppViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val partyUrl by PartyServer.activeUrl.collectAsStateWithLifecycle()
    val startFailed by PartyServer.startFailed.collectAsStateWithLifecycle()
    val controls by PartyServer.controls.collectAsStateWithLifecycle()
    val url = partyUrl.takeIf { settings.partyEnabled }
    val qr = remember(url) { url?.let { QRCodeHelper.generate(it) }?.asImageBitmap() }
    var guests by remember { mutableIntStateOf(PartyServer.connectedGuests()) }
    LaunchedEffect(url) {
        while (url != null) {
            guests = PartyServer.connectedGuests()
            delay(2_000)
        }
    }
    val copiedMessage = stringResource(R.string.player_party_link_copied)
    val noBrowser = stringResource(R.string.player_party_no_browser)
    val clipLabel = stringResource(R.string.player_party_title)
    PartyScreen(
        state = PartyState(
            enabled = settings.partyEnabled,
            startFailed = startFailed,
            url = url,
            qr = qr,
            guests = guests,
            controls = controls,
        ),
        actions = PartyActions(
            onBack = onBack,
            onToggle = viewModel::togglePartyMode,
            onCopy = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText(clipLabel, url))
                viewModel.showMessage(copiedMessage)
            },
            onOpen = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    .onFailure { viewModel.showMessage(noBrowser) }
            },
            onControls = { PartyServer.updateControls(it) },
        ),
        modifier = modifier,
    )
}
