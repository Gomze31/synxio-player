package fr.synxio.player.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.navigation.NavHostController
import fr.synxio.player.ui.components.LocalPlayerAnimatedScope
import fr.synxio.player.ui.components.PlayerSheetState
import fr.synxio.player.ui.haptics.SynxioHaptics
import fr.synxio.player.ui.screens.nowplaying.NowPlayingScreen
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Hôte du lecteur plein écran, posé par-dessus la coquille.
 *
 * Le lecteur suit [expansion] : il monte depuis le mini-lecteur et redescend vers lui sous le
 * doigt, et la pochette du mini-lecteur grandit jusqu'à sa place (élément partagé, d'où le
 * conteneur AnimatedVisibility sans transition propre). Animations réduites : simple fondu,
 * sans déplacement. Chaque sortie vers un autre écran referme d'abord le lecteur.
 */
@Composable
internal fun PlayerHost(
    visible: Boolean,
    viewModel: AppViewModel,
    navController: NavHostController,
    sheet: PlayerSheetState?,
    expansion: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    haptics: SynxioHaptics,
    reduceMotion: Boolean,
    onClose: () -> Unit,
) {
    fun leaveTo(route: String) {
        onClose()
        navController.navigate(route)
    }
    AnimatedVisibility(
        visible = visible,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        CompositionLocalProvider(LocalPlayerAnimatedScope provides this) {
            NowPlayingScreen(
                viewModel = viewModel,
                onCollapse = onClose,
                onOpenAlbum = { id -> leaveTo(Routes.album(id)) },
                onOpenArtist = { name -> leaveTo(Routes.artist(name)) },
                onEditTags = { songId -> leaveTo(Routes.tags(songId)) },
                onOpenEqualizer = { leaveTo(Routes.EQUALIZER) },
                onOpenDriveMode = { leaveTo(Routes.DRIVE_MODE) },
                onOpenPartyMode = { leaveTo(Routes.PARTY_MODE) },
                onTrim = { song -> leaveTo(Routes.trim(song.id)) },
                // Le geste est posé avant la couche graphique : ses coordonnées restent
                // celles de l'écran, pas celles du lecteur qui descend sous le doigt.
                modifier = Modifier
                    .playerDismissGesture(sheet, expansion, scope, haptics, reduceMotion)
                    .graphicsLayer {
                        val e = expansion.value.coerceIn(0f, 1f)
                        translationY = if (reduceMotion) 0f else (1f - e) * size.height
                        alpha = if (reduceMotion) e else 1f
                    },
            )
        }
    }
}

/**
 * Balayage vers le bas qui referme le lecteur en suivant le doigt.
 *
 * Le geste ne part que du haut de l'écran ([PlayerSheetState.canStartDrag]) ; une liste
 * défilable (paroles, file) consomme entièrement le geste vertical : le lecteur ne se
 * ferme pas depuis ces zones. Un `tick` haptique signale
 * le franchissement du seuil de fermeture, une fois par geste. Animations réduites : rien
 * ne suit le doigt, la décision tombe au relâcher. Sans hauteur d'écran mesurée
 * ([sheet] nul), le geste est inactif.
 */
private fun Modifier.playerDismissGesture(
    sheet: PlayerSheetState?,
    expansion: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    haptics: SynxioHaptics,
    reduceMotion: Boolean,
): Modifier = if (sheet == null) this else pointerInput(sheet, reduceMotion, haptics) {
    val spec: AnimationSpec<Float> = if (reduceMotion) Motion.standard(Motion.SHORT) else Motion.spatial()
    val tracker = VelocityTracker()
    var allowed = false
    var start = 1f
    var total = 0f
    var ticked = false
    // Le lecteur peut être saisi en pleine animation : la règle de décision et le retour
    // en cas d'annulation partent de l'ancre la plus proche du départ, pas de la valeur
    // intermédiaire (saisi en se fermant, il ne doit pas se rouvrir sur un infime glissé).
    fun origin(from: Float): Float = if (from > 0.5f) 1f else 0f
    detectVerticalDragGestures(
        onDragStart = { offset ->
            allowed = sheet.canStartDrag(offset.y / size.height)
            start = expansion.value
            total = 0f
            ticked = false
            tracker.resetTracking()
        },
        onDragEnd = {
            if (!allowed) return@detectVerticalDragGestures
            val velocity = tracker.calculateVelocity().y
            val target = if (reduceMotion) {
                if (total > size.height * PlayerSheetState.OPEN_THRESHOLD || velocity >= PlayerSheetState.FLING_VELOCITY) 0f else 1f
            } else {
                sheet.settle(origin(start), expansion.value, velocity)
            }
            scope.launch { expansion.animateTo(target, spec) }
        },
        onDragCancel = {
            if (allowed) scope.launch { expansion.animateTo(origin(start), spec) }
        },
    ) { change, dragAmount ->
        if (!allowed) return@detectVerticalDragGestures
        change.consume()
        total += dragAmount
        tracker.addPosition(change.uptimeMillis, change.position)
        if (!reduceMotion) {
            val next = sheet.dragTo(start, total)
            if (!ticked && next <= 1f - PlayerSheetState.OPEN_THRESHOLD) {
                ticked = true
                haptics.tick()
            }
            scope.launch { expansion.snapTo(next) }
        }
    }
}
