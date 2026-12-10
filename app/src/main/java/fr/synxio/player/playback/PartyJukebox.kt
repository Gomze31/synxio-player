package fr.synxio.player.playback

/** Ce qu'un invité voit d'un morceau : ni chemin de fichier, ni donnée personnelle. */
data class PartyTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
)

/** Réglages de l'hôte pour la soirée. Le verrou l'emporte sur les deux autres. */
data class PartyControls(
    val guestsCanAdd: Boolean = true,
    val guestsCanVote: Boolean = true,
    val locked: Boolean = false,
) {
    val addAllowed: Boolean get() = guestsCanAdd && !locked
    val voteAllowed: Boolean get() = guestsCanVote && !locked
}

/**
 * Ce que le serveur web demande au lecteur. Les appels arrivent des fils HTTP :
 * l'implémentation se charge de rejoindre le fil principal pour toucher au lecteur.
 */
interface PartyHost {
    /** Recherche dans la bibliothèque de l'hôte (titre, artiste, album). */
    fun search(query: String, limit: Int): List<PartyTrack>

    /** Morceau de la bibliothèque, ou null si l'identifiant n'y figure pas. */
    fun track(songId: Long): PartyTrack?

    /** Identifiants des morceaux à venir, dans l'ordre de lecture ; null si le lecteur ne répond pas. */
    fun upcoming(): List<Long>?

    /** Ajoute le morceau en fin de file. Faux si l'identifiant est inconnu ou le lecteur indisponible. */
    fun enqueue(songId: Long): Boolean

    /**
     * Réordonne les morceaux à venir. [plan] reçoit la file fraîche sur le fil du lecteur et
     * rend les déplacements à appliquer : lecture et écriture ne peuvent pas se croiser.
     */
    fun reorder(plan: (upcoming: List<Long>) -> List<PartyJukebox.Move>): Boolean
}

/**
 * Règles du jukebox, sans Android ni réseau : invités, votes, limite d'ajouts, ordre de la file.
 *
 * Un invité est un identifiant aléatoire posé en cookie par le serveur, jamais une adresse IP
 * (plusieurs téléphones partagent souvent la même derrière un répéteur). Toutes les méthodes
 * sont synchronisées : elles sont appelées depuis les fils HTTP et le fil du lecteur.
 */
