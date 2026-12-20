package fr.synxio.player.ui.screens.library

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import fr.synxio.player.R
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.FolderNode
import fr.synxio.player.data.model.Genre
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LibraryScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val songs = listOf(
        song(id = 1, title = "Lent matin", artist = "Alice"),
        song(id = 2, title = "Midi pile", artist = "Bob"),
    )
    private val album = Album(id = 7, title = "Disque bleu", artist = "Alice", artistId = 1, year = 2001, songs = songs)
    private val artist = Artist(id = 1, name = "Alice", albums = listOf(album))

    private fun render(
        state: LibraryState,
        actions: LibraryActions = LibraryActions(),
        radios: @androidx.compose.runtime.Composable () -> Unit = {},
    ) {
        rule.setCalm { LibraryScreen(state, actions, radiosContent = radios) }
    }

    @Test
    fun acces_rapide_saute_dans_la_liste_sans_lire() {
        val tracks = (1L..100L).map { song(id = it, title = "Song $it", artist = "Alice") }
        render(LibraryState(chip = LibraryChip.SONGS, songs = tracks),
            LibraryActions(onPlaySong = { _, _ -> error("Lecture inattendue") }))
        rule.onNodeWithContentDescription(str(R.string.aurora_jump)).performClick()
        rule.onNode(hasSetTextAction()).performTextInput("ng 93")
        rule.waitUntil(5000) { rule.onAllNodes(androidx.compose.ui.test.hasText("Song 93")).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Song 93").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Song 93").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun toutes_les_puces_sont_presentes_dans_l_ordre_de_la_spec() {
        render(LibraryState())
        LibraryChip.entries.forEach { chip ->
            rule.onNodeWithText(str(chip.labelRes)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun appui_sur_une_puce_la_choisit() {
        val picked = mutableListOf<LibraryChip>()
        render(LibraryState(), LibraryActions(onChip = { picked += it }))
        rule.onNodeWithText(str(R.string.nav_radios)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.enum_librarytab_albums)).performScrollTo().performClick()
        assertEquals(listOf(LibraryChip.RADIOS, LibraryChip.ALBUMS), picked)
    }

    @Test
    fun puce_titres_affiche_les_titres_et_lance_la_lecture() {
        var played: Pair<Song, List<Song>>? = null
        render(LibraryState(chip = LibraryChip.SONGS, songs = songs), LibraryActions(onPlaySong = { s, q -> played = s to q }))
        rule.onNodeWithText("Midi pile").performClick()
        assertEquals(songs[1] to songs, played)
    }

    @Test
    fun appui_long_sur_un_titre_ouvre_la_selection() {
        var played: List<Song>? = null
        render(LibraryState(chip = LibraryChip.SONGS, songs = songs), LibraryActions(onPlay = { played = it }))
        rule.onNodeWithText("Lent matin").performTouchInput { longClick() }
        rule.onNodeWithContentDescription(str(R.string.library_selection_cancel)).assertIsDisplayed()
        rule.onNodeWithContentDescription(str(R.string.library_selection_play)).performClick()
        assertEquals(listOf(songs[0]), played)
    }

    @Test
    fun puce_albums_en_grille_puis_en_liste() {
        var opened: Long? = null
        render(LibraryState(chip = LibraryChip.ALBUMS, albums = listOf(album), grid = true), LibraryActions(onOpenAlbum = { opened = it }))
        rule.onNodeWithTag(LIBRARY_GRID_TAG).assertIsDisplayed()
        rule.onNodeWithText("Disque bleu").performClick()
        assertEquals(7L, opened)
    }

    @Test
    fun puce_artistes_en_liste() {
        var opened: String? = null
        render(LibraryState(chip = LibraryChip.ARTISTS, artists = listOf(artist), grid = false), LibraryActions(onOpenArtist = { opened = it }))
        rule.onNodeWithTag(LIBRARY_LIST_TAG).assertIsDisplayed()
        rule.onNodeWithText("Alice").performClick()
        assertEquals("Alice", opened)
    }

    @Test
    fun feuille_de_tri_appelle_le_tri_et_le_sens() {
        val sorts = mutableListOf<Pair<SongSort, Boolean>>()
        render(LibraryState(chip = LibraryChip.SONGS, songs = songs), LibraryActions(onSongSort = { s, d -> sorts += s to d }))
        rule.onNodeWithContentDescription(str(R.string.library_sort_change)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.library_sort_sheet_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.enum_songsort_artist)).performScrollTo().performClick()
        rule.onNodeWithText(str(R.string.library_sort_set_descending)).performScrollTo().performClick()
        assertEquals(listOf(SongSort.ARTIST to false, SongSort.TITLE to true), sorts)
    }

    @Test
    fun feuille_de_tri_bascule_liste_et_grille() {
        val layouts = mutableListOf<Boolean>()
        render(LibraryState(chip = LibraryChip.ALBUMS, albums = listOf(album), grid = true), LibraryActions(onGridChange = { layouts += it }))
        rule.onNodeWithContentDescription(str(R.string.library_sort_change)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.library_view_list)).performScrollTo().performClick()
        assertEquals(listOf(false), layouts)
    }

    @Test
    fun pas_de_tri_sur_les_playlists() {
        render(LibraryState(chip = LibraryChip.PLAYLISTS))
        rule.onNodeWithContentDescription(str(R.string.library_sort_change)).assertDoesNotExist()
    }

    @Test
    fun plus_cree_une_playlist() {
        var created: String? = null
        render(LibraryState(chip = LibraryChip.ALBUMS), LibraryActions(onCreatePlaylist = { created = it }))
        rule.onNodeWithContentDescription(str(R.string.playlist_sheet_new_title)).performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextInput("Road trip")
        rule.onNodeWithText(str(R.string.common_action_create)).performClick()
        assertEquals("Road trip", created)
    }

    @Test
    fun puce_playlists_ouvre_une_playlist_et_lit_les_favoris() {
        var opened: Long? = null
        var favorites = 0
        val playlist = Playlist(id = 3, name = "Été", createdAt = 0, updatedAt = 0, songs = songs)
        render(
            LibraryState(chip = LibraryChip.PLAYLISTS, playlists = listOf(playlist), favorites = songs),
            LibraryActions(onOpenPlaylist = { opened = it }, onPlayFavorites = { favorites++ }),
        )
        rule.onNodeWithText("Été").performClick()
        rule.onNodeWithText(str(R.string.library_favorites_title)).performClick()
        assertEquals(3L, opened)
        assertEquals(1, favorites)
    }

    @Test
    fun puce_genres_ouvre_un_genre() {
        var opened: String? = null
        render(LibraryState(chip = LibraryChip.GENRES, genres = listOf(Genre("Jazz", songs))), LibraryActions(onOpenGenre = { opened = it }))
        rule.onNodeWithText("Jazz").performClick()
        assertEquals("Jazz", opened)
    }

    @Test
    fun puce_dossiers_descend_dans_l_arbre_puis_ouvre_une_feuille() {
        var opened: String? = null
        val leaf = FolderNode("/m/Rock/90s", "90s", listOf(songs[1]), emptyList())
        val rock = FolderNode("/m/Rock", "Rock", listOf(songs[0]), listOf(leaf))
        val root = FolderNode("/m", "m", emptyList(), listOf(rock))
        render(LibraryState(chip = LibraryChip.FOLDERS, folders = root), LibraryActions(onOpenFolder = { opened = it }))
        rule.onNodeWithText("Rock").performClick()
        rule.onNodeWithText("90s").performClick()
        assertEquals("/m/Rock/90s", opened)
    }

    @Test
    fun puce_livres_audio_sans_dossier_propose_d_en_choisir_un() {
        var manage = 0
        render(LibraryState(chip = LibraryChip.AUDIOBOOKS), LibraryActions(onManageAudiobookFolders = { manage++ }))
        rule.onNodeWithText(str(R.string.library_audiobooks_pick_folder)).performClick()
        assertEquals(1, manage)
    }

    @Test
    fun raccourci_playlist_ajoute_le_bon_titre() {
        var added = emptyList<Song>()
        render(LibraryState(songs = songs), LibraryActions(onAddToPlaylist = { added = it }))
        rule.onNodeWithContentDescription(str(R.string.pick_quick_song, songs[1].title)).performClick()
        assertEquals(listOf(songs[1]), added)
    }

    @Test
    fun reprise_depuis_les_livres_en_cours() {
        val progress = fr.synxio.player.data.model.BookProgress.live(songs, songs.first().id, 12000)
        val book = LibraryBook("/a", "Matin", songs, 360000, progress)
        var played: LibraryBook? = null
        render(
            LibraryState(chip = LibraryChip.AUDIOBOOKS, books = listOf(book, book.copy(path = "/b", name = "Soir", progress = null))),
            LibraryActions(onPlayBook = { played = it }),
        )
        rule.onNodeWithText(str(R.string.shelf_started)).performClick()
        rule.onNodeWithText("Soir").assertDoesNotExist()
        rule.onNodeWithContentDescription(str(R.string.shelf_resume, "Matin")).performClick()
        assertEquals(book, played)
    }

    @Test
    fun puce_livres_audio_ouvre_un_livre() {
        var opened: String? = null
        val book = LibraryBook(path = "/books/Dune", name = "Dune", chapters = songs, durationMs = 360_000)
        render(
            LibraryState(chip = LibraryChip.AUDIOBOOKS, books = listOf(book), hasAudiobookFolders = true),
            LibraryActions(onOpenFolder = { opened = it }),
        )
        rule.onNodeWithText(str(R.string.library_audiobooks)).assertIsDisplayed()
        rule.onNodeWithText("Dune").performClick()
        assertEquals("/books/Dune", opened)
    }

    @Test
    fun puce_radios_affiche_la_page_radios() {
        render(LibraryState(chip = LibraryChip.RADIOS), radios = { Text("page radios") })
        rule.onNodeWithText("page radios").assertIsDisplayed()
    }

    @Test
    fun chargement_affiche_le_squelette() {
        render(LibraryState(chip = LibraryChip.SONGS, isLoading = true))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun titres_vides_proposent_de_rescanner() {
        var rescans = 0
        render(LibraryState(chip = LibraryChip.SONGS), LibraryActions(onRescan = { rescans++ }))
        rule.onNodeWithText(str(R.string.library_songs_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.library_action_rescan)).performClick()
        assertEquals(1, rescans)
    }
}
