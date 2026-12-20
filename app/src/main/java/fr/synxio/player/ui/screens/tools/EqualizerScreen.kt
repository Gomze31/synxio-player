package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.layout.Arrangement
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.theme.calm.Radii
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import fr.synxio.design.auroraLight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.EqCategory
import fr.synxio.player.data.model.EqCurve
import fr.synxio.player.data.model.EqCurves
import fr.synxio.player.playback.EqualizerCapabilities
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.SliderRow
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.text.description
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.text.name
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import java.util.Locale
import kotlin.math.roundToInt

/** Données de l'égaliseur : ce que l'appareil sait faire et les réglages courants. */
@Immutable
data class EqualizerState(
    val capabilities: EqualizerCapabilities = EqualizerCapabilities(),
    val bandLevels: List<Short> = emptyList(),
    val enabled: Boolean = false,
    val presetIndex: Int = -1,
    val bassBoost: Int = 0,
    val virtualizer: Int = 0,
    val reverbPreset: Int = 0,
    val loudness: Int = 0,
    val activeCurveId: String? = null,
    /** Casque ou enceinte connecté, vide s'il n'y en a pas. */
    val connectedDevice: String = "",
    /** Profil mémorisé pour [connectedDevice]. */
    val rememberedCurveId: String? = null,
) {
    /** Niveau affiché de chaque bande : celui du modèle, sinon celui lu sur l'appareil. */
    fun level(index: Int): Short = bandLevels.getOrElse(index) { capabilities.bands[index].levelMillibel }
}

class EqualizerActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onEnabled: (Boolean) -> Unit = {},
    val onBand: (Int, Short) -> Unit = { _, _ -> },
    val onReset: () -> Unit = {},
    val onCurve: (EqCurve) -> Unit = {},
    val onPreset: (Int) -> Unit = {},
    val onBassBoost: (Int) -> Unit = {},
    val onVirtualizer: (Int) -> Unit = {},
    val onReverb: (Int) -> Unit = {},
    val onLoudness: (Int) -> Unit = {},
    val onRememberProfile: () -> Unit = {},
    val onForgetProfile: () -> Unit = {},
)

/** Millibels → « +3,5 dB » : signe explicite, une décimale seulement si utile. */
internal fun formatDb(millibel: Int, locale: Locale): String {
    val sign = if (millibel > 0) "+" else ""
    val text = if (millibel % 100 == 0) "${millibel / 100}" else String.format(locale, "%.1f", millibel / 100f)
    return "$sign$text dB"
}

/** 60 → « 60 Hz », 3 600 → « 3,6 kHz ». */
internal fun formatFrequency(hz: Int, locale: Locale): String =
    if (hz >= 1000) {
        (if (hz % 1000 == 0) "${hz / 1000}" else String.format(locale, "%.1f", hz / 1000f)) + " kHz"
    } else "$hz Hz"

/**
 * Égaliseur : interrupteur, une ligne à curseur par bande (valeur lue en décibels), profils
 * d'écoute et préréglages du constructeur en puces, effets. Égaliseur coupé : les curseurs
 * restent visibles mais grisés. Effets indisponibles sur l'appareil : leur section disparaît.
 */
