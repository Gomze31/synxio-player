package fr.synxio.player.widget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import fr.synxio.player.MainActivity
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.playback.PlaybackService
import fr.synxio.player.playback.PlayerConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.glance.color.ColorProvider as dayNight

/*
 * Briques communes aux deux widgets Synxio, au style Calme.
 *
 * Un widget passe par RemoteViews : pas de flou, pas d'animation, des mises à jour
 * comptées. L'identité Calme s'y traduit sans effet : un fond uni (jetons clair, sombre ou
 * noir), l'encre pour le texte, un seul accent pour le bouton lecture, la progression et
 * les commandes actives. La pochette est la seule image. Les couleurs viennent de
 * [WidgetColors], testé sur la JVM.
 */

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun widgetUpdater(): WidgetUpdater
    fun playerConnection(): PlayerConnection
}

internal fun Context.widgetEntryPoint(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

/** Ce que le widget affiche quand son propre état Glance est encore vide. */
internal class WidgetFallback(val snapshot: WidgetSnapshot, val theme: WidgetTheme)

/**
 * Dernière photo connue et thème de l'application, lus avant la composition.
 *
 * Un widget fraîchement posé n'a pas encore d'état Glance : sans repli, il affichait
 * « Touchez lecture » alors qu'un titre était en pause. Écrire cet état depuis
 * `provideGlance` ne suffisait pas : la session l'avait déjà lu. Les images manquantes
 * (aucun widget n'existait quand le morceau a commencé) sont préparées ici.
 */
internal suspend fun widgetFallback(context: Context): WidgetFallback {
    val updater = context.widgetEntryPoint().widgetUpdater()
    val snapshot = runCatching { updater.ensurePrepared(WidgetSnapshotStore.load(context)) }
        .getOrElse { WidgetSnapshotStore.load(context) }
    return WidgetFallback(snapshot, updater.themeMode())
}

/** État affiché : celui publié au widget, sinon le repli ; jamais « en lecture » sans service. */
internal fun resolveSnapshot(prefs: androidx.datastore.preferences.core.Preferences, fallback: WidgetFallback): WidgetSnapshot {
    val own = WidgetSnapshot.from(prefs)
    val snapshot = if (own.isEmpty) fallback.snapshot else own
    // Processus tué pendant la lecture : la photo dit « en lecture » alors que rien ne joue.
    return if (snapshot.isPlaying && !PlaybackService.isRunning) snapshot.copy(isPlaying = false) else snapshot
}

/** Thème publié au widget, sinon celui lu au moment de la composition. */
internal fun resolveTheme(prefs: androidx.datastore.preferences.core.Preferences, fallback: WidgetFallback): WidgetTheme =
    prefs[WidgetSnapshot.Keys.THEME]?.let { WidgetTheme.of(it) } ?: fallback.theme

/**
 * Couleurs d'un widget Calme, au format Glance.
 *
 * En thème « système », chaque couleur est une paire jour/nuit : c'est le lanceur qui
 * choisit, au moment d'afficher, selon le mode sombre du téléphone. Les valeurs viennent
 * de [WidgetColors] ; l'accent est celui de la pochette quand elle en donne un, sinon la
 * braise Synxio, et le bouton lecture prend alors le dégradé du logo ([signature]).
 */
internal class WidgetPalette(private val theme: WidgetTheme, accentDark: Int, accentLight: Int) {

    /** Bouton lecture au dégradé signature (aucun accent de pochette). */
    val signature = WidgetColors.usesSignature(accentDark, accentLight)

    private val day = WidgetColors.day(accentLight)
    private val night = WidgetColors.night(accentDark, black = theme == WidgetTheme.AMOLED)

    private fun pick(of: (WidgetScheme) -> Color): ColorProvider = when (theme) {
        WidgetTheme.SYSTEM -> dayNight(day = of(day), night = of(night))
        WidgetTheme.LIGHT -> ColorProvider(of(day))
        WidgetTheme.DARK, WidgetTheme.AMOLED -> ColorProvider(of(night))
    }

    val background = pick { it.background }
    val text = pick { it.ink }
    val textVariant = pick { it.inkMuted }
    val accent = pick { it.accent }
    /** Pastille derrière une commande active (aléatoire, répétition). */
    val activeFill = pick { it.activeFill }
    val track = pick { it.track }
    /** Fond d'une pochette absente. */
    val placeholder = pick { it.placeholder }
    /** Icône posée sur le disque d'accent, ou sur le dégradé signature. */
    val onAccent = if (signature) ColorProvider(WidgetColors.onSignature) else pick { it.onAccent }

    companion object {
        fun of(s: WidgetSnapshot, theme: WidgetTheme) = WidgetPalette(theme, s.accent, s.accentLight)
    }
}

/**
 * Fond du widget : aplat uni aux coins du système.
 *
 * Android 12+ : coins `system_app_widget_background_radius` et vue marquée comme fond
 * (`appWidgetBackground`) pour les transitions du lanceur. Avant, `cornerRadius` est sans
 * effet : un fond arrondi en drawable, teinté, le remplace.
 */
@Composable
internal fun WidgetSurface(
    palette: WidgetPalette,
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable () -> Unit,
) {
    val base = modifier.fillMaxSize().appWidgetBackground()
    val scene = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        base.background(palette.background).cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        base.background(
            imageProvider = ImageProvider(R.drawable.widget_bg_round),
            colorFilter = ColorFilter.tint(palette.background),
        )
    }
    Box(modifier = scene, content = { content() })
}

