package fr.synxio.player.ui

import androidx.compose.ui.graphics.graphicsLayer
import android.Manifest
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SharedTransitionLayout
import fr.synxio.player.ui.haptics.LocalSynxioHaptics
import fr.synxio.player.ui.haptics.rememberSynxioHaptics
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavGraphBuilder
import fr.synxio.player.ui.components.LocalNavAnimatedScope
import fr.synxio.player.ui.components.LocalPlayerAnimatedScope
import fr.synxio.player.ui.components.LocalSharedTransitionScope
import fr.synxio.player.ui.components.SynxioSnackbar
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.glowShadow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import android.content.Intent
import android.os.Build
import android.util.Base64
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalWindowInfo
import fr.synxio.player.ui.components.PlayerSheetState
import fr.synxio.player.ui.haptics.SynxioHaptics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation.NavBackStackEntry
import com.google.accompanist.permissions.shouldShowRationale
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import fr.synxio.player.ui.theme.AmbientBackdrop
import fr.synxio.player.ui.theme.shaders.LocalSceneUniforms
import fr.synxio.player.ui.theme.shaders.LocalShaderSupport
import fr.synxio.player.ui.theme.shaders.SceneUniforms
import fr.synxio.player.ui.theme.LocalScenePulse
import fr.synxio.player.ui.theme.rememberScenePulse
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.glass
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.components.MiniPlayer
import fr.synxio.player.ui.screens.DuplicatesScreen
import fr.synxio.player.ui.screens.RecentsScreen
import fr.synxio.player.ui.screens.AlbumDetailScreen
import fr.synxio.player.ui.screens.ArtistDetailScreen
import fr.synxio.player.ui.screens.AdvancedSearchScreen
import fr.synxio.player.ui.screens.AboutScreen
import fr.synxio.player.ui.screens.BackupScreen
import fr.synxio.player.ui.screens.EqualizerScreen
import fr.synxio.player.ui.screens.HistoryScreen
import fr.synxio.player.ui.screens.HomeScreen
import fr.synxio.player.ui.screens.LibraryScreen
import fr.synxio.player.ui.screens.NaturalPlaylistScreen
import fr.synxio.player.ui.screens.PermissionScreen
import fr.synxio.player.ui.screens.PlaylistDetailScreen
import fr.synxio.player.ui.screens.AudiobooksScreen
import fr.synxio.player.ui.screens.RepairScreen
import fr.synxio.player.ui.screens.RulePlaylistEditorScreen
import fr.synxio.player.ui.screens.SearchScreen
import fr.synxio.player.ui.screens.SettingsScreen
import fr.synxio.player.ui.screens.SongListScreen
import fr.synxio.player.ui.screens.StatsScreen
import fr.synxio.player.ui.screens.StatsTab
import fr.synxio.player.ui.screens.RecapScreen
import fr.synxio.player.ui.screens.AlarmsScreen
import fr.synxio.player.ui.screens.TagEditorScreen
import fr.synxio.player.ui.screens.nowplaying.NowPlayingScreen
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.UpdateViewModel
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.platform.LocalConfiguration
import fr.synxio.player.ui.components.SynxioNavRail
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.layout.NavPlacement
import fr.synxio.player.ui.layout.WindowLayoutPolicy
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.text.resolve

/**
 * Destinations de la barre de navigation basse.
 *
 * Cinq au plus (règle Material) : les livres audio, sixième onglet auparavant, sont
 * accessibles depuis l'en-tête de la bibliothèque. Libellés courts volontairement :
 * "Bibliothèque" passerait à la ligne sur un écran étroit.
 */
enum class TopLevel(val route: String, @StringRes val labelRes: Int, val icon: ImageVector) {
    HOME("home", R.string.home_nav_home, Icons.Rounded.Home),
    LIBRARY("library", R.string.home_nav_library, Icons.Rounded.LibraryMusic),
    SEARCH("search", R.string.home_nav_search, Icons.Rounded.Search),
    RADIOS("radios", R.string.home_nav_radios, Icons.Rounded.Radio),
    SETTINGS("settings", R.string.home_nav_settings, Icons.Rounded.Settings),
}

