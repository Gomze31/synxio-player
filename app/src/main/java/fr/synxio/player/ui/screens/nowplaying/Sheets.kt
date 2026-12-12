package fr.synxio.player.ui.screens.nowplaying

import fr.synxio.player.store.StoreFeatures
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import fr.synxio.player.data.model.UiText
import fr.synxio.player.ui.components.BrandButton
import fr.synxio.player.ui.components.EmptyState
import fr.synxio.player.ui.components.GlassButton
import fr.synxio.player.ui.components.LumenChip
import fr.synxio.player.ui.components.SheetHandle
import fr.synxio.player.ui.components.pressBounce
import fr.synxio.player.ui.components.shimmer
import fr.synxio.player.ui.components.pulseAlpha
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.EyebrowTextStyle
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.glass
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.DragHandle
import fr.synxio.player.ui.components.reorderHandle
import fr.synxio.player.ui.components.reorderItem
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.core.util.RingtoneHelper
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.FlowArc
import fr.synxio.player.data.model.LyricLine
import fr.synxio.player.data.model.Lyrics
import fr.synxio.player.data.model.Song
import fr.synxio.player.playback.SleepTimerState
import fr.synxio.player.ui.components.Artwork
import fr.synxio.player.ui.components.SongRow
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.LyricsTextStyle
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.theme.Radius
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import fr.synxio.player.ui.text.label
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import androidx.compose.material.icons.rounded.Stop

/** Style commun des chiffres qui bougent (durées, vitesses) : chasse fixe, pas de tremblement. */
private const val TabularNums = "tnum"

/** Titre de feuille : `headlineSmall` en Bricolage, annoncé comme en-tête par TalkBack. */
@Composable
private fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.semantics { heading() },
    )
}

/**
 * Paroles synchronisées. La ligne active grossit et s'éclaire ; toucher une ligne
 * déplace la lecture à cet instant, ce qui rend l'écran utile et pas seulement joli.
 */
@Composable
fun LyricsPane(
    lyrics: Lyrics,
    loading: Boolean,
    positionMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    offsetMs: Long = 0L,
    offsetLabel: String = "",
    emptyMessage: String = stringResource(R.string.player_lyrics_empty_default),
    isTranslating: Boolean = false,
    targetLanguage: String? = null,
    translationNote: String? = null,
    onTranslate: (String) -> Unit = {},
    onRevertTranslation: () -> Unit = {},
    onNudgeOffset: (Long) -> Unit = {},
    onResetOffset: () -> Unit = {},
) {
    if (loading) {
        // Squelette de lignes plutôt qu'un rond qui tourne : on voit que du texte arrive.
        Column(modifier.padding(vertical = 120.dp), verticalArrangement = Arrangement.spacedBy(Space.lg)) {
            listOf(0.82f, 0.64f, 0.9f, 0.5f, 0.74f).forEach { width ->
                Box(
                    Modifier
                        .fillMaxWidth(width)
                        .height(22.dp)
                        .clip(SynxioShape.pill)
                        .shimmer()
                )
            }
        }
        return
    }

    if (lyrics.lines.isEmpty()) {
        Box(modifier, Alignment.Center) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Space.xxl),
            )
        }
        return
    }

    val reduceMotion = LocalReduceMotion.current
    val listState = rememberLazyListState()
    // Le décalage déplace la *lecture des paroles*, pas la lecture audio : on interroge
    // la timeline des paroles à une position décalée plutôt que de réécrire les temps.
    val adjustedPosition = positionMs + offsetMs
    val activeIndex = remember(adjustedPosition, lyrics) { lyrics.indexAt(adjustedPosition) }

    LaunchedEffect(activeIndex, reduceMotion) {
        if (activeIndex >= 0) {
            // On garde la ligne active à un tiers de l'écran : on lit ce qui arrive.
            // Animations réduites : on saute directement à la ligne, sans glisser.
            if (reduceMotion) listState.scrollToItem(activeIndex, scrollOffset = -220)
            else listState.animateScrollToItem(activeIndex, scrollOffset = -220)
        }
    }

    Column(modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 120.dp),
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            itemsIndexed(lyrics.lines) { index, line ->
                LyricRow(
                    line = line,
                    active = index == activeIndex,
                    synced = lyrics.synced,
                    sungChars = if (index == activeIndex) line.sungChars(adjustedPosition) else -1,
                    // Symétrique du décalage : on retire ce qu'on a ajouté pour retomber
                    // sur l'instant réel du morceau.
                    onClick = { line.timeMs?.let { onSeek(it - offsetMs) } },
                )
            }
        }

        // Le réglage n'a de sens que sur des paroles horodatées.
        if (lyrics.synced) {
            LyricsOffsetBar(
                label = offsetLabel,
                aligned = offsetMs == 0L,
                onNudge = onNudgeOffset,
                onReset = onResetOffset,
            )
        }

        if (translationNote != null) {
            Text(
                text = translationNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.md),
            )
        }

        // Traduction : un seul bouton, dont le rôle dépend de l'état.
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Space.touchTarget)
                .padding(horizontal = Space.sm, vertical = Space.xs),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isTranslating) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(Space.sm))
                Text(stringResource(R.string.player_lyrics_translating), style = MaterialTheme.typography.labelLarge)
            } else if (targetLanguage != null) {
                TextButton(onClick = onRevertTranslation) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.sm))
                    Text(stringResource(R.string.player_lyrics_original))
                }
            } else {
                TextButton(onClick = { onTranslate(fr.synxio.player.core.util.AppLocale.mlKitLanguage()) }) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(Space.sm))
                    Text(stringResource(R.string.player_lyrics_translate))
                }
            }
        }
    }
}

