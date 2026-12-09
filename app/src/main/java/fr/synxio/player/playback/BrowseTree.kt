package fr.synxio.player.playback

import fr.synxio.player.R
import fr.synxio.player.core.util.fuzzyScore
import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.data.db.PlayStatEntity
import fr.synxio.player.data.db.PodcastProgressEntity
import fr.synxio.player.data.model.Album
import fr.synxio.player.data.model.LibraryVocabulary
import fr.synxio.player.data.model.RulePlaylistEngine
import fr.synxio.player.data.model.TrackTraits
import fr.synxio.player.data.model.Artist
import fr.synxio.player.data.model.BookProgress
import fr.synxio.player.data.model.DailyMix
import fr.synxio.player.data.model.DailyMixKind
import fr.synxio.player.data.model.EpisodeState
import fr.synxio.player.data.model.Memory
import fr.synxio.player.data.model.Genre
import fr.synxio.player.data.model.Playlist
import fr.synxio.player.data.model.RadioStation
import fr.synxio.player.data.model.Song
import fr.synxio.player.data.model.UiText
import fr.synxio.player.data.model.UiTextResolver
import fr.synxio.player.data.model.chapterText
import fr.synxio.player.data.model.episodeState
import fr.synxio.player.data.model.inBookOrder
import fr.synxio.player.data.model.remainingText
import fr.synxio.player.data.model.statusText
import fr.synxio.player.data.repo.SearchResults
import kotlin.random.Random

/**
 * Identifiants de l'arborescence exposée à Android Auto, Assistant et aux `MediaBrowser`.
 *
 * Un titre parcouru porte l'identifiant de son parent : « album/12|345 » joue le titre 345
 * dans la file de l'album 12. Sans ce contexte, choisir un titre dans un album sur la
 * voiture lançait toute la bibliothèque à partir de lui.
 */
object BrowseIds {
    const val ROOT = "synxio://root"

    const val TAB_HOME = "synxio://tab/home"
    const val TAB_LIBRARY = "synxio://tab/library"
    const val TAB_PLAYLISTS = "synxio://tab/playlists"
    const val TAB_RADIOS = "synxio://tab/radios"

    const val CAT_SONGS = "synxio://songs"
    const val CAT_ALBUMS = "synxio://albums"
    const val CAT_ARTISTS = "synxio://artists"
    const val CAT_GENRES = "synxio://genres"
    const val CAT_FAVORITES = "synxio://favorites"
    const val CAT_RECENT = "synxio://recent"
    const val CAT_RECENTLY_PLAYED = "synxio://recently-played"
    const val CAT_MOST_PLAYED = "synxio://most-played"
    const val CAT_CONTINUE = "synxio://continue"
    const val CAT_AUDIOBOOKS = "synxio://audiobooks"
    const val CAT_PODCASTS = "synxio://podcasts"

    const val ALBUM_PREFIX = "synxio://album/"
    const val ARTIST_PREFIX = "synxio://artist/"
    const val GENRE_PREFIX = "synxio://genre/"
    const val PLAYLIST_PREFIX = "synxio://playlist/"
    /** Livre audio : `synxio://book/` suivi du chemin de son dossier. */
    const val BOOK_PREFIX = "synxio://book/"
    const val RADIO_PREFIX = "synxio://radio/"
    /** Mix du jour : `synxio://mix/` suivi de `DailyMix.key`. */
    const val MIX_PREFIX = "synxio://mix/"
    /** Carte Souvenirs : `synxio://memory/` suivi de `Memory.key`. */
    const val MEMORY_PREFIX = "synxio://memory/"
    /** « Surprends-moi » : file calculée du jour. */
    const val SURPRISE = "synxio://surprise"
    /** La file sauvegardée au dernier arrêt, reprise là où elle en était. */
    const val LAST_QUEUE = "synxio://last-queue"
    const val SEARCH_PREFIX = "synxio://search/"
    /** « Tout lire » d'une recherche par genre ou période : `synxio://search-all/` suivi de la requête. */
    const val SEARCH_ALL_PREFIX = "synxio://search-all/"
    const val INFO_PREFIX = "synxio://info/"

    /** « Lecture aléatoire » d'un parent : `synxio://shuffle/` suivi de l'identifiant du parent. */
    const val SHUFFLE_PREFIX = "synxio://shuffle/"
    const val SHUFFLE_ALL = SHUFFLE_PREFIX + CAT_SONGS

    private const val CONTEXT_SEPARATOR = '|'

    fun songInContext(parentId: String, songId: Long): String = "$parentId$CONTEXT_SEPARATOR$songId"

    /** Parent et titre d'un identifiant contextuel, ou null pour tout autre identifiant. */
    fun parseSongInContext(id: String): Pair<String, Long>? {
        val cut = id.lastIndexOf(CONTEXT_SEPARATOR)
        if (cut <= 0) return null
        val songId = id.substring(cut + 1).toLongOrNull() ?: return null
        return id.substring(0, cut) to songId
    }
}

/** Icônes de catégorie, traduites en ressources par [MediaLibraryTree]. */
enum class BrowseIcon { HOME, LIBRARY, PLAYLISTS, RADIOS, ALBUMS, ARTISTS, GENRES, SONGS, FAVORITES, HISTORY, MOST_PLAYED, NEW, SHUFFLE, INFO, BOOKS, PODCASTS, RESUME }

/** Mise en page demandée à l'hôte pour les enfants d'un nœud. */
enum class ChildStyle { LIST, GRID, CATEGORY_LIST, CATEGORY_GRID }

/** D'où vient l'image d'un nœud. La résolution en URI se fait côté Android. */
sealed interface NodeArt {
    data class Icon(val icon: BrowseIcon) : NodeArt
    data class OfSong(val song: Song) : NodeArt
    data class OfAlbum(val album: Album) : NodeArt
    data class OfArtist(val artist: Artist) : NodeArt
    data class OfRadio(val station: RadioStation) : NodeArt
    /** Mosaïque 2×2 des pochettes de ces titres (albums distincts, quatre au plus). */
    data class Mosaic(val songs: List<Song>) : NodeArt
}

enum class NodeKind(val browsable: Boolean, val playable: Boolean) {
    FOLDER(true, false),
    /** Contenu qui s'ouvre et se lance d'un toucher : album, playlist, genre, mix, souvenir. */
    FOLDER_PLAYABLE(true, true),
    ALBUM(true, false),
    ARTIST(true, false),
    GENRE(true, false),
    PLAYLIST(true, false),
    SONG(false, true),
    RADIO(false, true),
    /** Élément jouable qui lance une file calculée (lecture aléatoire). */
    ACTION(false, true),
    /** Message d'état (bibliothèque vide, permission manquante) : ni jouable ni navigable. */
    INFO(false, false),
}

/** État de complétion affiché par Android Auto (coche, barre de progression). */
enum class Completion { NOT_PLAYED, PARTIALLY_PLAYED, FULLY_PLAYED }

