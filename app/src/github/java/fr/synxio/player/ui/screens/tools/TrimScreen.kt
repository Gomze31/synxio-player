package fr.synxio.player.ui.screens.tools

import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.RangeSliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Hauteur de la bande d'onde : assez haute pour viser une poignée au pouce. */
private val WaveHeight = 128.dp

/** Bornes d'un extrait, en ms. Réglages fins d'une seconde ; un extrait dure au moins une seconde. */
data class TrimRange(val startMs: Long, val endMs: Long, val totalMs: Long) {
    val lengthMs: Long get() = endMs - startMs
    val canSave: Boolean get() = lengthMs >= STEP
    val canStartEarlier: Boolean get() = startMs > 0
    val canStartLater: Boolean get() = startMs + STEP <= endMs - STEP
    val canEndEarlier: Boolean get() = endMs - STEP >= startMs + STEP
    val canEndLater: Boolean get() = endMs < totalMs

    fun startEarlier() = if (canStartEarlier) copy(startMs = (startMs - STEP).coerceAtLeast(0)) else this
    fun startLater() = if (canStartLater) copy(startMs = startMs + STEP) else this
    fun endEarlier() = if (canEndEarlier) copy(endMs = endMs - STEP) else this
    fun endLater() = if (canEndLater) copy(endMs = (endMs + STEP).coerceAtMost(totalMs)) else this

    /** Trois premières secondes de l'extrait (pré-écoute du début). */
    fun headWindow(): LongRange = startMs..minOf(startMs + PREVIEW, endMs)

    /** Trois dernières secondes de l'extrait (pré-écoute de la fin). */
    fun tailWindow(): LongRange = maxOf(endMs - PREVIEW, startMs)..endMs

    companion object {
        const val STEP = 1_000L
        const val PREVIEW = 3_000L
        fun whole(durationMs: Long): TrimRange = durationMs.coerceAtLeast(STEP).let { TrimRange(0, it, it) }
    }
}

data class TrimState(
    val title: String,
    val artist: String,
    val artworkModel: Any?,
    val range: TrimRange,
    val seed: Long = 0,
    val previewPlaying: Boolean = false,
    val processing: Boolean = false,
)

class TrimActions(
    val onBack: () -> Unit = {},
    val onRange: (TrimRange) -> Unit = {},
    val onPreviewAll: () -> Unit = {},
    val onPreviewHead: () -> Unit = {},
    val onPreviewTail: () -> Unit = {},
    val onSave: () -> Unit = {},
)

/**
 * Découpe d'un titre : la sélection se règle à la poignée sur l'onde (deux curseurs
 * accessibles au lecteur d'écran) ou à la seconde près, s'écoute, puis s'enregistre en
 * nouveau fichier — l'original n'est pas touché.
 */
@Composable
fun TrimContent(state: TrimState, actions: TrimActions, modifier: Modifier = Modifier, playhead: () -> Float = { -1f }) {
    val range = state.range
    val c = CalmTheme.colors
    ToolPage(stringResource(R.string.tools_trim_title), actions.onBack, modifier) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m), verticalAlignment = Alignment.CenterVertically) {
                Artwork(state.artworkModel, 64.dp)
                Spacer(Modifier.width(Space.l))
                Column(Modifier.weight(1f)) {
                    Text(state.title, style = CalmTheme.type.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(state.artist, style = CalmTheme.type.body, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(R.string.tools_trim_total_duration, range.totalMs.asDuration()),
                        style = CalmTheme.type.caption.tabular(),
                        color = c.inkMuted,
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.tools_trim_selection_label), style = CalmTheme.type.label, color = c.inkMuted)
                Text(
                    range.lengthMs.asDuration(),
                    style = CalmTheme.type.display.tabular(),
                    color = c.ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
            WaveformRange(state.seed, range, playhead) { actions.onRange(it) }
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen), horizontalArrangement = Arrangement.SpaceBetween) {
                Bound(
                    label = stringResource(R.string.tools_trim_start_label),
                    value = range.startMs,
                    alignment = Alignment.Start,
                    earlier = Nudge(stringResource(R.string.tools_trim_start_earlier), range.canStartEarlier) { actions.onRange(range.startEarlier()) },
                    later = Nudge(stringResource(R.string.tools_trim_start_later), range.canStartLater) { actions.onRange(range.startLater()) },
                )
                Bound(
                    label = stringResource(R.string.tools_trim_end_label),
                    value = range.endMs,
                    alignment = Alignment.End,
                    earlier = Nudge(stringResource(R.string.tools_trim_end_earlier), range.canEndEarlier) { actions.onRange(range.endEarlier()) },
                    later = Nudge(stringResource(R.string.tools_trim_end_later), range.canEndLater) { actions.onRange(range.endLater()) },
                )
            }
            ToolSection(stringResource(R.string.tools_trim_preview_title))
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                SecondaryButton(stringResource(R.string.tools_trim_preview_start), actions.onPreviewHead, Modifier.weight(1f), icon = Icons.Rounded.FastRewind)
                SecondaryButton(stringResource(R.string.tools_trim_preview_end), actions.onPreviewTail, Modifier.weight(1f), icon = Icons.Rounded.FastForward)
            }
            SecondaryButton(
                stringResource(if (state.previewPlaying) R.string.tools_trim_preview_stop else R.string.tools_trim_preview_play),
                actions.onPreviewAll,
                Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
                icon = if (state.previewPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            )
            Spacer(Modifier.height(Space.l))
        }
        ToolFooter {
            PrimaryButton(
                stringResource(if (state.processing) R.string.tools_trim_saving else R.string.tools_trim_save_action),
                actions.onSave,
                Modifier.fillMaxWidth(),
                enabled = !state.processing && range.canSave,
                icon = Icons.Rounded.ContentCut,
            )
        }
    }
}