/**
 * Réglage fin de la synchronisation des paroles.
 *
 * Les fichiers .lrc trouvés en ligne sont souvent calés sur une autre édition du
 * morceau — une intro plus longue suffit à décaler tout le texte. Un pas de 500 ms
 * permet de rattraper ça à l'oreille, en écoutant, sans quitter l'écran.
 */
@Composable
private fun LyricsOffsetBar(
    label: String,
    aligned: Boolean,
    onNudge: (Long) -> Unit,
    onReset: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.sm, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        TextButton(onClick = { onNudge(-500L) }) { Text(stringResource(R.string.player_lyrics_nudge_back)) }

        // Largeur fixe : sans elle, passer de « synchro » à « +2,5 s » décale les deux
        // boutons, et le toucher suivant tombe à côté de celui qu'on visait.
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularNums),
            color = if (aligned) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(88.dp),
        )

        TextButton(onClick = { onNudge(500L) }) { Text(stringResource(R.string.player_lyrics_nudge_forward)) }

        // Bouton explicite : le libellé lui-même était cliquable pour réinitialiser,
        // sans rien qui l'indique — on remettait le décalage à zéro en croyant lire.
        if (!aligned) {
            IconButton(onClick = onReset) {
                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.player_lyrics_offset_reset))
            }
        }
    }
}

