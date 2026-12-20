package fr.synxio.player.ui.screens.welcome

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.theme.calm.Ambience
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/** Où en est l'accès aux fichiers audio : jamais demandé, refusé, ou refusé pour de bon. */
enum class WelcomeState { NotAsked, Denied, PermanentlyDenied }

/**
 * État de Bienvenue d'après la demande système. Après un refus, Android propose encore la demande
 * tant qu'il juge utile d'expliquer ([shouldShowRationale]) ; sinon (« Ne plus demander » ou deux
 * refus) la fenêtre système ne s'affichera plus et seuls les réglages permettent d'accorder l'accès.
 */
fun welcomeState(asked: Boolean, shouldShowRationale: Boolean): WelcomeState = when {
    !asked -> WelcomeState.NotAsked
    shouldShowRationale -> WelcomeState.Denied
    else -> WelcomeState.PermanentlyDenied
}

/** Ouvre la fiche de l'app dans les réglages système (Autorisations). */
fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

/**
 * Écran unique du premier lancement : le nom, une phrase, un bouton « Autoriser l'accès à la
 * musique ». Il remplace l'onboarding de quatre pages et l'écran d'autorisation, et réapparaît tant
 * que l'accès manque. Refusé : une explication et la possibilité de redemander ; refusé pour de bon :
 * l'explication et un bouton vers les réglages système. Aucun mouvement : rien ne change sans action.
 * Onde : le champ de couleur de la palette (sans pochette) éclaire la scène, le nom porte la couleur primaire.
 */
@Composable
fun WelcomeScreen(
    state: WelcomeState,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CalmTheme.colors
    val t = CalmTheme.type
    Box(modifier.fillMaxSize()) {
      Ambience(artwork = null, modifier = Modifier.matchParentSize(), veilTop = .48f, veilBottom = .90f)
      Box(
        Modifier
            .fillMaxSize()
            .systemBarsPadding(),
        contentAlignment = Alignment.Center,
      ) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen, vertical = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            fr.synxio.design.SignatureMark(Modifier.size(88.dp), c.accent)
            Spacer(Modifier.height(Space.m))
            Text(
                text = "Synxio Player",
                style = t.display,
                color = c.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Space.l))
            Text(
                text = stringResource(R.string.welcome_sentence),
                style = t.title,
                color = c.inkMuted,
                textAlign = TextAlign.Center,
            )
            when (state) {
                WelcomeState.NotAsked -> Unit
                WelcomeState.Denied -> Explanation(R.string.welcome_denied_body)
                WelcomeState.PermanentlyDenied -> Explanation(R.string.welcome_permanently_denied_body)
            }
            Spacer(Modifier.height(Space.xxl))
            if (state == WelcomeState.PermanentlyDenied) {
                PrimaryButton(
                    text = stringResource(R.string.welcome_open_settings),
                    onClick = onOpenSettings,
                    icon = Icons.Rounded.Settings,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                PrimaryButton(
                    text = stringResource(R.string.welcome_allow),
                    onClick = onAllow,
                    icon = Icons.Rounded.LibraryMusic,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(Space.l))
            Text(
                text = stringResource(R.string.welcome_promise),
                style = t.caption,
                color = c.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
      }
    }
}

@Composable
private fun Explanation(textRes: Int) {
    Spacer(Modifier.height(Space.m))
    Text(
        text = stringResource(textRes),
        style = CalmTheme.type.body,
        color = CalmTheme.colors.inkMuted,
        textAlign = TextAlign.Center,
    )
}
