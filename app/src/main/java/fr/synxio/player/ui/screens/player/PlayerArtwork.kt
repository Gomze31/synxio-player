package fr.synxio.player.ui.screens.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.min
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.components.SharedKeys
import fr.synxio.player.ui.components.sharedPlayerElement
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.theme.calm.CalmTheme
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space

/**
 * Grande pochette (rayon `large`) posée dans un halo de sa propre couleur, avec une lueur portée :
 * la seule image forte du lecteur. Les pochettes
 * de la file défilent à l'horizontale ; s'arrêter sur une autre page passe à ce titre, et un
 * changement de titre venu d'ailleurs fait suivre la page. Seule la pochette en cours est
 * l'élément partagé avec le mini-lecteur. Animations réduites : la page saute sans glisser.
 */
@Composable
internal fun PlayerArtwork(
    song: Song,
    queue: List<Song>,
    queueIndex: Int,
    onSkipTo: (Int) -> Unit,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
) {
    val reduceMotion = CalmTheme.reduceMotion
    val shape = RoundedCornerShape(Radii.large)
    // Onde : la pochette avance quand la musique joue et recule d'un pas en pause (ressort), posée
    // sur une ombre neutre décalée vers le bas. Jamais de halo coloré.
    val scale by animateFloatAsState(
        targetValue = if (playing) 1f else 0.86f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.6f, stiffness = 260f),
        label = "artworkPresence",
    )
    val spotlight = Modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .shadow(elevation = 20.dp, shape = shape, clip = false)
    if (queue.isEmpty() || queueIndex !in queue.indices) {
        // Radio ou flux sans file : une seule pochette, sans balayage.
        BoxWithConstraints(modifier.fillMaxSize().testTag(PlayerTags.ARTWORK), contentAlignment = Alignment.Center) {
            Artwork(
                model = song.artworkUri,
                size = min(maxWidth, maxHeight),
                radius = Radii.large,
                modifier = spotlight.sharedPlayerElement(SharedKeys.playerArt(song.id), shape),
            )
        }
        return
    }
    val pager = rememberPagerState(initialPage = queueIndex, pageCount = { queue.size })
    val latestSkip by rememberUpdatedState(onSkipTo)
    val latestIndex by rememberUpdatedState(queueIndex)
    LaunchedEffect(queueIndex) {
        if (queueIndex != pager.currentPage) {
            if (reduceMotion) pager.scrollToPage(queueIndex) else pager.animateScrollToPage(queueIndex)
        }
    }
    LaunchedEffect(pager.settledPage) {
        if (pager.settledPage != latestIndex) latestSkip(pager.settledPage)
    }
    HorizontalPager(
        state = pager,
        modifier = modifier.fillMaxSize().testTag(PlayerTags.ARTWORK),
        contentPadding = PaddingValues(horizontal = Space.screen),
        pageSpacing = Space.l,
        key = { page -> "${queue.getOrNull(page)?.id}#$page" },
    ) { page ->
        val item = queue[page]
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val side = min(maxWidth, maxHeight)
            Box(
                if (page == queueIndex) spotlight.sharedPlayerElement(SharedKeys.playerArt(item.id), shape) else Modifier,
            ) {
                Artwork(model = item.artworkUri, size = side, radius = Radii.large)
            }
        }
    }
}
