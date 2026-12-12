package fr.synxio.player.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import fr.synxio.player.ui.design.CalmTopBar

/**
 * Cadre des routes secondaires (Réglages, Radios) : barre Calme avec retour au-dessus de l'écran.
 * Provisoire : chaque écran retrouvera son propre en-tête en 4.2 (Réglages) et 5.1 (Radios), et ce
 * cadre disparaîtra avec lui.
 */
@Composable
internal fun SecondaryRoute(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(title = title, onBack = onBack)
        Box(Modifier.weight(1f)) { content() }
    }
}