@Composable
private fun LyricRow(line: LyricLine, active: Boolean, synced: Boolean, sungChars: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val color by animateColorAsState(
        targetValue = when {
            !synced -> scheme.onSurface
            active -> scheme.primary
            else -> scheme.onSurfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = Motion.standardOrSnap(reduceMotion),
        label = "lyricColor",
    )
    // Animations réduites : la ligne active ne grossit plus, seule la couleur la distingue.
    // L'échelle passe par graphicsLayer : changer la taille de police relançait la mise
    // en page de la ligne à chaque image de l'animation.
    val scale by animateFloatAsState(
        targetValue = if (active || reduceMotion) 1f else 0.9f,
        animationSpec = if (reduceMotion) snap() else Motion.spatial(),
        label = "lyricScale",
    )
    val brand = SynxioTheme.colors.brandBrushHorizontal

    // Paroles mot à mot : la signature avance avec la voix, le reste de la ligne attend en retrait.
    val wordByWord = active && synced && sungChars >= 0 && line.text.isNotBlank()
    val waiting = scheme.onSurface.copy(alpha = 0.45f)
    val text = remember(line.text, wordByWord, sungChars, brand, waiting) {
        if (!wordByWord) AnnotatedString(line.text.ifBlank { "♪" })
        else buildAnnotatedString {
            val cut = sungChars.coerceIn(0, line.text.length)
            withStyle(SpanStyle(brush = brand)) { append(line.text, 0, cut) }
            withStyle(SpanStyle(color = waiting)) { append(line.text, cut, line.text.length) }
        }
    }

    Text(
        text = text,
        // La ligne chantée prend la signature Lumen, comme éclairée par un projecteur.
        style = if (active && synced && !wordByWord) LyricsTextStyle.copy(brush = brand) else LyricsTextStyle,
        color = if (wordByWord) Color.Unspecified else color,
        modifier = (if (active && synced && !wordByWord) Modifier.pulseAlpha() else Modifier)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .clickable(
                enabled = synced,
                onClickLabel = stringResource(R.string.player_lyrics_play_from_line),
                onClick = onClick,
            )
            .padding(horizontal = Space.sm),
    )
}

/**
 * File d'attente. Chaque ligne porte un bouton « Plus » (48 dp) qui ouvre Monter,
 * Descendre et Retirer : des cibles franches et accessibles au lecteur d'écran, là
 * où deux flèches de 28 dp empilées se touchaient mutuellement.
 */
@Composable
fun QueueSheet(
    queue: List<Song>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    onSaveAsPlaylist: (String) -> Unit,
    onDismiss: () -> Unit,
    flowActive: Boolean = false,
    flowArc: FlowArc = FlowArc.STEADY,
    flowReason: UiText? = null,
    onToggleFlow: () -> Unit = {},
    onFlowArc: (FlowArc) -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { SheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        QueuePane(
            queue = queue,
            currentIndex = currentIndex,
            isPlaying = isPlaying,
            onSelect = onSelect,
            onRemove = onRemove,
            onMove = onMove,
            onClear = onClear,
            onSaveAsPlaylist = onSaveAsPlaylist,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            flowActive = flowActive,
            flowArc = flowArc,
            flowReason = flowReason,
            onToggleFlow = onToggleFlow,
            onFlowArc = onFlowArc,
        )
    }
}

/**
 * Corps de la file d'attente, sans son contenant : la feuille l'enveloppe sur téléphone, le
 * volet du lecteur en deux colonnes l'affiche tel quel.
 *
 * [fill] : la liste prend la hauteur restante (volet) au lieu de se borner à 520 dp (feuille).
 */
@Composable
fun QueuePane(
    queue: List<Song>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onClear: () -> Unit,
    onSaveAsPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier,
    fill: Boolean = false,
    flowActive: Boolean = false,
    flowArc: FlowArc = FlowArc.STEADY,
    flowReason: UiText? = null,
    onToggleFlow: () -> Unit = {},
    onFlowArc: (FlowArc) -> Unit = {},
) {
    val reduceMotion = LocalReduceMotion.current
    var naming by remember { mutableStateOf(false) }
    // Clés stables malgré les doublons (un même titre peut être deux fois dans la file) :
    // « id#rang d'apparition ». Une clé indexée changerait à chaque déplacement et
    // empêcherait `animateItem` de suivre la ligne.
    val keys = remember(queue) {
        val seen = HashMap<Long, Int>()
        queue.map { song ->
            val n = seen.getOrDefault(song.id, 0)
            seen[song.id] = n + 1
            "${song.id}#$n"
        }
    }

    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = Space.xl, end = Space.md, top = Space.xs, bottom = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.player_queue_eyebrow), style = EyebrowTextStyle, color = MaterialTheme.colorScheme.primary)
                SheetTitle(stringResource(R.string.player_queue_title))
                Text(
                    text = pluralStringResource(R.plurals.common_songs_count, queue.size, queue.size),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularNums),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (queue.isNotEmpty()) {
                GlassButton(
                    text = stringResource(R.string.common_action_save),
                    onClick = { naming = true },
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                )
                Spacer(Modifier.width(Space.xs))
                GlassButton(text = stringResource(R.string.player_queue_clear), onClick = onClear, icon = Icons.Rounded.Close)
            }
        }

        // Flow (6.0, étape 7) : réordonne ce qui suit le titre courant par tempo et
        // tonalité. Appui = bascule (second appui : ordre d'avant), appui long = l'arc.
        if (queue.size - currentIndex - 1 >= 2) {
            var arcMenu by remember { mutableStateOf(false) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = Space.xl, end = Space.md, bottom = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (flowActive) stringResource(R.string.player_queue_flow_arc, flowArc.label())
                        else stringResource(R.string.player_action_flow),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = when {
                            flowActive && flowReason != null ->
                                stringResource(R.string.player_np_flow_reason, flowReason.resolve())
                            flowActive -> stringResource(R.string.player_queue_flow_active)
                            else -> stringResource(R.string.player_queue_flow_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
                Spacer(Modifier.width(Space.sm))
                Box {
                    GlassButton(
                        text = stringResource(if (flowActive) R.string.player_queue_flow_restore else R.string.player_action_flow),
                        onClick = onToggleFlow,
                        icon = if (flowActive) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.AutoAwesome,
                        onLongClick = { arcMenu = true },
                    )
                    DropdownMenu(expanded = arcMenu, onDismissRequest = { arcMenu = false }) {
                        FlowArc.entries.forEach { arc ->
                            DropdownMenuItem(
                                text = { Text(arc.label()) },
                                leadingIcon = if (flowActive && arc == flowArc) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null) }
                                } else null,
                                onClick = { arcMenu = false; onFlowArc(arc) },
                            )
                        }
                    }
                }
            }
        }

        if (queue.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.player_queue_empty_title),
                subtitle = stringResource(R.string.player_queue_empty_subtitle),
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                modifier = Modifier.heightIn(max = 360.dp),
            )
        }

        // Glisser-déposer par la poignée ; Monter/Descendre restent dans le menu pour
        // le lecteur d'écran, qui ne sait pas faire glisser.
        // Ouverte sur le titre en cours, pas sur le début d'une file de 300 titres.
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = (currentIndex - 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0)),
        )
        val keyed = remember(queue, keys) { keys.zip(queue) }
        val reorder = fr.synxio.player.ui.components.rememberReorderState(
            listState = listState,
            source = keyed,
            keyOf = { it.first },
            onCommit = onMove,
        )
        LazyColumn(
            state = listState,
            modifier = if (fill) Modifier.weight(1f) else Modifier.heightIn(max = 520.dp),
            contentPadding = PaddingValues(horizontal = Space.sm, vertical = Space.sm),
        ) {
            itemsIndexed(reorder.items, key = { _, item -> item.first }) { index, (key, song) ->
                var menuOpen by remember { mutableStateOf(false) }
                val dragged = reorder.draggingKey == key
                // L'index affiché suit la copie locale : pendant un glissement, la ligne
                // en cours de lecture se repère par sa clé, pas par sa position.
                val isCurrentRow = keys.getOrNull(currentIndex) == key
                // Balayer une ligne vers la gauche la retire de la file ; le fond rouge
                // qui se dévoile dit ce qui va se passer avant qu'on lâche.
                val dismiss = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            keys.indexOf(key).takeIf { it >= 0 }?.let(onRemove)
                            true
                        } else false
                    },
                )
                val lift by animateFloatAsState(if (dragged && !reduceMotion) 1.03f else 1f, Motion.spatial(), label = "queueLift")
                SwipeToDismissBox(
                    state = dismiss,
                    enableDismissFromStartToEnd = false,
                    gesturesEnabled = !dragged,
                    backgroundContent = {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(SynxioShape.artworkMd)
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = Space.xl),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    },
                    modifier = (if (reduceMotion || dragged) {
                        Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
                    } else {
                        Modifier.animateItem()
                    }).reorderItem(reorder, key),
                ) {
                SongRow(
                    song = song,
                    onClick = { keys.indexOf(key).takeIf { it >= 0 }?.let(onSelect) },
                    isCurrent = isCurrentRow,
                    isPlaying = isPlaying,
                    // La ligne saisie se soulève : verre dense et léger agrandissement.
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = lift
                            scaleY = lift
                        }
                        .then(
                            if (dragged) Modifier.glass(SynxioShape.artworkMd, strength = 1f)
                            else Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, SynxioShape.artworkMd)
                        ),
                    trailing = {
                        Icon(
                            Icons.Rounded.DragHandle,
                            contentDescription = stringResource(R.string.player_queue_move_item, song.title),
                            tint = if (dragged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(Space.touchTarget)
                                .reorderHandle(reorder, key)
                                .padding(12.dp),
                        )
                        Box {
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.size(Space.touchTarget),
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.player_queue_item_options, song.title))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                if (index > 0) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.reorder_move_up)) },
                                        leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                                        onClick = { menuOpen = false; onMove(index, index - 1) },
                                    )
                                }
                                if (index < queue.lastIndex) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.reorder_move_down)) },
                                        leadingIcon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null) },
                                        onClick = { menuOpen = false; onMove(index, index + 1) },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.player_queue_remove_item)) },
                                    leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null) },
                                    onClick = { menuOpen = false; onRemove(index) },
                                )
                            }
                        }
                    },
                )
                }
            }
        }
    }
    if (naming) {
        val today = remember { java.text.SimpleDateFormat("dd/MM", java.util.Locale.FRANCE).format(java.util.Date()) }
        val defaultName = stringResource(R.string.player_queue_default_name, today)
        var name by remember { mutableStateOf(defaultName) }
        AlertDialog(
            onDismissRequest = { naming = false },
            title = { Text(stringResource(R.string.player_queue_save_title), style = MaterialTheme.typography.headlineSmall) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.player_queue_save_name)) },
                    singleLine = true,
                    shape = fr.synxio.player.ui.theme.SynxioShape.cardSm,
                )
            },
            confirmButton = {
                fr.synxio.player.ui.components.BrandButton(
                    text = stringResource(R.string.common_action_create),
                    onClick = { onSaveAsPlaylist(name.ifBlank { defaultName }); naming = false },
                )
            },
            dismissButton = { TextButton(onClick = { naming = false }) { Text(stringResource(R.string.common_action_cancel)) } },
        )
    }
}

