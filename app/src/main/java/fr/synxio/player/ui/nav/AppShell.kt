package fr.synxio.player.ui.nav

import fr.synxio.player.ui.theme.calm.auroraAction
import fr.synxio.player.ui.theme.calm.Fluid
import android.content.Intent
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import dev.chrisbanes.haze.rememberHazeState
import fr.synxio.player.ui.theme.calm.LocalHazeState
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.glass
import fr.synxio.player.ui.theme.calm.glassSource
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import fr.synxio.player.R
import fr.synxio.player.store.StoreScreens
import fr.synxio.player.ui.components.LocalPlayerAnimatedScope
import fr.synxio.player.ui.components.LocalSharedTransitionScope
import fr.synxio.player.ui.components.MetadataProgressPill
import fr.synxio.player.ui.components.MiniPlayer
import fr.synxio.player.ui.components.PlayerSheetState
import fr.synxio.design.haptics.LocalSynxioHaptics
import fr.synxio.design.haptics.rememberSynxioHaptics
import fr.synxio.player.ui.layout.WindowLayoutPolicy
import fr.synxio.player.ui.design.CalmSnackbar
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Étiquettes de test de la coquille. */
object AppShellTags {
    const val BAR = "app_nav_bar"
    const val RAIL = "app_nav_rail"
}

/**
 * Coquille Calme, sans état : contenu, accessoire bas (mini-lecteur, progression), barre de
 * navigation sous 600 dp ou rail à gauche au-dessus ([WindowLayoutPolicy.MEDIUM_WIDTH_DP]),
 * et [overlay] par-dessus tout (lecteur plein écran). [showNav] faux : écrans plein écran,
 * ni barre ni rail.
 *
 * Le rail est le voisin de gauche du Scaffold, pas son contenu : le mini-lecteur et les
 * messages restent ainsi dans la colonne de contenu, jamais sous le rail.
 */
@Composable
fun AppShell(
    selected: TopLevel?,
    onSelect: (TopLevel) -> Unit,
    modifier: Modifier = Modifier,
    showNav: Boolean = true,
    snackbarHost: @Composable () -> Unit = {},
    sidebar: (@Composable () -> Unit)? = null,
    deck: (@Composable () -> Unit)? = null,
    bottomAccessory: @Composable ColumnScope.() -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val onRail = LocalWindowInfo.current.containerDpSize.width.value >= WindowLayoutPolicy.MEDIUM_WIDTH_DP
    // Onde : le contenu est la source du verre ; navigation et mini-lecteur le floutent.
    val haze = rememberHazeState()
    CompositionLocalProvider(LocalHazeState provides haze) {
    Box(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            if (onRail && showNav) {
                if (sidebar != null) sidebar() else CalmNavRail(selected, onSelect)
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
                snackbarHost = snackbarHost,
                bottomBar = {
                    val docked = showNav && !onRail
                    val dock = if (docked) Modifier.navigationBarsPadding()
                        .padding(horizontal = Space.m, vertical = Space.s)
                        .glass(Fluid.Dock, strength = .82f) else Modifier
                    Column(dock) {
                        bottomAccessory()
                        if (showNav && !onRail) {
                            // La barre absorbe déjà l'encoche de navigation système (navigationBarsPadding).
                            CalmNavBar(selected, onSelect)
                        } else {
                            // Sans elle (écran plein, ou navigation sur le rail), plus rien
                            // n'absorbe cette encoche : le mini-lecteur descendait sous la barre
                            // système, qui interceptait la moitié basse de ses boutons.
                            Spacer(Modifier.fillMaxWidth().navigationBarsPadding())
                        }
                    }
                },
                content = { padding -> Box(Modifier.fillMaxSize().glassSource()) { content(padding) } },
            )
            if (showNav) deck?.invoke()
        }
        overlay()
    }
    }
}

/**
 * Barre basse Flux : quatre destinations sur une plaque de verre qui floute le contenu ; l'indicateur
 * asymétrique glisse d'onglet en onglet sur un ressort Expressive et
 * s'étire en chemin (coupé par « Réduire les animations »).
 */
