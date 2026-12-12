package fr.synxio.player.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * « Annuler » après un retrait ou un vidage de file remet les éléments du lecteur tels quels :
 * une webradio ou un fichier ouvert depuis une autre app (identifiant négatif, hors MediaStore)
 * garde son adresse, au lieu d'un `content://media/.../-123` illisible reconstruit depuis le morceau.
 */
@RunWith(RobolectricTestRunner::class)
class QueueUndoItemsTest {

    private val radio = RadioStation(
        stationUuid = "uuid-fip", name = "FIP", url = "https://icecast.example/fip.mp3",
        urlResolved = "https://icecast.example/fip-hifi.aac", homepage = "", favicon = "", tags = "jazz",
        country = "France", language = "fr", votes = 0, codec = "AAC", bitrate = 192, hls = 0,
    ).toMediaItem()

    private val external = MediaItem.Builder()
        .setMediaId("-4242")
        .setUri(Uri.parse("content://com.android.providers.downloads.documents/document/77"))
        .setMediaMetadata(MediaMetadata.Builder().setTitle("memo").build())
        .build()

    private val unknown = "Titre inconnu"

    private fun uris(items: List<MediaItem>) = items.map { it.localConfiguration?.uri?.toString() }

    @Test
    fun vider_puis_annuler_garde_l_adresse_de_la_radio_et_du_fichier_externe() {
        val library = song(id = 5).toMediaItem()
        val items = listOf(radio, library, external)
        val songs = items.map { it.toSynthesizedSong(unknown) }
        val snapshot = QueueSnapshot.of(songs, index = 0, positionMs = 12_000L, playing = true, items = items)!!

        val restored = snapshot.itemsToRestore(addedSince = emptyList())

        assertEquals(uris(items), uris(restored))
        assertEquals(items.map { it.mediaId }, restored.map { it.mediaId })
    }

    @Test
    fun retirer_puis_annuler_garde_l_adresse_de_la_radio() {
        val queue = listOf(song(id = 1).toMediaItem(), radio, song(id = 2).toMediaItem())
        val removal = QueueRemoval.of(queue.map { it.toSynthesizedSong(unknown) }, index = 1, item = radio)!!

        assertEquals("https://icecast.example/fip-hifi.aac", removal.itemToRestore().localConfiguration?.uri?.toString())
    }

    @Test
    fun annuler_ne_jette_pas_ce_qui_a_ete_ajoute_apres_le_vidage() {
        val before = listOf(song(id = 1).toMediaItem(), song(id = 2).toMediaItem())
        val snapshot = QueueSnapshot.of(before.map { it.toSynthesizedSong(unknown) }, 1, 0L, false, items = before)!!
        val addedLater = listOf(radio)

        val restored = snapshot.itemsToRestore(addedSince = addedLater)

        // La file d'avant revient en tête (l'index et la position restent valables), l'ajout suit.
        assertEquals(listOf("1", "2", radio.mediaId), restored.map { it.mediaId })
        assertEquals(uris(before + addedLater), uris(restored))
    }

    @Test
    fun sans_elements_memorises_la_file_est_reconstruite_depuis_les_morceaux() {
        val snapshot = QueueSnapshot.of(listOf(song(id = 3)), 0, 0L, false)!!
        assertEquals(listOf("3"), snapshot.itemsToRestore(emptyList()).map { it.mediaId })
        val removal = QueueRemoval.of(listOf(song(id = 3)), 0)!!
        assertEquals(song(id = 3).uri, removal.itemToRestore().localConfiguration?.uri)
    }

    @Test
    fun sans_vidage_du_lecteur_pas_d_annulation() {
        // Lecteur déconnecté : la file est restée en place, la rétablir la doublerait.
        assertNull(QueueSnapshot.afterClear(listOf(song(id = 1)), 0, 0L, false, cleared = null))
    }

    @Test
    fun apres_vidage_l_annulation_remet_les_elements_retires() {
        val cleared = listOf(radio, song(id = 2).toMediaItem())
        val songs = cleared.map { it.toSynthesizedSong(unknown) }

        val snapshot = QueueSnapshot.afterClear(songs, 1, 5_000L, true, cleared = cleared)!!

        assertEquals(uris(cleared), uris(snapshot.itemsToRestore(emptyList())))
        assertEquals(1, snapshot.index)
    }
}
