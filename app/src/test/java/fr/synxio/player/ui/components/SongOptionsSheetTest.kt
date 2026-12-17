package fr.synxio.player.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import fr.synxio.player.R
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.song
import fr.synxio.player.ui.design.assertDoesNotExistCompat
import fr.synxio.player.ui.design.setCalm
import fr.synxio.player.ui.design.str
import fr.synxio.player.ui.viewmodel.SongInsights
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SongOptionsSheetTest {
    @get:Rule
    val rule = createComposeRule()

    private val track = song(id = 3, title = "Nuit claire", artist = "Alice", album = "Disque bleu")

    private fun actions(calls: MutableList<String>, removable: Boolean = false) = SongActions(
        onPlayNext = { calls += "next" },
        onAddToQueue = { calls += "queue" },
        onToggleFavorite = { calls += "fav" },
        onAddToPlaylist = { calls += "playlist" },
        onOpenAlbum = { calls += "album" },
        onRemoveFromPlaylist = if (removable) ({ calls += "remove" }) else null,
        onDelete = { calls += "delete" },
    )

    @Test
    fun affiche_le_titre_et_relaie_lire_ensuite_puis_ferme() {
        val calls = mutableListOf<String>()
        rule.setCalm { SongOptionsSheet(track, isFavorite = false, actions = actions(calls), onDismiss = { calls += "dismiss" }) }
        rule.waitForIdle()
        rule.onNodeWithText("Nuit claire").assertIsDisplayed()
        rule.onNodeWithText(str(R.string.song_sheet_play_next)).performClick()
        assertEquals(listOf("next", "dismiss"), calls)
    }

    @Test
    fun favori_change_de_libelle_selon_l_etat() {
        rule.setCalm { SongOptionsSheet(track, isFavorite = true, actions = actions(mutableListOf()), onDismiss = {}) }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.song_sheet_remove_favorite)).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(str(R.string.song_sheet_add_favorite)).assertDoesNotExistCompat()
    }

    @Test
    fun retirer_de_la_playlist_n_apparait_que_si_l_ecran_le_propose() {
        rule.setCalm { SongOptionsSheet(track, isFavorite = false, actions = actions(mutableListOf()), onDismiss = {}) }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.song_sheet_remove_from_playlist)).assertDoesNotExistCompat()
    }

    @Test
    fun retirer_de_la_playlist_relaie_l_action() {
        val calls = mutableListOf<String>()
        rule.setCalm { SongOptionsSheet(track, false, actions(calls, removable = true), onDismiss = { calls += "dismiss" }) }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.song_sheet_remove_from_playlist)).performScrollTo().performClick()
        assertEquals(listOf("remove", "dismiss"), calls)
    }

    @Test
    fun supprimer_passe_par_la_corbeille_systeme_sur_android_11_et_plus() {
        val calls = mutableListOf<String>()
        rule.setCalm { SongOptionsSheet(track, false, actions(calls), onDismiss = { calls += "dismiss" }) }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.song_sheet_delete_from_device)).performScrollTo().performClick()
        assertEquals(listOf("delete", "dismiss"), calls)
    }

    @Test
    fun details_du_fichier_affichent_ecoutes_et_chemin() {
        val insights = SongInsights(playCount = 4, skipCount = 0, lastPlayedAt = 0L, completion = null, loudnessDbfs = null)
        rule.setCalm { SongDetailsSheet(track, insights, onDismiss = {}) }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.song_sheet_details_title)).assertIsDisplayed()
        rule.onNodeWithText(track.path).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun plusieurs_destinations_conservent_la_selection_pendant_la_recherche() {
        val lists = listOf(Playlist(1, "Route", 0, 0, emptyList()), Playlist(2, "Été", 0, 1, emptyList()))
        var picked = emptyList<Long>()
        rule.setCalm {
            AddToPlaylistSheet(lists, {}, {}, {}, listOf(track), { picked = it })
        }
        rule.onNodeWithText(str(R.string.pick_many)).performClick()
        rule.onNodeWithText("Route").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("ete")
        rule.onNodeWithText("Route").assertDoesNotExistCompat()
        rule.onNodeWithText("Été").performClick()
        rule.onNodeWithText(str(R.string.pick_done, 2)).performClick()
        assertEquals(listOf(1L, 2L), picked)
    }

    @Test
    fun ajouter_depuis_la_playlist_ignore_les_titres_presents_et_respecte_l_ordre() {
        val existing = song(id = 1, title = "Déjà là")
        val second = song(id = 2, title = "Soleil")
        val list = Playlist(1, "Route", 0, 0, listOf(existing))
        var picked = emptyList<Long>()
        rule.setCalm {
            TrackPicker(list, listOf(existing, second, track), {}) { picked = it.map { song -> song.id } }
        }
        rule.waitForIdle()
        rule.onNodeWithText(existing.title).assertDoesNotExistCompat()
        rule.onNodeWithText(track.title).performClick()
        rule.onNodeWithText(second.title).performClick()
        rule.onNodeWithText(str(R.string.pick_done, 2)).performClick()
        assertEquals(listOf(track.id, second.id), picked)
    }

    @Test
    fun ajout_a_une_playlist_existante_puis_creation() {
        val picked = mutableListOf<String>()
        val playlists = listOf(Playlist(id = 1, name = "Route", createdAt = 0, updatedAt = 0, songs = listOf(track)))
        rule.setCalm {
            AddToPlaylistSheet(
                playlists = playlists,
                onSelect = { picked += "select:${it.name}" },
                onCreate = { picked += "create:$it" },
                onDismiss = { picked += "dismiss" },
            )
        }
        rule.waitForIdle()
        rule.onNodeWithText("Route").performClick()
        assertEquals(listOf("select:Route", "dismiss"), picked)
    }

    @Test
    fun creation_d_une_playlist_depuis_le_selecteur() {
        val picked = mutableListOf<String>()
        rule.setCalm {
            AddToPlaylistSheet(playlists = emptyList(), onSelect = {}, onCreate = { picked += it }, onDismiss = {})
        }
        rule.waitForIdle()
        rule.onNodeWithText(str(R.string.playlist_sheet_new_ellipsis)).performClick()
        rule.waitForIdle()
        rule.onNode(hasSetTextAction()).performTextClearance()
        rule.onNode(hasSetTextAction()).performTextInput("Soirée")
        rule.onNodeWithText(str(R.string.common_action_create)).performClick()
        assertEquals(listOf("Soirée"), picked)
    }
}
