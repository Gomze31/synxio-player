package fr.synxio.player.ui.layout

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Largeur maximale d'une colonne de lecture : au-delà, les lignes deviennent pénibles à suivre. */
val ContentMaxWidth: Dp = 840.dp

/**
 * Colonne de lecture : `widthIn(max = 840.dp)` centré dans la largeur disponible.
 *
 * Mesure maison plutôt que `wrapContentWidth` : sous 840 dp les contraintes passent telles
 * quelles, le téléphone se dessine donc exactement comme avant.
 */
fun Modifier.contentWidth(): Modifier = layout { measurable, constraints ->
    val max = ContentMaxWidth.roundToPx()
    if (!constraints.hasBoundedWidth || constraints.maxWidth <= max) {
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        val placeable = measurable.measure(
            constraints.copy(minWidth = minOf(constraints.minWidth, max), maxWidth = max)
        )
        val width = constraints.maxWidth
        layout(width, placeable.height) { placeable.place((width - placeable.width) / 2, 0) }
    }
}

/**
 * Nombre de colonnes d'une grille adaptative : autant de cellules d'au moins [minCellDp] que la
 * largeur en contient, espacement compris. Jamais moins d'une.
 */
fun adaptiveColumns(availableDp: Float, minCellDp: Float, spacingDp: Float = 0f): Int {
    if (minCellDp <= 0f || availableDp <= 0f) return 1
    return ((availableDp + spacingDp) / (minCellDp + spacingDp)).toInt().coerceAtLeast(1)
}

/**
 * Taille minimale d'une cellule d'album sur grand écran, déduite du réglage « colonnes » du
 * téléphone : la carte garde à peu près la taille qu'elle a sur un téléphone de 360 dp avec ce
 * réglage, et la grille gagne des colonnes au lieu de grossir les pochettes.
 */
fun albumMinCellDp(phoneColumns: Int): Int = when (phoneColumns.coerceIn(2, 4)) {
    2 -> 200
    3 -> 160
    else -> 128
}
