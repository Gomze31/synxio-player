package fr.synxio.player.widget

import android.content.Context
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.media3.common.Player
import fr.synxio.player.R

/**
 * Widget étendu : grande pochette, métadonnées, progression et commandes complètes
 * (aléatoire, précédent, lecture, suivant, répétition, favori, ouverture du lecteur).
 *
 * Deux dispositions selon la forme posée : pochette au-dessus quand le widget est haut,
 * pochette à gauche quand il est large. Aucune n'écrase les commandes.
 */
class SynxioLargeWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val fallback = widgetFallback(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val snapshot = resolveSnapshot(prefs, fallback)
            val palette = WidgetPalette.of(snapshot, resolveTheme(prefs, fallback))
            WidgetSurface(snapshot, palette, GlanceModifier.clickable(openPlayerAction())) {
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(PADDING),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val size = LocalSize.current
                    val inner = size.width - PADDING * 2
                    // Hauteur prise par le titre, la progression et les commandes.
                    val stackedArt = size.height - PADDING * 2 - CONTROLS_BLOCK
                    when {
                        snapshot.isEmpty -> EmptyContent(palette)
                        stackedArt >= inner * 0.55f -> StackedHeader(snapshot, palette, minOf(stackedArt, inner, 220.dp))
                        else -> SideHeader(
                            snapshot, palette,
                            (size.height - PADDING * 2 - SIDE_CONTROLS_BLOCK).coerceIn(56.dp, 150.dp),
                        )
                    }
                    if (!snapshot.isEmpty) {
                        WidgetProgressSlot(snapshot, palette, top = 12.dp)
                        Spacer(GlanceModifier.height(8.dp))
                        FullControls(snapshot, palette)
                    }
                }
            }
        }
    }

    /** Pochette centrée au-dessus, titre et favori en dessous. */
    @Composable
    private fun StackedHeader(s: WidgetSnapshot, palette: WidgetPalette, artSide: Dp) {
        Box(modifier = GlanceModifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            WidgetArtwork(s, palette, artSide)
        }
        Spacer(GlanceModifier.height(14.dp))
        TitleRow(s, palette)
    }

    /** Pochette à gauche, métadonnées à droite : pour les widgets plus larges que hauts. */
    @Composable
    private fun SideHeader(s: WidgetSnapshot, palette: WidgetPalette, artSide: Dp) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WidgetArtwork(s, palette, artSide)
            Spacer(GlanceModifier.width(14.dp))
            // Widget au plus bas : la ligne de boutons ne tient pas sous le titre ; le cœur
            // passe à droite, et le lecteur s'ouvre toujours d'un toucher sur la pochette.
            if (artSide < 88.dp) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    WidgetTitle(s.title, palette, 17.sp)
                    WidgetSubtitle(s.artist, palette, 13.sp)
                }
                FavoriteButton(s, palette)
            } else {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    if (artSide >= 96.dp) {
                        WidgetEyebrow(eyebrowFor(s), palette)
                        Spacer(GlanceModifier.height(2.dp))
                    }
                    WidgetTitle(s.title, palette, 18.sp)
                    WidgetSubtitle(s.artist, palette, 14.sp)
                    if (s.album.isNotBlank() && artSide >= 110.dp) WidgetSubtitle(s.album, palette, 12.sp)
                    Spacer(GlanceModifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FavoriteButton(s, palette)
                        OpenButton(palette)
                    }
                }
            }
        }
    }

    @Composable
    private fun TitleRow(s: WidgetSnapshot, palette: WidgetPalette) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                WidgetTitle(s.title, palette, 18.sp)
                WidgetSubtitle(s.artist, palette, 13.sp)
            }
            FavoriteButton(s, palette)
            OpenButton(palette)
        }
    }

    @Composable
    private fun FavoriteButton(s: WidgetSnapshot, palette: WidgetPalette) {
        WidgetIconButton(
            iconRes = if (s.favorite) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border,
            description = widgetString(if (s.favorite) R.string.widgets_action_favorite_remove else R.string.widgets_action_favorite_add),
            action = commandAction(PlayerCommandAction.FAVORITE),
            tint = if (s.favorite) palette.accent else palette.textVariant,
            size = 44.dp,
            iconSize = 22.dp,
        )
    }

    @Composable
    private fun OpenButton(palette: WidgetPalette) {
        WidgetIconButton(
            iconRes = R.drawable.ic_widget_open,
            description = widgetString(R.string.widgets_action_open_player),
            action = openPlayerAction(),
            tint = palette.textVariant,
            size = 44.dp,
            iconSize = 22.dp,
        )
    }

    @Composable
    private fun FullControls(s: WidgetSnapshot, palette: WidgetPalette) {
        val repeatOn = s.repeatMode != Player.REPEAT_MODE_OFF
        // Cinq commandes sur la largeur : elles rétrécissent plutôt que d'être rognées.
        val slot = (LocalSize.current.width - PADDING * 2) / 5
        val playSize = minOf(60.dp, slot)
        val buttonSize = minOf(48.dp, slot)
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Slot {
                WidgetIconButton(
                    R.drawable.ic_widget_shuffle,
                    widgetString(if (s.shuffle) R.string.widgets_shuffle_on else R.string.widgets_shuffle_off),
                    commandAction(PlayerCommandAction.SHUFFLE),
                    if (s.shuffle) palette.accent else palette.textVariant,
                    size = buttonSize,
                    iconSize = 22.dp,
                    active = s.shuffle,
                    activeFill = palette.activeFill,
                )
            }
            Slot {
                WidgetIconButton(R.drawable.ic_widget_previous, widgetString(R.string.widgets_action_previous),
                    mediaKeyAction(KeyEvent.KEYCODE_MEDIA_PREVIOUS), palette.text, size = buttonSize, iconSize = 28.dp)
            }
            Slot { PlayPauseButton(s.isPlaying, palette, playSize) }
            Slot {
                WidgetIconButton(R.drawable.ic_widget_next, widgetString(R.string.widgets_action_next),
                    mediaKeyAction(KeyEvent.KEYCODE_MEDIA_NEXT), palette.text, size = buttonSize, iconSize = 28.dp)
            }
            Slot {
                WidgetIconButton(
                    if (s.repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_widget_repeat_one else R.drawable.ic_widget_repeat,
                    widgetString(
                        when (s.repeatMode) {
                            Player.REPEAT_MODE_ONE -> R.string.widgets_repeat_one
                            Player.REPEAT_MODE_ALL -> R.string.widgets_repeat_all
                            else -> R.string.widgets_repeat_off
                        }
                    ),
                    commandAction(PlayerCommandAction.REPEAT),
                    if (repeatOn) palette.accent else palette.textVariant,
                    size = buttonSize,
                    iconSize = 22.dp,
                    active = repeatOn,
                    activeFill = palette.activeFill,
                )
            }
        }
    }

    @Composable
    private fun EmptyContent(palette: WidgetPalette) {
        val context = LocalContext.current
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WidgetEyebrow(context.getString(R.string.widget_eyebrow_brand), palette)
            Spacer(GlanceModifier.height(4.dp))
            WidgetTitle(context.getString(R.string.widget_empty_title), palette, 18.sp)
            WidgetSubtitle(context.getString(R.string.widget_empty_subtitle_large), palette)
            Spacer(GlanceModifier.height(16.dp))
            PlayPauseButton(false, palette, 60.dp)
        }
    }

    @Composable
    private fun RowScope.Slot(content: @Composable () -> Unit) {
        Box(GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) { content() }
    }

    private companion object {
        val PADDING = 16.dp
        /** Titre (≈ 44 dp) + progression (≈ 16 dp) + commandes (≈ 60 dp) + marges. */
        val CONTROLS_BLOCK = 150.dp
        /** Progression et commandes sous une pochette posée à gauche. */
        val SIDE_CONTROLS_BLOCK = 92.dp
    }
}

class SynxioLargeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SynxioLargeWidget()
}