private class Nudge(val description: String, val enabled: Boolean, val onClick: () -> Unit)

/** Une borne : libellé, valeur, et ses deux réglages fins (cibles de 48 dp). */
@Composable
private fun Bound(label: String, value: Long, alignment: Alignment.Horizontal, earlier: Nudge, later: Nudge) {
    val c = CalmTheme.colors
    Column(horizontalAlignment = alignment) {
        Text(label, style = CalmTheme.type.label, color = c.inkMuted)
        Text(value.asDuration(), style = CalmTheme.type.title.tabular(), color = c.ink)
        Row(Modifier.padding(top = Space.xs), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            NudgeButton("-1s", earlier)
            NudgeButton("+1s", later)
        }
    }
}

@Composable
private fun NudgeButton(text: String, nudge: Nudge) {
    val c = CalmTheme.colors
    Box(
        Modifier
            .size(Space.touchTarget)
            .clip(CircleShape)
            .background(c.surfaceRaised)
            .clickable(enabled = nudge.enabled, role = Role.Button, onClick = nudge.onClick)
            .semantics { contentDescription = nudge.description },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = CalmTheme.type.label.tabular(), color = if (nudge.enabled) c.ink else c.inkFaint)
    }
}

/**
 * Bande d'onde avec sa sélection. L'onde est une silhouette stable générée depuis l'identifiant
 * du titre (décoder l'enveloppe réelle imposerait un passage FFmpeg complet) ; les durées
 * affichées, elles, sont exactes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaveformRange(seed: Long, range: TrimRange, playhead: () -> Float, onRange: (TrimRange) -> Unit) {
    val amplitudes = remember(seed) { waveAmplitudes(seed) }
    val rangeLabel = stringResource(R.string.tools_trim_range_description)
    val total = range.totalMs.toFloat()
    val slider = remember(total) { RangeSliderState(0f, total, trackRange = 0f..total) }
    // Une sélection déplacée en bloc peut commencer après la fin précédente.
    if (range.startMs.toFloat() > slider.endValue) slider.endValue = range.endMs.toFloat()
    slider.startValue = range.startMs.toFloat()
    slider.endValue = range.endMs.toFloat()
    RangeSlider(
        state = slider,
        onValueChange = { v -> onRange(range.copy(startMs = v.start.toLong(), endMs = v.endInclusive.toLong())) },
        startThumb = { Handle() },
        endThumb = { Handle() },
        track = { state -> WaveTrack(state, amplitudes, total, playhead) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.screen, vertical = Space.m)
            .semantics { contentDescription = rangeLabel },
    )
}

/** Barres atténuées hors sélection, à l'accent dedans ; tête de lecture pendant la pré-écoute. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaveTrack(state: RangeSliderState, amplitudes: FloatArray, total: Float, playhead: () -> Float) {
    val c = CalmTheme.colors
    Canvas(Modifier.fillMaxWidth().height(WaveHeight)) {
        val span = (state.trackRange.endInclusive - state.trackRange.start).coerceAtLeast(1f)
        val startX = (state.startValue - state.trackRange.start) / span * size.width
        val endX = (state.endValue - state.trackRange.start) / span * size.width
        drawRoundRect(
            color = c.surfaceSunken,
            topLeft = Offset(startX, 0f),
            size = Size((endX - startX).coerceAtLeast(0f), size.height),
            cornerRadius = CornerRadius(Radii.small.toPx()),
        )
        val bar = 3.dp.toPx()
        val step = bar + 2.dp.toPx()
        val count = (size.width / step).toInt().coerceAtLeast(1)
        val mid = size.height / 2f
        for (i in 0 until count) {
            val x = i * step + bar / 2f
            val a = amplitudes[(i * amplitudes.size / count).coerceIn(0, amplitudes.lastIndex)]
            val h = (size.height * 0.86f * a).coerceAtLeast(bar)
            drawRoundRect(
                color = if (x in startX..endX) c.accent else c.inkFaint,
                topLeft = Offset(x - bar / 2f, mid - h / 2f),
                size = Size(bar, h),
                cornerRadius = CornerRadius(bar / 2f),
            )
        }
        val ms = playhead()
        if (ms >= 0f) {
            val px = (ms / total).coerceIn(0f, 1f) * size.width
            drawLine(c.ink, Offset(px, 0f), Offset(px, size.height), strokeWidth = 2.dp.toPx())
        }
    }
}

/** Poignée : trait fin sur toute la hauteur et pastille centrale ; zone tactile de 32 dp. */
@Composable
private fun Handle() {
    val c = CalmTheme.colors
    Box(Modifier.width(32.dp).height(WaveHeight), contentAlignment = Alignment.Center) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(c.ink))
        Box(Modifier.size(20.dp).clip(CircleShape).background(c.ink))
    }
}

