package fr.synxio.player.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import fr.synxio.player.R
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/**
 * Curseur de progression : piste de 4 dp `surfaceSunken`, part écoulée en accent, pouce de
 * 12 dp. [valueDescription] : position lisible (ex. « 1:23 sur 3:45 »). La zone tactile (48 dp) déborde la piste. [value] est dans 0..1.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentDescription: String = stringResource(R.string.design_progress),
    valueDescription: String? = null,
) {
    val c = CalmTheme.colors
    Slider(
        value = value.coerceIn(0f, 1f),
        onValueChange = onValueChange,
        modifier = modifier.semantics {
            this.contentDescription = contentDescription
            if (valueDescription != null) stateDescription = valueDescription
        },
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = 0f..1f,
        colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.surfaceSunken),
        thumb = {
            // Zone tactile de 48 dp ; le pouce visible fait 12 dp.
            Box(Modifier.size(Space.touchTarget), contentAlignment = Alignment.Center) {
                Box(Modifier.size(12.dp).background(if (enabled) c.accent else c.inkFaint, CircleShape))
            }
        },
        track = { state ->
            val fraction = state.value.coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(4.dp).background(c.surfaceSunken, CircleShape), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(if (enabled) c.accent else c.inkFaint, CircleShape))
            }
        },
    )
}
