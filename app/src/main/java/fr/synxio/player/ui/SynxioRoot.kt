package fr.synxio.player.ui

import androidx.compose.ui.platform.LocalWindowInfo
import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.SeasonalBackdrop
import fr.synxio.player.ui.viewmodel.AppViewModel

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

    // Mise en page décidée une fois, ici, depuis la taille de la fenêtre : les écrans la
    // lisent par LocalSynxioLayout. La configuration suit la rotation, le pli et le
    // multi-fenêtre (`configChanges` complet au manifeste).
    val window = LocalWindowInfo.current.containerDpSize
    val synxioLayout = remember(window) {
        WindowLayoutPolicy(window.width.value.toInt(), window.height.value.toInt())
    }

    // Les écrans transparents partagent le décor de la saison.
    Box(Modifier.fillMaxSize().background(CalmTheme.colors.background)) {
        SeasonalBackdrop()
        CompositionLocalProvider(LocalSynxioLayout provides synxioLayout) {
        if (permission.status.isGranted) {
            MainShell(viewModel, openPlayerRequest, openDriveModeRequest, openRunRequest)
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
