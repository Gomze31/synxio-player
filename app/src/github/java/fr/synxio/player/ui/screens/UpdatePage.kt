package fr.synxio.player.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.synxio.design.Signature
import fr.synxio.design.SignatureMark
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.screens.tools.ToolPage
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.UpdateUiState
import java.text.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import kotlin.math.PI
import kotlin.math.sin

private val link = Regex("""!?\[([^]]*)]\([^)]+\)""")
private val bullet = Regex("""^[-*+]\s+""")

internal fun releaseHighlights(notes: String): List<String> {
    val lines = notes.replace(Regex("(?s)<!--.*?-->"), "").lineSequence()
        .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("**Full Changelog") }
        .toList()
    return lines.filter { bullet.containsMatchIn(it) }.ifEmpty { lines }.map {
        it.replace(bullet, "").replace(link, "$1").replace("**", "").replace("`", "").trim()
    }.filter(String::isNotBlank).distinct()
}

@Composable
internal fun UpdatePage(
    state: UpdateUiState, auto: Boolean?, lastCheck: Long,
    onClose: () -> Unit, onAuto: (Boolean) -> Unit, onCancel: () -> Unit, onAction: () -> Unit,
) {
    val c = CalmTheme.colors
    val t = CalmTheme.type
    val release = state.available ?: state.installedRelease
    val locale = LocalConfiguration.current.locales[0]
    val date = remember(release?.publishedAt, locale) {
        release?.publishedAt?.let { raw ->
            runCatching { LocalDate.parse(raw).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)) }.getOrNull()
        }
    }
    val last = remember(lastCheck, locale) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale).format(Date(lastCheck))
    }
    val notes = remember(release?.notes) { releaseHighlights(release?.notes.orEmpty()) }
    var expanded by rememberSaveable(release?.versionName) { mutableStateOf(false) }
    val status = when {
        state.checking -> R.string.settings_update_checking
        state.verifying -> R.string.update_verify
        state.downloading -> R.string.update_transfer_title
        state.ready -> R.string.update_ready
        state.available != null -> R.string.home_update_title
        state.message != null -> R.string.update_failed
        state.checked -> R.string.update_current
        else -> R.string.settings_updates_title
    }
    val reduced = CalmTheme.reduceMotion
    val entry = remember(reduced) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(entry) { if (!reduced) entry.animateTo(1f, tween(CalmMotion.EMPHASIS)) }
    ToolPage(stringResource(R.string.settings_updates_title), onClose,
        Modifier.background(c.background).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        Column(
            Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen, vertical = Space.s),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 620.dp).fillMaxWidth().graphicsLayer {
                    alpha = entry.value
                    translationY = (1 - entry.value) * 20.dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(Space.l),
            ) {
                Column(
                    Modifier.fillMaxWidth().clip(Signature.Fold).background(Signature.Graphite)
                        .background(Brush.radialGradient(listOf(Signature.Indigo.copy(.24f), Color.Transparent)))
                        .padding(Space.l),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    Text("SYNXIO  /  " + (state.available?.versionName ?: state.currentVersion),
                        style = t.overline, color = Signature.Cyan)
                    UpdateOrbit(state)
                    Crossfade(status, animationSpec = tween(if (reduced) 0 else CalmMotion.STANDARD), label = "updateStatus") {
                        Text(stringResource(it), style = t.headline, color = Color.White, textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite; heading() })
                    }
                    val details = when {
                        state.downloading && release != null && release.sizeBytes > 0 ->
                            stringResource(R.string.update_transfer, fileSize((state.progress * release.sizeBytes).toLong()), fileSize(release.sizeBytes))
                        state.available != null -> listOfNotNull(
                            date?.let { stringResource(R.string.settings_update_published, it) },
                            state.available.sizeBytes.takeIf { it > 0 }?.let { fileSize(it) },
                        ).joinToString("  ·  ")
                        lastCheck > 0 -> stringResource(R.string.update_last, last)
                        else -> stringResource(R.string.settings_update_installed, state.currentVersion)
                    }
                    if (details.isNotBlank()) Text(details, style = t.label, color = Color.White.copy(.82f), textAlign = TextAlign.Center)
                }
                state.message?.let {
                    Text(it, color = c.danger, style = t.body, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                when {
                    state.downloading -> {
                        PrimaryButton(stringResource(R.string.update_hide), onClose, Modifier.fillMaxWidth())
                        CalmTextButton(stringResource(R.string.common_action_cancel), onCancel, Modifier.fillMaxWidth())
                    }
                    !state.busy -> {
                        val action = when {
                            state.ready -> R.string.update_install
                            state.message != null -> R.string.update_retry
                            state.available != null -> R.string.home_update_confirm
                            else -> R.string.settings_update_check_title
                        }
                        PrimaryButton(stringResource(action), onAction, Modifier.fillMaxWidth())
                    }
                }
                if (state.available != null) {
                    Text(stringResource(R.string.settings_update_installed, state.currentVersion), style = t.bodyStrong, color = c.ink)
                    Text(stringResource(R.string.update_security), style = t.caption, color = c.inkMuted)
                }
                if (notes.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().background(c.surfaceRaised, Signature.Dock).padding(Space.l),
                        verticalArrangement = Arrangement.spacedBy(Space.m)) {
                        Text(stringResource(R.string.update_notes), style = t.title, color = c.ink,
                            modifier = Modifier.semantics { heading() })
                        for (note in if (expanded) notes else notes.take(3)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                                Spacer(Modifier.padding(top = Space.s).size(8.dp).background(Signature.gradient, CircleShape))
                                Text(note, style = t.body, color = c.ink)
                            }
                        }
                        if (notes.size > 3) CalmTextButton(
                            stringResource(if (expanded) R.string.update_less else R.string.update_more),
                            { expanded = !expanded },
                        )
                    }
                }
                if (auto != null) SwitchRow(
                    stringResource(R.string.update_auto), auto, onAuto,
                    Modifier.background(c.surface, Signature.Dock), subtitle = stringResource(R.string.update_daily),
                )
                Spacer(Modifier.height(Space.s))
            }
        }
    }
}

