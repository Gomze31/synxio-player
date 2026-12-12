package fr.synxio.player.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.key
import androidx.compose.ui.unit.Dp
import fr.synxio.player.ui.layout.LocalSynxioLayout
import fr.synxio.player.ui.layout.PaneCount
import fr.synxio.player.ui.layout.adaptiveColumns
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.text.longDuration
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.DailyMixKind
import fr.synxio.player.data.model.Insights
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.bookToResume
import fr.synxio.player.data.model.chapterText
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.data.model.remainingText
import fr.synxio.player.data.repo.SmartPlaylist
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.ui.components.AlbumCard
import fr.synxio.player.ui.components.ArtistCard
import fr.synxio.player.ui.components.Artwork
import fr.synxio.player.ui.components.ArtworkMosaic
import fr.synxio.player.ui.components.BrandButton
import fr.synxio.player.ui.components.BrandPlayButton
import fr.synxio.player.ui.components.BrandProgressBar
import fr.synxio.player.ui.components.EmptyState
import fr.synxio.player.ui.components.GlassCard
import fr.synxio.player.ui.components.LumenChip
import fr.synxio.player.ui.components.PlayingIndicator
import fr.synxio.player.ui.components.ScreenHeader
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.components.SectionHeader
import fr.synxio.player.ui.components.SkeletonCard
import fr.synxio.player.ui.components.enterCascade
import fr.synxio.player.ui.components.pressBounce
import fr.synxio.player.ui.components.shimmer
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.EyebrowTextStyle
import fr.synxio.player.ui.theme.LocalArtworkColors
import fr.synxio.player.ui.theme.LocalReduceMotion
import fr.synxio.player.ui.theme.Motion
import fr.synxio.player.ui.theme.Radius
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.TabularNumbers
import fr.synxio.player.ui.theme.glass
import fr.synxio.player.ui.theme.glowShadow
import fr.synxio.player.ui.theme.isDarkSurface
import fr.synxio.player.ui.viewmodel.AppViewModel
import java.util.Calendar

/** Nombre de titres montrés dans les carrousels « Reprendre » et « Les plus écoutés ». */
private const val CAROUSEL_SIZE = 15

/** Largeurs des cartes de carrousel : fixes pour que les rangées gardent leur rythme. */
private val SongCardWidth = 148.dp
private val AlbumCardWidth = 164.dp
private val ArtistCardWidth = 116.dp
private val SmartCardWidth = 164.dp

/** Pochette de la carte héros : assez grande pour porter la lumière de l'écran. */
private val HeroArtSize = 132.dp

/**
 * Accueil éditorial Lumen.
 *
 * Une page de magazine plutôt qu'un tableau de bord : une salutation, une carte héros
 * qui met en scène le titre en cours (ou celui à reprendre), puis des rangées de
 * pochettes. Chaque section entre en cascade, une fois, à la première ouverture.
 *
 * [onOpenSmartPlaylist] est optionnel pour garder la signature compatible : sans lui,
 * toucher une playlist intelligente la lance directement.
 */