@Composable
fun EqualizerScreen(
    state: EqualizerState,
    actions: EqualizerActions,
    modifier: Modifier = Modifier,
    locale: Locale = AppLocale.current(),
) {
    ToolPage(
        title = stringResource(R.string.player_eq_title),
        onBack = actions.onBack,
        modifier = modifier,
        actions = { IconAction(Icons.Rounded.Refresh, stringResource(R.string.player_action_refresh), actions.onRefresh) },
    ) {
        val caps = state.capabilities
        if (!caps.available) {
            CenteredFill {
                EmptyState(
                    title = stringResource(R.string.player_eq_unavailable_title),
                    message = stringResource(R.string.player_eq_unavailable_subtitle),
                    icon = Icons.Rounded.Equalizer,
                    actionLabel = stringResource(R.string.common_action_retry),
                    onAction = actions.onRefresh,
                )
            }
            return@ToolPage
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            SwitchRow(
                title = stringResource(R.string.player_eq_enable),
                subtitle = pluralStringResource(R.plurals.player_eq_bands_detected, caps.bands.size, caps.bands.size),
                checked = state.enabled,
                onCheckedChange = actions.onEnabled,
            )
            ToolSection(
                stringResource(R.string.player_eq_bands_title),
                actionLabel = stringResource(R.string.player_eq_reset_flat),
                onAction = actions.onReset,
            )
            val min = caps.minLevel.toFloat()
            val max = caps.maxLevel.toFloat()
            EqCurveCard(state, locale, onBand = actions.onBand)
            caps.bands.forEachIndexed { index, band ->
                val frequency = formatFrequency(band.centerFreqHz, locale)
                val level = state.level(index)
                SliderRow(
                    title = frequency,
                    value = level.toFloat().coerceIn(min, max),
                    onValueChange = { actions.onBand(index, it.roundToInt().toShort()) },
                    valueLabel = formatDb(level.toInt(), locale),
                    valueRange = min..max,
                    enabled = state.enabled,
                    contentDescription = stringResource(R.string.player_eq_band_description, frequency),
                )
            }
            if (state.connectedDevice.isNotBlank()) DeviceSection(state, actions)
            ProfilesSection(state.activeCurveId, actions.onCurve)
            if (caps.presets.isNotEmpty()) {
                ToolSection(stringResource(R.string.player_eq_presets_title))
                ChipFlow {
                    caps.presets.forEachIndexed { index, preset ->
                        CalmChip(preset, selected = state.presetIndex == index, onClick = { actions.onPreset(index) })
                    }
                }
            }
            EffectsSection(state, actions, locale)
            Spacer(Modifier.height(Space.xxxl))
        }
    }
}

/**
 * Courbe de l'égaliseur : les niveaux des bandes reliés par une courbe lissée, l'aire dessous
 * teintée, un point par bande et sa fréquence dessous. Glisser verticalement près d'une bande la
 * règle (la plus proche du doigt). Doublon visuel des curseurs, qui restent le chemin accessible :
 * la courbe est cachée à TalkBack. Égaliseur coupé : courbe grisée, sans geste.
 */