@Composable
private fun UpdateOrbit(state: UpdateUiState) {
    val reduced = CalmTheme.reduceMotion
    val scanning = state.checking || state.verifying || (state.downloading && state.progress <= 0f)
    val motion = remember { Animatable(0f) }
    LaunchedEffect(scanning, reduced) {
        motion.snapTo(0f)
        if (scanning && !reduced) motion.animateTo(360f, infiniteRepeatable(tween(1900, easing = LinearEasing)))
    }
    val amount by animateFloatAsState(
        if (state.downloading) state.progress else 1f,
        animationSpec = tween(if (reduced || !state.downloading || state.progress < .01f) 0 else CalmMotion.QUICK), label = "transfer",
    )
    Box(Modifier.size(148.dp).semantics {
        if (scanning) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        else if (state.downloading) progressBarRangeInfo = ProgressBarRangeInfo(state.progress, 0f..1f)
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val radius = size.minDimension / 2f
            val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(Color.White.copy(.12f), style = stroke)
            rotate(if (scanning) motion.value else 0f) {
                drawArc(Signature.gradient, -90f, if (scanning) 108f else 360f * amount, false, style = stroke)
            }
            // Les graduations forment deux crêtes autour du symbole de Synxio.
            repeat(60) { index ->
                rotate(index * 6f) {
                    val wave = sin(index * PI / 15 + if (scanning) motion.value * PI / 180 else 0.0).toFloat()
                    val y = center.y - radius + 10.dp.toPx()
                    drawLine(if (index % 5 == 0) Signature.Cyan else Color.White.copy(.36f),
                        Offset(center.x, y), Offset(center.x, y + (3 + 9 * wave * wave).dp.toPx()),
                        1.5.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        if (state.downloading && !scanning) {
            Text(stringResource(R.string.tools_percent, (state.progress * 100).toInt()),
                style = CalmTheme.type.title, color = Color.White)
        } else SignatureMark(Modifier.size(44.dp), Color.White)
    }
}