@Composable
fun HomeScreen(
    viewModel: AppViewModel,
    onOpenAlbum: (Long) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlayer: () -> Unit,
    onSeeAll: () -> Unit,
    onSeeRecents: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSmartPlaylist: ((SmartPlaylistId) -> Unit)? = null,
    onOpenBook: ((String) -> Unit)? = null,
    onOpenInsights: (() -> Unit)? = null,
    onOpenRun: (() -> Unit)? = null,
    onDescribePlaylist: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val bookProgress by viewModel.bookProgress.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val mostPlayed by viewModel.mostPlayed.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val smartPlaylists by viewModel.smartPlaylists.collectAsStateWithLifecycle()
    val dailyMixes by viewModel.dailyMixes.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val insights by viewModel.insights.collectAsStateWithLifecycle()
    val runDone by viewModel.runDone.collectAsStateWithLifecycle()
    // Triés par le ViewModel hors du thread principal, jamais pendant la composition.
    val recentAlbums by viewModel.recentAlbums.collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    // Seulement l'identifiant et l'état lecture/pause : playerState change 4×/s avec la
    // position et recomposerait tout l'accueil pour rien.
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()

    // Premier scan pas encore terminé : un squelette qui a la forme de l'accueil plutôt
    // qu'un rond qui tourne au milieu du vide, l'écran ne « saute » pas à l'arrivée.
    if (library.isLoading && library.songs.isEmpty()) {
        HomeSkeleton(modifier)
        return
    }

    if (library.isEmpty) {
        EmptyState(
            title = stringResource(R.string.home_empty_title),
            subtitle = stringResource(R.string.home_empty_subtitle),
            icon = Icons.Rounded.LibraryMusic,
            actionLabel = stringResource(R.string.home_action_rescan),
            onAction = { viewModel.rescan() },
            modifier = modifier,
        )
        return
    }

    val resumeSongs = remember(recentlyPlayed) { recentlyPlayed.take(CAROUSEL_SIZE) }
    val topSongs = remember(mostPlayed) { mostPlayed.take(CAROUSEL_SIZE) }
    // Le « Flow du jour » a sa propre section : la rangée des mixs ne le montre plus.
    val mixRow = remember(dailyMixes) { dailyMixes.filter { it.kind != DailyMixKind.FLOW } }
    val flowMix = remember(dailyMixes) { dailyMixes.firstOrNull { it.kind == DailyMixKind.FLOW } }
    // Carte « Course » : podomètre présent et une course déjà lancée (même test que la bibliothèque).
    val context = LocalContext.current
    val hasStepDetector = remember(context) {
        (context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)
            ?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null
    }
    val runCard = onOpenRun?.takeIf { showRunCard(hasStepDetector, runDone) }
    // Le titre en cours est cherché dans la bibliothèque à partir de son seul identifiant :
    // lire playerState ici recomposerait l'accueil à chaque tic de position.
    val currentSong = remember(currentSongId, library.songs) {
        currentSongId?.let { id -> library.songs.firstOrNull { it.id == id } }
    }
    val heroSong = currentSong ?: recentlyPlayed.firstOrNull()
    // Le livre entamé écouté en dernier, avec ses chapitres dans l'ordre de lecture.
    val resumeBook = remember(bookProgress, library.audiobooks) {
        bookProgress.bookToResume()?.let { (path, progress) ->
            val chapters = library.audiobooks.filter { it.folderPath == path }.inBookOrder()
            if (chapters.isEmpty()) null else Triple(path, progress, chapters)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = Space.bottomInset + Space.xl),
    ) {
        // Rang d'apparition de chaque section : la cascade suit l'ordre de lecture de la
        // page, quelles que soient les sections absentes. Remis à zéro à chaque passage du
        // constructeur de liste, qui peut être rejoué.
        var order = 0
        val headerIndex = order++
        item(key = "greeting", contentType = "greeting") {
            GreetingHeader(
                songCount = library.songs.size,
                totalDurationMs = library.totalDurationMs,
                modifier = Modifier.enterCascade(headerIndex, "home-greeting"),
                onOpenSettings = onOpenSettings,
            )
        }

        val quickIndex = order++
        item(key = "quick", contentType = "quick") {
            QuickActions(
                canShuffle = library.songs.isNotEmpty(),
                onShuffleAll = { viewModel.shufflePlay(library.songs) },
                favoriteCount = favorites.size,
                onFavorites = { viewModel.play(favorites) },
                // La puce ouvre l'écran des ajouts récents au lieu de lancer la lecture :
                // « qu'est-ce qui est arrivé ? » est une question, pas une commande.
                onRecent = onSeeRecents,
                insightsLabel = insights?.let { insightsChipLabel(it) },
                onInsights = onOpenInsights,
                modifier = Modifier.enterCascade(quickIndex, "home-quick"),
            )
        }

        if (heroSong != null) {
            val heroIndex = order++
            item(key = "hero", contentType = "hero") {
                val isCurrent = heroSong.id == currentSongId
                HeroCard(
                    song = heroSong,
                    isCurrent = isCurrent,
                    isPlaying = isCurrent && isPlaying,
                    onOpen = { if (isCurrent) onOpenPlayer() else viewModel.playSong(heroSong, recentlyPlayed) },
                    onPlayPause = {
                        if (isCurrent) viewModel.togglePlayPause() else viewModel.playSong(heroSong, recentlyPlayed)
                    },
                    modifier = Modifier
                        .animateItem(fadeInSpec = null, fadeOutSpec = null)
                        .enterCascade(heroIndex, "home-hero"),
                )
            }
        }

        if (resumeBook != null) {
            val index = order++
            val (path, progress, chapters) = resumeBook
            item(key = "book", contentType = "book") {
                HomeSection(
                    title = stringResource(R.string.home_book_title),
                    eyebrow = stringResource(R.string.home_label_audiobook),
                    modifier = Modifier.enterCascade(index, "home-book"),
                ) {
                    ResumeBookCard(
                        name = path.substringAfterLast('/', path),
                        progress = progress,
                        chapters = chapters,
                        isPlaying = isPlaying && chapters.any { it.id == currentSongId },
                        onOpen = onOpenBook?.let { { it(path) } },
                        onResume = {
                            if (chapters.any { it.id == currentSongId }) viewModel.togglePlayPause()
                            else viewModel.resumeBook(chapters)
                        },
                    )
                }
            }
        }

        if (resumeSongs.isNotEmpty()) {
            val index = order++
            item(key = "s-resume", contentType = "songSection") {
                HomeSection(
                    title = stringResource(R.string.home_resume_title),
                    eyebrow = stringResource(R.string.home_resume_eyebrow),
                    modifier = Modifier.enterCascade(index, "home-resume"),
                ) {
                    SongCarousel(
                        songs = resumeSongs,
                        currentSongId = currentSongId,
                        isPlaying = isPlaying,
                        onClick = { song -> viewModel.playSong(song, recentlyPlayed) },
                    )
                }
            }
        }

        if (recentlyAdded.isNotEmpty()) {
            val index = order++
            item(key = "s-added", contentType = "songSection") {
                HomeSection(
                    title = stringResource(R.string.home_added_title),
                    eyebrow = stringResource(R.string.home_added_eyebrow),
                    actionLabel = stringResource(R.string.home_action_see_all),
                    onAction = onSeeRecents,
                    modifier = Modifier.enterCascade(index, "home-added"),
                ) {
                    SongCarousel(
                        songs = recentlyAdded,
                        currentSongId = currentSongId,
                        isPlaying = isPlaying,
                        onClick = { song -> viewModel.playSong(song, recentlyAdded) },
                    )
                }
            }
        }

        if (topSongs.isNotEmpty()) {
            val index = order++
            item(key = "s-top", contentType = "songSection") {
                HomeSection(
                    title = stringResource(R.string.home_top_title),
                    eyebrow = stringResource(R.string.home_top_eyebrow),
                    modifier = Modifier.enterCascade(index, "home-top"),
                ) {
                    SongCarousel(
                        songs = topSongs,
                        currentSongId = currentSongId,
                        isPlaying = isPlaying,
                        ranked = true,
                        onClick = { song -> viewModel.playSong(song, mostPlayed) },
                    )
                }
            }
        }

        if (mixRow.isNotEmpty()) {
            val index = order++
            item(key = "s-mixes", contentType = "smartSection") {
                HomeSection(
                    title = stringResource(R.string.home_mixes_title),
                    eyebrow = stringResource(R.string.home_mixes_eyebrow),
                    modifier = Modifier.enterCascade(index, "home-mixes"),
                ) {
                    CardShelf(
                        items = mixRow,
                        itemKey = { it.key },
                        minCellWidth = SmartCardWidth,
                        horizontalPadding = Space.gutter,
                        spacing = Space.md,
                    ) { i, mix, cell ->
                            MosaicCard(
                                title = mix.title.resolve(),
                                subtitle = mix.subtitle.resolve(),
                                artworkUris = mix.artworkUris,
                                onClickLabel = stringResource(R.string.home_mixes_play),
                                // Un mix est fait pour être écouté tel quel : le toucher
                                // le lance, dans l'ordre composé.
                                onClick = { viewModel.play(mix.songs) },
                                modifier = cell.enterCascade(i, "mix-${mix.key}"),
                            )
                    }
                }
            }
        }

        // Section « Flow » (6.0) : la carte « Flow du jour » (étape 7, si ≥ 8 titres aimés
        // analysés), « Course » (étape 8 : seulement si le podomètre existe et qu'une course a
        // déjà été lancée) et « Décris ta playlist » (étape 9). Absente si elle n'a rien à montrer.
        if (flowMix != null || runCard != null || onDescribePlaylist != null) {
            val index = order++
            item(key = "s-flow", contentType = "smartSection") {
                HomeSection(
                    title = stringResource(R.string.home_flow_title),
                    eyebrow = stringResource(R.string.home_flow_eyebrow),
                    modifier = Modifier.enterCascade(index, "home-flow"),
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Space.gutter),
                        horizontalArrangement = Arrangement.spacedBy(Space.md),
                    ) {
                        if (flowMix != null) {
                            item(key = flowMix.key) {
                                MosaicCard(
                                    title = flowMix.title.resolve(),
                                    subtitle = flowMix.subtitle.resolve(),
                                    artworkUris = flowMix.artworkUris,
                                    onClickLabel = stringResource(R.string.home_flow_play),
                                    onClick = { viewModel.play(flowMix.songs) },
                                    modifier = Modifier
                                        .animateItem()
                                        .enterCascade(0, "flow-${flowMix.key}"),
                                )
                            }
                        }
                        if (runCard != null) {
                            item(key = "run") {
                                FlowActionCard(
                                    icon = Icons.Rounded.DirectionsRun,
                                    title = stringResource(R.string.home_run_title),
                                    subtitle = stringResource(R.string.home_run_subtitle),
                                    onClickLabel = stringResource(R.string.home_run_open),
                                    onClick = runCard,
                                    modifier = Modifier
                                        .animateItem()
                                        .enterCascade(1, "flow-run"),
                                )
                            }
                        }
                        if (onDescribePlaylist != null) {
                            item(key = "describe") {
                                FlowActionCard(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = stringResource(R.string.home_describe_title),
                                    subtitle = stringResource(R.string.home_describe_subtitle),
                                    onClickLabel = stringResource(R.string.home_describe_open),
                                    onClick = onDescribePlaylist,
                                    modifier = Modifier
                                        .animateItem()
                                        .enterCascade(2, "flow-describe"),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (memories.isNotEmpty()) {
            val index = order++
            item(key = "s-memories", contentType = "smartSection") {
                HomeSection(
                    title = stringResource(R.string.home_memories_title),
                    eyebrow = stringResource(R.string.home_memories_eyebrow),
                    modifier = Modifier.enterCascade(index, "home-memories"),
                ) {
                    CardShelf(
                        items = memories,
                        itemKey = { it.key },
                        minCellWidth = SmartCardWidth,
                        horizontalPadding = Space.gutter,
                        spacing = Space.md,
                    ) { i, memory, cell ->
                            val context = LocalContext.current
                            MosaicCard(
                                title = memory.title.resolve(),
                                subtitle = memory.subtitle.resolve(),
                                artworkUris = memory.artworkUris,
                                onClickLabel = stringResource(R.string.home_memories_play),
                                onClick = { viewModel.play(memory.songs) },
                                // Appui long : la carte devient une playlist, nommée comme elle.
                                onLongClick = { viewModel.createPlaylist(memory.title.resolve(context), memory.songs) },
                                modifier = cell.enterCascade(i, "memory-${memory.key}"),
                            )
                    }
                }
            }
        }

        if (smartPlaylists.isNotEmpty()) {
            val index = order++
            item(key = "s-smart", contentType = "smartSection") {
                HomeSection(
                    title = stringResource(R.string.home_section_for_you),
                    eyebrow = stringResource(R.string.home_smart_eyebrow),
                    modifier = Modifier.enterCascade(index, "home-smart"),
                ) {
                    CardShelf(
                        items = smartPlaylists,
                        itemKey = { it.id.name },
                        minCellWidth = SmartCardWidth,
                        horizontalPadding = Space.gutter,
                        spacing = Space.md,
                    ) { i, playlist, cell ->
                            SmartPlaylistCard(
                                playlist = playlist,
                                onClick = {
                                    if (onOpenSmartPlaylist != null) onOpenSmartPlaylist(playlist.id)
                                    else viewModel.play(playlist.songs)
                                },
                                modifier = cell.enterCascade(i, "smart-${playlist.id.name}"),
                            )
                    }
                }
            }
        }

        if (recentAlbums.isNotEmpty()) {
            val index = order++
            item(key = "s-albums", contentType = "albumSection") {
                HomeSection(
                    title = stringResource(R.string.enum_librarytab_albums),
                    eyebrow = stringResource(R.string.home_eyebrow_your_library),
                    actionLabel = stringResource(R.string.home_action_see_all),
                    onAction = onSeeAll,
                    modifier = Modifier.enterCascade(index, "home-albums"),
                ) {
                    CardShelf(
                        items = recentAlbums,
                        itemKey = { it.id },
                        minCellWidth = AlbumCardWidth,
                        // AlbumCard porte déjà Space.sm de marge interne : gutter = md + sm.
                        horizontalPadding = Space.md,
                        spacing = 0.dp,
                    ) { i, album, cell ->
                            // La pochette de la carte voyage jusqu'à l'en-tête de l'album
                            // (élément partagé posé par AlbumCard).
                            AlbumCard(
                                album = album,
                                onClick = { onOpenAlbum(album.id) },
                                modifier = cell
                                    .enterCascade(i, album.id)
                                    .width(AlbumCardWidth),
                            )
                    }
                }
            }
        }

        if (topArtists.isNotEmpty()) {
            val index = order++
            item(key = "s-artists", contentType = "artistSection") {
                HomeSection(
                    title = stringResource(R.string.enum_librarytab_artists),
                    eyebrow = stringResource(R.string.home_artists_eyebrow),
                    actionLabel = stringResource(R.string.home_action_see_all),
                    onAction = onSeeAll,
                    modifier = Modifier.enterCascade(index, "home-artists"),
                ) {
                    CardShelf(
                        items = topArtists,
                        itemKey = { it.name },
                        minCellWidth = ArtistCardWidth,
                        horizontalPadding = Space.md,
                        spacing = 0.dp,
                    ) { i, artist, cell ->
                            ArtistCard(
                                artist = artist,
                                onClick = { onOpenArtist(artist.name) },
                                modifier = cell
                                    .enterCascade(i, "artist-${artist.name}")
                                    .width(ArtistCardWidth),
                            )
                    }
                }
            }
        }
    }
}

/** Salutation selon l'heure et grand titre éditorial, avec la taille de la bibliothèque. */
@Composable
private fun GreetingHeader(
    songCount: Int,
    totalDurationMs: Long,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
) {
    // Calculée une fois par entrée sur l'écran : inutile de relire l'horloge à chaque
    // recomposition.
    val (greetingRes, titleRes) = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.home_greeting_morning to R.string.home_greeting_morning_title
            in 12..17 -> R.string.home_greeting_afternoon to R.string.home_greeting_afternoon_title
            in 18..22 -> R.string.home_greeting_evening to R.string.home_greeting_evening_title
            else -> R.string.home_greeting_night to R.string.home_greeting_night_title
        }
    }
    ScreenHeader(
        title = stringResource(titleRes),
        eyebrow = stringResource(greetingRes),
        subtitle = stringResource(R.string.home_header_subtitle, songsCount(songCount), longDuration(totalDurationMs)),
        modifier = modifier.padding(top = Space.sm),
        // Les Réglages ont quitté la barre de navigation (7.0) : engrenage de l'en-tête.
        actions = {
            if (onOpenSettings != null) {
                IconAction(Icons.Rounded.Settings, stringResource(R.string.nav_settings), onOpenSettings)
            }
        },
    )
}

/**
 * Raccourcis de l'accueil en puces Lumen : plus compactes que des tuiles, elles laissent
 * la place aux pochettes, qui sont le vrai contenu de l'écran.
 */
@Composable
private fun QuickActions(
    canShuffle: Boolean,
    onShuffleAll: () -> Unit,
    favoriteCount: Int,
    onFavorites: () -> Unit,
    onRecent: () -> Unit,
    modifier: Modifier = Modifier,
    insightsLabel: String? = null,
    onInsights: (() -> Unit)? = null,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = Space.gutter, vertical = Space.xs),
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        // « 9 jours d'affilée · 3 h 20 cette semaine » : ouvre Statistiques › Insights. Absente
        // tant que les insights ne sont pas calculés ou que rien ne permet d'y aller.
        if (insightsLabel != null && onInsights != null) {
            item(key = "insights") {
                LumenChip(
                    label = insightsLabel,
                    selected = false,
                    onClick = onInsights,
                    icon = Icons.Rounded.Insights,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        if (canShuffle) {
            item(key = "shuffle") {
                LumenChip(
                    label = stringResource(R.string.home_chip_shuffle_all),
                    selected = false,
                    onClick = onShuffleAll,
                    icon = Icons.Rounded.Shuffle,
                )
            }
        }
        // Sans favori, la puce ne lancerait rien : elle est retirée plutôt que laissée muette.
        if (favoriteCount > 0) {
            item(key = "favorites") {
                LumenChip(
                    label = stringResource(R.string.home_chip_favorites, favoriteCount),
                    selected = false,
                    onClick = onFavorites,
                    icon = Icons.Rounded.Favorite,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        item(key = "recent") {
            LumenChip(
                label = stringResource(R.string.home_chip_recent),
                selected = false,
                onClick = onRecent,
                icon = Icons.Rounded.NewReleases,
            )
        }
    }
}

/**
 * Libellé de la puce Insights : la série puis la semaine, réduit à ce qui existe
 * (« 3 h 20 cette semaine » sans série ; « Insights » sans écoute du tout).
 */
@Composable
private fun insightsChipLabel(insights: Insights): String {
    val streak = insights.streak.current
    val streakPart = if (streak > 0) pluralStringResource(R.plurals.home_insights_streak, streak, streak) else null
    val weekPart = if (insights.weekMinutes > 0) {
        stringResource(R.string.home_insights_week, formatMinutes(insights.weekMinutes))
    } else null
    val parts = listOfNotNull(streakPart, weekPart)
    return if (parts.isEmpty()) "Insights" else parts.joinToString(" · ")
}

/**
 * Carte héros : le titre en cours (ou celui à reprendre) mis en scène. La pochette
 * éclaire la carte : le verre est infusé de sa couleur, une lueur teintée glisse dessous,
 * un halo diffus s'étale depuis le coin. La teinte change en fondu lent d'un morceau à
 * l'autre, au rythme de l'aurore du fond.
 */
/**
 * Carte de reprise d'un livre audio : couverture, titre, chapitre en cours et temps
 * restant, barre d'avancement. Le bouton reprend au bon endroit ; la carte ouvre le livre.
 */
@Composable
private fun ResumeBookCard(
    name: String,
    progress: BookProgress,
    chapters: List<Song>,
    isPlaying: Boolean,
    onOpen: (() -> Unit)?,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .padding(horizontal = Space.gutter)
            .fillMaxWidth()
            .clip(SynxioShape.card)
            .glass(SynxioShape.card, strength = 0.45f)
            .then(
                if (onOpen != null) {
                    Modifier.clickable(onClickLabel = stringResource(R.string.home_book_open), role = Role.Button, onClick = onOpen)
                } else Modifier
            )
            .padding(Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.lg),
    ) {
        Artwork(
            model = chapters.firstOrNull()?.artworkUri,
            modifier = Modifier.size(64.dp),
            shape = SynxioShape.artworkSm,
        )
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Space.xxs))
            Text(
                UiText.Join(listOf(progress.chapterText(), progress.remainingText())).resolve(),
                style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Space.xs))
            BrandProgressBar(progress = progress.fraction)
        }
        BrandPlayButton(isPlaying = isPlaying, onClick = onResume, size = 48.dp)
    }
}

@Composable
private fun HeroCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val art = LocalArtworkColors.current
    val colors = SynxioTheme.colors
    val reduce = LocalReduceMotion.current
    val scheme = MaterialTheme.colorScheme
    // Les couleurs de pochette ne valent que pour le titre en cours ; pour une reprise, la
    // signature Lumen prend le relais.
    val target = if (isCurrent) art.vibrant ?: art.seed ?: colors.brandEnd else colors.brandEnd
    val tint by animateColorAsState(
        targetValue = target,
        animationSpec = tween(if (reduce) 0 else Motion.PALETTE, easing = Motion.Standard),
        label = "heroTint",
    )
    val haloAlpha = if (isDarkSurface) 0.34f else 0.20f
    val eyebrow = stringResource(
        when {
            !isCurrent -> R.string.home_resume_title
            isPlaying -> R.string.home_now_playing
            else -> R.string.common_state_paused
        }
    )
    val openLabel = stringResource(if (isCurrent) R.string.mini_player_open else R.string.home_action_resume)

    Box(
        modifier
            .padding(horizontal = Space.gutter, vertical = Space.md)
            .fillMaxWidth()
            .pressBounce(0.98f)
            .clip(SynxioShape.card)
            .glass(SynxioShape.card, strength = 0.8f, tint = tint)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(tint.copy(alpha = haloAlpha), Color.Transparent),
                        center = Offset(0f, size.height),
                        radius = size.maxDimension * 0.9f,
                    )
                )
            }
            .clickable(
                role = Role.Button,
                onClickLabel = openLabel,
                onClick = onOpen,
            )
            .padding(Space.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(
                model = song.artworkUri,
                modifier = Modifier
                    .size(HeroArtSize)
                    .glowShadow(SynxioShape.artworkLg, tint, elevation = 24.dp),
                shape = SynxioShape.artworkLg,
                contentDescription = stringResource(R.string.home_artwork_of, song.title),
            )
            Spacer(Modifier.width(Space.lg))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent) {
                        PlayingIndicator(isPlaying = isPlaying, color = scheme.primary)
                        Spacer(Modifier.width(Space.sm))
                    }
                    Text(
                        eyebrow.uppercase(),
                        style = EyebrowTextStyle,
                        color = scheme.primary,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(Space.xs))
                Text(
                    song.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.displayArtist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Space.md))
                if (isCurrent) {
                    // Le geste principal de l'écran : le bouton lecture signature.
                    BrandPlayButton(isPlaying = isPlaying, onClick = onPlayPause, size = 52.dp)
                } else {
                    BrandButton(text = stringResource(R.string.home_action_resume), onClick = onPlayPause, icon = Icons.Rounded.PlayArrow)
                }
            }
        }
    }
}

