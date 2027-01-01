package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.repo.DuplicateGroup
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.DuplicatesViewModel
import kotlinx.coroutines.delay
import kotlin.math.pow

@Composable
internal fun CompareCopiesSheet(viewModel: DuplicatesViewModel, group: DuplicateGroup, dismiss: () -> Unit) {
    val context = LocalContext.current
    val first = group.keeper
    var second by remember(group) { mutableStateOf(group.others.first()) }
    val tracks = listOf(first, second)
    val measurements by produceState<List<Float?>?>(null, first, second) {
        value = null
        value = tracks.map { viewModel.measure(it) }
    }
    val preview = remember { ExoPlayer.Builder(context.applicationContext).build() }
    var active by remember { mutableIntStateOf(-1) }
    var position by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var resume by remember { mutableStateOf(false) }
    var confirm by remember { mutableIntStateOf(-1) }
    val end = minOf(first.durationMs, second.durationMs).coerceAtLeast(1L)
    DisposableEffect(preview) {
        preview.setAudioAttributes(AudioAttributes.DEFAULT, true)
        preview.setHandleAudioBecomingNoisy(true)
        preview.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlayerError(error: PlaybackException) { failed = true }
        })
        onDispose {
            preview.release()
            if (resume) viewModel.resumeMusic()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { preview.pause() }
    LaunchedEffect(playing) {
        while (playing) {
            position = preview.currentPosition.coerceIn(0L, end)
            if (position >= end) preview.pause()
            delay(100)
        }
    }
    fun listen(index: Int) {
        if (active == index && playing) {
            preview.pause()
            return
        }
        if (active < 0 && !resume) resume = viewModel.pauseMusic()
        val at = if (active < 0) position else preview.currentPosition
        val gains = comparisonGains(measurements.orEmpty())
        val start = if (at >= end) 0L else at.coerceAtLeast(0L)
        preview.volume = gains[index]
        preview.setMediaItem(MediaItem.fromUri(tracks[index].uri), start)
        preview.prepare()
        preview.play()
        active = index
        failed = false
    }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.aurora_compare)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Space.screen)) {
            if (group.others.size > 1) {
                ChipRow {
                    group.others.forEach { other ->
                        CalmChip(other.fileName, other == second, {
                            preview.pause()
                            preview.clearMediaItems()
                            position = 0L
                            active = -1
                            second = other
                        })
                    }
                }
            }
            val levels = measurements
            val note = when {
                failed -> R.string.aurora_failed
                levels == null -> R.string.aurora_measuring
                levels.any { it == null } -> R.string.aurora_unmeasured
                else -> R.string.aurora_matched
            }
            Text(stringResource(note), color = CalmTheme.colors.inkMuted, style = CalmTheme.type.caption)
            tracks.forEachIndexed { index, song ->
                val label = if (index == 0) "A" else "B"
                TrackRow(
                    title = "$label · ${song.fileName}",
                    subtitle = "${song.extension} · ~${song.approxBitrateKbps} kb/s · ${fileSize(song.sizeBytes)}",
                    onClick = { if (levels != null) listen(index) },
                    isCurrent = active == index,
                    duration = song.durationMs.asDuration(),
                )
            }
            SliderRow(
                title = stringResource(R.string.aurora_position),
                value = position.toFloat(),
                valueLabel = position.asDuration(),
                valueRange = 0f..end.toFloat(),
                onValueChange = { position = it.toLong(); if (active >= 0) preview.seekTo(position) },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                tracks.indices.forEach { index ->
                    val label = if (index == 0) "A" else "B"
                    SecondaryButton(
                        stringResource(if (active == index && playing) R.string.aurora_pause_copy else R.string.aurora_play_copy, label),
                        { listen(index) }, Modifier.weight(1f), enabled = levels != null,
                    )
                }
            }
            tracks.indices.forEach { index ->
                CalmTextButton(
                    stringResource(R.string.aurora_keep, if (index == 0) "A" else "B"),
                    { preview.pause(); confirm = index }, Modifier.fillMaxWidth(),
                )
            }
        }
    }
    if (confirm >= 0) {
        val target = tracks[confirm]
        val source = tracks[1 - confirm]
        ConfirmSheet(
            title = stringResource(R.string.aurora_replace),
            message = stringResource(R.string.aurora_replace_info, source.path, target.path),
            confirmLabel = stringResource(R.string.aurora_replace),
            destructive = false,
            onDismiss = { confirm = -1 },
            onConfirm = { viewModel.replaceInPlaylists(source, target); dismiss() },
        )
    }
}

internal fun comparisonGains(levels: List<Float?>): List<Float> {
    if (levels.size != 2 || levels.any { it == null || !it.isFinite() }) return listOf(1f, 1f)
    val measured = levels.filterNotNull()
    val target = measured.min()
    return measured.map { 10.0.pow((target - it) / 20.0).toFloat() }
}