/** Amplitudes pseudo-aléatoires mais stables pour un même titre (bruit lissé sous une enveloppe). */
private fun waveAmplitudes(seed: Long, n: Int = 120): FloatArray {
    var s = seed xor 0x5DEECE66DL
    fun next(): Float {
        s = (s * 6364136223846793005L + 1442695040888963407L)
        return ((s ushr 33).toInt() and 0xFFFF) / 65535f
    }
    val raw = FloatArray(n) { next() }
    return FloatArray(n) { i ->
        val smooth = (raw[(i - 1).coerceAtLeast(0)] + raw[i] * 2f + raw[(i + 1).coerceAtMost(n - 1)]) / 4f
        val t = i / (n - 1f)
        val envelope = 0.45f + 0.55f * kotlin.math.abs(kotlin.math.sin(t * Math.PI.toFloat()))
        (0.18f + 0.82f * smooth * envelope).coerceIn(0.1f, 1f)
    }
}

/**
 * Route de la découpe : tient la pré-écoute (MediaPlayer préparé hors du fil principal,
 * libéré en sortie) et la sélection ; l'écriture est confiée à [onTrim].
 */
@Composable
fun TrimScreen(song: Song, onTrim: (startMs: Long, endMs: Long) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var range by remember(song.id) { mutableStateOf(TrimRange.whole(song.durationMs)) }
    var processing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var previewJob by remember { mutableStateOf<Job?>(null) }
    // Lue seulement au dessin de l'onde : la suivre ne recompose pas l'écran à chaque image.
    val playhead = remember { mutableFloatStateOf(-1f) }

    LaunchedEffect(song.uri) {
        player = withContext(Dispatchers.IO) {
            val created = runCatching { MediaPlayer.create(context, song.uri) }.getOrNull()
            if (isActive) created else null.also { created?.runCatching { release() } }
        }
    }
    DisposableEffect(song.uri) {
        onDispose {
            previewJob?.cancel()
            player?.runCatching { if (isPlaying) stop(); release() }
            player = null
        }
    }
    fun stopPreview() {
        previewJob?.cancel()
        player?.runCatching { if (isPlaying) pause() }
        playing = false
    }
    fun playPreview(window: LongRange) {
        stopPreview()
        val p = player ?: return
        val start = window.first.coerceAtLeast(0L).toInt()
        val end = window.last.coerceAtMost(song.durationMs).toInt()
        if (start >= end) return
        runCatching {
            p.seekTo(start)
            p.start()
            playing = true
            previewJob = scope.launch {
                delay((end - start).toLong())
                stopPreview()
            }
        }
    }
    // Suivi de la tête de lecture, seulement pendant une pré-écoute.
    LaunchedEffect(playing) {
        if (!playing) {
            playhead.floatValue = -1f
            return@LaunchedEffect
        }
        while (isActive) {
            withFrameMillis { }
            playhead.floatValue = player?.runCatching { currentPosition.toFloat() }?.getOrNull() ?: -1f
        }
    }
    TrimContent(
        state = TrimState(
            title = song.title,
            artist = song.displayArtist,
            artworkModel = song.artworkUri,
            range = range,
            seed = song.id,
            previewPlaying = playing,
            processing = processing,
        ),
        actions = TrimActions(
            onBack = { stopPreview(); onBack() },
            onRange = { stopPreview(); range = it },
            onPreviewAll = { if (playing) stopPreview() else playPreview(range.startMs..range.endMs) },
            onPreviewHead = { playPreview(range.headWindow()) },
            onPreviewTail = { playPreview(range.tailWindow()) },
            onSave = {
                stopPreview()
                processing = true
                onTrim(range.startMs, range.endMs)
                onBack()
            },
        ),
        playhead = { playhead.floatValue },
    )
}
