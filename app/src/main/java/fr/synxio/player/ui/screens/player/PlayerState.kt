package fr.synxio.player.ui.screens.player

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.media.Chapter
import fr.synxio.player.data.model.BookChapter
import fr.synxio.player.data.model.FlowArc
import fr.synxio.player.data.model.RepeatMode
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.UiText
import fr.synxio.player.playback.AudioOutputKind
import fr.synxio.player.ui.viewmodel.LyricsUiState

/**
 * Ce qui remplace la pochette dans la feuille du lecteur (une colonne), ou ce que montre le
 * volet de droite (deux colonnes). [NONE] : la pochette.
 */
enum class PlayerPanel { NONE, LYRICS, QUEUE, CHAPTERS }

/** Livre audio en cours : ses fichiers dans l'ordre, ses chapitres intégrés et la liste à parcourir. */
@Immutable
data class PlayerBook(
    val files: List<Song>,
    val embeddedChapters: Map<Long, List<Chapter>>,
    val chapters: List<BookChapter>,
)

/** Sortie audio externe (casque, Bluetooth, voiture…) ; nulle quand le son sort du haut-parleur. */
@Immutable
data class PlayerOutput(
    val label: String,
    val kind: AudioOutputKind,
    /** Phrase lue par TalkBack (« Lecture sur Galaxy Buds, batterie 80 % »). */
    val description: String,
)

/**
 * Tout ce que le lecteur affiche, déjà prêt. La position, qui change plusieurs fois par
 * seconde, n'en fait pas partie : l'écran la lit par un lambda au plus près de l'affichage.
 */
@Immutable
data class PlayerState(
    val song: Song? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isFavorite: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val hasNext: Boolean = false,
    val queue: List<Song> = emptyList(),
    val queueIndex: Int = -1,
    val priorityCount: Int = 0,
    /** Panneau demandé ; voir [shownPanel] pour celui qui est réellement affiché. */
    val panel: PlayerPanel = PlayerPanel.NONE,
    /** Deux colonnes (largeur >= 600 dp ou téléphone couché). */
    val wide: Boolean = false,
    val lyrics: LyricsUiState = LyricsUiState(),
    /** Temps restant de la minuterie, nul si elle est arrêtée. */
    val sleepRange: fr.synxio.player.playback.SleepRange? = null,
    val alternateBook: Boolean? = null,
    val sleepRemainingMs: Long? = null,
    val output: PlayerOutput? = null,
    val flowActive: Boolean = false,
    val flowArc: FlowArc = FlowArc.STEADY,
    val flowReason: UiText? = null,
    val book: PlayerBook? = null,
    /** Couleur de la pochette qui teinte le fond (réglage « Fond teinté par la pochette ») ; nulle : fond uni. */
    val tint: Color? = null,
) {
    /** Titres restant après celui en cours. */
    val upNextCount: Int get() = (queue.size - queueIndex - 1).coerceAtLeast(0)

    /** « 3 / 12 » quand la file compte plus d'un titre. */
    val queuePosition: String? get() =
        if (queue.size > 1 && queueIndex >= 0) "${queueIndex + 1} / ${queue.size}" else null

    val shown: PlayerPanel get() = shownPanel(panel, wide, isBook = book != null)
}

