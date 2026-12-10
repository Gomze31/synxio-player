package fr.synxio.player.playback

import fr.synxio.player.playback.PartyJukebox.AddVerdict
import fr.synxio.player.playback.PartyJukebox.Move
import fr.synxio.player.playback.PartyJukebox.VoteVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyJukeboxTest {

    private var now = 1_000_000L
    private fun jukebox(maxGuests: Int = PartyJukebox.MAX_GUESTS) =
        PartyJukebox(clock = { now }, maxGuests = maxGuests)

    /** Applique les deplacements comme le lecteur : un par un, sur la liste deja modifiee. */
    private fun apply(queue: List<Long>, moves: List<Move>): List<Long> {
        val list = queue.toMutableList()
        moves.forEach { list.add(it.to, list.removeAt(it.from)) }
        return list
    }

    // --- Invites ---

    @Test
    fun `un identifiant non emis par le serveur est refuse`() {
        val j = jukebox()
        assertFalse(j.touch("forged"))
        assertEquals(AddVerdict.UNKNOWN_GUEST, j.checkAdd("forged", 1, emptyList()))
        assertEquals(VoteVerdict.UNKNOWN_GUEST, j.vote("forged", 1, listOf(1L)))
        assertFalse(j.allowSearch("forged"))
        assertFalse(j.register(""))
    }

    @Test
    fun `seuls les invites revenus avec leur cookie et vus recemment sont comptes`() {
        val j = jukebox()
        j.register("a"); j.register("b"); j.register("ghost")
        assertEquals(0, j.recentGuests())
        j.touch("a"); j.touch("b")
        assertEquals(2, j.recentGuests())
        now += PartyJukebox.RECENT_WINDOW_MS + 1
        j.touch("a")
        assertEquals(1, j.recentGuests())
    }

    @Test
    fun `table pleine - un invite sans activite cede sa place avant un votant`() {
        val j = jukebox(maxGuests = 2)
        j.register("voter"); j.vote("voter", 7, listOf(7L))
        now += 10
        j.register("idle")
        now += 10
        assertTrue(j.register("new"))
        assertTrue(j.touch("voter"))
        assertFalse(j.touch("idle"))
        assertEquals(1, j.votesFor(7))
    }

    @Test
    fun `evincer un invite retire ses votes`() {
        val j = jukebox(maxGuests = 1)
        j.register("a"); j.vote("a", 7, listOf(7L))
        assertTrue(j.register("b"))
        assertEquals(0, j.votesFor(7))
        assertFalse(j.isGuestTrack(7))
    }

    // --- Ajouts ---

    @Test
    fun `un ajout toutes les cinq secondes par invite`() {
        val j = jukebox()
        j.register("a"); j.register("b")
        assertEquals(AddVerdict.OK, j.checkAdd("a", 1, emptyList()))
        j.recordAdd("a", 1)
        assertEquals(AddVerdict.RATE_LIMITED, j.checkAdd("a", 2, listOf(1L)))
        // La limite est par invite, pas globale.
        assertEquals(AddVerdict.OK, j.checkAdd("b", 2, listOf(1L)))
        now += PartyJukebox.ADD_INTERVAL_MS
        assertEquals(AddVerdict.OK, j.checkAdd("a", 2, listOf(1L)))
    }

    @Test
    fun `verifier un ajout ne consomme pas la limite`() {
        val j = jukebox()
        j.register("a")
        repeat(3) { assertEquals(AddVerdict.OK, j.checkAdd("a", 1, emptyList())) }
    }

    @Test
    fun `cinq ajouts en attente au plus, liberes quand un titre est joue`() {
        val j = jukebox()
        j.register("a")
        val queue = ArrayList<Long>()
        for (id in 1L..5L) {
            assertEquals(AddVerdict.OK, j.checkAdd("a", id, queue))
            j.recordAdd("a", id); queue += id
            now += PartyJukebox.ADD_INTERVAL_MS
        }
        assertEquals(AddVerdict.TOO_MANY_PENDING, j.checkAdd("a", 6, queue))
        // Le premier titre passe en lecture : il n'est plus a venir.
        queue.removeAt(0)
        j.prune(queue)
        assertEquals(AddVerdict.OK, j.checkAdd("a", 6, queue))
    }

    @Test
    fun `un titre deja dans la file n'est pas ajoute deux fois`() {
        val j = jukebox()
        j.register("a")
        assertEquals(AddVerdict.ALREADY_QUEUED, j.checkAdd("a", 3, listOf(1L, 3L)))
    }

    // --- Votes ---

    @Test
    fun `une voix par invite et par titre`() {
        val j = jukebox()
        j.register("a"); j.register("b")
        val queue = listOf(1L, 2L)
        assertEquals(VoteVerdict.OK, j.vote("a", 2, queue))
        assertEquals(VoteVerdict.ALREADY_VOTED, j.vote("a", 2, queue))
        assertEquals(VoteVerdict.OK, j.vote("b", 2, queue))
        assertEquals(VoteVerdict.OK, j.vote("a", 1, queue))
        assertEquals(2, j.votesFor(2))
        assertEquals(1, j.votesFor(1))
    }

    @Test
    fun `on ne vote que pour un titre a venir`() {
        val j = jukebox()
        j.register("a")
        assertEquals(VoteVerdict.NOT_IN_QUEUE, j.vote("a", 9, listOf(1L, 2L)))
        assertEquals(0, j.votesFor(9))
    }

    @Test
    fun `la vue d'un titre depend de l'invite`() {
        val j = jukebox()
        j.register("a"); j.register("b")
        j.recordAdd("a", 5)
        j.vote("b", 5, listOf(5L))
        assertEquals(PartyJukebox.TrackView(votes = 1, voted = false, mine = true), j.view("a", 5))
        assertEquals(PartyJukebox.TrackView(votes = 1, voted = true, mine = false), j.view("b", 5))
        assertEquals(PartyJukebox.TrackView(votes = 1, voted = false, mine = false), j.view(null, 5))
    }

    @Test
    fun `les votes d'un titre joue sont oublies`() {
        val j = jukebox()
        j.register("a")
        j.vote("a", 1, listOf(1L, 2L))
        j.prune(listOf(2L))
        assertEquals(0, j.votesFor(1))
        // Le titre revient plus tard dans la file : on peut revoter.
        assertEquals(VoteVerdict.OK, j.vote("a", 1, listOf(2L, 1L)))
    }

    // --- Ordre ---

    @Test
    fun `sans vote la file ne bouge pas`() {
        val j = jukebox()
        assertTrue(j.plan(listOf(1L, 2L, 3L)).isEmpty())
        assertTrue(j.plan(emptyList()).isEmpty())
    }

    @Test
    fun `un titre vote passe devant les titres moins votes`() {
        val j = jukebox()
        j.register("a")
        val queue = listOf(1L, 2L, 3L, 4L)
        j.vote("a", 3, queue)
        val moves = j.plan(queue)
        assertEquals(listOf(Move(2, 0)), moves)
        assertEquals(listOf(3L, 1L, 2L, 4L), apply(queue, moves))
    }

    @Test
    fun `a egalite l'ordre de la file est conserve`() {
        val j = jukebox()
        j.register("a"); j.register("b")
        val queue = listOf(1L, 2L, 3L, 4L, 5L)
        j.vote("a", 4, queue); j.vote("a", 2, queue)
        j.vote("b", 5, queue); j.vote("a", 5, queue)
        // 5 a deux voix ; 2 et 4 une voix chacun, dans leur ordre d'origine ; puis le reste.
        assertEquals(listOf(5L, 2L, 4L, 1L, 3L), apply(queue, j.plan(queue)))
    }

    @Test
    fun `une file deja dans l'ordre des votes ne produit aucun deplacement`() {
        val j = jukebox()
        j.register("a")
        val queue = listOf(1L, 2L, 3L)
        j.vote("a", 1, queue)
        assertTrue(j.plan(queue).isEmpty())
        val sorted = apply(listOf(2L, 1L, 3L), j.plan(listOf(2L, 1L, 3L)))
        assertTrue(j.plan(sorted).isEmpty())
    }

    @Test
    fun `les doublons de la file de l'hote sont deplaces sans rien perdre`() {
        val j = jukebox()
        j.register("a")
        val queue = listOf(1L, 2L, 1L, 3L, 2L)
        j.vote("a", 2, queue)
        val result = apply(queue, j.plan(queue))
        assertEquals(listOf(2L, 2L, 1L, 1L, 3L), result)
        assertEquals(queue.sorted(), result.sorted())
    }

    // --- Reglages de l'hote ---

    @Test
    fun `le verrou l'emporte sur les autorisations`() {
        assertTrue(PartyControls().addAllowed)
        assertTrue(PartyControls().voteAllowed)
        val locked = PartyControls(locked = true)
        assertFalse(locked.addAllowed)
        assertFalse(locked.voteAllowed)
        assertFalse(PartyControls(guestsCanAdd = false).addAllowed)
        assertTrue(PartyControls(guestsCanAdd = false).voteAllowed)
    }

    // --- Entrees HTTP (fonctions pures du serveur) ---

    @Test
    fun `les nouvelles routes restent sous le jeton`() {
        val token = "AbCdEfGhIjKlMnOpQrStUv"
        assertEquals(PartyServer.Route.SEARCH, PartyServer.route("/$token/api/search", token))
        assertEquals(PartyServer.Route.ADD, PartyServer.route("/$token/api/add", token))
        assertEquals(PartyServer.Route.VOTE, PartyServer.route("/$token/api/vote", token))
        listOf("/api/add", "/api/vote", "/api/search", "/wrong/api/add", "/$token/api/add/x", "/$token/api/remove")
            .forEach { assertEquals(it, PartyServer.Route.NOT_FOUND, PartyServer.route(it, token)) }
    }

    @Test
    fun `le corps d'une mutation ne contient qu'un identifiant numerique`() {
        assertEquals(42L, PartyServer.parseSongId("id=42"))
        assertEquals(42L, PartyServer.parseSongId("id=42\n"))
        listOf("", "id=", "id=-1", "id=4 2", "id=1&id=2", "id=abc", "song=1", "id=1234567890123456789012", "{\"id\":1}")
            .forEach { assertNull(it, PartyServer.parseSongId(it)) }
        assertNull(PartyServer.parseSongId(null))
    }

    @Test
    fun `l'identifiant d'invite est lu dans le cookie et son format verifie`() {
        val id = PartyServer.newToken()
        assertEquals(id, PartyServer.guestIdFromCookie("sxp=$id"))
        assertEquals(id, PartyServer.guestIdFromCookie("theme=dark; sxp=$id; other=1"))
        assertNull(PartyServer.guestIdFromCookie(null))
        assertNull(PartyServer.guestIdFromCookie("other=$id"))
        assertNull(PartyServer.guestIdFromCookie("sxp=short"))
        assertNull(PartyServer.guestIdFromCookie("sxp=${id.dropLast(1)}<"))
        assertNull(PartyServer.guestIdFromCookie("xsxp=$id"))
    }
}