/** Progression d'un livre, d'un chapitre ou d'un épisode ; [fraction] de 0 à 1. */
data class Progress(val completion: Completion, val fraction: Float)

data class BrowseNode(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val kind: NodeKind,
    val art: NodeArt? = null,
    /** Mise en page des enfants navigables de ce nœud. */
    val browsableStyle: ChildStyle? = null,
    /** Mise en page des enfants jouables de ce nœud. */
    val playableStyle: ChildStyle? = null,
    /** En-tête de section, pour les éléments consécutifs qui le partagent. */
    val groupTitle: String? = null,
    /** Mise en page de ce nœud lui-même dans la liste de son parent (tuile de mix dans l'accueil en liste). */
    val selfStyle: ChildStyle? = null,
    /** Progression d'écoute, pour les livres, chapitres et épisodes seulement. */
    val progress: Progress? = null,
    /** Actions du menu contextuel Android Auto, identifiants de [AutoKeys]. */
    val actions: List<String> = emptyList(),
    val song: Song? = null,
    val station: RadioStation? = null,
)

/** Ce que l'arborescence lit de l'app : la bibliothèque, les playlists et les radios. */
interface BrowseSource {
    val hasPermission: Boolean
    val hasScanned: Boolean
    val songs: List<Song>
    val albums: List<Album>
    val artists: List<Artist>
    val genres: List<Genre>
    val playlists: List<Playlist>
    val favorites: List<Song>
    /** Identifiants des favoris : décide quelle action, favori ou retrait, un titre porte. */
    val favoriteIds: Set<Long> get() = favorites.mapTo(HashSet()) { it.id }
    val recentlyPlayed: List<Song>
    val mostPlayed: List<Song>
    val recentlyAdded: List<Song>
    val radios: List<RadioStation>
    val audiobooks: List<Song> get() = emptyList()
    val podcasts: List<Song> get() = emptyList()
    /** Positions de reprise des podcasts et chapitres, par identifiant de morceau. */
    val savedPositions: Map<Long, PodcastProgressEntity> get() = emptyMap()
    val dailyMixes: List<DailyMix> get() = emptyList()
    val memories: List<Memory> get() = emptyList()
    /** Lectures par titre : « Surprends-moi » cherche les titres joués au plus une fois. */
    val playCounts: Map<Long, Int> get() = emptyMap()
    /** File sauvegardée au dernier arrêt, avec son index et sa position. Null sans file. */
    val lastQueue: BrowseQueue? get() = null
    /** Statistiques, notes et traits par titre : une phrase dictée « jamais écoutés », « calme » les lit. */
    val playStats: Map<Long, PlayStatEntity> get() = emptyMap()
    val ratings: Map<Long, Int> get() = emptyMap()
    val traits: Map<String, TrackTraits> get() = emptyMap()
    fun search(query: String, limitPerSection: Int): SearchResults
}

/** Demande vocale : « Ok Google, joue … sur Synxio », avec les précisions de l'Assistant. */
data class VoiceRequest(
    val query: String,
    /** `MediaStore.EXTRA_MEDIA_FOCUS` : type de média que l'Assistant a reconnu. */
    val focus: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val title: String? = null,
    val genre: String? = null,
    val playlist: String? = null,
) {
    companion object {
        const val FOCUS_ARTIST = "vnd.android.cursor.item/artist"
        const val FOCUS_ALBUM = "vnd.android.cursor.item/album"
        const val FOCUS_GENRE = "vnd.android.cursor.item/genre"
        const val FOCUS_PLAYLIST = "vnd.android.cursor.item/playlist"
        const val FOCUS_TITLE = "vnd.android.cursor.item/audio"
        const val FOCUS_ANY = "vnd.android.cursor.item/*"
    }
}

/**
 * File à lancer, titre de départ et position dans ce titre (reprise d'un livre ou d'un
 * podcast). [radio] : une webradio demandée à la voix, [songs] est alors vide.
 */
data class BrowseQueue(
    val songs: List<Song>,
    val startIndex: Int = 0,
    val startPositionMs: Long = 0L,
    val radio: RadioStation? = null,
)

/** Ce qu'une action du menu contextuel demande au service, avec le message à afficher. */
sealed interface AutoAction {
    /** Ressource du message de confirmation ; le service la résout dans la langue de l'app. */
    val messageRes: Int

    data class SetFavorite(val song: Song, val favorite: Boolean) : AutoAction {
        override val messageRes: Int
            get() = if (favorite) R.string.playback_auto_message_favorite_added else R.string.playback_auto_message_favorite_removed
    }

    data class PlayNext(val songs: List<Song>) : AutoAction {
        override val messageRes: Int get() = R.string.playback_auto_message_play_next
    }

    data class AddToQueue(val songs: List<Song>) : AutoAction {
        override val messageRes: Int get() = R.string.playback_auto_message_added_to_queue
    }

    data class Shuffle(val songs: List<Song>) : AutoAction {
        override val messageRes: Int get() = R.string.playback_auto_shuffle
    }
}

/**
 * Arborescence de navigation pour la voiture, sans dépendance à Android.
 *
 * Racine en quatre onglets (Pour toi, Bibliothèque, Playlists, Radios), comme le demande
 * Android Auto ; chaque catégorie précise si ses enfants s'affichent en liste ou en grille.
 */
