package fr.synxio.player.ui.screens.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.hasText
import fr.synxio.player.R
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.Song
import fr.synxio.player.song
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Écran haut : l'en-tête (pochette de 240 dp) et les premières lignes tiennent sans défiler.
@Config(qualifiers = "w400dp-h1000dp")
@RunWith(RobolectricTestRunner::class)
class DetailScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val songs = listOf(
        song(id = 1, title = "Aube", artist = "Alice", track = 1),
        song(id = 2, title = "Zénith", artist = "Alice", track = 2),
    )
    private val loaded = DetailState(title = "Disque bleu", subtitle = "Alice", meta = "2001 · 2 titres", songs = songs)

    private fun render(state: DetailState, actions: DetailActions = DetailActions()) {
        rule.setCalm { DetailScreen(state, actions) }
    }

    @Test
    fun etat_charge_affiche_en_tete_meta_et_titres() {
        render(loaded)
        rule.onNodeWithText("Disque bleu").assertIsDisplayed()
        rule.onNodeWithText("2001 · 2 titres").assertIsDisplayed()
        rule.onNodeWithText("Aube").assertIsDisplayed()
        rule.onNodeWithText("Zénith").assertIsDisplayed()
        // Le grand titre de l'en-tête suffit : la barre ne le répète pas au repos.
        rule.onAllNodesWithText("Disque bleu").assertCountEquals(1)
    }

    @Test
    fun lecture_aleatoire_et_titre_relaient_les_gestes() {
        val calls = mutableListOf<String>()
        var played: Pair<Song, List<Song>>? = null
        render(
            loaded,
            DetailActions(
                onPlay = { calls += "play" },
                onShuffle = { calls += "shuffle" },
                onPlaySong = { s, q -> played = s to q },
            ),
        )
        rule.onNodeWithText(str(R.string.design_play)).performClick()
        rule.onNodeWithText(str(R.string.design_shuffle)).performClick()
        rule.onNodeWithText("Zénith").performClick()
        assertEquals(listOf("play", "shuffle"), calls)
        assertEquals(songs[1] to songs, played)
    }

    @Test
    fun appui_long_et_bouton_options_ouvrent_le_menu_du_titre() {
        val menus = mutableListOf<Long>()
        render(loaded, DetailActions(onSongMenu = { menus += it.id }))
        rule.onNodeWithText("Aube").performTouchInput { longClick() }
        rule.onNodeWithContentDescription(str(R.string.lists_options_for, "Zénith")).performClick()
        assertEquals(listOf(1L, 2L), menus)
    }

    @Test
    fun plus_ouvre_les_options_de_l_ecran_et_relaie_le_choix() {
        val calls = mutableListOf<String>()
        render(
            loaded,
            DetailActions(
                options = listOf(
                    DetailOption(Icons.Rounded.Edit, "Renommer") { calls += "rename" },
                    DetailOption(Icons.Rounded.Delete, "Supprimer", destructive = true, enabled = false) { calls += "delete" },
                ),
            ),
        )
        rule.onNodeWithContentDescription(str(R.string.design_more)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Supprimer").assertIsNotEnabled()
        rule.onNodeWithText("Renommer").performClick()
        assertEquals(listOf("rename"), calls)
    }

    @Test
    fun sous_titre_touchable_ouvre_l_artiste() {
        var opened = 0
        render(loaded.copy(subtitleClickLabel = "Voir l'artiste"), DetailActions(onSubtitleClick = { opened++ }))
        rule.onNodeWithText("Alice").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun numeros_de_piste_a_la_place_des_pochettes() {
        // Sans numéro dans les tags (0), la ligne prend son rang plutôt qu'un « 0 ».
        render(loaded.copy(songs = songs + song(id = 3, title = "Sans numéro", track = 0), showTrackNumbers = true))
        rule.onNodeWithText("1").assertIsDisplayed()
        rule.onNodeWithText("2").assertIsDisplayed()
        rule.onNodeWithText("3").assertIsDisplayed()
        rule.onNodeWithText("0").assertDoesNotExist()
    }

    @Test
    fun un_titre_de_la_liste_principale_lance_la_file_complete_une_apparition_les_apparitions() {
        val all = songs + song(id = 5, title = "Ancien", artist = "Alice")
        val duo = song(id = 9, title = "Duo", artist = "Bob")
        val played = mutableListOf<List<Song>>()
        render(
            DetailState(title = "Alice", songs = songs.take(1), queue = all, featured = listOf(duo), featuredTitle = "Apparaît sur"),
            DetailActions(onPlaySong = { _, q -> played += q }),
        )
        rule.onNodeWithText("Aube").performClick()
        rule.onNodeWithTag(DETAIL_LIST_TAG).performScrollToNode(hasText("Duo"))
        rule.onNodeWithText("Duo").performClick()
        assertEquals(listOf(all, listOf(duo)), played)
    }

    @Test
    fun rien_a_jouer_grise_lecture_et_aleatoire() {
        render(loaded.copy(songs = emptyList()))
        rule.onNodeWithText(str(R.string.design_play)).assertIsNotEnabled()
        rule.onNodeWithText(str(R.string.design_shuffle)).assertIsNotEnabled()
    }

    @Test
    fun file_sans_titre_affiche_garde_lecture_active() {
        render(loaded.copy(songs = emptyList(), queue = songs))
        rule.onNodeWithText(str(R.string.design_play)).assertIsEnabled()
        rule.onNodeWithText(str(R.string.design_shuffle)).assertIsEnabled()
    }

    @Test
    fun liste_vide_affiche_l_etat_vide_avec_retour() {
        var back = 0
        render(loaded.copy(songs = emptyList()), DetailActions(onBack = { back++ }))
        rule.onNodeWithTag(DETAIL_LIST_TAG).performScrollToNode(hasText(str(R.string.library_detail_empty_title)))
        rule.onNodeWithText(str(R.string.library_detail_empty_title)).assertIsDisplayed()
        rule.onNodeWithText(str(R.string.library_action_back)).performClick()
        assertEquals(1, back)
    }

    @Test
    fun introuvable_affiche_le_message_et_permet_de_revenir() {
        var back = 0
        render(
            DetailState(status = DetailStatus.MISSING, title = "Album", missingTitle = "Album introuvable", missingMessage = "Il a peut-être été supprimé."),
            DetailActions(onBack = { back++ }),
        )
        rule.onNodeWithText("Album introuvable").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.library_action_back)).performClick()
        rule.onNodeWithContentDescription(str(R.string.design_back)).performClick()
        assertEquals(2, back)
    }

    @Test
    fun chargement_affiche_le_squelette() {
        render(DetailState(status = DetailStatus.LOADING))
        rule.onNodeWithContentDescription(str(R.string.design_loading)).assertIsDisplayed()
    }

    @Test
    fun artiste_sections_recents_albums_et_apparitions() {
        val album = Album(id = 7, title = "Disque vert", artist = "Alice", artistId = 1, year = 2004, songs = songs)
        var openedAlbum: Long? = null
        render(
            DetailState(
                title = "Alice",
                songs = songs.take(1),
                songsTitle = "Récemment ajoutés",
                albums = listOf(album),
                albumsTitle = "Albums",
                featured = listOf(song(id = 9, title = "Duo", artist = "Bob")),
                featuredTitle = "Apparaît sur",
            ),
            DetailActions(onOpenAlbum = { openedAlbum = it }),
        )
        rule.onNodeWithText("Récemment ajoutés").assertIsDisplayed()
        rule.onNodeWithTag(DETAIL_LIST_TAG).performScrollToNode(hasText("Disque vert"))
        rule.onNodeWithText("Disque vert").performClick()
        assertEquals(7L, openedAlbum)
        rule.onNodeWithTag(DETAIL_LIST_TAG).performScrollToNode(hasText("Duo"))
        rule.onNodeWithText("Apparaît sur").assertIsDisplayed()
    }

    @Test
    fun un_titre_present_deux_fois_ne_fait_pas_planter_la_liste() {
        render(loaded.copy(songs = songs + songs.first()))
        rule.onAllNodesWithText("Aube").assertCountEquals(2)
    }
}
