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
 * Réglages : provisoire jusqu'à leur hub (5.1). Radios : la page de la puce de la Bibliothèque,
 * sans en-tête propre, que ce cadre coiffe d'un titre et d'un retour.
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