/** Texte des ressources dans la langue de l'app : le contexte d'un widget garde celle du système. */
@Composable
internal fun widgetString(id: Int): String = AppLocale.localized(LocalContext.current).getString(id)

/**
 * Pochette du morceau (coins déjà arrondis dans l'image, voir WidgetArtRenderer), ou
 * aplat neutre avec une note. Un toucher ouvre le lecteur complet.
 */
@Composable
internal fun WidgetArtwork(snapshot: WidgetSnapshot, palette: WidgetPalette, size: Dp) {
    val art = rememberBitmap(snapshot.artPath)
    val open = openPlayerAction()
    if (art != null) {
        Image(
            provider = ImageProvider(art),
            contentDescription = widgetString(R.string.widgets_artwork_open_player),
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(size).clickable(open),
        )
    } else {
        Box(
            modifier = GlanceModifier.size(size).cornerRadius(size * WidgetMetrics.ART_CORNER_FRACTION).background(palette.placeholder)
                .clickable(open),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_note),
                contentDescription = widgetString(R.string.widgets_action_open_player),
                colorFilter = ColorFilter.tint(palette.accent),
                modifier = GlanceModifier.size(size * 0.42f),
            )
        }
    }
}

/** Surtitre : état de la lecture, petites capitales en encre atténuée (l'accent est réservé à l'action). */
@Composable
internal fun WidgetEyebrow(text: String, palette: WidgetPalette) {
    Text(
        text = text.uppercase(),
        maxLines = 1,
        style = TextStyle(
            color = palette.textVariant,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily("sans-serif-medium"),
        ),
    )
}

/** Libellé du surtitre selon l'état. */
@Composable
internal fun eyebrowFor(s: WidgetSnapshot): String {
    return widgetString(WidgetLabels.eyebrow(s))
}

@Composable
internal fun WidgetTitle(text: String, palette: WidgetPalette, fontSize: TextUnit) {
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(color = palette.text, fontSize = fontSize, fontWeight = FontWeight.Medium),
    )
}

@Composable
internal fun WidgetSubtitle(text: String, palette: WidgetPalette, fontSize: TextUnit = 13.sp) {
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(color = palette.textVariant, fontSize = fontSize),
    )
}

/**
 * Emplacement de la barre de progression : la barre en pause (position exacte), un
 * vide de même hauteur pendant la lecture, rien pour un direct. Voir
 * [WidgetSnapshot.showsProgress] : la barre ne s'actualise qu'aux changements d'état.
 */
@Composable
internal fun WidgetProgressSlot(snapshot: WidgetSnapshot, palette: WidgetPalette, top: Dp) {
    if (!snapshot.reservesProgress) return
    Spacer(GlanceModifier.height(top))
    if (snapshot.showsProgress) {
        LinearProgressIndicator(
            progress = snapshot.progressAt(System.currentTimeMillis()),
            color = palette.accent,
            backgroundColor = palette.track,
            modifier = GlanceModifier.fillMaxWidth().height(WidgetMetrics.progressHeight).cornerRadius(WidgetMetrics.progressHeight / 2),
        )
    } else {
        Spacer(GlanceModifier.height(WidgetMetrics.progressHeight))
    }
}

/**
 * Bouton lecture/pause : disque au dégradé signature (ou uni, à l'accent de la pochette), icône
 * contrastée dessus.
 * Le libellé dit l'action ; il change avec l'état, ce qui l'annonce aussi.
 */
