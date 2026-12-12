package fr.synxio.player.ui.nav

import android.content.Intent
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import fr.synxio.player.R
import fr.synxio.player.store.StoreScreens
import fr.synxio.player.ui.components.LocalPlayerAnimatedScope
import fr.synxio.player.ui.components.LocalSharedTransitionScope
import fr.synxio.player.ui.components.MiniPlayer
import fr.synxio.player.ui.components.PlayerSheetState
import fr.synxio.player.ui.components.SynxioNavRail
import fr.synxio.player.ui.components.SynxioSnackbar
import fr.synxio.player.ui.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.haptics.SynxioHaptics
import fr.synxio.player.ui.haptics.rememberSynxioHaptics
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.layout.NavPlacement
import fr.synxio.player.ui.screens.nowplaying.NowPlayingScreen
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.glass
import fr.synxio.player.ui.theme.glowShadow
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
internal fun MainScaffold(viewModel: AppViewModel, openPlayerRequest: Long, openDriveModeRequest: Long, openRunRequest: Long, onSurfaceVisible: (Boolean) -> Unit) {
    val navController = rememberNavController()
    val showNav = shouldShowNav(navController)
    // Grand écran : la navigation quitte le bas pour un rail à gauche du contenu.
    val navOnRail = LocalSynxioLayout.current.nav == NavPlacement.RAIL
    val snackbarHost = remember { SnackbarHostState() }
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val miniHidden by viewModel.miniPlayerHidden.collectAsStateWithLifecycle()
    // Seul le réglage haptique sert ici : le reste des réglages ne doit pas recomposer
    // tout l'écran.
    val hapticsEnabled by remember(viewModel) {
        viewModel.settings.map { it.hapticsEnabled }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)
    val metadataProgress by viewModel.metadataProgress.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current
    val haptics = rememberSynxioHaptics(hapticsEnabled)

    // 0 = mini-lecteur, 1 = plein écran. Un seul état continu : le doigt, le retour
    // prédictif et le tap y écrivent tous, l'affichage ne fait que le lire.
    // Bornes 0..1 : le dépassement d'un ressort ne doit pas basculer `expanded` /
    // `fullyExpanded` en fin d'animation.
    val expansion = remember { Animatable(0f).apply { updateBounds(0f, 1f) } }
    val expanded by remember { derivedStateOf { expansion.value > 0f } }
    val fullyExpanded by remember { derivedStateOf { expansion.value >= 1f } }
    // snapshotFlow : lire `expansion.value` ici en composition recomposerait MainScaffold
    // à chaque image pendant le geste.
    val hasSong = playerState.currentSong != null
    LaunchedEffect(miniHidden, hasSong) {
        snapshotFlow { expansion.value > 0f }
            .distinctUntilChanged()
            .collect { open -> onSurfaceVisible(open || (!miniHidden && hasSong)) }
    }
    val scope = rememberCoroutineScope()
    // La fenêtre peut ne pas être mesurée à la première composition : sans hauteur
    // positive, pas de suivi au doigt (les gestes se replient sur l'ouverture simple).
    val screenHeightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val sheet = remember(screenHeightPx) {
        if (screenHeightPx > 0f) PlayerSheetState(screenHeightPx) else null
    }
    fun playerSpec(): AnimationSpec<Float> =
        if (reduceMotion) Motion.standard(Motion.SHORT) else Motion.spatial()
    fun openPlayer() { scope.launch { expansion.animateTo(1f, playerSpec()) } }
    fun closePlayer() { scope.launch { expansion.animateTo(0f, playerSpec()) } }
    // Seuil d'ouverture déjà signalé pendant le balayage vers le haut en cours.
    var expandTicked by remember { mutableStateOf(false) }

    // Un jeton plutôt qu'un booléen : la notification peut demander le lecteur plusieurs
    // fois pendant que l'app tourne, chaque demande doit l'ouvrir.
    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest > 0L) openPlayer()
    }

    // Notification « Voiture détectée » ou ouverture automatique : un jeton par demande.
    LaunchedEffect(openDriveModeRequest) {
        if (openDriveModeRequest > 0L && navController.currentDestination?.route != Routes.DRIVE_MODE) {
            closePlayer()
            navController.navigate(Routes.DRIVE_MODE)
        }
    }

    // Raccourci « Course » de l'écran d'accueil : un jeton par demande.
    LaunchedEffect(openRunRequest) {
        if (openRunRequest > 0L && navController.currentDestination?.route != Routes.RUN_MODE) {
            closePlayer()
            navController.navigate(Routes.RUN_MODE)
        }
    }

    // « Quitter avec la voiture » : la voiture débranchée referme l'écran du mode voiture.
    LaunchedEffect(Unit) {
        viewModel.carExitRequests.collect { _ ->
            if (navController.currentDestination?.route == Routes.DRIVE_MODE) navController.popBackStack()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHost.showSnackbar(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.actionMessages.collect { message ->
            val result = snackbarHost.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) message.onAction()
        }
    }

    // Le partage est collecté ici et non dans l'écran du lecteur : la carte doit pouvoir
    // être générée depuis n'importe où, y compris quand le lecteur est replié.
    val context = LocalContext.current
    val shareChooserTitle = stringResource(R.string.home_share_chooser)
    LaunchedEffect(Unit) {
        viewModel.shareIntents.collect { intent ->
            runCatching {
                context.startActivity(Intent.createChooser(intent, shareChooserTitle))
            }.onFailure { android.util.Log.w("ShareCard", "startActivity a échoué", it) }
        }
    }

    PredictiveBackHandler(enabled = expanded) { progress ->
        // L'aperçu part de la position courante : le lecteur peut être en cours d'ouverture.
        val from = expansion.value
        // Cible à rétablir si le geste est annulé : celle de l'animation en cours (le
        // premier `snapTo` l'interrompt), ou la valeur courante au repos. Revenir à `from`
        // laisserait le lecteur à mi-course, mini-lecteur invisible et taps avalés.
        val restore = expansion.targetValue
        try {
            progress.collect { event ->
                // Aperçu partiel : le lecteur ne descend que de 40 % pendant le geste système.
                if (!reduceMotion) expansion.snapTo(from * (1f - event.progress * 0.4f))
            }
        } catch (e: CancellationException) {
            // Geste annulé : la coroutine du gestionnaire peut être annulée elle aussi, le
            // retour en place passe donc par la portée de l'écran.
            scope.launch { expansion.animateTo(restore, playerSpec()) }
            throw e
        }
        // Hors du `try` : l'annulation de la fermeture (second retour, doigt qui reprend le
        // lecteur) ne doit pas le rouvrir.
        closePlayer()
    }

    // Saveur github : proposition de mise à jour au démarrage. Saveur play : rien.
    StoreScreens.StartupUpdateCheck(snackbarHost)

    // Couche commune des éléments partagés : pochettes des grilles vers les détails, et
    // pochette du mini-lecteur vers le lecteur plein écran.
    CompositionLocalProvider(LocalSynxioHaptics provides haptics) {
    SharedTransitionLayout(Modifier.fillMaxSize()) {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
    Box(Modifier.fillMaxSize()) {
        // Le rail est le voisin de gauche du Scaffold, pas son contenu : le mini-lecteur et
        // les messages restent ainsi dans la colonne de contenu, jamais sous le rail.
        Row(Modifier.fillMaxSize()) {
        if (navOnRail && showNav) {
            val railEntry by navController.currentBackStackEntryAsState()
            SynxioNavRail(
                currentRoute = railEntry?.destination?.route,
                onSelect = { navController.navigateToTopLevel(it.route) },
            )
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHost) { SynxioSnackbar(it) } },
            bottomBar = {
                Column {
                    // Seules les récupérations demandées à la main s'affichent ici : la passe
                    // automatique de la bibliothèque reste discrète, visible dans les réglages.
                    AnimatedVisibility(
                        visible = metadataProgress.manual && !fullyExpanded,
                        enter = slideInVertically(Motion.enter()) { it / 2 } + fadeIn(Motion.enter()),
                        exit = slideOutVertically(Motion.exit()) { it / 2 } + fadeOut(Motion.exit()),
                    ) {
                        fr.synxio.player.ui.components.MetadataProgressPill(metadataProgress)
                    }
                    AnimatedVisibility(
                        visible = playerState.currentSong != null && !fullyExpanded && !miniHidden,
                        enter = slideInVertically(Motion.enter()) { it / 2 } + fadeIn(Motion.enter()),
                        exit = slideOutVertically(Motion.exit()) { it / 2 } + fadeOut(Motion.exit()),
                    ) {
                        CompositionLocalProvider(LocalPlayerAnimatedScope provides this) {
                        MiniPlayer(
                            state = playerState,
                            position = viewModel.position,
                            // Le mini-lecteur s'efface pendant la première moitié de l'ouverture.
                            modifier = Modifier.graphicsLayer {
                                alpha = (1f - 2f * expansion.value).coerceIn(0f, 1f)
                            },
                            onExpand = { openPlayer() },
                            onExpandDrag = { totalY ->
                                val s = sheet
                                if (!reduceMotion && s != null) {
                                    val next = s.dragTo(0f, totalY)
                                    // Un `tick` au franchissement du seuil d'ouverture, une fois par geste.
                                    if (!expandTicked && next >= PlayerSheetState.OPEN_THRESHOLD) {
                                        expandTicked = true
                                        haptics.tick()
                                    }
                                    scope.launch { expansion.snapTo(next) }
                                }
                            },
                            onExpandRelease = { velocity ->
                                expandTicked = false
                                val s = sheet
                                val target = if (reduceMotion || s == null) 1f else s.settle(0f, expansion.value, velocity)
                                scope.launch { expansion.animateTo(target, playerSpec()) }
                            },
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onPrevious = viewModel::previous,
                            onDismiss = viewModel::dismissMiniPlayer,
                        )
                        }
                    }

                    if (showNav && !navOnRail) {
                        // `NavigationBar` absorbe déjà l'encoche de navigation système.
                        BottomBar(navController)
                    } else {
                        // Sans elle (écran plein, ou navigation sur le rail), plus rien
                        // n'absorbe cette encoche : le mini-lecteur
                        // descendait sous la barre système, qui interceptait la moitié
                        // basse de ses boutons. Ils paraissaient affichés mais ne
                        // répondaient qu'au tiers supérieur.
                        Spacer(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        )
                    }
                }
            },
        ) { padding ->
            AppNavHost(
                navController = navController,
                viewModel = viewModel,
                onOpenPlayer = { openPlayer() },
                // Marge haute réservée aux onglets : leurs en-têtes éditoriaux n'ont pas de
                // barre Material. Les écrans secondaires ont une TopAppBar qui absorbe déjà
                // la barre d'état ; ajouter la marge du Scaffold la doublait.
                modifier = Modifier.padding(
                    top = if (showNav) padding.calculateTopPadding() else 0.dp,
                    bottom = padding.calculateBottomPadding(),
                ),
            )
        }
        }

        // Le lecteur suit [expansion] : il monte depuis le mini-lecteur et redescend vers
        // lui sous le doigt, et la pochette du mini-lecteur grandit jusqu'à sa place
        // (élément partagé, d'où le conteneur AnimatedVisibility sans transition propre).
        // Animations réduites : simple fondu, sans déplacement.
        AnimatedVisibility(
            visible = expanded,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
        ) {
            CompositionLocalProvider(LocalPlayerAnimatedScope provides this) {
            NowPlayingScreen(
                viewModel = viewModel,
                onCollapse = { closePlayer() },
                onOpenAlbum = { id ->
                    closePlayer()
                    navController.navigate(Routes.album(id))
                },
                onOpenArtist = { name ->
                    closePlayer()
                    navController.navigate(Routes.artist(name))
                },
                onEditTags = { songId ->
                    closePlayer()
                    navController.navigate(Routes.tags(songId))
                },
                onOpenEqualizer = {
                    closePlayer()
                    navController.navigate(Routes.EQUALIZER)
                },
                onOpenDriveMode = {
                    closePlayer()
                    navController.navigate(Routes.DRIVE_MODE)
                },
                onOpenPartyMode = {
                    closePlayer()
                    navController.navigate(Routes.PARTY_MODE)
                },
                onTrim = { song ->
                    closePlayer()
                    navController.navigate(Routes.trim(song.id))
                },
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
    }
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

/**
 * Les écrans plein écran, qui ont leur propre barre de titre et un bouton retour.
 *
 * Décidé ici plutôt que dans [BottomBar] : le conteneur doit connaître la réponse pour
 * compenser l'encoche de navigation quand la barre est masquée.
 */
@Composable
private fun shouldShowNav(navController: NavHostController): Boolean {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: return true

    val fullScreen = route.startsWith("album/") ||
            route.startsWith("artist/") ||
            route.startsWith("genre/") ||
            route.startsWith("folder/") ||
            route.startsWith("playlist/") ||
            route.startsWith("smart/") ||
            route.startsWith("rule/") ||
            route.startsWith("rule_editor/") ||
            route.startsWith("tags/") ||
            route.startsWith("trim/") ||
            route == Routes.EQUALIZER ||
            route == Routes.REPAIR ||
            route == Routes.DOWNLOAD ||
            route == Routes.STATS ||
            route == Routes.HISTORY ||
            route == Routes.BACKUP ||
            route == Routes.ABOUT ||
            route == Routes.ADVANCED_SEARCH ||
            route == Routes.DUPLICATES ||
            route == Routes.RECENTS ||
            route == Routes.DRIVE_MODE ||
            route == Routes.RUN_MODE ||
            route == Routes.NATURAL ||
            route == Routes.PARTY_MODE

    return !fullScreen
}

/**
 * Barre de navigation flottante en verre.
 *
 * Une pilule translucide posée au-dessus de l'aurore, au lieu de la barre opaque pleine
 * largeur de Material. L'onglet actif porte une capsule à la signature Lumen qui
 * **glisse** d'un onglet à l'autre (ressort spatial) au lieu de clignoter : on voit d'où
 * l'on vient et où l'on va.
 */
@Composable
private fun BottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedIndex = TopLevel.entries.indexOfFirst { it.route == currentRoute }
    val reduceMotion = LocalReduceMotion.current
    val haptics = LocalSynxioHaptics.current
    val colors = SynxioTheme.colors

    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Space.md, end = Space.md, top = Space.xs, bottom = Space.sm)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .glowShadow(SynxioShape.pill, colors.brandEnd.copy(alpha = 0.5f), elevation = 18.dp)
                .clip(SynxioShape.pill)
                .glass(SynxioShape.pill, strength = 1f)
                .padding(horizontal = Space.xs),
        ) {
            val itemWidth = maxWidth / TopLevel.entries.size
            val indicatorWidth = 56.dp
            val target = itemWidth * selectedIndex.coerceAtLeast(0) + (itemWidth - indicatorWidth) / 2
            val offset by animateDpAsState(
                targetValue = target,
                animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "navIndicatorOffset",
            )
            val indicatorAlpha by animateFloatAsState(
                if (selectedIndex >= 0) 1f else 0f,
                Motion.standardOrSnap(reduceMotion, Motion.SHORT),
                label = "navIndicatorAlpha",
            )
            // Capsule commune, dessinée sous les icônes : elle voyage, les icônes restent.
            Box(
                Modifier
                    .offset(x = offset, y = 9.dp)
                    .size(width = indicatorWidth, height = 32.dp)
                    .graphicsLayer { alpha = indicatorAlpha }
                    .clip(SynxioShape.pill)
                    .background(colors.brandBrushHorizontal)
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopLevel.entries.forEach { destination ->
                    NavItem(
                        destination = destination,
                        selected = currentRoute == destination.route,
                        onClick = {
                            if (currentRoute != destination.route) haptics.tap()
                            navController.navigateToTopLevel(destination.route)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

/**
 * Une destination, commune à la barre basse et au rail des grands écrans (`SynxioNavRail`) :
 * l'appelant fixe la taille. [showLabel] faux : icône seule, le nom reste lu par TalkBack.
 */
@Composable
internal fun NavItem(
    destination: TopLevel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = SynxioTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val iconTint by animateColorAsState(
        if (selected) colors.onBrand else scheme.onSurfaceVariant,
        Motion.standardOrSnap(reduceMotion, Motion.SHORT),
        label = "navIconTint",
    )
    val labelTint by animateColorAsState(
        if (selected) scheme.onSurface else scheme.onSurfaceVariant,
        Motion.standardOrSnap(reduceMotion, Motion.SHORT),
        label = "navLabelTint",
    )
    val iconScale by animateFloatAsState(
        if (selected && !reduceMotion) 1.08f else 1f,
        Motion.spatialBouncy(),
        label = "navIcon",
    )
    Column(
        modifier = modifier
            .clip(SynxioShape.pill)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(width = 56.dp, height = 32.dp), contentAlignment = Alignment.Center) {
            Icon(
                destination.icon,
                contentDescription = if (showLabel) null else stringResource(destination.labelRes),
                tint = iconTint,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
            )
        }
        if (showLabel) Spacer(Modifier.height(3.dp))
        if (showLabel) Text(
            text = stringResource(destination.labelRes),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            color = labelTint,
            // Espacement nul : sur un écran de 360 dp, une colonne fait ~65 dp et
            // « Recherche » débordait avec l'espacement par défaut des libellés.
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.sp,
            ),
        )
    }
}
