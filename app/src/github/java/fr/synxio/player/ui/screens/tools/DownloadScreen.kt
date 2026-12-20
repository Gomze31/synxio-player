package fr.synxio.player.ui.screens.tools

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import fr.synxio.design.auroraLight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SearchField
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.theme.calm.CalmMotion
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

/** Action principale du pied d'écran ; on ne passe de l'une à l'autre que par un fondu. */
enum class DownloadAction { DOWNLOADING, READY, NO_VIDEO }

/** Téléchargeur : barre d'adresse, page YouTube, moteur yt-dlp et téléchargement en cours. */
@Immutable
data class DownloadState(
    val address: String = "",
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    /** Chargement de la page web, 0..100 ; la jauge ne s'affiche qu'entre les deux. */
    val pageProgress: Int = 100,
    val engineVersion: String? = null,
    val engineOutdated: Boolean = false,
    val engineUpdating: Boolean = false,
    val downloading: Boolean = false,
    /** Avancement du téléchargement, 0..100. */
    val progress: Float = 0f,
    /** Une vidéo est affichée (ou un lien de vidéo saisi) : on peut la télécharger. */
    val videoOpen: Boolean = false,
) {
    val action: DownloadAction
        get() = when {
            downloading -> DownloadAction.DOWNLOADING
            videoOpen -> DownloadAction.READY
            else -> DownloadAction.NO_VIDEO
        }
    val pageLoading: Boolean get() = pageProgress in 1..99
    val canUpdateEngine: Boolean get() = !engineUpdating && !downloading
}

class DownloadActions(
    val onBack: () -> Unit = {},
    val onAddressChange: (String) -> Unit = {},
    val onOpen: () -> Unit = {},
    val onPaste: () -> Unit = {},
    val onWebBack: () -> Unit = {},
    val onWebForward: () -> Unit = {},
    val onHome: () -> Unit = {},
    val onReload: () -> Unit = {},
    val onUpdateEngine: () -> Unit = {},
    val onDownload: () -> Unit = {},
)

/**
 * Téléchargeur YouTube en Calme : une barre, la recherche ou le lien, la navigation web, la
 * ligne du moteur yt-dlp, la page ([web]) et l'action principale en pied d'écran (accent :
 * « Télécharger en MP3 » seulement, quand une vidéo est ouverte).
 */
@Composable
fun DownloadScreen(state: DownloadState, actions: DownloadActions, modifier: Modifier = Modifier, web: @Composable () -> Unit = {}) {
    val c = CalmTheme.colors
    val reduce = CalmTheme.reduceMotion
    // Les jauges glissent vers la nouvelle valeur au lieu de sauter de palier en palier.
    val pageFraction by animateFloatAsState(
        targetValue = state.pageProgress / 100f,
        animationSpec = if (reduce) snap() else CalmMotion.spatial(CalmMotion.QUICK),
        label = "pageProgress",
    )
    val downloadFraction by animateFloatAsState(
        targetValue = (state.progress / 100f).coerceIn(0f, 1f),
        animationSpec = if (reduce) snap() else CalmMotion.spatial(CalmMotion.STANDARD),
        label = "downloadProgress",
    )
    val pageLoadingLabel = stringResource(R.string.tools_download_page_loading)

    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(title = stringResource(R.string.tools_download_title), onBack = actions.onBack) {
            IconAction(Icons.Rounded.Home, stringResource(R.string.tools_download_web_home), actions.onHome)
            IconAction(Icons.Rounded.Refresh, stringResource(R.string.tools_download_web_refresh), actions.onReload)
        }
        SearchField(
            value = state.address,
            onValueChange = actions.onAddressChange,
            placeholder = stringResource(R.string.tools_download_field_placeholder),
            label = stringResource(R.string.tools_download_field_placeholder),
            clearLabel = stringResource(R.string.tools_download_field_clear),
            onSearch = actions.onOpen,
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.xs), verticalAlignment = Alignment.CenterVertically) {
            IconAction(
                Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.tools_download_web_previous), actions.onWebBack,
                tint = c.inkMuted, enabled = state.canGoBack,
            )
            IconAction(
                Icons.AutoMirrored.Rounded.ArrowForward, stringResource(R.string.tools_download_web_next), actions.onWebForward,
                tint = c.inkMuted, enabled = state.canGoForward,
            )
            Spacer(Modifier.weight(1f))
            IconAction(Icons.Rounded.ContentPaste, stringResource(R.string.tools_download_field_paste), actions.onPaste, tint = c.inkMuted)
            IconAction(Icons.Rounded.Search, stringResource(R.string.tools_download_field_open), actions.onOpen)
        }
        // Jauge de la page : un filet qui apparaît et disparaît en fondu, sans faire sauter la mise en page.
        PageLoadingBar(visible = state.pageLoading, fraction = { pageFraction }, label = pageLoadingLabel)
        EngineRow(state, actions.onUpdateEngine)
        if (state.downloading) {
            ToolProgress(
                label = stringResource(R.string.tools_download_status_title),
                fraction = downloadFraction,
                counter = stringResource(R.string.tools_percent, state.progress.toInt()),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { web() }
        DownloadFooter(state, actions.onDownload)
    }
}

