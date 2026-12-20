package fr.synxio.player.showcase

import fr.synxio.player.ui.screens.settings.*
import fr.synxio.player.ui.screens.library.*
import fr.synxio.player.ui.screens.modes.*
import fr.synxio.player.ui.screens.tools.*
import fr.synxio.player.ui.screens.welcome.*
import fr.synxio.player.ui.screens.search.*
import fr.synxio.player.ui.screens.listening.*
import fr.synxio.player.ui.viewmodel.*
import fr.synxio.player.data.model.*
import fr.synxio.player.data.meta.EnrichProgress
import fr.synxio.player.playback.RunState
import fr.synxio.player.core.prefs.Settings
import androidx.compose.foundation.layout.PaddingValues
import fr.synxio.player.playback.PlayerUiState
import fr.synxio.player.ui.components.MiniPlayer
import fr.synxio.player.ui.nav.AppShell
import fr.synxio.player.ui.nav.TopLevel
import kotlinx.coroutines.flow.MutableStateFlow
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.BuildConfig
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.Genre
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.raw
import fr.synxio.player.data.repo.SmartPlaylist
import fr.synxio.player.data.repo.SmartPlaylistId
import fr.synxio.player.data.model.DailyMix
import fr.synxio.player.data.model.DailyMixKind
import fr.synxio.player.data.model.Song
import fr.synxio.player.playback.PlayerPosition
import fr.synxio.player.data.model.LyricLine
import fr.synxio.player.data.model.Lyrics
import fr.synxio.player.data.repo.SearchResults
import fr.synxio.player.playback.BandInfo
import fr.synxio.player.playback.EqualizerCapabilities
import fr.synxio.player.ui.screens.detail.DetailActions
import fr.synxio.player.ui.screens.detail.DetailScreen
import fr.synxio.player.ui.screens.detail.DetailState
import fr.synxio.player.ui.screens.player.PlayerPanel
import fr.synxio.player.ui.screens.search.SearchActions
import fr.synxio.player.ui.screens.search.SearchScreen
import fr.synxio.player.ui.screens.search.SearchState
import fr.synxio.player.ui.screens.settings.SettingsHubActions
import fr.synxio.player.ui.screens.settings.SettingsHubScreen
import fr.synxio.player.ui.screens.settings.SettingsHubState
import fr.synxio.player.ui.screens.tools.EqualizerActions
import fr.synxio.player.ui.screens.tools.EqualizerScreen
import fr.synxio.player.ui.screens.tools.EqualizerState
import fr.synxio.player.ui.screens.you.YouActions
import fr.synxio.player.ui.screens.you.YouScreen
import fr.synxio.player.ui.screens.you.YouState
import fr.synxio.player.ui.viewmodel.LyricsUiState
import fr.synxio.player.ui.screens.home.HomeActions
import fr.synxio.player.ui.screens.home.HomeScreen
import fr.synxio.player.ui.screens.home.HomeState
import fr.synxio.player.ui.screens.library.LibraryActions
import fr.synxio.player.ui.screens.library.LibraryChip
import fr.synxio.player.ui.screens.library.LibraryScreen
import fr.synxio.player.ui.screens.library.LibraryState
import fr.synxio.player.ui.screens.player.PlayerActions
import fr.synxio.player.ui.screens.player.PlayerScreen
import fr.synxio.player.ui.screens.player.PlayerState
import fr.synxio.player.ui.screens.player.playerBackground
import fr.synxio.player.ui.theme.calm.ArtworkColors
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.CalmThemeMode
import fr.synxio.player.ui.theme.calm.SynxioCalmTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.EventListener
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import android.graphics.BitmapFactory
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import java.io.FileOutputStream
import javax.imageio.ImageIO