/** Une section de l'accueil : en-tête avec surtitre, puis son carrousel. */
@Composable
private fun HomeSection(
    title: String,
    eyebrow: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        SectionHeader(title = title, eyebrow = eyebrow, actionLabel = actionLabel, onAction = onAction)
        content()
    }
}

@Composable
private fun SongCarousel(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    onClick: (Song) -> Unit,
    ranked: Boolean = false,
) {
    CardShelf(
        items = songs,
        itemKey = { it.id },
        minCellWidth = SongCardWidth,
        horizontalPadding = Space.gutter,
        spacing = Space.md,
    ) { index, song, cell ->
        SongCard(
            song = song,
            isCurrent = song.id == currentSongId,
            isPlaying = song.id == currentSongId && isPlaying,
            rank = if (ranked) index + 1 else null,
            onClick = { onClick(song) },
            modifier = cell.enterCascade(index, song.id),
        )
    }
}

/**
 * Rangée de cartes de l'accueil. Téléphone et fenêtres moyennes : le carrousel horizontal
 * d'origine. À partir de 840 dp : une grille adaptative, les cartes s'élargissent pour
 * remplir la ligne (une largeur posée après [Modifier.weight] ne s'applique plus).
 *
 * Grille non paresseuse : elle vit dans un élément du `LazyColumn` de l'accueil, où une
 * `LazyVerticalGrid` imbriquée n'aurait pas de hauteur bornée. Les rangées sont courtes
 * (20 cartes au plus).
 */
