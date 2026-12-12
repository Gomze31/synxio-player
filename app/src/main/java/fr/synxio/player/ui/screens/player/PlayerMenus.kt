package fr.synxio.player.ui.screens.player

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.RingtoneHelper
import fr.synxio.player.data.model.Song
import fr.synxio.player.playback.AbLoopState
import fr.synxio.player.store.StoreFeatures
import fr.synxio.player.ui.components.StarRating
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.screens.library.ConfirmSheet
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Actions du menu du titre (en-tête du lecteur). Chaque action ferme la feuille. */
internal class PlayerSongMenuActions(
    val onAddToPlaylist: () -> Unit,
    val onOpenAlbum: () -> Unit,
    val onOpenArtist: () -> Unit,
    val onEditTags: () -> Unit,
    val onShare: () -> Unit,
    val onTrim: () -> Unit,
    val onDelete: () -> Unit,
)

/**
 * Menu du titre en cours : format et débit, note (titres de la bibliothèque), playlist, album,
 * artiste, tags, carte à partager, sonnerie, découpe (version GitHub) et suppression du fichier.
 */
@Composable
internal fun PlayerSongMenuSheet(
    song: Song,
    rating: Int,
    onRate: (Int) -> Unit,
    actions: PlayerSongMenuActions,
    onDismiss: () -> Unit,
) {
    val c = CalmTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Sonnerie sans l'autorisation « Modifier les paramètres système » : on explique dans la
    // feuille et on laisse choisir d'aller aux réglages.
    var ringtoneNeedsPermission by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    fun run(action: () -> Unit) { action(); onDismiss() }

    CalmSheet(onDismiss = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(
                Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Artwork(song.artworkUri, 52.dp)
                Column(Modifier.weight(1f)) {
                    Text(song.title, style = CalmTheme.type.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${song.extension} · ~${song.approxBitrateKbps} kb/s",
                        style = CalmTheme.type.caption.copy(fontFeatureSettings = "tnum"),
                        color = c.inkMuted,
                        maxLines = 1,
                    )
                }
            }
            // Hors flux et radios : la note est attachée à un titre de la bibliothèque.
            if (song.id > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Space.screen),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.player_menu_rating), style = CalmTheme.type.body, color = c.ink, modifier = Modifier.weight(1f))
                    StarRating(rating = rating, onRate = onRate, starSize = 30.dp)
                }
            }
            MenuRow(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.song_sheet_add_to_playlist)) { run(actions.onAddToPlaylist) }
            MenuRow(Icons.Rounded.Album, stringResource(R.string.song_sheet_go_to_album)) { run(actions.onOpenAlbum) }
            MenuRow(Icons.Rounded.Person, stringResource(R.string.song_sheet_go_to_artist)) { run(actions.onOpenArtist) }
            MenuRow(Icons.Rounded.Edit, stringResource(R.string.song_sheet_edit_tags)) { run(actions.onEditTags) }
            MenuRow(Icons.Rounded.Share, stringResource(R.string.player_menu_share_card)) { run(actions.onShare) }
            MenuRow(Icons.Rounded.RingVolume, stringResource(R.string.player_menu_set_ringtone)) {
                if (RingtoneHelper.hasWriteSettingsPermission(context)) {
                    scope.launch(Dispatchers.IO) { RingtoneHelper.setAsRingtone(context, song) }
                    onDismiss()
                } else {
                    ringtoneNeedsPermission = true
                }
            }
            if (ringtoneNeedsPermission) {
                Text(
                    stringResource(R.string.player_ringtone_permission),
                    style = CalmTheme.type.body,
                    color = c.inkMuted,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.xs),
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = Space.s), horizontalArrangement = Arrangement.End) {
                    CalmTextButton(stringResource(R.string.player_action_later), { ringtoneNeedsPermission = false })
                    CalmTextButton(stringResource(R.string.player_action_open_settings), {
                        context.startActivity(RingtoneHelper.getWriteSettingsIntent(context))
                        onDismiss()
                    })
                }
            }
            // La découpe passe par le FFmpeg de youtubedl-android : version GitHub seulement.
            if (StoreFeatures.TRIM) {
                MenuRow(Icons.Rounded.ContentCut, stringResource(R.string.player_menu_trim)) { run(actions.onTrim) }
            }
            MenuRow(Icons.Rounded.Delete, stringResource(R.string.player_menu_delete_file), destructive = true) {
                // Android 11+ affiche sa propre confirmation (corbeille système) ; avant, on confirme.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) run(actions.onDelete) else confirmDelete = true
            }
        }
    }
    if (confirmDelete) {
        ConfirmSheet(
            title = stringResource(R.string.song_sheet_delete_title),
            message = stringResource(R.string.song_sheet_delete_message, song.title),
            confirmLabel = stringResource(R.string.common_action_delete),
            onDismiss = { confirmDelete = false },
            onConfirm = { confirmDelete = false; run(actions.onDelete) },
        )
    }
}

/** Options d'écoute (« Plus ») : vitesse, égaliseur, karaoké, boucle A-B, modes Voiture et Soirée. */
@Composable
internal fun PlayerMoreSheet(
    speed: Float,
    karaoke: Boolean,
    abLoop: AbLoopState,
    onSpeed: () -> Unit,
    onEqualizer: () -> Unit,
    onKaraoke: () -> Unit,
    onAbLoop: () -> Unit,
    onDriveMode: () -> Unit,
    onPartyMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    fun run(action: () -> Unit) { action(); onDismiss() }
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.player_more_title)) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            MenuRow(Icons.Rounded.Speed, stringResource(R.string.player_menu_speed), subtitle = "${trimRatio(speed)}×") { run(onSpeed) }
            MenuRow(Icons.Rounded.Equalizer, stringResource(R.string.player_eq_title)) { run(onEqualizer) }
            MenuRow(
                Icons.Rounded.Mic,
                stringResource(R.string.player_menu_karaoke),
                subtitle = stringResource(if (karaoke) R.string.common_state_on else R.string.common_state_off),
            ) { run(onKaraoke) }
            MenuRow(
                Icons.Rounded.Repeat,
                stringResource(R.string.player_menu_ab_loop),
                subtitle = when (abLoop) {
                    AbLoopState.OFF -> null
                    AbLoopState.START_SET -> stringResource(R.string.player_msg_loop_start_set)
                    AbLoopState.LOOPING -> stringResource(R.string.player_msg_loop_active)
                },
            ) { run(onAbLoop) }
            MenuRow(Icons.Rounded.DirectionsCar, stringResource(R.string.player_menu_car)) { run(onDriveMode) }
            MenuRow(Icons.Rounded.Celebration, stringResource(R.string.you_party)) { run(onPartyMode) }
        }
    }
}

private fun trimRatio(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()

/** Ligne d'action de feuille : 56 dp, icône et libellé, en `danger` si destructrice. */
@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val c = CalmTheme.colors
    val ink = if (destructive) c.danger else c.ink
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.screen, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
    ) {
        Icon(icon, contentDescription = null, tint = if (destructive) c.danger else c.inkMuted, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = CalmTheme.type.body, color = ink)
            if (subtitle != null) Text(subtitle, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2)
        }
    }
}
