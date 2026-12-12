package fr.synxio.player.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.nav.NavItem
import fr.synxio.player.ui.nav.TopLevel
import fr.synxio.player.ui.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.glass
import fr.synxio.player.ui.theme.glowShadow

/** Largeur de la pilule du rail. */
private val RailWidth = 80.dp

/** Capsule de sélection : la même que celle de la barre basse. */
private val IndicatorWidth = 56.dp
private val IndicatorHeight = 32.dp

/** Hauteur d'une destination : celle de la barre basse, réduite si la fenêtre est basse. */
private val ItemMaxHeight = 68.dp
private val ItemMinHeight = 48.dp

/** Sous cette hauteur, le libellé ne tient plus sous l'icône : icône seule, nom lu par TalkBack. */
private val ItemLabelMinHeight = 56.dp

/** Icône + écart + libellé, tels que dessinés par `NavItem`. */
private val ItemContentHeight = 51.dp

/**
 * Rail de navigation des grands écrans : la barre basse Lumen, tournée d'un quart.
 *
 * Même pilule de verre flottante, même capsule à la signature qui **glisse** d'une
 * destination à l'autre, mêmes icônes et libellés ([TopLevel]). Sur une fenêtre basse
 * (téléphone couché) les destinations se resserrent jusqu'à 48 dp, puis le rail défile.
 */
@Composable
fun SynxioNavRail(
    currentRoute: String?,
    onSelect: (TopLevel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val destinations = TopLevel.entries
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalSynxioHaptics.current
    val colors = SynxioTheme.colors

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            // Le rail absorbe lui-même la barre d'état, l'encoche et le bord gauche : il vit
            // hors du Scaffold.
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
            .padding(start = Space.md, end = Space.xs, top = Space.sm, bottom = Space.sm),
        contentAlignment = Alignment.Center,
    ) {
        val itemHeight = ((maxHeight - Space.xs * 2) / destinations.size)
            .coerceIn(ItemMinHeight, ItemMaxHeight)
        val showLabels = itemHeight >= ItemLabelMinHeight
        val indicatorInset =
            (itemHeight - if (showLabels) ItemContentHeight else IndicatorHeight) / 2

        Box(
            Modifier
                .width(RailWidth)
                .glowShadow(SynxioShape.pill, colors.brandEnd.copy(alpha = 0.5f), elevation = 18.dp)
                .clip(SynxioShape.pill)
                .glass(SynxioShape.pill, strength = 1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = Space.xs),
        ) {
            val offset by animateDpAsState(
                targetValue = itemHeight * selectedIndex.coerceAtLeast(0) + indicatorInset,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "railIndicatorOffset",
            )
            val indicatorAlpha by animateFloatAsState(
                if (selectedIndex >= 0) 1f else 0f,
                Motion.standardOrSnap(reduceMotion, Motion.SHORT),
                label = "railIndicatorAlpha",
            )
            // Capsule commune, dessinée sous les icônes : elle voyage, les icônes restent.
            Box(
                Modifier
                    .offset(x = (RailWidth - IndicatorWidth) / 2, y = offset)
                    .size(width = IndicatorWidth, height = IndicatorHeight)
                    .graphicsLayer { alpha = indicatorAlpha }
                    .clip(SynxioShape.pill)
                    .background(colors.brandBrushHorizontal)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                destinations.forEach { destination ->
                    NavItem(
                        destination = destination,
                        selected = currentRoute == destination.route,
                        onClick = {
                            if (currentRoute != destination.route) haptics.tap()
                            onSelect(destination)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight),
                        showLabel = showLabels,
                    )
                }
            }
        }
    }
}