@Composable
private fun <T> CardShelf(
    items: List<T>,
    itemKey: (T) -> Any,
    minCellWidth: Dp,
    horizontalPadding: Dp,
    spacing: Dp,
    card: @Composable (index: Int, item: T, cell: Modifier) -> Unit,
) {
    if (LocalSynxioLayout.current.panes != PaneCount.TWO) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            itemsIndexed(items, key = { _, it -> itemKey(it) }) { index, item ->
                card(index, item, Modifier.animateItem())
            }
        }
        return
    }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
    ) {
        val columns = adaptiveColumns(maxWidth.value, minCellWidth.value, spacing.value)
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            items.chunked(columns).forEachIndexed { rowIndex, rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    rowItems.forEachIndexed { i, item ->
                        key(itemKey(item)) {
                            card(rowIndex * columns + i, item, Modifier.weight(1f))
                        }
                    }
                    // Dernière ligne incomplète : les cartes gardent la largeur des autres.
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * Carte de titre : la pochette fait la carte. Le titre en cours porte un petit égaliseur
 * dans une pastille de verre ; les classements, une médaille pour le podium.
 */
@Composable
private fun SongCard(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    rank: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = SynxioTheme.colors
    val playingState = stringResource(if (isPlaying) R.string.common_state_playing else R.string.common_state_paused)
    Column(
        modifier = modifier
            .pressBounce()
            .width(SongCardWidth)
            .clip(SynxioShape.artworkMd)
            .clickable(onClickLabel = stringResource(R.string.common_action_play), role = Role.Button, onClick = onClick)
            .semantics {
                if (isCurrent) stateDescription = playingState
            }
            // Sans cette marge, l'arrondi du clip rognait le bas du nom de l'artiste.
            .padding(bottom = Space.sm),
    ) {
        Box {
            Artwork(
                model = song.artworkUri,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                shape = SynxioShape.artworkMd,
            )
            if (rank != null) {
                val medal = when (rank) {
                    1 -> colors.rankGold
                    2 -> colors.rankSilver
                    3 -> colors.rankBronze
                    else -> null
                }
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(Space.sm)
                        .clip(SynxioShape.pill)
                        .then(
                            if (medal != null) Modifier.background(medal)
                            else Modifier.glass(SynxioShape.pill, strength = 1f)
                        )
                        .padding(horizontal = Space.sm, vertical = Space.xxs),
                ) {
                    Text(
                        "$rank",
                        style = MaterialTheme.typography.labelLarge.merge(TabularNumbers),
                        // Les médailles sont claires : un chiffre sombre y reste lisible.
                        color = if (medal != null) Color.Black.copy(alpha = 0.85f) else scheme.onSurface,
                    )
                }
            }
            if (isCurrent) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Space.sm)
                        .size(32.dp)
                        .clip(SynxioShape.pill)
                        .glass(SynxioShape.pill, strength = 1f),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayingIndicator(isPlaying = isPlaying, color = scheme.primary)
                }
            }
        }
        Spacer(Modifier.height(Space.sm))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrent) scheme.primary else scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = song.displayArtist,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Playlist intelligente : mosaïque des pochettes, nom, nombre de titres. */
