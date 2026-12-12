package fr.synxio.player.ui.screens.listening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.tabular
import androidx.compose.material3.Text
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import fr.synxio.player.R

/** Étiquette de test de la liste d'un écran d'écoute. */
internal const val LISTENING_LIST_TAG = "listening-list"

/** « 3 h 20 » ou « 48 min » ; « 0 min » sans écoute. Les formats viennent des ressources (FR/EN). */
internal fun formatMinutes(context: Context, minutes: Int): String {
    val hours = minutes / 60
    return if (hours > 0) {
        context.getString(R.string.listening_duration_hours_minutes, hours, minutes % 60)
    } else {
        context.getString(R.string.listening_duration_minutes, minutes)
    }
}

@Composable
internal fun formatMinutes(minutes: Int): String = formatMinutes(LocalContext.current, minutes)

/** Même format depuis des millisecondes (temps d'écoute d'une période). */
@Composable
internal fun formatListening(ms: Long): String = formatMinutes((ms / 60_000).toInt())

/**
 * Barre horizontale de graphique : piste creusée, part remplie à l'accent. Statique : aucune
 * animation d'entrée, le chiffre est déjà là. Décorative pour TalkBack, la description du
 * graphique entier porte les valeurs.
 */
@Composable
internal fun ChartBar(fraction: Float, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.small)
    Box(modifier.fillMaxWidth().height(8.dp).background(c.surfaceSunken, shape)) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .background(c.accent, shape),
            )
        }
    }
}

/**
 * Un chiffre clé : valeur en `headline` chiffres tabulaires, libellé en dessous, note facultative.
 * Lu d'un tenant par TalkBack grâce à [description] (valeur finale, pas un texte morcelé).
 */
@Composable
internal fun Metric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    footnote: String? = null,
    description: String = "$value $label",
) {
    val c = CalmTheme.colors
    Column(modifier.clearAndSetSemantics { contentDescription = description }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = CalmTheme.type.headline.tabular(), color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (footnote != null) {
            Text(footnote, style = CalmTheme.type.caption.tabular(), color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Barre verticale pleine hauteur de son conteneur : socle creusé, part remplie à l'accent. */
@Composable
internal fun VerticalBar(fraction: Float, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val shape = RoundedCornerShape(Radii.small)
    Box(modifier.background(c.surfaceSunken, shape), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
        if (fraction > 0f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0.06f, 1f))
                    .background(c.accent, shape),
            )
        }
    }
}
