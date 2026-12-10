package fr.synxio.player.data.listenbrainz

import fr.synxio.player.data.lastfm.PendingScrobble
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenBrainzPayloadTest {

    private fun entry(ts: Long, album: String = "Album", durationSec: Long = 200) =
        PendingScrobble(ts, "Artiste", "Titre $ts", album, durationSec)

    private fun parse(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    @Test
    fun `une seule ecoute part en single`() {
        val root = parse(ListenBrainzPayload.listens(listOf(entry(1_700_000_000))))
        assertEquals("single", root.text("listen_type"))
        val payload = root.getValue("payload").jsonArray
        assertEquals(1, payload.size)
        val listen = payload[0].jsonObject
        assertEquals(1_700_000_000L, listen.getValue("listened_at").jsonPrimitive.long)
        val meta = listen.getValue("track_metadata").jsonObject
        assertEquals("Artiste", meta.text("artist_name"))
        assertEquals("Titre 1700000000", meta.text("track_name"))
        assertEquals("Album", meta.text("release_name"))
        val info = meta.getValue("additional_info").jsonObject
        assertEquals(200_000L, info.getValue("duration_ms").jsonPrimitive.long)
        assertEquals("Synxio Player", info.text("media_player"))
        assertEquals("Synxio Player", info.text("submission_client"))
    }

    @Test
    fun `plusieurs ecoutes partent en import, dans l'ordre`() {
        val root = parse(ListenBrainzPayload.listens(listOf(entry(10), entry(20), entry(30))))
        assertEquals("import", root.text("listen_type"))
        val stamps = root.getValue("payload").jsonArray.map { it.jsonObject.getValue("listened_at").jsonPrimitive.long }
        assertEquals(listOf(10L, 20L, 30L), stamps)
    }

    @Test
    fun `album vide et duree inconnue sont omis`() {
        val root = parse(ListenBrainzPayload.listens(listOf(entry(10, album = " ", durationSec = 0))))
        val meta = root.getValue("payload").jsonArray[0].jsonObject.getValue("track_metadata").jsonObject
        assertFalse(meta.containsKey("release_name"))
        assertFalse(meta.getValue("additional_info").jsonObject.containsKey("duration_ms"))
    }

    @Test
    fun `en ecoute - pas de listened_at`() {
        val root = parse(ListenBrainzPayload.playingNow(entry(0)))
        assertEquals("playing_now", root.text("listen_type"))
        val payload = root.getValue("payload").jsonArray
        assertEquals(1, payload.size)
        assertFalse(payload[0].jsonObject.containsKey("listened_at"))
        assertTrue(payload[0].jsonObject.containsKey("track_metadata"))
    }

    @Test
    fun `guillemets, antislash et unicode restent du JSON valide`() {
        val tricky = PendingScrobble(5, "AC\\DC \"live\"", "Été\n« 自由 »", "", 31)
        val meta = parse(ListenBrainzPayload.listens(listOf(tricky)))
            .getValue("payload").jsonArray[0].jsonObject.getValue("track_metadata").jsonObject
        assertEquals("AC\\DC \"live\"", meta.text("artist_name"))
        assertEquals("Été\n« 自由 »", meta.text("track_name"))
    }

    @Test
    fun `reponse de validation du jeton`() {
        assertEquals("yannis", ListenBrainzPayload.validatedUser("""{"code":200,"message":"Token valid.","valid":true,"user_name":"yannis"}"""))
        assertEquals("", ListenBrainzPayload.validatedUser("""{"valid":true}"""))
        assertNull(ListenBrainzPayload.validatedUser("""{"code":200,"message":"Token invalid.","valid":false}"""))
        assertNull(ListenBrainzPayload.validatedUser("<html>502</html>"))
        assertNull(ListenBrainzPayload.validatedUser(""))
    }
}