@Composable
private fun SmartPlaylistCard(
    playlist: SmartPlaylist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = MosaicCard(
    title = playlist.title.resolve(),
    subtitle = songsCount(playlist.songCount),
    artworkUris = playlist.artworkUris,
    onClickLabel = stringResource(R.string.lists_open_playlist),
    onClick = onClick,
    modifier = modifier,
)

/** Carte de playlist ou de mix : mosaïque de pochettes, titre, sous-titre. */
/**
 * Carte d'action de la section « Flow » : même empreinte carrée qu'une mosaïque, verre,
 * icône en haut, titre et sous-titre en bas. Pas de pochette : elle ouvre un écran.
 */
@Composable
private fun FlowActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        modifier = modifier
            .width(SmartCardWidth)
            .aspectRatio(1f)
            .semantics { contentDescription = onClickLabel },
        onClick = onClick,
        contentPadding = Space.md,
    ) {
        Column(Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.weight(1f))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(Space.xxs))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MosaicCard(
    title: String,
    subtitle: String,
    artworkUris: List<Any>,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val saveAsPlaylistLabel = stringResource(R.string.home_save_as_playlist)
    Column(
        modifier = modifier
            .pressBounce()
            .width(SmartCardWidth)
            .clip(SynxioShape.artworkMd)
            .combinedClickable(
                onClickLabel = onClickLabel,
                role = Role.Button,
                onLongClickLabel = onLongClick?.let { saveAsPlaylistLabel },
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(bottom = Space.sm),
    ) {
        ArtworkMosaic(
            models = artworkUris,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            shape = SynxioShape.artworkMd,
        )
        Spacer(Modifier.height(Space.sm))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Squelette du premier chargement : mêmes marges et mêmes proportions que l'accueil
 * réel (en-tête, puces, carte héros, carrousels), balayé par un reflet discret.
 */
@Composable
private fun HomeSkeleton(modifier: Modifier = Modifier) {
    val loadingDescription = stringResource(R.string.home_loading)
    Column(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = loadingDescription }
            .padding(vertical = Space.xl),
    ) {
        Column(Modifier.padding(horizontal = Space.gutter)) {
            Box(Modifier.width(90.dp).height(12.dp).clip(SynxioShape.pill).shimmer())
            Spacer(Modifier.height(Space.sm))
            Box(Modifier.fillMaxWidth(0.8f).height(34.dp).clip(SynxioShape.cardSm).shimmer())
            Spacer(Modifier.height(Space.sm))
            Box(Modifier.width(180.dp).height(14.dp).clip(SynxioShape.pill).shimmer())
            Spacer(Modifier.height(Space.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                repeat(3) {
                    Box(Modifier.width(112.dp).height(36.dp).clip(SynxioShape.pill).shimmer())
                }
            }
            Spacer(Modifier.height(Space.lg))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(HeroArtSize + Space.xxl)
                    .clip(SynxioShape.card)
                    .shimmer()
            )
            Spacer(Modifier.height(Space.xl))
            Box(Modifier.width(180.dp).height(22.dp).clip(RoundedPill).shimmer())
        }
        Spacer(Modifier.height(Space.sm))
        Row(Modifier.padding(horizontal = Space.md)) {
            repeat(3) { SkeletonCard(Modifier.width(SongCardWidth + Space.lg)) }
        }
    }
}

/** Rayon des barres de titre du squelette. */
private val RoundedPill = androidx.compose.foundation.shape.RoundedCornerShape(Radius.xs)