@Composable
private fun CalmNavBar(selected: TopLevel?, onSelect: (TopLevel) -> Unit) {
    val c = CalmTheme.colors
    val haptics = LocalSynxioHaptics.current
    val reduce = CalmTheme.reduceMotion
    val tabs = TopLevel.entries
    val index = tabs.indexOf(selected).coerceAtLeast(0)
    val positionState = animateFloatAsState(
        targetValue = index.toFloat(),
        animationSpec = if (reduce) snap() else spring(dampingRatio = Fluid.Motion.Damping, stiffness = Fluid.Motion.Stiffness),
        label = "navCapsule",
    )
    val pill = RoundedCornerShape(fr.synxio.player.ui.theme.calm.seasonalRadius(12))
    Box(
        Modifier
            .testTag(AppShellTags.BAR)
            .fillMaxWidth(),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(NAV_HEIGHT)) {
            val itemWidth = maxWidth / tabs.size
            if (selected != null) {
                Box(
                    Modifier
                        // Lu au placement seulement : le glissement ne recompose pas la barre.
                        .offset {
                            IntOffset(
                                ((itemWidth * positionState.value + (itemWidth - CAPSULE_WIDTH) / 2).toPx()).roundToInt(),
                                CAPSULE_TOP.roundToPx(),
                            )
                        }
                        .size(CAPSULE_WIDTH, CAPSULE_HEIGHT)
                        // S'étire pendant le glissement (jusqu'à +40 %), revient au repos.
                        .graphicsLayer {
                            val travel = kotlin.math.abs(positionState.value - index)
                            scaleX = 1f + 0.4f * travel.coerceAtMost(1f)
                        }
                        .background(auroraAction(), pill),
                )
            }
            Row(Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val isSelected = tab == selected
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .selectable(selected = isSelected, role = Role.Tab) {
                                if (!isSelected) haptics.tap()
                                onSelect(tab)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(CAPSULE_TOP + (CAPSULE_HEIGHT - 24.dp) / 2))
                        Icon(
                            tab.icon,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else c.inkMuted,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(7.dp))
                        CompositionLocalProvider(LocalContentColor provides if (isSelected) c.accent else c.inkMuted) {
                            NavLabel(tab)
                        }
                    }
                }
            }
        }
    }
}

private val NAV_HEIGHT = 68.dp
private val CAPSULE_TOP = 6.dp
private val CAPSULE_WIDTH = 50.dp
private val CAPSULE_HEIGHT = 32.dp

/** Rail des grands écrans : mêmes destinations, filet vertical à droite. */
@Composable
private fun CalmNavRail(selected: TopLevel?, onSelect: (TopLevel) -> Unit) {
    val c = CalmTheme.colors
    val haptics = LocalSynxioHaptics.current
    val colors = NavigationRailItemDefaults.colors(
        selectedIconColor = c.accent,
        selectedTextColor = c.ink,
        indicatorColor = c.accent.copy(.15f),
        unselectedIconColor = c.inkMuted,
        unselectedTextColor = c.inkMuted,
    )
    Row(Modifier.fillMaxHeight().testTag(AppShellTags.RAIL)) {
        NavigationRail(
            containerColor = Color.Transparent,
            contentColor = c.ink,
            modifier = Modifier.glass(RoundedCornerShape(topEnd = Radii.large, bottomEnd = Radii.large), strength = 1f),
        ) {
            TopLevel.entries.forEach { tab ->
                NavigationRailItem(
                    selected = tab == selected,
                    onClick = {
                        if (tab != selected) haptics.tap()
                        onSelect(tab)
                    },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = { NavLabel(tab) },
                    colors = colors,
                )
            }
        }
    }
}

/**
 * Libellé d'onglet, style `label`, toujours sur une ligne : sur un écran étroit (359 dp) ou
 * avec un grand texte, il rétrécit jusqu'à 10 sp au lieu de passer à la ligne ou d'être tronqué.
 */
@Composable
private fun NavLabel(tab: TopLevel) {
    BasicText(
        text = stringResource(tab.labelRes),
        modifier = Modifier.padding(horizontal = 3.dp),
        style = CalmTheme.type.caption.merge(color = LocalContentColor.current),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = CalmTheme.type.caption.fontSize, stepSize = 0.5.sp),
    )
}

/**
 * Destination sélectionnée : celle de la route courante, ou, sur une route secondaire
 * (Réglages, Radios, détails), la dernière destination visitée, qui reste allumée.
 */
@Composable
private fun rememberSelectedTab(route: String?): TopLevel {
    var last by rememberSaveable { mutableStateOf(TopLevel.HOME) }
    val current = TopLevel.fromRoute(route)
    SideEffect { if (current != null) last = current }
    return current ?: last
}

/**
 * Coquille reliée à l'app : pile de navigation, messages, mini-lecteur et lecteur plein écran
 * piloté par un seul état continu d'ouverture.
 */