class BrowseTree(
    private val source: BrowseSource,
    private val shuffle: (List<Song>) -> List<Song> = { it.shuffled() },
    /** Numéro du jour : graine de « Surprends-moi », stable jusqu'à minuit. */
    private val today: () -> Long = { java.time.LocalDate.now().toEpochDay() },
    /** Horloge en millisecondes pour les règles « pas écouté depuis N jours » d'une phrase dictée. */
    private val now: () -> Long = { System.currentTimeMillis() },
    /** Met en phrase les textes des moteurs purs (mixs, souvenirs, livres) dans la langue de l'app. */
    private val texts: UiTextResolver,
) {

    private fun text(id: Int, vararg args: Any): String = texts.resolve(UiText.Res(id, args.toList()))

    private fun counted(id: Int, quantity: Int): String = texts.resolve(UiText.Plural(id, quantity))

    private fun titles(count: Int): String = counted(R.plurals.common_songs_count, count)

    fun root(): List<BrowseNode> = listOf(
        BrowseNode(BrowseIds.TAB_HOME, text(R.string.playback_auto_for_you), kind = NodeKind.FOLDER, art = NodeArt.Icon(BrowseIcon.HOME),
            browsableStyle = ChildStyle.CATEGORY_LIST, playableStyle = ChildStyle.LIST),
        BrowseNode(BrowseIds.TAB_LIBRARY, text(R.string.playback_auto_library), kind = NodeKind.FOLDER, art = NodeArt.Icon(BrowseIcon.LIBRARY),
            browsableStyle = ChildStyle.CATEGORY_LIST, playableStyle = ChildStyle.LIST),
        BrowseNode(BrowseIds.TAB_PLAYLISTS, "Playlists", kind = NodeKind.FOLDER, art = NodeArt.Icon(BrowseIcon.PLAYLISTS),
            browsableStyle = ChildStyle.GRID, playableStyle = ChildStyle.LIST),
        BrowseNode(BrowseIds.TAB_RADIOS, "Radios", kind = NodeKind.FOLDER, art = NodeArt.Icon(BrowseIcon.RADIOS),
            browsableStyle = ChildStyle.GRID, playableStyle = ChildStyle.GRID),
    )

    fun children(parentId: String): List<BrowseNode> {
        if (parentId == BrowseIds.ROOT) return root()
        // Les radios sont des flux réseau : elles se passent de la permission audio.
        if (parentId == BrowseIds.TAB_RADIOS) return radios()
        if (!source.hasPermission) return listOf(permissionNeeded())

        return when {
            parentId == BrowseIds.TAB_HOME -> home()
            parentId == BrowseIds.TAB_LIBRARY -> library()
            parentId == BrowseIds.TAB_PLAYLISTS -> playlists()
            parentId == BrowseIds.CAT_ALBUMS -> albums(source.albums.sortedBy { it.title.lowercase() })
            parentId == BrowseIds.CAT_ARTISTS -> artists()
            parentId == BrowseIds.CAT_GENRES -> genres()
            parentId == BrowseIds.CAT_AUDIOBOOKS -> books()
            parentId == BrowseIds.CAT_CONTINUE -> continueListening().map { it.node }
            // Un livre ou des podcasts se lisent dans l'ordre : pas de lecture aléatoire.
            parentId == BrowseIds.CAT_PODCASTS -> source.podcasts.map { episodeNode(BrowseIds.CAT_PODCASTS, it) }
            parentId.startsWith(BrowseIds.BOOK_PREFIX) -> songsOf(parentId).orEmpty().map { songNode(parentId, it) }
            parentId.startsWith(BrowseIds.ARTIST_PREFIX) -> artistDetail(parentId)
            else -> songsOf(parentId)?.let { songs ->
                if (songs.isEmpty()) listOf(emptyFor(parentId)) else withShuffle(parentId, songs) + songNodes(parentId, songs)
            } ?: emptyList()
        }.ifEmpty { listOf(emptyFor(parentId)) }
    }

    /** Nœud isolé : catégorie, album, playlist, titre en contexte. */
    fun item(id: String): BrowseNode? {
        if (id == BrowseIds.ROOT) return BrowseNode(BrowseIds.ROOT, "Synxio", kind = NodeKind.FOLDER)
        root().firstOrNull { it.id == id }?.let { return it }
        BrowseIds.parseSongInContext(id)?.let { (parent, songId) ->
            if (parent == BrowseIds.CAT_CONTINUE) return continueListening().firstOrNull { it.song.id == songId }?.node
            val song = songsOf(parent)?.firstOrNull { it.id == songId } ?: return null
            return songNode(parent, song)
        }
        id.toLongOrNull()?.let { songId ->
            val song = source.songs.firstOrNull { it.id == songId } ?: return null
            return songNode(BrowseIds.CAT_SONGS, song).copy(id = id)
        }
        // Les catégories et dossiers se retrouvent dans leur parent.
        return listOf(BrowseIds.TAB_HOME, BrowseIds.TAB_LIBRARY, BrowseIds.TAB_PLAYLISTS, BrowseIds.TAB_RADIOS,
            BrowseIds.CAT_ALBUMS, BrowseIds.CAT_ARTISTS, BrowseIds.CAT_GENRES, BrowseIds.CAT_AUDIOBOOKS)
            .asSequence()
            .flatMap { children(it).asSequence() }
            .firstOrNull { it.id == id }
    }

    /**
     * File à lancer pour un élément jouable choisi dans l'arborescence.
     *
     * Un titre en contexte joue la liste de son parent à partir de lui ; une lecture
     * aléatoire mélange cette liste. Null pour un identifiant inconnu.
     */
    fun queueFor(id: String): BrowseQueue? {
        if (id.startsWith(BrowseIds.SHUFFLE_PREFIX)) {
            val songs = songsOf(id.removePrefix(BrowseIds.SHUFFLE_PREFIX))?.takeIf { it.isNotEmpty() } ?: return null
            return BrowseQueue(shuffle(songs), 0)
        }
        if (id == BrowseIds.SURPRISE) return surprise()?.let { BrowseQueue(it) }
        if (id == BrowseIds.LAST_QUEUE) return source.lastQueue?.takeIf { it.songs.isNotEmpty() }
        BrowseIds.parseSongInContext(id)?.let { (parent, songId) ->
            if (parent == BrowseIds.CAT_CONTINUE) return continueListening().firstOrNull { it.song.id == songId }?.queue
            val songs = songsOf(parent) ?: return null
            val index = songs.indexOfFirst { it.id == songId }
            return if (index >= 0) BrowseQueue(songs, index) else null
        }
        // Tuile jouable : son contenu entier dans l'ordre, mélangé pour un genre.
        if (id.startsWith(BrowseIds.BOOK_PREFIX)) return null
        val songs = songsOf(id)?.takeIf { it.isNotEmpty() } ?: return null
        return BrowseQueue(if (id.startsWith(BrowseIds.GENRE_PREFIX)) shuffle(songs) else songs)
    }

    fun radioFor(id: String): RadioStation? =
        id.removePrefix(BrowseIds.RADIO_PREFIX).takeIf { id.startsWith(BrowseIds.RADIO_PREFIX) }
            ?.let { uuid -> source.radios.firstOrNull { it.stationUuid == uuid } }

    /**
     * Action du menu contextuel sur un élément : null si l'action ne s'y applique pas
     * (favori sur un album, tout sur une radio) ou si l'élément est inconnu.
     */
    fun action(actionId: String, mediaId: String): AutoAction? {
        val inContext = BrowseIds.parseSongInContext(mediaId)
        val song = inContext?.let { (parent, songId) -> songsOf(parent)?.firstOrNull { it.id == songId } }
        if (inContext != null && song == null) return null
        val parentId = inContext?.first ?: mediaId
        if (mediaId.startsWith(BrowseIds.RADIO_PREFIX) || parentId.startsWith(BrowseIds.BOOK_PREFIX)) return null
        val content = songsOf(parentId)?.takeIf { it.isNotEmpty() } ?: return null
        return when (actionId) {
            AutoKeys.ACTION_FAVORITE -> song?.let { AutoAction.SetFavorite(it, favorite = true) }
            AutoKeys.ACTION_UNFAVORITE -> song?.let { AutoAction.SetFavorite(it, favorite = false) }
            AutoKeys.ACTION_PLAY_NEXT -> AutoAction.PlayNext(song?.let(::listOf) ?: content)
            AutoKeys.ACTION_ADD_TO_QUEUE -> AutoAction.AddToQueue(song?.let(::listOf) ?: content)
            AutoKeys.ACTION_SHUFFLE -> AutoAction.Shuffle(shuffle(content))
            else -> null
        }
    }

    /**
     * Résultats de la recherche tapée ou dictée sur l'écran de la voiture, par sections.
     *
     * En tête : « Tout lire » si la demande est un genre ou une période, puis l'artiste
     * ou la playlist qui porte exactement ce nom. Ensuite trois titres, les artistes,
     * albums, playlists, mixs, livres et podcasts, radios, puis le reste des titres.
     */
    fun search(query: String): List<BrowseNode> {
        val q = query.trim()
        if (q.isEmpty() || !source.hasPermission) return emptyList()
        val results = source.search(q, SEARCH_LIMIT)
        val parent = BrowseIds.SEARCH_PREFIX + q

        val artists = results.artists.take(5).map { artistNode(it).copy(groupTitle = text(R.string.playback_auto_artists)) to fuzzyScore(it.name, q) }
        val playlists = matchingPlaylists(q).take(5).map { playlistNode(it).copy(groupTitle = "Playlists") to fuzzyScore(it.name, q) }
        val exact = (artists + playlists).filter { it.second >= EXACT_SCORE }.map { it.first }
        val albums = results.albums.take(8).map { albumNode(it).copy(groupTitle = "Albums") }
        val mixes = source.dailyMixes.filter { it.songs.isNotEmpty() && fuzzyScore(texts.resolve(it.title), q) >= MATCH_SCORE }.take(3)
            .map { mixNode(it).copy(groupTitle = text(R.string.playback_auto_mixes)) }
        val listening = books().filter { fuzzyScore(it.title, q) >= MATCH_SCORE }.take(3).map { it.copy(groupTitle = text(R.string.playback_auto_books_and_podcasts)) } +
            source.podcasts.filter { fuzzyScore(it.title.cleanTitle(), q) >= MATCH_SCORE }.take(3)
                .map { episodeNode(BrowseIds.CAT_PODCASTS, it).copy(groupTitle = text(R.string.playback_auto_books_and_podcasts)) }
        val radios = source.radios.filter { fuzzyScore(it.name, q) >= MATCH_SCORE }.take(5)
            .map { radioNode(it).copy(groupTitle = "Radios") }
        val songs = results.songs.take(SEARCH_LIMIT).map { songNode(parent, it).copy(groupTitle = text(R.string.playback_auto_songs)) }

        val intent = VoiceInterpreter.interpret(q.normalizeForSearch(), VoiceRequest(q), currentYear(), vocabulary())
        val playAll = if (intent.years != null || intent.rules != null || bestGenre(q) != null) {
            songsOf(BrowseIds.SEARCH_ALL_PREFIX + q)?.let { all ->
                listOf(BrowseNode(BrowseIds.SEARCH_ALL_PREFIX + q, text(R.string.playback_auto_play_all), titles(all.size), NodeKind.FOLDER_PLAYABLE,
                    NodeArt.Icon(BrowseIcon.SHUFFLE), playableStyle = ChildStyle.LIST, actions = CONTAINER_ACTIONS))
            }.orEmpty()
        } else emptyList()

        val ordered = playAll + exact + songs.take(3) + artists.map { it.first } + albums + playlists.map { it.first } +
            mixes + listening + radios + songs.drop(3)
        return ordered.distinctBy { it.id }.take(SEARCH_LIMIT)
    }

    /**
     * Résout « Joue … » dicté à l'Assistant ou tapé sur l'écran.
     *
     * [VoiceInterpreter] lit la phrase ; chaque sujet se résout avec les règles de nom,
     * puis la période filtre. Sans sujet, les règles s'enchaînent : artiste, album,
     * playlist, genre, titres. Repli : titres de la période, puis favoris au hasard.
     * Null seulement sans permission ou sans bibliothèque.
     */
    fun resolveVoice(request: VoiceRequest): BrowseQueue? {
        if (!source.hasPermission || source.songs.isEmpty()) return null
        val intent = VoiceInterpreter.interpret(request.query.normalizeForSearch(), request, currentYear(), vocabulary())
        val years = intent.years
        fun queue(songs: List<Song>) = BrowseQueue(if (intent.shuffle) shuffle(songs) else songs)

        // Une playlist qui porte le nom entier de la demande gagne (« Années 80 »).
        intent.text?.let { best(source.playlists.filter { p -> p.songs.isNotEmpty() }, it, EXACT_SCORE) { p -> p.name } }
            ?.let { return queue(it.songs) }

        when (intent.action) {
            VoiceIntent.Action.RESUME_BOOK -> continueListening().firstOrNull()?.let { return it.queue }
            VoiceIntent.Action.RESUME_LAST -> source.lastQueue?.takeIf { it.songs.isNotEmpty() }?.let { return it }
            VoiceIntent.Action.SHUFFLE -> return BrowseQueue(shuffle(source.songs))
            VoiceIntent.Action.PLAY -> Unit
        }

        // Une playlist décrite (« du rock calme », « jamais écoutés », « rock ou métal ») : les
        // mêmes règles que l'écran « Décris ta playlist », évaluées sur la bibliothèque.
        intent.rules?.let { rules ->
            RulePlaylistEngine.evaluate(rules, source.songs, source.playStats, source.favoriteIds, now(), source.ratings, source.traits)
                .takeIf { it.isNotEmpty() }
                ?.let { return BrowseQueue(it) }
        }

        val name = intent.name
        when (intent.subject) {
            VoiceIntent.Subject.ARTIST -> name?.let(::bestArtist)?.let { return queue(it.songs.inYears(years)) }
            VoiceIntent.Subject.ALBUM -> name?.let { bestAlbum(it, request.artist) }?.let { return queue(it.songs.inYears(years)) }
            VoiceIntent.Subject.PLAYLIST -> name?.let(::bestPlaylist)?.let { return queue(it.songs.inYears(years)) }
            VoiceIntent.Subject.GENRE -> name?.let(::bestGenre)?.let { return BrowseQueue(shuffle(it.songs.inYears(years))) }
            VoiceIntent.Subject.TITLE -> name?.let { bestSong(it, request.artist) }?.let { return songWithAlbum(it) }
            VoiceIntent.Subject.MIX -> bestMix(name)?.let { return queue(it.songs) }
            VoiceIntent.Subject.MEMORY -> source.memories.firstOrNull { it.songs.isNotEmpty() }?.let { return queue(it.songs) }
            VoiceIntent.Subject.RADIO -> name?.let { best(source.radios, it) { r -> r.name } }?.let { return BrowseQueue(emptyList(), radio = it) }
            VoiceIntent.Subject.FAVORITES -> if (source.favorites.isNotEmpty()) return queue(source.favorites.inYears(years))
            null -> Unit
        }

        // Règles générales sur le nom, la période appliquée ensuite.
        if (name != null) {
            bestArtist(name)?.let { return queue(it.songs.inYears(years)) }
            bestAlbum(name, request.artist)?.let { return queue(it.songs.inYears(years)) }
            bestPlaylist(name)?.let { return queue(it.songs.inYears(years)) }
            bestGenre(name)?.let { return BrowseQueue(shuffle(it.songs.inYears(years))) }
            val results = source.search(name, 50)
            if (results.songs.isNotEmpty()) return queue(results.songs.inYears(years))
            results.albums.flatMap { it.songs }.takeIf { it.isNotEmpty() }?.let { return queue(it.inYears(years)) }
        }

        // Période seule, ou genre inconnu avec une période : tous les titres de la période.
        if (years != null) {
            source.songs.filter { it.year in years }.takeIf { it.isNotEmpty() }?.let { return BrowseQueue(shuffle(it)) }
        }
        // Rien demandé de précis (« mets de la musique ») : toute la bibliothèque. Sinon, y
        // compris une reprise sans rien à reprendre, les favoris au hasard.
        if (intent.action == VoiceIntent.Action.PLAY && name == null && years == null && intent.subject == null) {
            return BrowseQueue(shuffle(source.songs))
        }
        return BrowseQueue(shuffle(source.favorites.ifEmpty { source.songs }))
    }

    /** Filtre par année de sortie ; une période sans aucun titre rend la liste entière. */
    private fun List<Song>.inYears(years: IntRange?): List<Song> =
        if (years == null) this else filter { it.year in years }.ifEmpty { this }

    /** Mix du jour (`daily`, `discovery`), mix d'un artiste par son nom ([DailyMix.artist]), sinon le premier. */
    private fun bestMix(name: String?): DailyMix? {
        val mixes = source.dailyMixes.filter { it.songs.isNotEmpty() }
        if (name == null) return mixes.firstOrNull()
        mixes.firstOrNull { it.key == name }?.let { return it }
        return best(mixes.filter { it.kind == DailyMixKind.ARTIST && it.artist != null }, name) { it.artist!! } ?: mixes.firstOrNull()
    }

    private fun currentYear(): Int = java.time.LocalDate.ofEpochDay(today()).year

    /** Genres et artistes de la bibliothèque, pour que la phrase dictée les reconnaisse. */
    private fun vocabulary() = LibraryVocabulary(
        genres = source.genres.map { it.name },
        artists = source.artists.map { it.name },
    )

    // --- Onglets --------------------------------------------------------------------

    private fun home(): List<BrowseNode> = buildList {
        // Reprendre : un livre ou un podcast entamé, puis la file laissée au dernier arrêt.
        val resumable = continueListening()
        if (resumable.isNotEmpty()) {
            add(BrowseNode(BrowseIds.CAT_CONTINUE, text(R.string.playback_auto_continue_listening), resumable.first().node.title,
                NodeKind.FOLDER, NodeArt.Icon(BrowseIcon.RESUME), playableStyle = ChildStyle.LIST, groupTitle = text(GROUP_RESUME)))
        }
        source.lastQueue?.takeIf { it.songs.isNotEmpty() }?.let { queue ->
            val current = queue.songs[queue.startIndex.coerceIn(0, queue.songs.lastIndex)]
            add(BrowseNode(BrowseIds.LAST_QUEUE, text(R.string.playback_auto_last_queue), "${current.title.cleanTitle()} · ${titles(queue.songs.size)}",
                NodeKind.ACTION, NodeArt.OfSong(current), groupTitle = text(GROUP_RESUME)))
        }

        // Pour toi : mixs du jour et souvenirs, en tuiles.
        addAll(source.dailyMixes.filter { it.songs.isNotEmpty() }.map { mixNode(it).copy(groupTitle = text(GROUP_FOR_YOU)) })
        addAll(source.memories.filter { it.songs.isNotEmpty() }.map { memoryNode(it).copy(groupTitle = text(GROUP_FOR_YOU)) })

        // Raccourcis.
        if (source.songs.isNotEmpty()) {
            add(BrowseNode(BrowseIds.SHUFFLE_ALL, text(R.string.playback_auto_shuffle), titles(source.songs.size),
                NodeKind.ACTION, NodeArt.Icon(BrowseIcon.SHUFFLE), groupTitle = text(GROUP_SHORTCUTS)))
        }
        category(BrowseIds.CAT_FAVORITES, text(R.string.playback_auto_favorites), source.favorites, BrowseIcon.FAVORITES, GROUP_SHORTCUTS)
        surprise()?.let { songs ->
            add(BrowseNode(BrowseIds.SURPRISE, text(R.string.playback_auto_surprise), titles(songs.size),
                NodeKind.ACTION, NodeArt.Icon(BrowseIcon.SHUFFLE), groupTitle = text(GROUP_SHORTCUTS)))
        }

        // Récents.
        category(BrowseIds.CAT_RECENTLY_PLAYED, text(R.string.playback_auto_recently_played), source.recentlyPlayed, BrowseIcon.HISTORY, GROUP_RECENT)
        category(BrowseIds.CAT_RECENT, text(R.string.playback_auto_recently_added), source.recentlyAdded, BrowseIcon.NEW, GROUP_RECENT)
        category(BrowseIds.CAT_MOST_PLAYED, text(R.string.playback_auto_most_played), source.mostPlayed, BrowseIcon.MOST_PLAYED, GROUP_RECENT)
    }

    private fun MutableList<BrowseNode>.category(id: String, title: String, songs: List<Song>, icon: BrowseIcon, group: Int) {
        if (songs.isEmpty()) return
        add(BrowseNode(id, title, titles(songs.size), NodeKind.FOLDER, NodeArt.Icon(icon), playableStyle = ChildStyle.LIST, groupTitle = text(group)))
    }

    /**
     * « Surprends-moi » : des favoris, puis des titres joués au plus une fois, deux titres
     * au plus par artiste, mélangés avec la graine du jour. Null sous trois titres.
     */
    private fun surprise(): List<Song>? {
        val random = Random(today())
        val favoriteIds = source.favorites.mapTo(HashSet()) { it.id }
        val favorites = source.favorites.shuffled(random)
        val rare = source.songs.filter { it.id !in favoriteIds && (source.playCounts[it.id] ?: 0) <= 1 }.shuffled(random)
        val picked = ArrayList<Song>(SURPRISE_SIZE)
        fun take(from: List<Song>, upTo: Int) {
            for (song in from) {
                if (picked.size >= upTo) return
                if (picked.any { it.id == song.id }) continue
                if (picked.count { it.displayArtist == song.displayArtist } >= SURPRISE_PER_ARTIST) continue
                picked += song
            }
        }
        take(favorites, SURPRISE_FAVORITES)
        take(rare, SURPRISE_SIZE)
        take(favorites, SURPRISE_SIZE)
        if (picked.size < SURPRISE_MIN) return null
        return picked.shuffled(random)
    }

    private fun library(): List<BrowseNode> = buildList {
        if (source.songs.isNotEmpty()) addAll(musicCategories())
        val books = source.audiobooks.groupBy { it.folderPath }
        if (books.isNotEmpty()) {
            add(BrowseNode(BrowseIds.CAT_AUDIOBOOKS, text(R.string.playback_auto_audiobooks), counted(R.plurals.playback_auto_books_count, books.size), NodeKind.FOLDER,
                NodeArt.Icon(BrowseIcon.BOOKS), browsableStyle = ChildStyle.LIST))
        }
        if (source.podcasts.isNotEmpty()) {
            add(BrowseNode(BrowseIds.CAT_PODCASTS, "Podcasts", counted(R.plurals.playback_auto_episodes_count, source.podcasts.size), NodeKind.FOLDER,
                NodeArt.Icon(BrowseIcon.PODCASTS), playableStyle = ChildStyle.LIST))
        }
    }

    private fun musicCategories(): List<BrowseNode> {
        return listOf(
            BrowseNode(BrowseIds.CAT_ALBUMS, "Albums", counted(R.plurals.common_albums_count, source.albums.size), NodeKind.FOLDER,
                NodeArt.Icon(BrowseIcon.ALBUMS), browsableStyle = ChildStyle.GRID),
            BrowseNode(BrowseIds.CAT_ARTISTS, text(R.string.playback_auto_artists), counted(R.plurals.playback_auto_artists_count, source.artists.size), NodeKind.FOLDER,
                NodeArt.Icon(BrowseIcon.ARTISTS), browsableStyle = ChildStyle.GRID),
            BrowseNode(BrowseIds.CAT_GENRES, "Genres", counted(R.plurals.playback_auto_genres_count, source.genres.size), NodeKind.FOLDER,
                NodeArt.Icon(BrowseIcon.GENRES), browsableStyle = ChildStyle.LIST),
            BrowseNode(BrowseIds.CAT_SONGS, text(R.string.playback_auto_all_songs), titles(source.songs.size), NodeKind.FOLDER,
                NodeArt.Icon(BrowseIcon.SONGS), playableStyle = ChildStyle.LIST),
        )
    }

    private fun playlists(): List<BrowseNode> =
        source.playlists.filter { it.songs.isNotEmpty() }.map(::playlistNode)

    private fun radios(): List<BrowseNode> = source.radios.map(::radioNode)
        .ifEmpty { listOf(info("radios", R.string.playback_auto_radios_empty_title, R.string.playback_auto_radios_empty_subtitle)) }

    // --- Catégories -----------------------------------------------------------------

    private fun albums(albums: List<Album>): List<BrowseNode> = albums.map(::albumNode)

    private fun artists(): List<BrowseNode> = source.artists.sortedBy { it.name.lowercase() }.map(::artistNode)

    private fun genres(): List<BrowseNode> = source.genres.sortedBy { it.name.lowercase() }.map { genre ->
        BrowseNode(BrowseIds.GENRE_PREFIX + genre.name, genre.name, titles(genre.songCount), NodeKind.FOLDER_PLAYABLE,
            genre.songs.firstOrNull()?.let(NodeArt::OfSong), playableStyle = ChildStyle.LIST, actions = CONTAINER_ACTIONS)
    }

    /** Page d'artiste : lecture aléatoire, ses albums s'il en a plusieurs, puis ses titres. */
    private fun artistDetail(parentId: String): List<BrowseNode> {
        val artist = source.artists.firstOrNull { it.name == parentId.removePrefix(BrowseIds.ARTIST_PREFIX) }
            ?: return emptyList()
        val songs = artist.songs
        return buildList {
            addAll(withShuffle(parentId, songs))
            if (artist.albums.size > 1) {
                addAll(artist.albums.sortedByDescending { it.year }.map { albumNode(it).copy(groupTitle = "Albums") })
            }
            addAll(songNodes(parentId, songs).map { it.copy(groupTitle = text(R.string.playback_auto_songs)) })
        }
    }

    /** Titres d'un parent jouable, dans l'ordre de la file qu'il lancera. Null si inconnu. */
    private fun songsOf(parentId: String): List<Song>? = when {
        parentId == BrowseIds.CAT_SONGS -> source.songs.sortedBy { it.title.lowercase() }
        parentId == BrowseIds.CAT_FAVORITES -> source.favorites
        parentId == BrowseIds.CAT_RECENT -> source.recentlyAdded
        parentId == BrowseIds.CAT_RECENTLY_PLAYED -> source.recentlyPlayed.take(HISTORY_LIMIT)
        parentId == BrowseIds.CAT_MOST_PLAYED -> source.mostPlayed.take(HISTORY_LIMIT)
        parentId.startsWith(BrowseIds.ALBUM_PREFIX) ->
            parentId.removePrefix(BrowseIds.ALBUM_PREFIX).toLongOrNull()
                ?.let { id -> source.albums.firstOrNull { it.id == id } }
                ?.songs?.sortedWith(compareBy({ it.disc }, { it.track }))
        parentId.startsWith(BrowseIds.ARTIST_PREFIX) ->
            source.artists.firstOrNull { it.name == parentId.removePrefix(BrowseIds.ARTIST_PREFIX) }?.songs
        parentId.startsWith(BrowseIds.GENRE_PREFIX) ->
            source.genres.firstOrNull { it.name == parentId.removePrefix(BrowseIds.GENRE_PREFIX) }?.songs
        parentId.startsWith(BrowseIds.PLAYLIST_PREFIX) ->
            parentId.removePrefix(BrowseIds.PLAYLIST_PREFIX).toLongOrNull()
                ?.let { id -> source.playlists.firstOrNull { it.id == id } }?.songs
        parentId.startsWith(BrowseIds.SEARCH_ALL_PREFIX) ->
            resolveVoice(VoiceRequest(parentId.removePrefix(BrowseIds.SEARCH_ALL_PREFIX)))?.songs?.takeIf { it.isNotEmpty() }
        parentId.startsWith(BrowseIds.SEARCH_PREFIX) ->
            source.search(parentId.removePrefix(BrowseIds.SEARCH_PREFIX), SEARCH_LIMIT).songs
        parentId == BrowseIds.CAT_PODCASTS -> source.podcasts
        parentId == BrowseIds.CAT_CONTINUE -> continueListening().map { it.song }
        parentId.startsWith(BrowseIds.BOOK_PREFIX) -> parentId.removePrefix(BrowseIds.BOOK_PREFIX).let { path ->
            source.audiobooks.filter { it.folderPath == path }.inBookOrder().takeIf { it.isNotEmpty() }
        }
        parentId.startsWith(BrowseIds.MIX_PREFIX) ->
            source.dailyMixes.firstOrNull { it.key == parentId.removePrefix(BrowseIds.MIX_PREFIX) }?.songs
        parentId.startsWith(BrowseIds.MEMORY_PREFIX) ->
            source.memories.firstOrNull { it.key == parentId.removePrefix(BrowseIds.MEMORY_PREFIX) }?.songs
        else -> null
    }

    private fun withShuffle(parentId: String, songs: List<Song>): List<BrowseNode> =
        if (songs.size < 3) emptyList()
        else listOf(BrowseNode(BrowseIds.SHUFFLE_PREFIX + parentId, text(R.string.playback_auto_shuffle), titles(songs.size),
            NodeKind.ACTION, NodeArt.Icon(BrowseIcon.SHUFFLE)))

    private fun songNodes(parentId: String, songs: List<Song>): List<BrowseNode> = songs.map { songNode(parentId, it) }

    // --- Livres audio et podcasts ----------------------------------------------------

    /** Élément de « Continuer l'écoute » : son nœud, et la file qui reprend au bon endroit. */
    private class Resumable(val node: BrowseNode, val song: Song, val queue: BrowseQueue, val lastPlayedSec: Long)

    /**
     * Livres entamés et pas finis, puis épisodes de podcast en cours, le plus récent en tête.
     * Chaque élément reprend le fichier en cours à sa position enregistrée.
     */
    private fun continueListening(): List<Resumable> {
        val saved = source.savedPositions
        val books = source.audiobooks.groupBy { it.folderPath }.mapNotNull { (path, songs) ->
            val files = songs.inBookOrder()
            val progress = BookProgress.of(files, saved) ?: return@mapNotNull null
            if (!progress.started || progress.finished) return@mapNotNull null
            val file = files[progress.fileIndex]
            val start = BookProgress.resumePosition(saved[file.id]?.positionMs ?: 0L, file.durationMs)
            val node = BrowseNode(
                BrowseIds.songInContext(BrowseIds.CAT_CONTINUE, file.id), bookName(path),
                texts.resolve(UiText.Join(listOf(progress.chapterText(), progress.remainingText()))), NodeKind.SONG, NodeArt.OfSong(file),
                groupTitle = text(R.string.playback_auto_audiobooks), progress = progress.toProgress(), song = file,
            )
            Resumable(node, file, BrowseQueue(files, progress.fileIndex, start), progress.lastPlayedSec)
        }
        val episodes = source.podcasts.mapNotNull { episode ->
            val entry = saved[episode.id] ?: return@mapNotNull null
            if (episodeState(entry, episode.durationMs) != EpisodeState.IN_PROGRESS) return@mapNotNull null
            val index = source.podcasts.indexOf(episode)
            val node = episodeNode(BrowseIds.CAT_CONTINUE, episode).copy(groupTitle = "Podcasts")
            Resumable(node, episode, BrowseQueue(source.podcasts, index, entry.positionMs), entry.lastPlayedSec)
        }
        return books.sortedByDescending { it.lastPlayedSec } + episodes.sortedByDescending { it.lastPlayedSec }
    }

    private fun books(): List<BrowseNode> = source.audiobooks.groupBy { it.folderPath }
        .map { (path, songs) ->
            val files = songs.inBookOrder()
            val progress = BookProgress.of(files, source.savedPositions)
            BrowseNode(
                BrowseIds.BOOK_PREFIX + path, bookName(path),
                progress?.statusText()?.let(texts::resolve) ?: texts.resolve(
                    UiText.Join(listOf(UiText.Plural(R.plurals.book_chapters_count, files.size), UiText.Duration(files.sumOf { it.durationMs })))
                ),
                NodeKind.ALBUM, files.firstOrNull()?.let(NodeArt::OfSong), playableStyle = ChildStyle.LIST,
                progress = progress?.toProgress(),
            )
        }
        .sortedBy { it.title.lowercase() }

    /** Progression d'un fichier (chapitre ou épisode) d'après sa position enregistrée. */
    private fun fileProgress(song: Song): Progress {
        val entry = source.savedPositions[song.id]
        return when (episodeState(entry, song.durationMs)) {
            EpisodeState.PLAYED -> Progress(Completion.FULLY_PLAYED, 1f)
            EpisodeState.NEW -> Progress(Completion.NOT_PLAYED, 0f)
            EpisodeState.IN_PROGRESS -> Progress(
                Completion.PARTIALLY_PLAYED,
                if (song.durationMs > 0L) ((entry?.positionMs ?: 0L).toFloat() / song.durationMs).coerceIn(0f, 1f) else 0f,
            )
        }
    }

    private fun BookProgress.toProgress(): Progress = when {
        finished -> Progress(Completion.FULLY_PLAYED, 1f)
        started -> Progress(Completion.PARTIALLY_PLAYED, fraction)
        else -> Progress(Completion.NOT_PLAYED, 0f)
    }

    /** Épisode : son émission, et où en est l'écoute s'il est entamé ou fini. */
    private fun episodeNode(parentId: String, episode: Song): BrowseNode {
        val entry = source.savedPositions[episode.id]
        val state = when (episodeState(entry, episode.durationMs)) {
            EpisodeState.PLAYED -> text(R.string.playback_auto_episode_played)
            EpisodeState.IN_PROGRESS -> text(
                R.string.book_remaining,
                UiText.Duration((episode.durationMs - (entry?.positionMs ?: 0L)).coerceAtLeast(0L)),
            )
            EpisodeState.NEW -> null
        }
        val show = episode.album.ifBlank { episode.displayArtist }.cleanTitle()
        return BrowseNode(BrowseIds.songInContext(parentId, episode.id), episode.title.cleanTitle(),
            listOfNotNull(show, state).joinToString(" · "), NodeKind.SONG, NodeArt.OfSong(episode),
            progress = fileProgress(episode), song = episode)
    }

    private fun bookName(path: String) = path.substringAfterLast('/', path)

    // --- Nœuds ----------------------------------------------------------------------

    private fun songNode(parentId: String, song: Song): BrowseNode {
        // Dans un album, l'album est déjà à l'écran : l'artiste suffit.
        val subtitle = if (parentId.startsWith(BrowseIds.ALBUM_PREFIX)) song.displayArtist.cleanTitle()
        else "${song.displayArtist.cleanTitle()} · ${song.displayAlbum}"
        val inBook = parentId.startsWith(BrowseIds.BOOK_PREFIX)
        val favoriteAction = if (song.id in source.favoriteIds) AutoKeys.ACTION_UNFAVORITE else AutoKeys.ACTION_FAVORITE
        return BrowseNode(BrowseIds.songInContext(parentId, song.id), song.title.cleanTitle(), subtitle,
            NodeKind.SONG, NodeArt.OfSong(song),
            progress = if (inBook) fileProgress(song) else null,
            actions = if (inBook) emptyList() else listOf(favoriteAction, AutoKeys.ACTION_PLAY_NEXT, AutoKeys.ACTION_ADD_TO_QUEUE, AutoKeys.ACTION_SHUFFLE),
            song = song)
    }

    private fun albumNode(album: Album) = BrowseNode(
        BrowseIds.ALBUM_PREFIX + album.id, album.title, album.artist, NodeKind.FOLDER_PLAYABLE,
        NodeArt.OfAlbum(album), playableStyle = ChildStyle.LIST, actions = CONTAINER_ACTIONS,
    )

    private fun artistNode(artist: Artist) = BrowseNode(
        BrowseIds.ARTIST_PREFIX + artist.name, artist.name,
        if (artist.albumCount > 1) "${counted(R.plurals.common_albums_count, artist.albumCount)} · ${titles(artist.songCount)}" else titles(artist.songCount),
        NodeKind.ARTIST, NodeArt.OfArtist(artist), browsableStyle = ChildStyle.GRID, playableStyle = ChildStyle.LIST,
    )

    private fun playlistNode(playlist: Playlist) = BrowseNode(
        BrowseIds.PLAYLIST_PREFIX + playlist.id, playlist.name, titles(playlist.songCount), NodeKind.FOLDER_PLAYABLE,
        mosaic(playlist.songs), playableStyle = ChildStyle.LIST, actions = CONTAINER_ACTIONS,
    )

    private fun mixNode(mix: DailyMix) = BrowseNode(
        BrowseIds.MIX_PREFIX + mix.key, texts.resolve(mix.title), titles(mix.songs.size), NodeKind.FOLDER_PLAYABLE,
        mosaic(mix.songs), playableStyle = ChildStyle.LIST, selfStyle = ChildStyle.GRID, actions = CONTAINER_ACTIONS,
    )

    private fun memoryNode(memory: Memory) = BrowseNode(
        BrowseIds.MEMORY_PREFIX + memory.key, texts.resolve(memory.title), titles(memory.songs.size), NodeKind.FOLDER_PLAYABLE,
        mosaic(memory.songs), playableStyle = ChildStyle.LIST, selfStyle = ChildStyle.GRID, actions = CONTAINER_ACTIONS,
    )

    /** Quatre pochettes d'albums distincts, dans l'ordre des titres. */
    private fun mosaic(songs: List<Song>): NodeArt = NodeArt.Mosaic(songs.distinctBy { it.albumId }.take(4))

    private fun radioNode(station: RadioStation) = BrowseNode(
        BrowseIds.RADIO_PREFIX + station.stationUuid, station.name,
        station.tags.split(',').firstOrNull { it.isNotBlank() }?.trim()?.replaceFirstChar { it.uppercase() }
            ?: station.country.ifBlank { "Webradio" },
        NodeKind.RADIO, NodeArt.OfRadio(station), station = station,
    )

    private fun permissionNeeded() = info(
        "permission", R.string.playback_auto_permission_title, R.string.playback_auto_permission_subtitle,
    )

    private fun emptyFor(parentId: String): BrowseNode = when {
        !source.hasScanned -> info("loading", R.string.playback_auto_loading_title, R.string.playback_auto_loading_subtitle)
        parentId == BrowseIds.TAB_PLAYLISTS -> info("playlists", R.string.playback_auto_playlists_empty_title, R.string.playback_auto_playlists_empty_subtitle)
        parentId == BrowseIds.CAT_FAVORITES -> info("favorites", R.string.playback_auto_favorites_empty_title, R.string.playback_auto_favorites_empty_subtitle)
        source.songs.isEmpty() -> info("empty", R.string.playback_auto_library_empty_title, R.string.playback_auto_library_empty_subtitle)
        else -> info("nothing", R.string.playback_auto_nothing_title, null)
    }

    private fun info(key: String, title: Int, subtitle: Int?) =
        BrowseNode(BrowseIds.INFO_PREFIX + key, text(title), subtitle?.let { text(it) }, NodeKind.INFO, NodeArt.Icon(BrowseIcon.INFO))

    // --- Recherche ------------------------------------------------------------------

    private fun bestArtist(name: String): Artist? = best(source.artists, name) { it.name }
    private fun bestGenre(name: String): Genre? = best(source.genres, name) { it.name }
    private fun bestPlaylist(name: String): Playlist? = best(source.playlists.filter { it.songs.isNotEmpty() }, name) { it.name }

    private fun bestAlbum(title: String, artist: String?): Album? {
        val candidates = if (artist.isNullOrBlank()) source.albums
        else source.albums.filter { fuzzyScore(it.artist, artist) >= MATCH_SCORE }.ifEmpty { source.albums }
        return best(candidates, title) { it.title }
    }

    private fun bestSong(title: String, artist: String?): Song? {
        val candidates = if (artist.isNullOrBlank()) source.songs
        else source.songs.filter { fuzzyScore(it.displayArtist, artist) >= MATCH_SCORE }.ifEmpty { source.songs }
        return best(candidates, title) { it.title.cleanTitle() }
    }

    /** Un titre précis : on le joue dans son album, pour que la suite ait du sens. */
    private fun songWithAlbum(song: Song): BrowseQueue {
        // L'album qui contient le titre : l'id MediaStore d'album peut regrouper des homonymes.
        val album = source.albums.firstOrNull { album -> album.songs.any { it.id == song.id } }
            ?.songs?.sortedWith(compareBy({ it.disc }, { it.track }))
        val index = album?.indexOfFirst { it.id == song.id } ?: -1
        return if (album != null && index >= 0) BrowseQueue(album, index) else BrowseQueue(listOf(song))
    }

    private fun matchingPlaylists(query: String): List<Playlist> =
        source.playlists.filter { it.songs.isNotEmpty() && fuzzyScore(it.name, query) >= MATCH_SCORE }

    private inline fun <T> best(items: List<T>, query: String, minScore: Int = MATCH_SCORE, name: (T) -> String): T? {
        if (query.isBlank()) return null
        var bestItem: T? = null
        var bestScore = 0
        for (item in items) {
            val score = fuzzyScore(name(item), query)
            if (score > bestScore) {
                bestScore = score
                bestItem = item
            }
        }
        return bestItem.takeIf { bestScore >= minScore }
    }

    companion object {
        /** Seuil de [fuzzyScore] au-delà duquel un nom correspond à la demande. */
        const val MATCH_SCORE = 400
        /** Seuil d'une correspondance exacte ou par préfixe : le nom entier de la demande. */
        const val EXACT_SCORE = 800
        private const val SEARCH_LIMIT = 30
        private const val HISTORY_LIMIT = 50

        /** En-têtes de section de l'accueil : identifiants de ressources, résolus par l'arbre. */
        val GROUP_RESUME = R.string.playback_auto_group_resume
        val GROUP_FOR_YOU = R.string.playback_auto_for_you
        val GROUP_SHORTCUTS = R.string.playback_auto_group_shortcuts
        val GROUP_RECENT = R.string.playback_auto_group_recent

        private const val SURPRISE_SIZE = 50
        private const val SURPRISE_FAVORITES = 30
        private const val SURPRISE_PER_ARTIST = 2
        private const val SURPRISE_MIN = 3

        /** Actions d'un contenu entier : album, playlist, genre, mix, souvenir. */
        private val CONTAINER_ACTIONS = listOf(AutoKeys.ACTION_PLAY_NEXT, AutoKeys.ACTION_ADD_TO_QUEUE, AutoKeys.ACTION_SHUFFLE)

        /**
         * Ressource du libellé du bouton de résolution montré par la voiture quand la bibliothèque est
         * inaccessible. Un scan en cours n'est pas une erreur : seule la permission compte.
         */
        fun phoneActionLabel(hasPermission: Boolean): Int? =
            if (hasPermission) null else R.string.playback_auto_open_on_phone
    }
}
