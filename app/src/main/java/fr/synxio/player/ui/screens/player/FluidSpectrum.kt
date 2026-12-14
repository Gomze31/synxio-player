package fr.synxio.player.ui.screens.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.playback.pulse.AudioPulse
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.LocalGlowEffects
import kotlinx.coroutines.flow.StateFlow

internal val LocalSpectrum = staticCompositionLocalOf<StateFlow<AudioPulse>?> { null }

internal fun spectrumEnabled(optedIn: Boolean, playing: Boolean, effects: Boolean, reduced: Boolean) =
    optedIn && playing && effects && !reduced

/** Aucun abonnement à l'arrêt. La lecture du flux reste dans la phase de dessin. */
@Composable
internal fun FluidSpectrum(playing: Boolean, modifier: Modifier) {
    val source = LocalSpectrum.current
    if (!spectrumEnabled(source != null, playing, LocalGlowEffects.current, CalmTheme.reduceMotion)) return
    val pulse = source?.collectAsStateWithLifecycle() ?: return
    fr.synxio.design.SignalStrip(modifier) { pulse.value.bands }
}