class PartyJukebox(
    private val clock: () -> Long = System::currentTimeMillis,
    private val addIntervalMs: Long = ADD_INTERVAL_MS,
    private val maxPending: Int = MAX_PENDING,
    private val maxGuests: Int = MAX_GUESTS,
) {
    /** Déplacement dans la liste des morceaux à venir (indices relatifs à cette liste). */
    data class Move(val from: Int, val to: Int)

    /** Ce qu'un invité voit d'un morceau de la file. */
    data class TrackView(val votes: Int, val voted: Boolean, val mine: Boolean)

    enum class AddVerdict { OK, UNKNOWN_GUEST, RATE_LIMITED, TOO_MANY_PENDING, ALREADY_QUEUED }

    enum class VoteVerdict { OK, UNKNOWN_GUEST, ALREADY_VOTED, NOT_IN_QUEUE }

    private class Guest(var lastSeen: Long) {
        /** Vrai dès que l'invité est revenu avec son cookie : un navigateur sans cookies ne compte pas. */
        var confirmed = false
        var lastAdd = NEVER
        var lastSearch = NEVER
        var active = false
    }

    private val guests = HashMap<String, Guest>()

    /** Votes par morceau : l'ensemble garantit une voix par invité et par titre. */
    private val votes = HashMap<Long, MutableSet<String>>()

    /** Morceaux ajoutés par un invité et pas encore joués : morceau -> invité. */
    private val additions = HashMap<Long, String>()

    /**
     * Enregistre un nouvel invité. Quand la table est pleine, le plus ancien invité sans
     * activité cède sa place (à défaut, le plus ancien tout court) : un navigateur qui refuse
     * les cookies crée un invité par requête et ne doit pas évincer ceux qui ont voté.
     */
    @Synchronized
    fun register(guestId: String): Boolean {
        if (guestId.isEmpty()) return false
        if (guestId in guests) return true
        if (guests.size >= maxGuests) {
            val victim = guests.entries.filter { !it.value.active }.minByOrNull { it.value.lastSeen }
                ?: guests.entries.minByOrNull { it.value.lastSeen }
                ?: return false
            evict(victim.key)
        }
        guests[guestId] = Guest(clock())
        return true
    }

    /** Note le passage d'un invité connu. Faux si l'identifiant n'a pas été émis par le serveur. */
    @Synchronized
    fun touch(guestId: String): Boolean {
        val guest = guests[guestId] ?: return false
        guest.lastSeen = clock()
        guest.confirmed = true
        return true
    }

    /** Invités revenus au moins une fois et vus depuis moins de [windowMs]. */
    @Synchronized
    fun recentGuests(windowMs: Long = RECENT_WINDOW_MS): Int {
        val now = clock()
        return guests.values.count { it.confirmed && now - it.lastSeen <= windowMs }
    }

    /** Vérifie un ajout sans rien enregistrer : l'ajout réel peut encore échouer côté lecteur. */
    @Synchronized
    fun checkAdd(guestId: String, songId: Long, upcoming: List<Long>): AddVerdict {
        val guest = guests[guestId] ?: return AddVerdict.UNKNOWN_GUEST
        if (songId in upcoming) return AddVerdict.ALREADY_QUEUED
        if (guest.lastAdd != NEVER && clock() - guest.lastAdd < addIntervalMs) return AddVerdict.RATE_LIMITED
        val pending = upcoming.toSet().count { additions[it] == guestId }
        if (pending >= maxPending) return AddVerdict.TOO_MANY_PENDING
        return AddVerdict.OK
    }

    /** Enregistre un ajout abouti : il compte dans la limite de l'invité. */
    @Synchronized
    fun recordAdd(guestId: String, songId: Long) {
        val guest = guests[guestId] ?: return
        guest.lastAdd = clock()
        guest.active = true
        additions[songId] = guestId
    }

    /** Une voix par invité et par titre, seulement pour un morceau à venir. */
    @Synchronized
    fun vote(guestId: String, songId: Long, upcoming: List<Long>): VoteVerdict {
        val guest = guests[guestId] ?: return VoteVerdict.UNKNOWN_GUEST
        if (songId !in upcoming) return VoteVerdict.NOT_IN_QUEUE
        if (!votes.getOrPut(songId) { HashSet() }.add(guestId)) return VoteVerdict.ALREADY_VOTED
        guest.active = true
        return VoteVerdict.OK
    }

    /** Une recherche parcourt toute la bibliothèque : on en limite la cadence par invité. */
    @Synchronized
    fun allowSearch(guestId: String, minIntervalMs: Long = SEARCH_INTERVAL_MS): Boolean {
        val guest = guests[guestId] ?: return false
        val now = clock()
        if (guest.lastSearch != NEVER && now - guest.lastSearch < minIntervalMs) return false
        guest.lastSearch = now
        return true
    }

    @Synchronized
    fun votesFor(songId: Long): Int = votes[songId]?.size ?: 0

    @Synchronized
    fun view(guestId: String?, songId: Long): TrackView = TrackView(
        votes = votes[songId]?.size ?: 0,
        voted = guestId != null && votes[songId]?.contains(guestId) == true,
        mine = guestId != null && additions[songId] == guestId,
    )

    /** Vrai si un invité a ajouté ce morceau ou voté pour lui. */
    @Synchronized
    fun isGuestTrack(songId: Long): Boolean = songId in additions || !votes[songId].isNullOrEmpty()

    /** Oublie votes et ajouts des morceaux qui ne sont plus à venir (joués ou retirés par l'hôte). */
    @Synchronized
    fun prune(upcoming: Collection<Long>) {
        val alive = upcoming as? Set<Long> ?: upcoming.toHashSet()
        votes.keys.retainAll(alive)
        additions.keys.retainAll(alive)
    }

    /**
     * Déplacements qui amènent [upcoming] à l'ordre des votes : plus de voix passe devant,
     * à égalité l'ordre de la file est conservé (tri stable). Le morceau en cours n'est pas
     * dans la liste, il ne peut donc jamais être doublé.
     *
     * Les déplacements s'appliquent l'un après l'autre, chacun sur la liste déjà modifiée.
     */
    @Synchronized
    fun plan(upcoming: List<Long>): List<Move> {
        if (votes.values.all { it.isEmpty() }) return emptyList()
        // On trie des positions, pas des identifiants : la file de l'hôte peut contenir des doublons.
        val target = upcoming.indices.sortedByDescending { votes[upcoming[it]]?.size ?: 0 }
        val current = upcoming.indices.toMutableList()
        val moves = ArrayList<Move>()
        for (i in target.indices) {
            if (current[i] == target[i]) continue
            val from = current.indexOf(target[i])
            current.add(i, current.removeAt(from))
            moves += Move(from, i)
        }
        return moves
    }

    private fun evict(guestId: String) {
        guests.remove(guestId)
        votes.values.forEach { it.remove(guestId) }
        additions.values.removeAll { it == guestId }
    }

    companion object {
        /** Délai minimal entre deux ajouts d'un même invité. */
        const val ADD_INTERVAL_MS = 5_000L

        /** Ajouts en attente (pas encore joués) autorisés par invité. */
        const val MAX_PENDING = 5

        /** Taille de la table des invités : borne la mémoire face à un client qui refuse les cookies. */
        const val MAX_GUESTS = 500

        /** Un invité est « connecté » s'il a été vu dans cette fenêtre (la page interroge toutes les 2 s). */
        const val RECENT_WINDOW_MS = 20_000L

        const val SEARCH_INTERVAL_MS = 250L

        private const val NEVER = Long.MIN_VALUE
    }
}