@Composable
internal fun PlayPauseButton(isPlaying: Boolean, palette: WidgetPalette, size: Dp) {
    val label = widgetString(WidgetLabels.playPause(isPlaying))
    Box(
        modifier = GlanceModifier
            .size(size)
            .cornerRadius(size / 2)
            .clickable(mediaKeyAction(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (palette.signature) {
            Image(
                provider = ImageProvider(R.drawable.widget_play_signature),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxSize(),
            )
        } else {
            Image(
                provider = ImageProvider(R.drawable.widget_circle),
                contentDescription = null,
                colorFilter = ColorFilter.tint(palette.accent),
                modifier = GlanceModifier.fillMaxSize(),
            )
        }
        Image(
            provider = ImageProvider(if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play),
            contentDescription = null,
            colorFilter = ColorFilter.tint(palette.onAccent),
            modifier = GlanceModifier.size(size * 0.46f),
        )
    }
}

/**
 * Bouton icône secondaire, zone tactile de [size].
 * [active] pose une pastille d'accent derrière l'icône (Android 12+, où elle s'arrondit).
 */
@Composable
internal fun WidgetIconButton(
    iconRes: Int,
    description: String,
    action: Action,
    tint: ColorProvider,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    active: Boolean = false,
    activeFill: ColorProvider? = null,
) {
    var modifier = GlanceModifier.size(size).cornerRadius(size / 2)
    if (active && activeFill != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        modifier = modifier.background(activeFill)
    }
    Box(
        modifier = modifier.clickable(action).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = description,
            colorFilter = ColorFilter.tint(tint),
            modifier = GlanceModifier.size(iconSize),
        )
    }
}

/** Charge une image préparée ; mémorisée par chemin (une nouvelle pochette = un nouveau fichier). */
@Composable
private fun rememberBitmap(path: String): Bitmap? = remember(path) {
    if (path.isEmpty()) null
    else runCatching { File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) } }.getOrNull()
}

/** Ouvre directement le lecteur plein écran (et non l'accueil de l'application). */
@Composable
internal fun openPlayerAction(): Action {
    val context = LocalContext.current
    return actionStartActivity(
        Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_SHOW_PLAYER
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
    )
}

internal fun mediaKeyAction(keyCode: Int): Action =
    actionRunCallback<MediaKeyAction>(actionParametersOf(MediaKeyAction.KEY_CODE to keyCode))

internal fun commandAction(command: String): Action =
    actionRunCallback<PlayerCommandAction>(actionParametersOf(PlayerCommandAction.COMMAND to command))

/**
 * Lecture/pause, précédent, suivant.
 *
 * Service vivant : la commande passe par le contrôleur de l'application, comme un appui
 * dans l'app. Le récepteur de touches média de Media3 ignore en effet toute touche autre
 * que « lecture » (pour ne pas démarrer un service au premier plan à tort) : l'ancien
 * widget envoyait précédent/suivant par ce chemin, et ces boutons ne faisaient rien.
 *
 * Service arrêté : lecture/pause passe par ce récepteur, qui démarre le service et
 * reprend la file sauvegardée (`onPlaybackResumption`).
 */
class MediaKeyAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val keyCode = parameters[KEY_CODE] ?: return
        if (PlaybackService.isRunning || keyCode != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            val connection = context.widgetEntryPoint().playerConnection()
            withContext(Dispatchers.Main) {
                when (keyCode) {
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> connection.togglePlayPause()
                    KeyEvent.KEYCODE_MEDIA_NEXT -> connection.next()
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> connection.previous()
                }
            }
            return
        }
        runCatching {
            for (action in intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
                context.sendBroadcast(
                    Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                        component = ComponentName(context, androidx.media3.session.MediaButtonReceiver::class.java)
                        putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(action, keyCode))
                    }
                )
            }
        }.onFailure { android.util.Log.w("SynxioWidget", "Touche média non envoyée", it) }
    }

    companion object {
        val KEY_CODE = ActionParameters.Key<Int>("key_code")
    }
}

/**
 * Aléatoire, répétition et favori n'ont pas de touche média : ils passent par la session
 * via le contrôleur de l'application, qui met la commande en attente s'il se connecte.
 */
class PlayerCommandAction : ActionCallback {

    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val command = parameters[COMMAND] ?: return
        val connection = context.widgetEntryPoint().playerConnection()
        // MediaController exige le thread sur lequel il a été créé : le principal.
        withContext(Dispatchers.Main) {
            when (command) {
                SHUFFLE -> connection.toggleShuffle()
                REPEAT -> connection.cycleRepeat()
                FAVORITE -> connection.toggleFavorite()
            }
        }
    }

    companion object {
        val COMMAND = ActionParameters.Key<String>("command")
        const val SHUFFLE = "shuffle"
        const val REPEAT = "repeat"
        const val FAVORITE = "favorite"
    }
}

/**
 * Demande au lanceur d'épingler un widget Synxio (Android 8+).
 *
 * Le système affiche sa propre confirmation : rien n'est ajouté sans l'accord de
 * l'utilisateur. Faux si le lanceur ne sait pas épingler.
 */
fun requestPinWidget(context: Context, large: Boolean): Boolean {
    val manager = android.appwidget.AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return false
    val provider = ComponentName(
        context,
        if (large) SynxioLargeWidgetReceiver::class.java else SynxioWidgetReceiver::class.java,
    )
    return runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
}