object Routes {
    const val ALBUM = "album/{albumId}"
    const val ARTIST = "artist/{artistName}"
    const val GENRE = "genre/{genreName}"
    const val FOLDER = "folder/{folderPath}"
    const val PLAYLIST = "playlist/{playlistId}"
    const val EQUALIZER = "equalizer"
    const val REPAIR = "repair"
    const val DOWNLOAD = "download"
    const val TAGS = "tags/{songId}"
    /** `tab` facultatif : `stats` ouvre le résumé, `stats?tab=INSIGHTS` le volet Insights. */
    const val STATS = "stats?tab={tab}"
    const val RECAP = "recap"
    const val ALARMS = "alarms"
    const val HISTORY = "history"
    const val BACKUP = "backup"
    const val ABOUT = "about"
    const val ADVANCED_SEARCH = "advanced_search"
    const val DUPLICATES = "duplicates"
    const val RECENTS = "recents"
    const val DRIVE_MODE = "drive_mode"
    const val RUN_MODE = "run_mode"
    const val SMART = "smart/{smartId}"
    const val RULE = "rule/{ruleId}"
    /** `draft` : nom et règles proposés par « Décris ta playlist », encodés par [ruleEditorDraft]. */
    const val RULE_EDITOR = "rule_editor/{ruleId}?draft={draft}"
    const val NATURAL = "natural"
    const val AUDIOBOOKS = "audiobooks"
    const val PARTY_MODE = "party_mode"
    const val TRIM = "trim/{songId}"

    fun album(id: Long) = "album/$id"
    fun stats(tab: StatsTab? = null) = if (tab == null) "stats" else "stats?tab=${tab.name}"
    fun smart(id: SmartPlaylistId) = "smart/${id.name}"
    fun rule(id: Long) = "rule/$id"
    fun ruleEditor(id: Long = -1L) = "rule_editor/$id"
    /** Éditeur en création, prérempli : première ligne le nom, puis le JSON des règles. */
    fun ruleEditorDraft(name: String, rules: fr.synxio.player.data.model.RulePlaylistRules) =
        "rule_editor/-1?draft=${(name + "\n" + rules.toJson()).encode()}"

    fun decodeRuleDraft(raw: String?): Pair<String, fr.synxio.player.data.model.RulePlaylistRules>? {
        val parts = raw?.let(::decode)?.split("\n", limit = 2) ?: return null
        if (parts.size != 2) return null
        return parts[0] to fr.synxio.player.data.model.RulePlaylistRules.fromJson(parts[1])
    }
    fun artist(name: String) = "artist/${name.encode()}"
    fun genre(name: String) = "genre/${name.encode()}"
    fun folder(path: String) = "folder/${path.encode()}"
    fun playlist(id: Long) = "playlist/$id"
    fun tags(songId: Long) = "tags/$songId"
    fun trim(songId: Long) = "trim/$songId"

    // Base64 URL-safe plutôt qu'URL-encoding : les noms d'artistes et les chemins de
    // dossiers contiennent des "/" et des "+" que Navigation décode déjà une fois,
    // ce qui casserait un double encodage classique.
    private val FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    private fun String.encode(): String =
        Base64.encodeToString(toByteArray(Charsets.UTF_8), FLAGS)