/** Filet de 2 dp, accent sur fond transparent ; sa place est réservée même caché. */
@Composable
private fun PageLoadingBar(visible: Boolean, fraction: () -> Float, label: String) {
    Box(Modifier.fillMaxWidth().height(2.dp)) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(CalmMotion.fade(CalmMotion.QUICK)),
            exit = fadeOut(CalmMotion.fade(CalmMotion.exit(CalmMotion.QUICK))),
        ) {
            LinearProgressIndicator(
                progress = fraction,
                modifier = Modifier.fillMaxWidth().height(2.dp).semantics { contentDescription = label },
                color = CalmTheme.colors.accent,
                trackColor = Color.Transparent,
                drawStopIndicator = {},
            )
        }
    }
}

/** Moteur de téléchargement : version visible, mise à jour à la main ; alerte après un échec typique. */
@Composable
private fun EngineRow(state: DownloadState, onUpdate: () -> Unit) {
    val c = CalmTheme.colors
    Row(
        Modifier.fillMaxWidth().auroraLight(if (state.engineOutdated) c.danger else c.accent).padding(horizontal = Space.screen, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = Space.m)) {
            Text(
                text = stringResource(if (state.engineOutdated) R.string.tools_download_engine_outdated else R.string.tools_download_engine_title),
                style = CalmTheme.type.bodyStrong,
                color = if (state.engineOutdated) c.danger else c.ink,
            )
            Text(
                text = state.engineVersion?.let { stringResource(R.string.tools_download_engine_version, it) }
                    ?: stringResource(R.string.tools_download_engine_version_unknown),
                style = CalmTheme.type.caption,
                color = c.inkMuted,
            )
        }
        SecondaryButton(
            text = stringResource(if (state.engineUpdating) R.string.tools_download_engine_updating else R.string.tools_download_engine_update),
            onClick = onUpdate,
            enabled = state.canUpdateEngine,
            icon = Icons.Rounded.SystemUpdateAlt,
        )
    }
}

/** Pied d'écran : télécharger (accent), ou expliquer qu'il faut ouvrir une vidéo, ou l'avancement. */
@Composable
private fun DownloadFooter(state: DownloadState, onDownload: () -> Unit) {
    val reduce = CalmTheme.reduceMotion
    AnimatedContent(
        targetState = state.action,
        transitionSpec = {
            fadeIn(CalmMotion.fade(CalmMotion.STANDARD, reduce)) togetherWith
                fadeOut(CalmMotion.fade(CalmMotion.exit(CalmMotion.STANDARD), reduce))
        },
        label = "downloadAction",
        modifier = Modifier.navigationBarsPadding(),
    ) { action ->
        ToolFooter {
            val wide = Modifier.fillMaxWidth()
            when (action) {
                DownloadAction.DOWNLOADING -> PrimaryButton(
                    text = stringResource(R.string.tools_download_progress_ongoing, state.progress.toInt()),
                    onClick = {},
                    enabled = false,
                    modifier = wide,
                )
                DownloadAction.READY -> PrimaryButton(
                    text = stringResource(R.string.tools_download_action_download),
                    onClick = onDownload,
                    icon = Icons.Rounded.Download,
                    modifier = wide,
                )
                // Pas de vidéo à l'écran : bouton secondaire qui explique au lieu de rester grisé.
                DownloadAction.NO_VIDEO -> SecondaryButton(
                    text = stringResource(R.string.tools_download_action_open_video),
                    onClick = onDownload,
                    icon = Icons.Rounded.VideoLibrary,
                    modifier = wide,
                )
            }
        }
    }
}
