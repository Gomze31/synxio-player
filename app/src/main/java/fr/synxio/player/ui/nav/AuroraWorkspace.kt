package fr.synxio.player.ui.nav

import fr.synxio.player.ui.theme.calm.auroraAction
import fr.synxio.player.ui.theme.calm.auroraPanel
import fr.synxio.player.ui.theme.calm.AuroraPalette
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.playback.PlayerUiState
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.screens.library.LibraryChip
import fr.synxio.player.ui.screens.player.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.viewmodel.AppViewModel

@Composable
internal fun AuroraSidebar(
    selected: TopLevel?, select: (TopLevel) -> Unit, choose: (LibraryChip) -> Unit,
) {
    val c = CalmTheme.colors
    Column(Modifier.width(194.dp).fillMaxHeight().background(AuroraPalette.rail(c)).systemBarsPadding()
        .verticalScroll(rememberScrollState()).padding(12.dp)) {
        Row(Modifier.heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
            fr.synxio.design.SignatureMark(Modifier.size(34.dp), c.accent)
            Text("Synxio Player", Modifier.padding(start = 10.dp), style = CalmTheme.type.bodyStrong, color = c.ink)
        }
        TopLevel.entries.forEach { tab ->
            SidebarItem(tab.icon, stringResource(tab.labelRes), selected == tab) { select(tab) }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.hairline))
        Text(stringResource(R.string.nav_library), Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            color = c.inkMuted, style = CalmTheme.type.bodyStrong)
        LibraryChip.entries.forEach { chip ->
            val icon = when (chip) {
                LibraryChip.PLAYLISTS -> Icons.Rounded.LibraryMusic
                LibraryChip.ALBUMS -> Icons.Rounded.Album
                LibraryChip.ARTISTS -> Icons.Rounded.Person
                LibraryChip.SONGS -> Icons.Rounded.MusicNote
                LibraryChip.FOLDERS -> Icons.Rounded.Folder
                LibraryChip.GENRES -> Icons.Rounded.LocalOffer
                LibraryChip.AUDIOBOOKS -> Icons.Rounded.Headphones
                LibraryChip.RADIOS -> Icons.Rounded.Radio
            }
            SidebarItem(icon, stringResource(chip.labelRes), false) { choose(chip) }
        }
    }
}

@Composable
private fun SidebarItem(icon: ImageVector, label: String, active: Boolean, click: () -> Unit) {
    val ink = if (active) Color.White else CalmTheme.colors.ink
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .then(if (active) Modifier.background(auroraAction()) else Modifier)
        .selectable(active, role = Role.Tab, onClick = click)
        .heightIn(min = 48.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(21.dp))
        Text(label, Modifier.padding(start = 10.dp), style = CalmTheme.type.label, color = ink)
    }
}

@Composable
internal fun AuroraDeck(vm: AppViewModel, playback: PlayerUiState, open: () -> Unit) {
    val song = playback.currentSong ?: return
    val c = CalmTheme.colors
    val ids by vm.favoriteIds.collectAsStateWithLifecycle()
    val favorite = song.id in ids
    val position = vm.position.collectAsStateWithLifecycle()
    Column(Modifier.width(322.dp).fillMaxHeight().systemBarsPadding().padding(10.dp)
        .auroraPanel(24.dp, .23f).verticalScroll(rememberScrollState()).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.aurora_playing), Modifier.weight(1f), color = c.ink, style = CalmTheme.type.title)
            IconAction(Icons.Rounded.OpenInFull, stringResource(R.string.mini_player_open), open)
        }
        Artwork(song.artworkUri, 260.dp, Modifier.align(Alignment.CenterHorizontally)
            .clickable(role = Role.Button, onClick = open), radius = 18.dp, seed = song.title)
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(song.title, style = CalmTheme.type.title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(song.displayArtist, style = CalmTheme.type.body, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconAction(if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                stringResource(if (favorite) R.string.favorite_action_remove else R.string.favorite_action_add),
                { vm.toggleFavorite(song) }, tint = if (favorite) c.accent else c.ink)
        }
        SeekSection(song.durationMs, { position.value }, vm::seekTo, playback.isPlaying)
        TransportRow(PlayerState(song = song, isPlaying = playback.isPlaying, hasNext = playback.hasNext,
            shuffle = playback.shuffleEnabled, repeatMode = playback.repeatMode, isBuffering = playback.isBuffering),
            PlayerActions(onPlayPause = vm::togglePlayPause, onPrevious = vm::previous, onNext = vm::next,
                onShuffle = vm::toggleShuffle, onRepeat = vm::cycleRepeat))
        Spacer(Modifier.height(14.dp))
        if (playback.queueIndex < playback.queue.lastIndex) Text(stringResource(R.string.player_np_chip_queue), style = CalmTheme.type.bodyStrong, color = c.ink)
        val first = (playback.queueIndex + 1).coerceAtLeast(0)
        for (index in first until minOf(first + 4, playback.queue.size)) {
            val item = playback.queue[index]
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { vm.skipToQueueIndex(index) }
                .heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(item.artworkUri, 40.dp, seed = item.title)
                Text(item.title, Modifier.padding(start = 10.dp), color = c.ink, style = CalmTheme.type.label,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