    fun decode(value: String): String =
        runCatching { String(Base64.decode(value, FLAGS), Charsets.UTF_8) }.getOrDefault(value)
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SynxioRoot(viewModel: AppViewModel, openPlayerRequest: Long, openDriveModeRequest: Long = 0L, openRunRequest: Long = 0L) {
    val permission = rememberPermissionState(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    )

    var permissionAsked by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(permission.status.isGranted) {
        if (permission.status.isGranted) viewModel.onPermissionGranted() else viewModel.onPermissionLost()
    }

    // Fond ambiant commun à toute l'app : les écrans sont transparents par-dessus.
    //
    // Le Surface d'origine fournissait aussi la couleur de texte par défaut. Sans elle,
    // tout texte sans couleur explicite retombait au noir : titre du lecteur et nom
    // d'album illisibles sur fond sombre. On la fournit explicitement.
    // Seul « en lecture » intéresse le fond : la position change quatre fois par seconde
    // et ne doit pas recomposer la racine de l'app.
    val isPlaying by remember(viewModel) {
        viewModel.playerState.map { it.isPlaying }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val sceneReactive by remember(viewModel) {
        viewModel.settings.map { it.sceneReactive }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = true)
    // Lecteur ouvert ou mini-lecteur visible : alimenté par MainScaffold.
    var surfaceVisible by remember { mutableStateOf(false) }
    val scenePulse = rememberScenePulse(
        pulse = viewModel.pulse,
        sceneReactive = sceneReactive,
        playing = isPlaying,
        surfaceVisible = surfaceVisible,
    )

    // Uniformes de l'aurore : remplis par le fond, lus par le verre réfracté et le canvas.
    val sceneUniforms = remember { SceneUniforms() }

    // Mise en page décidée une fois, ici, depuis la taille de la fenêtre : les écrans la
    // lisent par LocalSynxioLayout. La configuration suit la rotation, le pli et le
    // multi-fenêtre (`configChanges` complet au manifeste).
    val configuration = LocalConfiguration.current
    val synxioLayout = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        WindowLayoutPolicy(configuration.screenWidthDp, configuration.screenHeightDp)
    }

    Box(Modifier.fillMaxSize()) {
        AmbientBackdrop(drifting = isPlaying, pulse = scenePulse, uniforms = sceneUniforms, shaders = viewModel.shaderSupport)
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            LocalScenePulse provides scenePulse,
            LocalShaderSupport provides viewModel.shaderSupport,
            LocalSceneUniforms provides sceneUniforms,
            LocalSynxioLayout provides synxioLayout,
        ) {
        if (permission.status.isGranted) {
            MainScaffold(viewModel, openPlayerRequest, openDriveModeRequest, openRunRequest, onSurfaceVisible = { surfaceVisible = it })
        } else {
            PermissionScreen(
                // Après « Ne plus demander », la demande système ne s'affiche plus : le
                // bouton renvoie alors vers les réglages de l'app au lieu de ne rien faire.
                permanentlyDenied = permissionAsked && !permission.status.shouldShowRationale,
                onRequest = {
                    permissionAsked = true
                    permission.launchPermissionRequest()
                },
            )
        }
        }
    }
}

@Composable
private fun MainScaffold(viewModel: AppViewModel, openPlayerRequest: Long, openDriveModeRequest: Long, openRunRequest: Long, onSurfaceVisible: (Boolean) -> Unit) {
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

    val updateViewModel: UpdateViewModel = hiltViewModel()
    val updateState by updateViewModel.state.collectAsStateWithLifecycle()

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

    LaunchedEffect(updateState.pendingIntent) {
        updateState.pendingIntent?.let { intent ->
            context.startActivity(intent)
            updateViewModel.consumeIntent()
        }
    }

    LaunchedEffect(updateState.message) {
        updateState.message?.let { msg ->
            snackbarHost.showSnackbar(msg)
            updateViewModel.consumeMessage()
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

    var dismissUpdate by remember { mutableStateOf(false) }

    if (updateState.hasUpdate && !dismissUpdate && !updateState.downloading) {
        AlertDialog(
            onDismissRequest = { dismissUpdate = true },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.home_update_title), style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    stringResource(
                        R.string.home_update_message,
                        updateState.available?.versionName.orEmpty(),
                        updateState.available?.notes.orEmpty(),
                    )
                )
            },
            confirmButton = {
                fr.synxio.player.ui.components.BrandButton(
                    text = stringResource(R.string.home_update_confirm),
                    onClick = { updateViewModel.downloadAndInstall() },
                )
            },
            dismissButton = {
                TextButton(onClick = { dismissUpdate = true }) {
                    Text(stringResource(R.string.home_update_later))
                }
            }
        )
    }

    if (updateState.downloading) {
        AlertDialog(
            onDismissRequest = { },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.home_update_downloading_title), style = MaterialTheme.typography.headlineSmall) },
            text = { 
                Column {
                    Text(stringResource(R.string.home_update_downloading_message))
                    Spacer(Modifier.padding(8.dp))
                    fr.synxio.player.ui.components.BrandProgressBar(
                        progress = updateState.progress,
                        height = 6.dp,
                    )
                }
            },
            confirmButton = { },
            dismissButton = {
                TextButton(onClick = { updateViewModel.cancel() }) {
                    Text(stringResource(R.string.common_action_cancel))
                }
            }
        )
    }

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