/**
 * Génère les captures de la page vitrine (dossier site/assets/screens) en rendant les vrais écrans
 * Compose avec des données inventées et des pochettes abstraites générées sur place (aucune image
 * protégée). Ignoré hors `-Psynxio.screenshots=true`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ShowcaseScreenshotsBase(private val lang: String) {
    @get:Rule
    val rule = createComposeRule()

    private val outDir = File(System.getenv("SYNXIO_GALLERY") ?: "../site/assets/screens", lang)
    private val artDir = File(System.getProperty("java.io.tmpdir"), "synxio-showcase-art").apply { mkdirs() }

    // Jeu de démonstration autonome. Aucune pochette issue de la bibliothèque de l'utilisateur.
    private val hues = listOf(202f, 268f, 162f, 338f, 22f, 223f, 197f, 287f)
    private val covers: List<Uri> = hues.mapIndexed { i, h -> cover(i, h) }

    private fun cover(index: Int, hue: Float): Uri {
        val file = File(artDir, "fluid-$index.png")
        val size = 512
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        fun tone(delta: Float, s: Float, v: Float) = java.awt.Color.getHSBColor((hue + delta) / 360f, s, v)
        val horizon = 300 + index % 3 * 24
        g.paint = GradientPaint(0f, 0f, tone(42f, 0.76f, 0.24f), 95f, horizon.toFloat(), tone(68f, 0.45f, 1f))
        g.fillRect(0, 0, size, size)
        val sun = 156 + index * 75 % 220
        g.color = tone(-15f, 0.19f, 1f)
        g.fillOval(sun - 66, horizon - 158, 132, 132)
        for (i in 0..24) {
            val ridge = java.awt.geom.Path2D.Double()
            val y = horizon + 16.0 * i
            ridge.moveTo(0.0, y + 32)
            ridge.curveTo(180.0, y - 150 + 6 * i, 320.0, y + 75 - 6 * i, 512.0, y - 100)
            ridge.lineTo(512.0, 700.0)
            ridge.lineTo(0.0, 700.0)
            ridge.closePath()
            g.color = tone(36f, 0.70f, 0.25f - 0.006f * i)
            g.fill(ridge)
            g.color = tone(-14f, 0.54f, 1f - 0.027f * i)
            g.draw(ridge)
        }
        // Several original cover styles make clipping and tint errors easier to see.
        if (index % 3 == 1) {
            g.paint = GradientPaint(0f, 0f, tone(-20f, .9f, .22f), 500f, 500f, tone(42f, .84f, .95f))
            g.fillRect(0, 0, size, size)
            g.translate(256, 256)
            for (i in 0..105) {
                g.rotate(.056)
                g.color = tone(i * .6f, .26f + i * .005f, 1f)
                g.drawOval(-190 + i, -200, 320 - i, 275)
            }
        } else if (index % 3 == 2) {
            g.paint = GradientPaint(0f, 0f, tone(-60f, .5f, .97f), 0f, 450f, tone(36f, .9f, .18f))
            g.fillRect(0, 0, size, size)
            g.color = java.awt.Color(255, 249, 218)
            g.fillOval(195, 115, 122, 122)
            for (i in 0..10) {
                g.color = tone(i * 5f, .7f, .62f - .05f * i)
                g.fillPolygon(intArrayOf(0, 140, 276, 410, 512, 512, 0),
                    intArrayOf(126+i*32, 235+i*21, 174+i*32, 110+i*34, 210+i*20, 512, 512), 7)
            }
        }
        g.dispose()
        ImageIO.write(img, "png", file)
        return Uri.fromFile(file)
    }

    private fun song(id: Long, title: String, artist: String, album: String, albumId: Long, ms: Long, art: Int, track: Int = 1) = Song(
        id = id, title = title, artist = artist, artistId = albumId, album = album, albumId = albumId,
        albumArtist = artist, genre = null, durationMs = ms, track = track, disc = 1, year = 2024,
        dateAddedSec = 1_700_000_000L + id, dateModifiedSec = 1_700_000_000L, sizeBytes = ms * 40,
        mimeType = "audio/flac", path = "/storage/emulated/0/Music/$album/$title.flac",
        artworkOverride = covers[art % covers.size],
    )

    private val songs = listOf(
        song(1, "Les Nuits Claires", "Marine Oslo", "Aube Lente", 1, 225_000, 0, 1),
        song(2, "Verre et Soleil", "Marine Oslo", "Aube Lente", 1, 198_000, 0, 2),
        song(3, "Marée Haute", "Atelier Pâle", "Courants", 2, 241_000, 1, 1),
        song(4, "Fenêtre sur Cour", "Atelier Pâle", "Courants", 2, 187_000, 1, 2),
        song(5, "Ligne Claire", "Lou Verdane", "Papier Peint", 3, 212_000, 2, 1),
        song(6, "Sous la Pluie d'Août", "Lou Verdane", "Papier Peint", 3, 256_000, 2, 2),
        song(7, "Petit Matin", "Sélène Argos", "Hors-Saison", 4, 203_000, 3, 1),
        song(8, "Cartes Postales", "Sélène Argos", "Hors-Saison", 4, 179_000, 3, 2),
        song(9, "Rivage", "Noé Castel", "Terres Basses", 5, 233_000, 4, 1),
        song(10, "Le Dernier Métro", "Noé Castel", "Terres Basses", 5, 218_000, 4, 2),
        song(11, "Ciel de Craie", "Juliette Brame", "Sel et Cendre", 6, 194_000, 5, 1),
        song(12, "Feu Doux", "Juliette Brame", "Sel et Cendre", 6, 247_000, 5, 2),
    )

    private val albums = songs.groupBy { it.albumId }.map { (id, list) ->
        Album(id, list.first().album, list.first().artist, id, 2020 + id.toInt(), list, list.first().artworkOverride)
    }

    // Un test par capture : la règle Compose ne se remonte qu'une fois par test.
    @Test fun home_dark() = homeShot(true)
    @Test fun home_light() = homeShot(false)
    @Test fun player_dark() = playerShot(true)
    @Test fun player_light() = playerShot(false)
    @Test fun library_dark() = libraryShot(true)
    @Test fun library_light() = libraryShot(false)

    // Galerie d'audit (app/build/design-audit) : tous les écrans, en français seulement.
    @Test fun audit_search_dark() = audit("search", true) {
        WithShell(TopLevel.SEARCH) {
            SearchScreen(
                SearchState(query = "ma", results = SearchResults(songs = songs.take(5), albums = albums.take(3))),
                SearchActions(),
                Modifier.padding(it),
            )
        }
    }
    @Test fun audit_search_idle_light() = audit("search-idle", false) {
        WithShell(TopLevel.SEARCH) {
            SearchScreen(
                SearchState(recent = listOf("Marine Oslo", "Courants", "Feu Doux"), genres = listOf("Pop", "Jazz", "Électro", "Folk", "Classique", "Hip-hop")),
                SearchActions(),
                Modifier.padding(it),
            )
        }
    }
    @Test fun audit_you_dark() = audit("you", true) {
        WithShell(TopLevel.YOU) { YouScreen(YouState(showDownload = false), YouActions {}, Modifier.padding(it)) }
    }
    @Test fun audit_settings_dark() = audit("settings", true) {
        SettingsHubScreen(SettingsHubState(), SettingsHubActions())
    }
    @Test fun audit_equalizer_dark() = audit("equalizer", true) {
        EqualizerScreen(
            EqualizerState(
                capabilities = EqualizerCapabilities(
                    available = true,
                    bands = listOf(60, 230, 910, 3600, 14000).mapIndexed { i, f -> BandInfo(i, f, 0) },
                    presets = listOf("Normal", "Rock", "Jazz"),
                    bassBoostSupported = true, virtualizerSupported = true,
                ),
                bandLevels = listOf<Short>(400, 150, -100, 250, 500),
                enabled = true,
                bassBoost = 300,
            ),
            EqualizerActions(),
        )
    }
    @Test fun audit_queue_dark() = audit("queue", true, tint = Color(0xFF22D3EE)) {
        PlayerScreen(
            state = PlayerState(song = songs[0], isPlaying = true, hasNext = true, queue = songs, queueIndex = 0, tint = Color(0xFF22D3EE), panel = PlayerPanel.QUEUE),
            actions = PlayerActions(),
            position = { PlayerPosition(positionMs = 72_000, durationMs = 225_000) },
        )
    }
    @Test fun audit_lyrics_dark() = audit("lyrics", true, tint = Color(0xFF22D3EE)) {
        val lines = listOf("Les nuits claires tombent sur la ville", "On marche au bord des quais", "La lumière reste accrochée aux vitres", "Et rien ne presse encore", "On compte les fenêtres allumées", "Jusqu'au matin")
            .mapIndexed { i, t -> LyricLine(i * 8_000L + 60_000L, t) }
        PlayerScreen(
            state = PlayerState(
                song = songs[0], isPlaying = true, hasNext = true, queue = songs, queueIndex = 0, tint = Color(0xFF22D3EE),
                panel = PlayerPanel.LYRICS, lyrics = LyricsUiState(lyrics = Lyrics(lines, synced = true, source = "lrc"), songId = 1),
            ),
            actions = PlayerActions(),
            position = { PlayerPosition(positionMs = 77_000, durationMs = 225_000) },
        )
    }
    @Test fun audit_player_paused_light() = audit("player-paused", false, tint = Color(0xFF22D3EE)) {
        PlayerScreen(
            state = PlayerState(song = songs[0], isPlaying = false, hasNext = true, queue = songs, queueIndex = 0, tint = Color(0xFF22D3EE)),
            actions = PlayerActions(),
            position = { PlayerPosition(positionMs = 72_000, durationMs = 225_000) },
        )
    }
    @Test fun audit_album_dark() = audit("album", true) {
        WithShell(TopLevel.LIBRARY) {
            DetailScreen(
                DetailState(
                    title = "Aube Lente", subtitle = "Marine Oslo", meta = "2021 · 2 titres · 7 min",
                    artwork = covers[0], songs = songs.take(2) + songs.drop(4).take(4), showTrackNumbers = true, currentSongId = 1,
                ),
                DetailActions(),
                Modifier.padding(it),
            )
        }
    }
    @Test fun audit_songs_dark() = audit("songs", true) {
        WithShell(TopLevel.LIBRARY) {
            LibraryScreen(
                LibraryState(chip = LibraryChip.SONGS, songs = songs, favoriteIds = setOf(1L, 3L)),
                LibraryActions(),
                Modifier.padding(it),
            )
        }
    }

    @Test fun audit_playlists_dark() = audit("playlists", true) {
        WithShell(TopLevel.LIBRARY) {
            LibraryScreen(
                LibraryState(
                    chip = LibraryChip.PLAYLISTS,
                    favorites = songs.take(4),
                    playlists = listOf(
                        Playlist(1, "Dimanche lent", 0, 0, songs.take(6)),
                        Playlist(2, "Route de nuit", 0, 0, songs.drop(4).take(5)),
                        Playlist(3, "Café", 0, 0, songs.drop(8)),
                    ),
                    smartPlaylists = listOf(
                        SmartPlaylist(SmartPlaylistId.ON_REPEAT, "En boucle".raw(), "Tes titres du moment".raw(), songs.take(5)),
                        SmartPlaylist(SmartPlaylistId.HIDDEN_GEMS, "Pépites cachées".raw(), "Peu écoutés, bien notés".raw(), songs.drop(6)),
                    ),
                ),
                LibraryActions(),
                Modifier.padding(it),
            )
        }
    }

    @Test fun audit_artists_dark() = audit("artists", true) {
        WithShell(TopLevel.LIBRARY) {
            LibraryScreen(
                LibraryState(
                    chip = LibraryChip.ARTISTS,
                    artists = albums.mapIndexed { i, a -> Artist(i.toLong(), a.artist, listOf(a)) },
                ),
                LibraryActions(),
                Modifier.padding(it),
            )
        }
    }

    @Test fun audit_genres_light() = audit("genres", false) {
        WithShell(TopLevel.LIBRARY) {
            LibraryScreen(
                LibraryState(
                    chip = LibraryChip.GENRES,
                    genres = listOf("Pop", "Jazz", "Électro", "Folk", "Rock", "Classique")
                        .mapIndexed { i, g -> Genre(g, songs.drop(i * 2).take(2)) },
                ),
                LibraryActions(),
                Modifier.padding(it),
            )
        }
    }

    @Test fun audit_welcome() = audit("welcome", true) {
        WelcomeScreen(WelcomeState.NotAsked, {}, {})
    }

    @Test fun audit_denied() = audit("denied", true) {
        WelcomeScreen(WelcomeState.PermanentlyDenied, {}, {})
    }

    @Test fun audit_stats() = audit("stats", true) {
        StatsScreen(StatsState(allTimePlays = 411, periodPlays = 184, periodListenedMs = 35340000L, librarySize = 738, mostPlayed = songs, genres = listOf("Ambient" to 48, "Jazz" to 28, "Pop" to 14)), StatsActions())
    }

    @Test fun audit_recents() = audit("recents", true) {
        RecentsScreen(RecentsState(sections = listOf(RecentsSection(R.string.home_added_title, songs))), RecentsActions())
    }

    @Test fun audit_history() = audit("history", true) {
        val entries = songs.mapIndexed { i, s -> HistoryViewModel.HistoryEntry("p$i", PlayHistory(s, java.time.Instant.EPOCH, 150000L), "14:" + (50 - i)) }
        val counts = listOf(4, 9, 12, 8, 3, 5, entries.size)
        val week = listOf("Jeudi", "Vendredi", "Samedi", "Dimanche", "Lundi", "Mardi", "Mercredi")
        val days = week.mapIndexed { i, label ->
            HistoryViewModel.HistoryDay("day-$i", label, entries.take(counts[i]).map { it.copy(key = "$i-${it.key}") })
        }.asReversed()
        val total = counts.sum()
        HistoryScreen(HistoryState(
            days = days, totalCount = total, filteredCount = total,
            distinctSongs = songs.distinctBy { it.id }.size, listenedMs = total * 150_000L,
            lastSevenDays = week.mapIndexed { i, label -> HistoryViewModel.DayCount(label.take(3), label, counts[i]) },
        ), HistoryActions())
    }

    @Test fun audit_recap() = audit("recap", true) {
        val recap = Recap(RecapPeriod.MONTH, 184, 35340000L, 72, listOf(RecapRank(songs.first(), 9, 2150000L)), emptyList(), null, null, 16, 20)
        RecapScreen(RecapState(recap), RecapActions())
    }

    @Test fun audit_alarms() = audit("alarms", false) {
        AlarmsScreen(AlarmsState(), AlarmsActions())
    }

    @Test fun audit_drive() = audit("drive", true) {
        DriveModeContent(DriveState(songs.first(), isPlaying = true, upNext = songs.withIndex().drop(1)), DriveActions())
    }

    @Test fun audit_natural() = audit("natural", true) {
        NaturalPlaylistScreen(NaturalPlaylistState(), NaturalActions())
    }

    @Test fun audit_party() = audit("party", true) {
        PartyScreen(PartyState(), PartyActions())
    }

    @Test fun audit_rules() = audit("rules", true) {
        val recent = SmartRule(RuleField.YEAR, RuleOperator.GREATER_THAN, "2020")
        RulePlaylistEditorScreen(
            RulePlaylistEditorState(loading = false, name = "Depuis 2021", rules = listOf(recent), matchCount = 8),
            false,
            RuleEditorActions(),
        )
    }

    @Test fun audit_run() = audit("run", true) {
        RunContent(RunScreenState(RunState(active = true, cadence = 154f, stable = true, currentBpm = 152f), currentTitle = songs.first().title, currentArtist = songs.first().artist), RunActions())
    }

    @Test fun audit_advanced() = audit("advanced", false) {
        val artist = songs.first().artist
        AdvancedSearchScreen(
            AdvancedSearchState(query = artist, songs = songs.filter { it.artist == artist }),
            AdvancedSearchActions(),
        )
    }

    @Test fun audit_about() = audit("about", true) {
        AboutScreen(AboutState(BuildConfig.VERSION_NAME.removeSuffix("-debug"), BuildConfig.UPDATE_REPO, false, 0L, 0), AboutActions())
    }

    @Test fun audit_backup() = audit("backup", false) {
        BackupScreen(BackupScreenState(), BackupActions())
    }

    @Test fun audit_duplicates() = audit("duplicates", true) {
        DuplicatesScreen(DuplicatesUiState(), DuplicatesActions())
    }

    @Test fun audit_repair() = audit("repair", true) {
        RepairScreen(WorkshopUiState(), EnrichProgress(), RepairActions())
    }

    @Test fun audit_tags() = audit("tags", true) {
        TagEditorScreen(TagEditorUiState(loading = false, song = songs.first()), 4, TagEditorActions())
    }

    @Test fun audit_folders() = audit("folders", true) {
        LibraryScreen(LibraryState(chip = LibraryChip.FOLDERS, folders = FolderNode("/", "Musique", songs, emptyList())), LibraryActions())
    }

    @Test fun audit_books() = audit("books", true) {
        val files = songs.take(3)
        val progress = fr.synxio.player.data.model.BookProgress.live(files, files[1].id, 68000L)
        val books = listOf(
            LibraryBook("/livre", "Sous les étoiles", files, 615000L, progress),
            LibraryBook("/mer", "La traversée", songs.drop(3), 8700000L),
            LibraryBook("/iles", "Carnets des îles", songs.drop(2), 5800000L, progress?.copy(finished = true)),
        )
        LibraryScreen(LibraryState(chip = LibraryChip.AUDIOBOOKS, hasAudiobookFolders = true, books = books), LibraryActions())
    }

    @Test fun audit_quick_player() = audit("quick-player", true) {
        PlayerScreen(PlayerState(song = songs.first()), PlayerActions(onQuickAdd = {}))
    }

    @Test fun audit_radios() = audit("radios", true) {
        val stations = listOf("Radio Azur", "Météore", "Onde Libre").map { RadioStation(it, it, "", "", "", "", "jazz", "France", "fr", 0, "MP3", 128, 0) }
        LibraryScreen(LibraryState(chip = LibraryChip.RADIOS), LibraryActions()) { RadiosPage(RadiosState(stations = stations), RadiosActions()) }
    }

    @Test fun audit_empty() = audit("empty", false) {
        HomeScreen(HomeState(isEmpty = true), HomeActions())
    }

    @Test fun audit_loading() = audit("loading", true) {
        HomeScreen(HomeState(isLoading = true), HomeActions())
    }

    @Test fun audit_error() = audit("error", true) {
        fr.synxio.player.ui.design.ErrorState("La bibliothèque est indisponible.", {})
    }

    @Test fun audit_components() = audit("components", true) {
        androidx.compose.foundation.layout.Column(Modifier.padding(20.dp)) {
            fr.synxio.design.FoldSurface(CalmTheme.colors.surfaceRaised) {
                androidx.compose.foundation.layout.Column {
                    fr.synxio.player.ui.design.SectionHeader("Collection")
                    fr.synxio.player.ui.design.TrackRow(title = songs.first().title, subtitle = songs.first().artist, artworkModel = songs.first().artworkUri, onClick = {})
                    fr.synxio.player.ui.design.SwitchRow("Mode silencieux", true, {})
                    fr.synxio.player.ui.design.SliderRow("Intensité", 0.6f, {}, "60 %")
                    fr.synxio.player.ui.design.PrimaryButton("Continuer", {})
                }
            }
            fr.synxio.player.ui.design.CalmSnackbar("Sélection enregistrée", "Annuler", {})
        }
    }

    @Config(qualifiers = "fr-w1220dp-h800dp-mdpi")
    @Test fun audit_tablet() = audit("tablet", true) {
        androidx.compose.runtime.CompositionLocalProvider(fr.synxio.player.ui.layout.LocalSynxioLayout provides fr.synxio.player.ui.layout.WindowLayoutPolicy(1220, 800)) {
            WithShell(TopLevel.HOME) { HomeScreen(homeState(), HomeActions(), Modifier.padding(it)) }
        }
    }

    @Config(qualifiers = "fr-w1220dp-h800dp-mdpi")
    @Test fun audit_split() = audit("split", true) {
        PlayerScreen(PlayerState(song = songs.first(), isPlaying = true, queue = songs, queueIndex = 0, hasNext = true, wide = true, panel = PlayerPanel.QUEUE), PlayerActions())
    }

    @Config(qualifiers = "fr-w320dp-h568dp-xhdpi")
    @Test fun audit_compact() = audit("compact", true) {
        WithShell(TopLevel.LIBRARY) {
            LibraryScreen(LibraryState(chip = LibraryChip.ALBUMS, albums = albums, songs = songs),
                LibraryActions(), Modifier.padding(it))
        }
    }

    @Test fun audit_collection() = audit("collection", true) {
        HomeScreen(homeState().copy(homeLayout = "PLAYLISTS,ARTISTS,ALBUMS"), HomeActions())
    }

    @Test fun audit_large() = audit("large", true) {
        HomeScreen(homeState(), HomeActions())
    }

    @Test fun audit_settings_appearance() = audit("settings-appearance", true) {
        AppearanceSettingsScreen(AppearanceSettingsState(Settings()), object : AppearanceSettingsActions {})
    }

    @Test fun audit_settings_library() = audit("settings-library", false) {
        LibrarySettingsScreen(LibrarySettingsState(Settings()), object : LibrarySettingsActions {})
    }

    @Test fun audit_settings_playback() = audit("settings-playback", true) {
        PlaybackSettingsScreen(PlaybackSettingsState(Settings(), hasTraits = true), object : PlaybackSettingsActions {})
    }

    @Test fun audit_settings_privacy() = audit("settings-privacy", true) {
        PrivacySettingsScreen(PrivacySettingsState(BuildConfig.VERSION_NAME.removeSuffix("-debug"), BuildConfig.VERSION_CODE), object : PrivacySettingsActions {})
    }

    @Test fun audit_settings_connections() = audit("settings-connections", true) {
        ConnectionsSettingsScreen(ConnectionsSettingsState(Settings()), object : ConnectionsSettingsActions {})
    }

    @Test fun audit_settings_lyrics() = audit("settings-lyrics", false) {
        LyricsSettingsScreen(LyricsSettingsState(Settings()), object : LyricsSettingsActions {})
    }

    @Test fun audit_settings_sound() = audit("settings-sound", true) {
        SoundSettingsScreen(SoundSettingsState(Settings()), object : SoundSettingsActions {})
    }

    private fun audit(base: String, dark: Boolean, tint: Color? = null, content: @Composable () -> Unit) {
        assumeTrue("Audit en français seulement", lang == "fr")
        shoot(base, dark, tint, coverArt, if (System.getenv("SYNXIO_GALLERY") != null) outDir else File("build/design-audit"), content)
    }

    private fun homeShot(dark: Boolean) = shoot("home", dark, art = coverArt) {
        WithShell(TopLevel.HOME) { HomeScreen(homeState(), HomeActions(), Modifier.padding(it)) }
    }

    /** Couleurs de la pochette en cours (celle de « Les Nuits Claires ») : elles éclairent l'aurore. */
    private val coverArt = ArtworkColors(seed = Color(0xFF22D3EE), dominant = Color(0xFF7068CD))

    /** La coquille de l'app : barre de navigation et mini-lecteur, comme sur le téléphone. */
    @Composable
    private fun WithShell(tab: TopLevel, content: @Composable (PaddingValues) -> Unit) {
        AppShell(
            selected = tab,
            onSelect = {},
            bottomAccessory = {
                MiniPlayer(
                    state = PlayerUiState(currentSong = songs[0], isPlaying = true, hasNext = true),
                    position = MutableStateFlow(PlayerPosition(positionMs = 72_000, durationMs = 225_000)),
                    onExpand = {}, onPlayPause = {}, onNext = {},
                )
            },
            content = content,
        )
    }

    private fun playerShot(dark: Boolean) = shoot("player", dark, tint = Color(0xFF22D3EE), art = coverArt) {
        PlayerScreen(
            state = PlayerState(
                song = songs[0], isPlaying = true, isFavorite = true, hasNext = true,
                queue = songs, queueIndex = 0, tint = Color(0xFF22D3EE),
            ),
            actions = PlayerActions(),
            position = { PlayerPosition(positionMs = 72_000, bufferedMs = 130_000, durationMs = 225_000) },
        )
    }

    private fun libraryShot(dark: Boolean) = shoot("library", dark, art = coverArt) {
        WithShell(TopLevel.LIBRARY) {
            LibraryScreen(
                LibraryState(chip = LibraryChip.ALBUMS, grid = true, albums = albums, songs = songs, favoriteIds = setOf(1L, 3L)),
                LibraryActions(),
                Modifier.padding(it),
            )
        }
    }

    private fun homeState() = HomeState(
        albums = albums,
        artists = albums.mapIndexed { i, a -> Artist(i.toLong(), a.artist, listOf(a)) },
        playlists = listOf(Playlist(1, "Dimanche lent", 0, 0, songs.take(6)),
            Playlist(2, "Route de nuit", 0, 0, songs.drop(4)), Playlist(3, "Café", 0, 0, songs.drop(8))),
        greetingRes = R.string.home_greeting_evening,
        resume = songs[0],
        currentSongId = songs[0].id,
        isPlaying = true,
        flow = DailyMix("flow", DailyMixKind.FLOW, songs.take(8), bpmStart = 92, bpmPeak = 128, bpmEnd = 96),
        mixes = listOf(
            DailyMix("daily", DailyMixKind.DAILY, songs.shuffled(java.util.Random(3)).take(10)),
            DailyMix("a1", DailyMixKind.ARTIST, songs.filter { it.artist == "Atelier Pâle" }, artist = "Atelier Pâle"),
            DailyMix("disc", DailyMixKind.DISCOVERY, songs.drop(6)),
        ),
        recentlyAdded = songs.reversed().take(8),
        recentlyPlayed = songs.drop(1).take(8),
    )

    private fun shoot(
        base: String,
        dark: Boolean,
        tint: Color? = null,
        art: ArtworkColors = ArtworkColors(),
        dir: File = outDir,
        content: @Composable () -> Unit,
    ) {
        assumeTrue("Générateur de captures : -Psynxio.screenshots=true", System.getProperty("synxio.screenshots") == "true")
        dir.mkdirs()
        val context = RuntimeEnvironment.getApplication()
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(context)
                .allowHardware(false)
                .components { add(PlainBitmapDecoder.Factory()) }
                .eventListener(object : EventListener() {
                    override fun onError(request: ImageRequest, result: ErrorResult) {
                        System.err.println("COIL ERROR " + request.data + " : " + result.throwable)
                    }
                })
                .build(),
        )
        val name = base + "-" + if (dark) "dark" else "light"
        rule.setContent {
            SynxioCalmTheme(
                themeMode = if (dark) CalmThemeMode.DARK else CalmThemeMode.LIGHT,
                artworkColors = art,
                reduceAnimations = true,
                textScale = if (base == "large") 1.8f else 1f,
            ) {
                Box(Modifier.fillMaxSize().background(playerBackground(CalmTheme.colors.background, tint, CalmTheme.colors.isDark)).padding(top = 28.dp)) { content() }
            }
        }
        // Coil décode hors du fil principal : on laisse les pochettes arriver avant la capture.
        repeat(10) {
            rule.waitForIdle()
            Thread.sleep(120)
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        FileOutputStream(File(dir, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

@Config(qualifiers = "fr-w411dp-h891dp-xhdpi")
class ShowcaseScreenshotsFrTest : ShowcaseScreenshotsBase("fr")

@Config(qualifiers = "en-w411dp-h891dp-xhdpi")
class ShowcaseScreenshotsEnTest : ShowcaseScreenshotsBase("en")

/**
 * Décodeur de test : BitmapFactory direct. Le décodeur par défaut de Coil passe par ImageDecoder,
 * que Robolectric ne sait pas lire depuis un fichier sous Windows.
 */
private class PlainBitmapDecoder(private val source: ImageSource) : Decoder {
    override suspend fun decode(): DecodeResult? {
        val bitmap = source.source().inputStream().use { BitmapFactory.decodeStream(it) } ?: return null
        return DecodeResult(bitmap.asImage(), false)
    }

    class Factory : Decoder.Factory {
        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder =
            PlainBitmapDecoder(result.source)
    }
}
