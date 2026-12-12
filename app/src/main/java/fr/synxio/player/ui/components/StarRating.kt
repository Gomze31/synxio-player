package fr.synxio.player.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import fr.synxio.player.R
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/**
 * Note de 1 à 5 étoiles. Toucher la note déjà donnée l'efface : c'est à l'appelant de
 * traduire ce second toucher (voir `AppViewModel.rateCurrent`).
 *
 * Étoiles pleines en `ink`, vides en `inkFaint` (l'accent est réservé à la lecture). Chaque
 * étoile est une cible d'au moins 48 dp et un choix d'un groupe, annoncé « 3 étoiles,
 * sélectionné » par le lecteur d'écran.
 */
@Composable
fun StarRating(
    rating: Int,
    onRate: (Int) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 22.dp,
) {
    val c = CalmTheme.colors
    val noRatingLabel = stringResource(R.string.rating_none)
    val ratingLabel = stringResource(R.string.rating_value, rating)
    val target = max(starSize + 18.dp, Space.touchTarget)
    Row(
        modifier = modifier
            .selectableGroup()
            .semantics { contentDescription = if (rating == 0) noRatingLabel else ratingLabel },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (stars in 1..5) {
            val filled = stars <= rating
            Box(
                Modifier
                    .selectable(selected = stars == rating, role = Role.RadioButton) { onRate(stars) }
                    .size(target),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = pluralStringResource(R.plurals.rating_stars, stars, stars),
                    tint = if (filled) c.ink else c.inkFaint,
                    modifier = Modifier.size(starSize),
                )
            }
        }
    }
}