@Composable
fun SleepTimerSheet(
    state: SleepTimerState,
    /** (minutes, finir le morceau, veille adaptative). */
    onStart: (Int, Boolean, Boolean) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    /** Livre audio : « Fin du chapitre », avec le temps qu'il reste (`dans 12 min`). */
    chapterEndLabel: String? = null,
    onChapterEnd: (() -> Unit)? = null,
) {
    var minutes by remember { mutableIntStateOf(30) }
    var finishTrack by remember { mutableStateOf(false) }
    var adaptive by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { SheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Space.xl, vertical = Space.sm)
        ) {
            SheetTitle(stringResource(R.string.player_sleep_title))
            Spacer(Modifier.height(Space.xs))
            Text(
                if (adaptive) stringResource(R.string.player_sleep_intro_adaptive)
                else stringResource(R.string.player_sleep_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Space.lg))

            if (state.active) {
                Text(
                    text = stringResource(R.string.player_sleep_stops_in, state.remainingMs.asDuration()) +
                        (if (state.finishCurrentTrack) " " + stringResource(R.string.player_sleep_suffix_track) else "") +
                        (if (state.adaptive) " " + stringResource(R.string.player_sleep_suffix_adaptive) else ""),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularNums),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(Space.md))
                GlassButton(
                    text = stringResource(R.string.player_sleep_cancel),
                    onClick = { onCancel(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(Space.xl))
            }

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                listOf(15, 30, 45, 60).forEach { preset ->
                    LumenChip(
                        label = "$preset min",
                        selected = minutes == preset,
                        onClick = { minutes = preset },
                    )
                }
            }

            Spacer(Modifier.height(Space.md))
            Text(
                "$minutes min",
                style = MaterialTheme.typography.displaySmall.merge(fr.synxio.player.ui.theme.TabularNumbers),
            )
            Slider(
                value = minutes.toFloat(),
                onValueChange = { minutes = it.toInt() },
                valueRange = 5f..180f,
                steps = 34,
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Space.touchTarget)
                    .toggleable(value = finishTrack, role = Role.Switch) { finishTrack = it },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.player_sleep_finish_track),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = finishTrack, onCheckedChange = null)
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Space.touchTarget)
                    .toggleable(value = adaptive, role = Role.Switch) { adaptive = it },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.player_sleep_adaptive_title), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.player_sleep_adaptive_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = adaptive, onCheckedChange = null)
            }

            // Sans durée : la lecture s'arrête à la fin du titre en cours, sans fondu vers le suivant.
            Spacer(Modifier.height(Space.md))
            GlassButton(
                text = stringResource(R.string.sleep_stop_after_track),
                onClick = { onStart(0, true, false); onDismiss() },
                icon = Icons.Rounded.Stop,
                modifier = Modifier.fillMaxWidth(),
            )

            if (onChapterEnd != null) {
                Spacer(Modifier.height(Space.md))
                GlassButton(
                    text = listOfNotNull(stringResource(R.string.player_sleep_chapter_end), chapterEndLabel).joinToString(" · "),
                    onClick = { onChapterEnd(); onDismiss() },
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(Space.lg))
            BrandButton(
                text = stringResource(R.string.player_sleep_start),
                onClick = { onStart(minutes, finishTrack, adaptive); onDismiss() },
                icon = Icons.Rounded.Bedtime,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Space.xl))
        }
    }
}