/**
 * `composable` qui fournit aussi sa portée d'animation aux éléments partagés
 * ([LocalNavAnimatedScope]) : une pochette posée avec `sharedNavElement` voyage alors
 * d'un écran à l'autre sans que l'écran ait à connaître la navigation.
 */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable(route = route, arguments = arguments) { entry ->
    CompositionLocalProvider(LocalNavAnimatedScope provides this) { content(entry) }
}

/**
 * Navigation gardée : n'agit que si l'écran courant est au premier plan. Un double appui rapide
 * n'ouvre donc pas deux fois le même écran, et deux appuis sur « Retour » ne vident pas la pile.
 */
private fun NavHostController.go(route: String) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navigate(route)
}

private fun NavHostController.back() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) popBackStack()
}

/** Un seul exemplaire de chaque onglet dans la pile, état conservé. */
private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    viewModel: AppViewModel,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val topLevelRoutes = remember { TopLevel.entries.map { it.route }.toSet() }
    fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch() =
        initialState.destination.route in topLevelRoutes && targetState.destination.route in topLevelRoutes

    // Deux gestes de navigation, deux mouvements :
    //  - entre onglets, un fondu enchaîné (« fade through ») : pas de direction, ce sont
    //    des lieux voisins ;
    //  - vers un détail, un glissement court sur l'axe horizontal (« shared axis ») qui
    //    dit « j'avance », et l'inverse au retour.
    // Le défaut de Navigation était un fondu de 700 ms, deux fois plus lent que le reste.
    NavHost(
        navController = navController,
        startDestination = TopLevel.HOME.route,
        modifier = modifier,
        enterTransition = {
            when {
                reduceMotion -> fadeIn(Motion.enter(Motion.SHORT))
                isTabSwitch() -> fadeIn(Motion.enter()) + scaleIn(Motion.enter(), initialScale = 0.97f)
                else -> fadeIn(Motion.enter()) + slideInHorizontally(Motion.enter()) { it / 10 }
            }
        },
        exitTransition = {
            when {
                reduceMotion || isTabSwitch() -> fadeOut(Motion.exit())
                else -> fadeOut(Motion.exit()) + slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { -it / 20 }
            }
        },
        popEnterTransition = {
            when {
                reduceMotion -> fadeIn(Motion.enter(Motion.SHORT))
                isTabSwitch() -> fadeIn(Motion.enter())
                else -> fadeIn(Motion.enter()) + slideInHorizontally(Motion.enter()) { -it / 20 }
            }
        },
        popExitTransition = {
            when {
                reduceMotion || isTabSwitch() -> fadeOut(Motion.exit())
                else -> fadeOut(Motion.exit()) + slideOutHorizontally(Motion.exit(Motion.MEDIUM)) { it / 10 }
            }
        },
    ) {
        screen(TopLevel.HOME.route) {
            HomeScreen(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenPlayer = onOpenPlayer,
                // Comme un appui sur l'onglet : sans ces options, « Tout voir » empilait une
                // seconde bibliothèque par-dessus celle de la barre de navigation.
                onSeeAll = { navController.navigateToTopLevel(TopLevel.LIBRARY.route) },
                onSeeRecents = { navController.go(Routes.RECENTS) },
                onOpenSmartPlaylist = { navController.go(Routes.smart(it)) },
                onOpenBook = { navController.go(Routes.folder(it)) },
                onOpenInsights = { navController.go(Routes.stats(StatsTab.INSIGHTS)) },
                onOpenRun = { navController.go(Routes.RUN_MODE) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
            )
        }

        screen(TopLevel.LIBRARY.route) {
            LibraryScreen(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenGenre = { navController.go(Routes.genre(it)) },
                onOpenFolder = { navController.go(Routes.folder(it)) },
                onEditTags = { navController.go(Routes.tags(it)) },
                onOpenPlaylist = { navController.go(Routes.playlist(it)) },
                onOpenSmartPlaylist = { navController.go(Routes.smart(it)) },
                onOpenRulePlaylist = { navController.go(Routes.rule(it)) },
                onCreateRulePlaylist = { navController.go(Routes.ruleEditor()) },
                onEditRulePlaylist = { navController.go(Routes.ruleEditor(it)) },
                onOpenAudiobooks = { navController.go(Routes.AUDIOBOOKS) },
                onOpenRun = { navController.go(Routes.RUN_MODE) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
            )
        }

        screen(Routes.NATURAL) {
            NaturalPlaylistScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onSave = { name, rules -> navController.go(Routes.ruleEditorDraft(name, rules)) },
            )
        }

        screen(Routes.AUDIOBOOKS) {
            AudiobooksScreen(
                viewModel = viewModel,
                onOpenFolder = { navController.go(Routes.folder(it)) },
                onBack = { navController.back() },
            )
        }

        screen(TopLevel.SEARCH.route) {
            SearchScreen(
                viewModel = viewModel,
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenGenre = { navController.go(Routes.genre(it)) },
                onNavigateToDownload = { navController.go(Routes.DOWNLOAD) },
                onDescribePlaylist = { navController.go(Routes.NATURAL) },
            )
        }

        screen(TopLevel.RADIOS.route) {
            fr.synxio.player.ui.screens.RadiosScreen(
                viewModel = viewModel,
            )
        }

        screen(TopLevel.SETTINGS.route) {
            SettingsScreen(
                viewModel = viewModel,
                onOpenEqualizer = { navController.go(Routes.EQUALIZER) },
                onOpenRepair = { navController.go(Routes.REPAIR) },
                onOpenDuplicates = { navController.go(Routes.DUPLICATES) },
                onNavigateToStats = { navController.go(Routes.stats()) },
                onNavigateToHistory = { navController.go(Routes.HISTORY) },
                onNavigateToBackup = { navController.go(Routes.BACKUP) },
                onNavigateToAbout = { navController.go(Routes.ABOUT) },
                onNavigateToAdvancedSearch = { navController.go(Routes.ADVANCED_SEARCH) },
                onOpenAlarms = { navController.go(Routes.ALARMS) },
            )
        }
        

        screen(Routes.ALBUM) { entry ->
            val id = entry.arguments?.getString("albumId")?.toLongOrNull()
            AlbumDetailScreen(
                viewModel = viewModel,
                albumId = id,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.ARTIST) { entry ->
            val name = entry.arguments?.getString("artistName")?.let(Routes::decode).orEmpty()
            ArtistDetailScreen(
                viewModel = viewModel,
                artistName = name,
                onBack = { navController.back() },
                onOpenAlbum = { navController.go(Routes.album(it)) },
            )
        }

        screen(Routes.GENRE) { entry ->
            val name = entry.arguments?.getString("genreName")?.let(Routes::decode).orEmpty()
            // Bibliothèque observée : après une restauration de processus ou une édition de tags,
            // l'écran se remplit ou se met à jour au lieu de rester sur un instantané vide.
            val library by viewModel.library.collectAsStateWithLifecycle()
            val genre = remember(library, name) { viewModel.genreByName(name) }
            SongListScreen(
                viewModel = viewModel,
                title = name,
                subtitle = stringResource(R.string.home_detail_genre),
                eyebrow = stringResource(R.string.home_detail_genre),
                songs = genre?.songs.orEmpty(),
                artworkModel = genre?.artworkUris?.firstOrNull(),
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.FOLDER) { entry ->
            val path = entry.arguments?.getString("folderPath")?.let(Routes::decode).orEmpty()
            val library by viewModel.library.collectAsStateWithLifecycle()
            val folder = remember(library, path) { viewModel.folderByPath(path) }
            val songs = folder?.songs.orEmpty()
            // Un dossier de livre audio est un livre : on y montre où en est l'écoute, et
            // le bouton principal reprend au chapitre en cours plutôt qu'au premier.
            val isBook = songs.isNotEmpty() && songs.all { it.isAudiobook }
            val bookProgress by viewModel.bookProgress.collectAsStateWithLifecycle()
            val progress = if (isBook) bookProgress[path] else null
            val resumable = progress != null && progress.started && !progress.finished
            val bookFallbackLabel = stringResource(R.string.home_detail_book_fallback)
            SongListScreen(
                viewModel = viewModel,
                title = folder?.name ?: stringResource(R.string.home_detail_folder),
                subtitle = path,
                eyebrow = stringResource(if (isBook) R.string.home_label_audiobook else R.string.home_detail_folder),
                songs = songs,
                artworkModel = songs.firstOrNull()?.artworkUri,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
                showTrackNumbers = isBook,
                playLabel = stringResource(if (resumable) R.string.home_action_resume else R.string.common_action_play),
                onPlay = if (isBook) ({ viewModel.resumeBook(songs) }) else null,
                topBarActions = {
                    if (isBook) {
                        val finished = progress?.finished == true
                        IconButton(
                            onClick = {
                                viewModel.setPlayed(songs, played = !finished, label = folder?.name ?: bookFallbackLabel)
                            },
                        ) {
                            Icon(
                                if (finished) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
                                contentDescription = stringResource(
                                    if (finished) R.string.home_book_mark_unplayed else R.string.home_book_mark_played
                                ),
                            )
                        }
                    }
                },
                headerExtras = {
                    if (isBook) fr.synxio.player.ui.screens.BookHeaderExtras(viewModel, songs, progress)
                },
            )
        }

        screen(Routes.PLAYLIST) { entry ->
            val id = entry.arguments?.getString("playlistId")?.toLongOrNull() ?: -1L
            PlaylistDetailScreen(
                viewModel = viewModel,
                playlistId = id,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.EQUALIZER) {
            EqualizerScreen(onBack = { navController.back() })
        }

        screen(Routes.REPAIR) {
            RepairScreen(onBack = { navController.back() })
        }

        screen(Routes.DOWNLOAD) {
            fr.synxio.player.ui.screens.DownloadScreen(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.DUPLICATES) {
            DuplicatesScreen(onBack = { navController.back() })
        }

        screen(Routes.RECENTS) {
            RecentsScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
            )
        }

        screen(Routes.DRIVE_MODE) {
            fr.synxio.player.ui.screens.DriveModeScreen(
                viewModel = viewModel,
                onExit = { navController.back() }
            )
        }

        screen(Routes.RUN_MODE) {
            fr.synxio.player.ui.screens.RunScreen(
                viewModel = viewModel,
                onExit = { navController.back() }
            )
        }

        screen(Routes.PARTY_MODE) {
            fr.synxio.player.ui.screens.PartyScreen(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.SMART) { entry ->
            // L'identifiant vient de l'URL : une valeur inconnue (raccourci obsolète,
            // lien restauré) ne doit pas faire planter la navigation.
            val id = entry.arguments?.getString("smartId")
                ?.let { name -> SmartPlaylistId.entries.firstOrNull { it.name == name } }
            val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
            val smart = remember(smartPlaylists, id) { smartPlaylists.firstOrNull { it.id == id } }
            SongListScreen(
                viewModel = viewModel,
                title = smart?.title?.resolve() ?: stringResource(R.string.home_smart_fallback_title),
                subtitle = smart?.description?.resolve() ?: stringResource(R.string.home_smart_fallback_subtitle),
                eyebrow = stringResource(R.string.home_section_for_you),
                songs = smart?.songs.orEmpty(),
                artworkModel = smart?.artworkUris?.firstOrNull(),
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
            )
        }

        screen(
            route = Routes.RULE,
            arguments = listOf(navArgument("ruleId") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("ruleId") ?: -1L
            val rulePlaylists by viewModel.rulePlaylists.collectAsStateWithLifecycle()
            val rule = rulePlaylists.firstOrNull { it.id == id }
            var menuExpanded by remember { mutableStateOf(false) }
            var deleting by remember { mutableStateOf(false) }

            SongListScreen(
                viewModel = viewModel,
                title = rule?.name ?: stringResource(R.string.home_rule_fallback_title),
                subtitle = stringResource(R.string.home_rule_playlist),
                eyebrow = stringResource(R.string.home_rule_playlist),
                songs = rule?.songs.orEmpty(),
                artworkModel = rule?.songs?.distinctBy { it.albumId }?.take(4)?.map { it.artworkUri },
                onBack = { navController.back() },
                onEditTags = { navController.go(Routes.tags(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                topBarActions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.home_rule_options))
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.home_action_edit)) },
                                onClick = {
                                    menuExpanded = false
                                    navController.go(Routes.ruleEditor(id))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.common_action_delete)) },
                                onClick = {
                                    menuExpanded = false
                                    deleting = true
                                },
                            )
                        }
                    }
                },
            )

            if (deleting && rule != null) {
                AlertDialog(
                    onDismissRequest = { deleting = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    title = { Text(stringResource(R.string.home_rule_delete_title), style = MaterialTheme.typography.headlineSmall) },
                    text = { Text(stringResource(R.string.home_rule_delete_message, rule.name)) },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.deleteRulePlaylist(rule)
                            deleting = false
                            navController.popBackStack()
                        }) { Text(stringResource(R.string.common_action_delete), color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = { deleting = false }) { Text(stringResource(R.string.common_action_cancel)) }
                    },
                )
            }
        }

        screen(
            route = Routes.RULE_EDITOR,
            arguments = listOf(
                navArgument("ruleId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("draft") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val id = entry.arguments?.getLong("ruleId") ?: -1L
            val draft = remember(entry) { Routes.decodeRuleDraft(entry.arguments?.getString("draft")) }
            RulePlaylistEditorScreen(
                ruleId = id,
                onBack = { navController.back() },
                draft = draft,
            )
        }

        screen(Routes.TAGS) { entry ->
            val songId = entry.arguments?.getString("songId")?.toLongOrNull() ?: -1L
            TagEditorScreen(
                songId = songId,
                onBack = { navController.back() },
                onMessage = viewModel::showMessage,
            )
        }

        // ========================================================================
        // NOUVELLES ROUTES
        // ========================================================================

        screen(
            route = Routes.STATS,
            arguments = listOf(
                navArgument("tab") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) { entry ->
            val initialTab = entry.arguments?.getString("tab")
                ?.let { name -> StatsTab.entries.firstOrNull { it.name == name } }
                ?: StatsTab.SUMMARY
            StatsScreen(
                viewModel = viewModel,
                initialTab = initialTab,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                // On reste sur l'écran : le mini-lecteur apparaît et l'on peut continuer à
                // parcourir. Le renvoyer en arrière coupait l'utilisateur dans son élan.
                onPlaySong = { songs, index -> viewModel.play(songs, index) },
                onOpenRecap = { navController.go(Routes.RECAP) },
            )
        }

        screen(Routes.ALARMS) {
            AlarmsScreen(onBack = { navController.back() })
        }

        screen(Routes.RECAP) {
            RecapScreen(
                onBack = { navController.back() },
                onPlay = { viewModel.play(it) },
            )
        }

        screen(Routes.HISTORY) {
            HistoryScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) },
                // On reste sur l'écran : le mini-lecteur apparaît et l'on peut continuer à
                // parcourir. Le renvoyer en arrière coupait l'utilisateur dans son élan.
                onPlaySong = { songs, index -> viewModel.play(songs, index) }
            )
        }

        screen(Routes.BACKUP) {
            BackupScreen(
                viewModel = viewModel,
                onBack = { navController.back() }
            )
        }

        screen(Routes.ABOUT) {
            AboutScreen(
                onBack = { navController.back() }
            )
        }

        screen(Routes.ADVANCED_SEARCH) {
            AdvancedSearchScreen(
                viewModel = viewModel,
                onBack = { navController.back() },
                onPlaySong = { songs, index -> viewModel.play(songs, index) },
                onOpenArtist = { navController.go(Routes.artist(it)) },
                onOpenAlbum = { navController.go(Routes.album(it)) }
            )
        }

        screen(Routes.TRIM) { entry ->
            val songId = entry.arguments?.getString("songId")?.toLongOrNull() ?: -1L
            val library by viewModel.library.collectAsStateWithLifecycle()
            val song = library.songs.find { it.id == songId }
            if (song != null) {
                fr.synxio.player.ui.screens.TrimScreen(
                    song = song,
                    viewModel = viewModel,
                    onBack = { navController.back() }
                )
            } else {
                // Naviguer hors composition : un popBackStack direct ici serait rejoué
                // à chaque recomposition.
                androidx.compose.runtime.LaunchedEffect(Unit) { navController.back() }
            }
        }
    }
}