@Immutable
data class PlayerActions(
    val onCollapse: () -> Unit = {},
    /** Menu du titre (en-tête). */
    val onSongMenu: () -> Unit = {},
    /** Options d'écoute (« Plus » de la rangée basse). */
    val onMore: () -> Unit = {},
    val onOpenAlbum: () -> Unit = {},
    val onOpenArtist: () -> Unit = {},
    val onChoosePlaylist: () -> Unit = {},
    val onQuickAdd: (() -> Unit)? = null,
    val onToggleFavorite: () -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    /** Va au titre de la file à cet index (balayage de la pochette, toucher d'une ligne). */
    val onSkipTo: (Int) -> Unit = {},
    val onPanel: (PlayerPanel) -> Unit = {},
    val onOutput: () -> Unit = {},
    val onResumeSleep: () -> Unit = {},
    val onSwitchQueue: () -> Unit = {},
    val onSleepTimer: () -> Unit = {},
    val onRemoveFromQueue: (Int) -> Unit = {},
    val onChangePriority: (Int) -> Unit = {},
    val onMoveInQueue: (Int, Int) -> Unit = { _, _ -> },
    val onClearQueue: () -> Unit = {},
    val onSaveQueue: () -> Unit = {},
    val onToggleFlow: () -> Unit = {},
    val onFlowArc: (FlowArc) -> Unit = {},
    val onTranslateLyrics: (String) -> Unit = {},
    val onRevertTranslation: () -> Unit = {},
    val onNudgeLyrics: (Long) -> Unit = {},
    val onResetLyricsOffset: () -> Unit = {},
    internal val onEditChapter: ((ChapterRequest) -> Unit)? = null,
    internal val editedFiles: Set<Long> = emptySet(),
    val onJumpToChapter: (BookChapter) -> Unit = {},
    /** Signet à cette position (ms dans le fichier en cours). */
    val onAddBookmark: (Long) -> Unit = {},
)

/**
 * Panneau réellement affiché. Une colonne : celui demandé (Chapitres seulement pour un livre).
 * Deux colonnes : le volet n'est jamais vide ; sans choix, un livre ouvre ses chapitres, le
 * reste les paroles.
 */
fun shownPanel(panel: PlayerPanel, wide: Boolean, isBook: Boolean): PlayerPanel {
    val valid = if (panel == PlayerPanel.CHAPTERS && !isBook) PlayerPanel.NONE else panel
    if (!wide || valid != PlayerPanel.NONE) return valid
    return if (isBook) PlayerPanel.CHAPTERS else PlayerPanel.LYRICS
}

/**
 * Panneau après un toucher de Paroles, File ou Chapitres. Une colonne : le même bouton referme
 * le panneau et rend la pochette. Deux colonnes : le volet passe simplement à cet onglet.
 */
fun togglePanel(shown: PlayerPanel, requested: PlayerPanel, wide: Boolean): PlayerPanel =
    if (!wide && shown == requested) PlayerPanel.NONE else requested

/**
 * Fond du lecteur : [background] mêlé de [tint] à 12 % (clair) ou 18 % (sombre), sans flou (spec
 * 7.0, §1.1) ; [background] tel quel sans teinte.
 */
fun playerBackground(background: Color, tint: Color?, dark: Boolean): Color =
    if (tint == null) background else lerp(background, tint.copy(alpha = 1f), if (dark) 0.18f else 0.12f)

/** Durée connue du titre : celle du lecteur, sinon celle de la bibliothèque. */
internal fun effectiveDuration(playerDurationMs: Long, fallbackMs: Long): Long =
    playerDurationMs.takeIf { it > 0 } ?: fallbackMs.coerceAtLeast(0)

/** Temps écoulé, borné à la durée : « 1:23 ». */
internal fun elapsedLabel(positionMs: Long, durationMs: Long): String =
    positionMs.coerceIn(0, durationMs.coerceAtLeast(0)).asDuration()

/** Temps restant, précédé du signe moins : « −2:22 ». */
internal fun remainingLabel(positionMs: Long, durationMs: Long): String =
    "−" + (durationMs - positionMs).coerceAtLeast(0).asDuration()

/** Étiquettes de test. */
internal object PlayerTags {
    const val ROOT = "player"
    const val ARTWORK = "player-artwork"
    const val LYRICS = "player-lyrics"
    const val QUEUE = "player-queue"
    const val CHAPTERS = "player-chapters"
    const val SIDE_PANE = "player-side-pane"
    const val ELAPSED = "player-elapsed"
    const val REMAINING = "player-remaining"
    const val SEEK = "player-seek"
}

/** Sum of the listed durations after this item, never a wall-clock prediction. */
internal fun remainingQueueDuration(state: PlayerState): Long {
    if (state.shuffle || state.repeatMode != RepeatMode.OFF || state.queueIndex !in state.queue.indices) return 0L
    var total = 0L
    for (i in state.queueIndex + 1 until state.queue.size) {
        val duration = state.queue[i].durationMs
        if (duration <= 0L || Long.MAX_VALUE - total < duration) return 0L
        total += duration
    }
    return total
}