@Composable
internal fun MainShell(
    viewModel: AppViewModel,
    openPlayerRequest: Long,
    openDriveModeRequest: Long,
    openRunRequest: Long,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showNav = route == null || !isFullScreenRoute(route)
    val selectedTab = rememberSelectedTab(route)
    val window = LocalWindowInfo.current.containerDpSize
    val landscape = window.width >= 1060.dp && window.height >= 540.dp
    val snackbarHost = remember { SnackbarHostState() }
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val miniHidden by viewModel.miniPlayerHidden.collectAsStateWithLifecycle()
    // Seul le réglage haptique sert ici : le reste des réglages ne doit pas recomposer
    // tout l'écran.
    val hapticsEnabled by remember(viewModel) {
        viewModel.settings.map { it.hapticsEnabled }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)
    val metadataProgress by viewModel.metadataProgress.collectAsStateWithLifecycle()
    val reduceMotion = CalmTheme.reduceMotion
    val haptics = rememberSynxioHaptics(hapticsEnabled)
    // Pastille et mini-lecteur montent depuis le bas ; simple fondu bref si « Réduire les animations ».
    val barEnter = if (reduceMotion) fadeIn(CalmMotion.fade(CalmMotion.QUICK)) else
        slideInVertically(CalmMotion.spatial(CalmMotion.STANDARD)) { it / 2 } + fadeIn(CalmMotion.fade(CalmMotion.STANDARD))
    val barExit = if (reduceMotion) fadeOut(CalmMotion.fade(CalmMotion.exit(CalmMotion.QUICK))) else
        slideOutVertically(CalmMotion.spatial(CalmMotion.exit(CalmMotion.STANDARD))) { it / 2 } +
            fadeOut(CalmMotion.fade(CalmMotion.exit(CalmMotion.STANDARD)))

    // 0 = mini-lecteur, 1 = plein écran. Un seul état continu : le doigt, le retour
    // prédictif et le tap y écrivent tous, l'affichage ne fait que le lire.
    // Bornes 0..1 : le dépassement d'un ressort ne doit pas basculer `expanded` /
    // `fullyExpanded` en fin d'animation.
    val expansion = remember { Animatable(0f).apply { updateBounds(0f, 1f) } }
    val expanded by remember { derivedStateOf { expansion.value > 0f } }
    val fullyExpanded by remember { derivedStateOf { expansion.value >= 1f } }
    val scope = rememberCoroutineScope()
    // La fenêtre peut ne pas être mesurée à la première composition : sans hauteur
    // positive, pas de suivi au doigt (les gestes se replient sur l'ouverture simple).
    val screenHeightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val sheet = remember(screenHeightPx) {
        if (screenHeightPx > 0f) PlayerSheetState(screenHeightPx) else null
    }
    fun playerSpec(): AnimationSpec<Float> =
        CalmMotion.spatial(CalmMotion.EMPHASIS, reduceMotion)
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
        AppShell(
            selected = selectedTab,
            onSelect = { navController.selectTopLevel(it, selectedTab) },
            showNav = showNav,
            sidebar = if (landscape) {
                {
                    val select: (TopLevel) -> Unit = { navController.selectTopLevel(it, selectedTab) }
                    AuroraSidebar(selectedTab, select) { chip ->
                        viewModel.setLibraryLastChip(chip.name)
                        select(TopLevel.LIBRARY)
                    }
                }
            } else null,
            deck = if (landscape && !miniHidden && playerState.currentSong != null) {
                { AuroraDeck(viewModel, playerState, ::openPlayer) }
            } else null,
            // Lecteur ouvert : les messages (dont « Annuler » après un retrait de la file) passent
            // au-dessus de lui ; sinon ils resteraient cachés dessous jusqu'à sa fermeture.
            snackbarHost = { if (!fullyExpanded) SnackbarHost(snackbarHost) { CalmSnackbar(it) } },
            bottomAccessory = {
                // Seules les récupérations demandées à la main s'affichent ici : la passe
                // automatique de la bibliothèque reste discrète, visible dans les réglages.
                AnimatedVisibility(
                    visible = metadataProgress.manual && !fullyExpanded,
                    enter = barEnter,
                    exit = barExit,
                ) {
                    MetadataProgressPill(metadataProgress)
                }
                AnimatedVisibility(
                    visible = playerState.currentSong != null && !fullyExpanded && !miniHidden && !(landscape && showNav),
                    enter = barEnter,
                    exit = barExit,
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
            },
            overlay = {
                PlayerHost(
                    visible = expanded,
                    viewModel = viewModel,
                    navController = navController,
                    sheet = sheet,
                    expansion = expansion,
                    scope = scope,
                    haptics = haptics,
                    reduceMotion = reduceMotion,
                    onClose = { closePlayer() },
                )
                if (fullyExpanded) {
                    // Sous l'en-tête du lecteur (56 dp) : jamais sur les commandes ni le bouton lecture.
                    SnackbarHost(
                        snackbarHost,
                        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp),
                    ) { CalmSnackbar(it) }
                }
            },
        ) { padding ->
            AppNavHost(
                navController = navController,
                viewModel = viewModel,
                onOpenPlayer = { openPlayer() },
                // Marge haute réservée aux destinations : leurs en-têtes n'ont pas de barre
                // Material. Les écrans plein écran ont une TopAppBar qui absorbe déjà la barre
                // d'état ; ajouter la marge du Scaffold la doublait.
                modifier = Modifier.padding(
                    top = if (showNav) padding.calculateTopPadding() else 0.dp,
                    bottom = padding.calculateBottomPadding(),
                ),
            )
        }
    }
    }
    }
}