@Composable
private fun EqCurveCard(state: EqualizerState, locale: Locale, onBand: (Int, Short) -> Unit) {
    val c = CalmTheme.colors
    val caps = state.capabilities
    val bands = caps.bands
    if (bands.isEmpty()) return
    val min = caps.minLevel.toFloat()
    val max = caps.maxLevel.toFloat()
    val line = if (state.enabled) c.accent else c.inkFaint
    val zero = c.hairline
    val latestBand by rememberUpdatedState(onBand)
    val levels = bands.indices.map { state.level(it).toFloat() }
    val shape = RoundedCornerShape(Radii.large)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.m, vertical = Space.s)
            .clip(shape)
            .background(c.surface, shape)
            .auroraLight(line, .14f)
            .padding(Space.l)
            .clearAndSetSemantics {},
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(state.enabled, bands.size, min, max) {
                    if (!state.enabled) return@pointerInput
                    var band = 0
                    fun levelAt(y: Float): Short {
                        val t = 1f - (y / size.height).coerceIn(0f, 1f)
                        return (min + (max - min) * t).roundToInt().toShort()
                    }
                    fun bandAt(x: Float): Int {
                        val step = size.width / bands.size
                        return (x / step).toInt().coerceIn(0, bands.size - 1)
                    }
                    detectDragGestures(
                        onDragStart = { o -> band = bandAt(o.x); latestBand(band, levelAt(o.y)) },
                        onDrag = { change, _ -> change.consume(); latestBand(band, levelAt(change.position.y)) },
                    )
                },
        ) {
            val step = size.width / bands.size
            fun x(i: Int) = step * (i + 0.5f)
            fun y(level: Float) = size.height * (1f - (level - min) / (max - min))
            val mid = y(0f)
            drawLine(zero, androidx.compose.ui.geometry.Offset(0f, mid), androidx.compose.ui.geometry.Offset(size.width, mid), 1.dp.toPx())
            val points = levels.mapIndexed { i, l -> androidx.compose.ui.geometry.Offset(x(i), y(l)) }
            val curve = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, points.first().y)
                lineTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val a = points[i - 1]
                    val b = points[i]
                    val cx = (a.x + b.x) / 2f
                    cubicTo(cx, a.y, cx, b.y, b.x, b.y)
                }
                lineTo(size.width, points.last().y)
            }
            val area = androidx.compose.ui.graphics.Path().apply {
                addPath(curve)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(area, line.copy(alpha = 0.16f))
            drawPath(curve, line, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            points.forEach { p ->
                drawCircle(c.surface, 7.dp.toPx(), p)
                drawCircle(line, 5.dp.toPx(), p)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = Space.s)) {
            bands.forEach { band ->
                Text(
                    formatFrequency(band.centerFreqHz, locale),
                    style = CalmTheme.type.caption.tabular(),
                    color = c.inkMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Profil d'écoute mémorisé pour le casque connecté, appliqué à sa reconnexion. */
@Composable
private fun DeviceSection(state: EqualizerState, actions: EqualizerActions) {
    ToolSection(stringResource(R.string.player_eq_device_eyebrow))
    ToolNote(state.connectedDevice, strong = true)
    val remembered = state.rememberedCurveId?.let { EqCurves.byId(it) }
    ToolNote(
        remembered?.let { stringResource(R.string.player_eq_profile_remembered, it.name()) }
            ?: stringResource(R.string.player_eq_profile_none),
    )
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        if (state.activeCurveId != null) {
            SecondaryButton(stringResource(R.string.player_eq_profile_remember), actions.onRememberProfile)
        } else {
            // Rien à mémoriser tant qu'aucun profil n'est choisi : on le dit plutôt qu'un bouton grisé muet.
            Text(stringResource(R.string.player_eq_profile_choose), style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted)
        }
        if (remembered != null) CalmTextButton(stringResource(R.string.player_eq_profile_forget), actions.onForgetProfile)
    }
}

/** Profils d'écoute par catégorie ; la description du profil actif suit sa catégorie. */
@Composable
private fun ProfilesSection(activeCurveId: String?, onCurve: (EqCurve) -> Unit) {
    ToolSection(stringResource(R.string.player_eq_profiles_title))
    EqCategory.entries.forEach { category ->
        val curves = EqCurves.byCategory(category)
        Text(
            category.label(),
            style = CalmTheme.type.caption,
            color = CalmTheme.colors.inkMuted,
            modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.s),
        )
        ChipFlow {
            curves.forEach { curve ->
                CalmChip(curve.name(), selected = activeCurveId == curve.id, onClick = { onCurve(curve) })
            }
        }
        curves.firstOrNull { it.id == activeCurveId }?.let { ToolNote(it.description()) }
    }
}

@Composable
private fun EffectsSection(state: EqualizerState, actions: EqualizerActions, locale: Locale) {
    val caps = state.capabilities
    if (!(caps.bassBoostSupported || caps.virtualizerSupported || caps.reverbSupported || caps.loudnessSupported)) return
    ToolSection(stringResource(R.string.player_eq_effects_title))
    if (caps.bassBoostSupported) {
        SliderRow(
            title = stringResource(R.string.player_eq_bass_boost),
            value = state.bassBoost.toFloat(),
            onValueChange = { actions.onBassBoost(it.roundToInt()) },
            valueLabel = "${state.bassBoost * 100 / 1000} %",
            valueRange = 0f..1000f,
            enabled = state.enabled,
        )
    }
    if (caps.virtualizerSupported) {
        SliderRow(
            title = stringResource(R.string.player_eq_virtualizer),
            value = state.virtualizer.toFloat(),
            onValueChange = { actions.onVirtualizer(it.roundToInt()) },
            valueLabel = "${state.virtualizer * 100 / 1000} %",
            valueRange = 0f..1000f,
            enabled = state.enabled,
        )
    }
    if (caps.reverbSupported) {
        SliderRow(
            title = stringResource(R.string.player_eq_reverb),
            value = state.reverbPreset.toFloat(),
            onValueChange = { actions.onReverb(it.roundToInt()) },
            valueLabel = if (state.reverbPreset == 0) stringResource(R.string.player_eq_reverb_none) else "${state.reverbPreset} / 6",
            valueRange = 0f..6f,
            steps = 5,
            enabled = state.enabled,
        )
    }
    if (caps.loudnessSupported) {
        SliderRow(
            title = stringResource(R.string.player_eq_loudness),
            value = state.loudness.toFloat(),
            onValueChange = { actions.onLoudness(it.roundToInt()) },
            valueLabel = formatDb(state.loudness, locale),
            valueRange = 0f..2000f,
            enabled = state.enabled,
        )
    }
}
