package fr.synxio.player.ui.screens.tools

import android.annotation.SuppressLint
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.repo.YoutubeUrls
import fr.synxio.player.ui.viewmodel.DownloadViewModel

private const val YOUTUBE_HOME = "https://m.youtube.com/"

/**
 * Téléchargeur YouTube : une WebView cantonnée à YouTube et un bouton qui télécharge
 * l'audio de la vidéo affichée. Tient [DownloadViewModel] et la WebView ; l'écran
 * ([DownloadScreen]) est sans état.
 *
 * Toute URL passe par [YoutubeUrls] (normalisation https, liste d'hôtes autorisés) : rien
 * d'autre n'est chargé dans la WebView. Les retours passent par la snackbar de l'app.
 */
@Composable
fun DownloadRoute(
    viewModel: DownloadViewModel,
    onMessage: (String) -> Unit,
    onLibraryChanged: () -> Unit,
    onBack: () -> Unit,
) {
    val isDownloading by viewModel.isDownloading.collectAsStateWithLifecycle()
    val progress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val ytDlpVersion by viewModel.ytDlpVersion.collectAsStateWithLifecycle()
    val ytDlpOutdated by viewModel.ytDlpOutdated.collectAsStateWithLifecycle()
    val isUpdatingYtDlp by viewModel.isUpdatingYtDlp.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refreshYtDlpVersion() }
    var currentUrl by remember { mutableStateOf(YOUTUBE_HOME) }
    var inputUrl by rememberSaveable { mutableStateOf("") }
    var webPageProgress by remember { mutableIntStateOf(100) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBackWeb by remember { mutableStateOf(false) }
    var canGoForwardWeb by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    // Textes lus hors composition (snackbar) : résolus ici, capturés par les lambdas.
    val clipboardLinkMessage = stringResource(R.string.tools_download_clipboard_link)
    val onlyYoutubeMessage = stringResource(R.string.tools_download_only_youtube)
    val clipboardEmptyMessage = stringResource(R.string.tools_download_clipboard_empty)
    val openVideoMessage = stringResource(R.string.tools_download_open_video_hint)

    fun back() {
        if (webView?.canGoBack() == true) webView?.goBack() else onBack()
    }

    // Retour système : reculer dans l'historique web s'il existe.
    BackHandler { back() }

    // Détection d'un lien YouTube dans le presse-papier à l'ouverture.
    LaunchedEffect(Unit) {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null && clipboard.hasPrimaryClip() &&
                clipboard.primaryClipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true
            ) {
                val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                // Seul un lien YouTube validé et reconstruit en https:// est repris.
                val safeUrl = YoutubeUrls.normalize(clipText)
                if (safeUrl != null) {
                    inputUrl = safeUrl
                    currentUrl = safeUrl
                    webView?.loadUrl(safeUrl)
                    onMessage(clipboardLinkMessage)
                }
            }
        }
    }

    fun load(url: String) {
        currentUrl = url
        inputUrl = url
        webView?.loadUrl(url)
    }

    fun loadTargetUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val youtubeUrl = YoutubeUrls.normalize(trimmed)
        val finalUrl = when {
            youtubeUrl != null -> youtubeUrl
            // Lien vers un autre site (ou autre schéma) : jamais chargé dans la WebView.
            // Tout autre texte devient une simple recherche YouTube (encodée), donc inoffensif.
            trimmed.contains("://") || trimmed.startsWith("javascript:", ignoreCase = true) -> {
                onMessage(onlyYoutubeMessage)
                return
            }
            else -> "https://m.youtube.com/results?search_query=${android.net.Uri.encode(trimmed)}"
        }
        load(finalUrl)
        focusManager.clearFocus()
    }

    val state = DownloadState(
        address = inputUrl,
        canGoBack = canGoBackWeb,
        canGoForward = canGoForwardWeb,
        pageProgress = webPageProgress,
        engineVersion = ytDlpVersion,
        engineOutdated = ytDlpOutdated,
        engineUpdating = isUpdatingYtDlp,
        downloading = isDownloading,
        progress = progress,
        videoOpen = YoutubeUrls.normalizeVideo(currentUrl) != null,
    )
    val actions = DownloadActions(
        onBack = ::back,
        onAddressChange = { inputUrl = it },
        onOpen = { loadTargetUrl(inputUrl.ifBlank { currentUrl }) },
        onPaste = {
            runCatching {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = clipboard?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                if (!clip.isNullOrBlank()) loadTargetUrl(clip) else onMessage(clipboardEmptyMessage)
            }
        },
        onWebBack = { webView?.goBack() },
        onWebForward = { webView?.goForward() },
        onHome = { load(YOUTUBE_HOME) },
        onReload = { webView?.reload() },
        onUpdateEngine = { if (state.canUpdateEngine) viewModel.updateYtDlp(onMessage) },
        onDownload = {
            // Le lien saisi d'abord, sinon la page affichée : toujours validé et canonique.
            // downloadYoutube annonce lui-même le démarrage dans la snackbar.
            val target = YoutubeUrls.normalizeVideo(inputUrl) ?: YoutubeUrls.normalizeVideo(currentUrl)
            if (target != null) viewModel.downloadYoutube(target, onMessage, onLibraryChanged) else onMessage(openVideoMessage)
        },
    )

    DownloadScreen(state, actions) {
        YoutubeWebView(
            initialUrl = currentUrl,
            onCreated = { webView = it },
            onHistory = { url, back, forward ->
                if (url != null) {
                    currentUrl = url
                    inputUrl = url
                }
                canGoBackWeb = back
                canGoForwardWeb = forward
            },
            onProgress = { value, back, forward ->
                webPageProgress = value
                canGoBackWeb = back
                canGoForwardWeb = forward
            },
        )
    }
}

/**
 * WebView cantonnée à YouTube : les autres liens HTTPS s'ouvrent dans le navigateur, tout autre
 * schéma (intent://, javascript:, file:…) est bloqué. Pas d'accès aux fichiers ni aux contenus.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YoutubeWebView(
    initialUrl: String,
    onCreated: (WebView) -> Unit,
    onHistory: (url: String?, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    onProgress: (progress: Int, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
) {
    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.userAgentString = settings.userAgentString.replace("; wv", "")

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val target = request?.url ?: return true
                        if (YoutubeUrls.isAllowedInWebView(target.toString())) return false
                        if (request.isForMainFrame && target.scheme.equals("https", ignoreCase = true)) {
                            runCatching {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW, target)
                                        .addCategory(Intent.CATEGORY_BROWSABLE)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        return true
                    }

                    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                        onHistory(url, view?.canGoBack() == true, view?.canGoForward() == true)
                        super.doUpdateVisitedHistory(view, url, isReload)
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        onProgress(newProgress, view?.canGoBack() == true, view?.canGoForward() == true)
                        super.onProgressChanged(view, newProgress)
                    }
                }

                onCreated(this)
                loadUrl(initialUrl)
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}
