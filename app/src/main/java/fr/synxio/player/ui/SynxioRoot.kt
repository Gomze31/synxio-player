package fr.synxio.player.ui

import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.layout.WindowLayoutPolicy
import fr.synxio.player.ui.nav.MainShell
import fr.synxio.player.ui.screens.welcome.WelcomeScreen
import fr.synxio.player.ui.screens.welcome.openAppSettings
import fr.synxio.player.ui.screens.welcome.welcomeState
import fr.synxio.player.ui.theme.AmbientBackdrop
import fr.synxio.player.ui.theme.LocalScenePulse
import fr.synxio.player.ui.theme.rememberScenePulse
import fr.synxio.player.ui.theme.shaders.LocalSceneUniforms
import fr.synxio.player.ui.theme.shaders.LocalShaderSupport
import fr.synxio.player.ui.theme.shaders.SceneUniforms
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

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
    // Lecteur ouvert ou mini-lecteur visible : alimenté par MainShell.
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
            MainShell(viewModel, openPlayerRequest, openDriveModeRequest, openRunRequest, onSurfaceVisible = { surfaceVisible = it })
        } else {
            val context = LocalContext.current
            WelcomeScreen(
                // Après « Ne plus demander », la demande système ne s'affiche plus : le bouton
                // renvoie alors vers les réglages de l'app au lieu de ne rien faire.
                state = welcomeState(permissionAsked, permission.status.shouldShowRationale),
                onAllow = {
                    permissionAsked = true
                    permission.launchPermissionRequest()
                },
                onOpenSettings = { openAppSettings(context) },
            )
        }
        }
    }
}