@Composable
fun SpeedSheet(
    speed: Float,
    pitch: Float,
    onApply: (Float, Float) -> Unit,
    onDismiss: () -> Unit,
    /** Podcast ou livre audio : la vitesse est retenue pour cette émission seulement. */
    showName: String? = null,
) {
    var currentSpeed by remember { mutableFloatStateOf(speed) }
    var currentPitch by remember { mutableFloatStateOf(pitch) }
    var linkPitch by remember { mutableStateOf(pitch == speed) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = { SheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Space.xl, vertical = Space.sm)
        ) {
            SheetTitle(stringResource(R.string.player_speed_title))
            if (showName != null) {
                Text(
                    text = stringResource(R.string.player_speed_show_memorised, showName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Space.lg))

            Text(
                stringResource(R.string.player_speed_value, "%.2f".format(currentSpeed)),
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularNums),
            )
            Slider(
                value = currentSpeed,
                onValueChange = {
                    currentSpeed = it
                    if (linkPitch) currentPitch = it
                },
                valueRange = 0.5f..2.5f,
            )

            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Space.touchTarget)
                    .toggleable(value = linkPitch, role = Role.Switch) {
                        linkPitch = it
                        if (it) currentPitch = currentSpeed
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.player_speed_link_pitch),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = linkPitch, onCheckedChange = null)
            }

            if (!linkPitch) {
                Text(
                    stringResource(R.string.player_speed_pitch_value, "%.2f".format(currentPitch)),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularNums),
                )
                Slider(
                    value = currentPitch,
                    onValueChange = { currentPitch = it },
                    valueRange = 0.5f..2f,
                )
            }

            Spacer(Modifier.height(Space.sm))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { preset ->
                    LumenChip(
                        label = "${preset}×",
                        selected = currentSpeed == preset,
                        onClick = {
                            currentSpeed = preset
                            if (linkPitch) currentPitch = preset
                        },
                    )
                }
            }

            Spacer(Modifier.height(Space.lg))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(Space.sm)) {
                GlassButton(
                    text = stringResource(R.string.player_action_reset),
                    onClick = { onApply(1f, 1f); onDismiss() },
                    modifier = Modifier.weight(1f),
                )
                BrandButton(
                    text = stringResource(R.string.player_action_apply),
                    onClick = { onApply(currentSpeed, currentPitch); onDismiss() },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(Space.xl))
        }
    }
}

/** Raccourci de la grille du menu du lecteur. */
private class QuickAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

@Composable
fun NowPlayingMenuSheet(
    song: Song,
    onOpenAlbum: () -> Unit,
    onOpenArtist: () -> Unit,
    onEditTags: () -> Unit,
    onRefreshLyrics: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenDriveMode: () -> Unit,
    onOpenPartyMode: () -> Unit,
    onShowLyrics: () -> Unit,
    onShowQueue: () -> Unit,
    onShowSleepTimer: () -> Unit,
    onShowSpeed: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleKaraoke: () -> Unit,
    onToggleAbLoop: () -> Unit,
    onDelete: () -> Unit,
    onTrim: () -> Unit,
    onDismiss: () -> Unit,
) {
    // `skipPartiallyExpanded` : sans lui la feuille s'ouvre à mi-hauteur et le contenu
    // qui dépasse est dessiné hors de ses limites, sous la barre de navigation système
    // qui intercepte alors les touchers. Le menu paraissait fonctionner — la feuille se
    // fermait au toucher du scrim — sans jamais déclencher l'action choisie.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    // Sonnerie sans l'autorisation « Modifier les paramètres système » : plutôt qu'un
    // Toast éphémère lancé pendant qu'on part vers les réglages, on explique dans la
    // feuille et on laisse l'utilisateur choisir d'y aller.
    var ringtoneNeedsPermission by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { SheetHandle() },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        // Complété par le décalage de la barre de navigation, que la feuille ne gère pas.
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = Space.md)
        ) {
            Row(
                Modifier.padding(horizontal = Space.xl, vertical = Space.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(song.artworkUri, Modifier.size(52.dp), SynxioShape.artworkSm)
                Spacer(Modifier.width(Space.lg))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "${song.extension} · ~${song.approxBitrateKbps} kb/s",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularNums),
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(Space.sm))

            // Grille de raccourcis : les réglages d'écoute qu'on touche le plus.
            val actions = listOf(
                QuickAction(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.player_np_chip_queue)) { onShowQueue(); onDismiss() },
                QuickAction(Icons.Rounded.Lyrics, stringResource(R.string.player_np_chip_lyrics)) { onShowLyrics(); onDismiss() },
                QuickAction(Icons.Rounded.Bedtime, stringResource(R.string.player_np_chip_timer)) { onShowSleepTimer(); onDismiss() },
                QuickAction(Icons.Rounded.Speed, stringResource(R.string.player_menu_speed)) { onShowSpeed(); onDismiss() },
                QuickAction(Icons.Rounded.Equalizer, stringResource(R.string.player_eq_title)) { onOpenEqualizer(); onDismiss() },
                QuickAction(Icons.Rounded.Mic, stringResource(R.string.player_menu_karaoke)) { onToggleKaraoke(); onDismiss() },
                QuickAction(Icons.Rounded.Repeat, stringResource(R.string.player_menu_ab_loop)) { onToggleAbLoop(); onDismiss() },
                QuickAction(Icons.Rounded.DirectionsCar, stringResource(R.string.player_menu_car)) { onOpenDriveMode(); onDismiss() },
            )

            Column(Modifier.fillMaxWidth().padding(horizontal = Space.md)) {
                actions.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { action ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .pressBounce(0.92f)
                                    .clip(RoundedCornerShape(Radius.md))
                                    .clickable(role = Role.Button, onClick = action.onClick)
                                    .padding(vertical = Space.sm, horizontal = Space.xs),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(Radius.sm))
                                        .glass(RoundedCornerShape(Radius.sm), strength = 0.9f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(action.icon, contentDescription = null, tint = scheme.primary)
                                }
                                Spacer(Modifier.height(Space.xs))
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(Space.sm))

            MenuRow(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.song_sheet_add_to_playlist)) { onAddToPlaylist(); onDismiss() }
            MenuRow(Icons.Rounded.Album, stringResource(R.string.song_sheet_go_to_album)) { onOpenAlbum(); onDismiss() }
            MenuRow(Icons.Rounded.Person, stringResource(R.string.song_sheet_go_to_artist)) { onOpenArtist(); onDismiss() }
            MenuRow(Icons.Rounded.Edit, stringResource(R.string.song_sheet_edit_tags)) { onEditTags(); onDismiss() }
            MenuRow(Icons.Rounded.Share, stringResource(R.string.player_menu_share_card)) { onShare(); onDismiss() }
            MenuRow(Icons.Rounded.RingVolume, stringResource(R.string.player_menu_set_ringtone)) {
                if (RingtoneHelper.hasWriteSettingsPermission(context)) {
                    scope.launch(Dispatchers.IO) { RingtoneHelper.setAsRingtone(context, song) }
                    onDismiss()
                } else {
                    ringtoneNeedsPermission = true
                }
            }
            if (ringtoneNeedsPermission) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.lg, vertical = Space.xs)
                        .clip(SynxioShape.card)
                        .background(scheme.surfaceContainerHigh)
                        .padding(start = Space.lg, end = Space.sm, top = Space.md, bottom = Space.xs),
                ) {
                    Text(
                        text = stringResource(R.string.player_ringtone_permission),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Row(Modifier.align(Alignment.End)) {
                        TextButton(onClick = { ringtoneNeedsPermission = false }) { Text(stringResource(R.string.player_action_later)) }
                        TextButton(onClick = {
                            context.startActivity(RingtoneHelper.getWriteSettingsIntent(context))
                            onDismiss()
                        }) { Text(stringResource(R.string.player_action_open_settings)) }
                    }
                }
            }

            Spacer(Modifier.height(Space.sm))

            // La découpe passe par le FFmpeg de youtubedl-android : saveur github seulement.
            if (StoreFeatures.TRIM) {
                MenuRow(Icons.Rounded.ContentCut, stringResource(R.string.player_menu_trim)) { onTrim(); onDismiss() }
            }
            MenuRow(Icons.Rounded.Delete, stringResource(R.string.player_menu_delete_file), destructive = true) {
                // Android 11+ affiche sa propre confirmation (corbeille système). Avant,
                // la suppression est directe et définitive : on confirme nous-mêmes.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    onDelete(); onDismiss()
                } else {
                    confirmDelete = true
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.song_sheet_delete_title)) },
            text = { Text(stringResource(R.string.song_sheet_delete_message, song.title)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                    onDismiss()
                }) { Text(stringResource(R.string.common_action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.common_action_cancel)) } },
        )
    }
}

/** Ligne d'action de feuille : 56 dp, icône + libellé, `error` si destructrice. */
@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .pressBounce(0.98f)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Space.xl, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(SynxioShape.cardSm)
                .background(
                    if (destructive) scheme.errorContainer.copy(alpha = 0.6f)
                    else scheme.primary.copy(alpha = 0.14f)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (destructive) scheme.error else scheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (destructive) scheme.error else scheme.onSurface,
        )
    }
}
