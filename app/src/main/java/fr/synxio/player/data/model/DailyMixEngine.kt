package fr.synxio.player.data.model

import androidx.compose.runtime.Immutable
import fr.synxio.player.R
import fr.synxio.player.data.db.PlayStatEntity
import kotlin.math.roundToInt
import kotlin.random.Random

enum class DailyMixKind { DAILY, SIMILAR, ARTIST, DISCOVERY, FLOW }

/**
 * Un mix renouvelé chaque jour.
 *
 * À la différence des playlists intelligentes, exhaustives et triées, un mix est court,
 * mélangé et varié : c'est une écoute à lancer telle quelle, pas un inventaire.
 */
@Immutable
data class DailyMix(
    /** Clé stable dans la journée : clé de liste Compose et de navigation. */
    val key: String,
    val kind: DailyMixKind,
    val songs: List<Song>,
    /** Mix d'un artiste ([DailyMixKind.ARTIST]) : son nom, qui est aussi le titre de la carte. */
    val artist: String? = null,
    /** Mix « Dans la lignée de… » ([DailyMixKind.SIMILAR]) : le titre de départ. */
    val seedTitle: String? = null,
    /** Flow du jour : tempo du premier titre, du plus rapide et du dernier, en BPM. */
    val bpmStart: Int = 0,
    val bpmPeak: Int = 0,
    val bpmEnd: Int = 0,
    val count: Int = songs.size,
) {
    /** Titre de la carte, mis en phrase par l'UI dans la langue de l'app. */
    val title: UiText
        get() = when (kind) {
            DailyMixKind.DAILY -> res(R.string.mix_daily_title)
            DailyMixKind.FLOW -> res(R.string.mix_flow_title)
            DailyMixKind.DISCOVERY -> res(R.string.mix_discovery_title)
            DailyMixKind.ARTIST -> artist!!.raw()
            DailyMixKind.SIMILAR -> res(R.string.mix_similar_title, seedTitle!!)
        }

    val subtitle: UiText
        get() = when (kind) {
            DailyMixKind.DAILY -> res(R.string.mix_daily_subtitle)
            DailyMixKind.FLOW -> plural(R.plurals.mix_flow_subtitle, count, count, bpmStart, bpmPeak, bpmEnd)
            DailyMixKind.DISCOVERY -> res(R.string.mix_discovery_subtitle)
            DailyMixKind.ARTIST -> res(R.string.mix_artist_subtitle, artist!!)
            DailyMixKind.SIMILAR -> res(R.string.mix_similar_subtitle)
        }

    val artworkUris get() = songs.asSequence().distinctBy { it.albumId }.take(4).map { it.artworkUri }.toList()
}

/**
 * Compose les mixs du jour à partir de la bibliothèque et des statistiques.
 *
 * Fonction pure : le hasard vient d'une graine tirée du numéro du jour, si bien qu'un mix
 * reste identique toute la journée (on peut y revenir) et change le lendemain. Rien n'est
 * stocké.
 */
object DailyMixEngine {

    const val MIX_SIZE = 25
    const val DAY_MS = 24L * 3600 * 1000
    private const val MIN_SIZE = 8
    private const val MAX_PER_ARTIST = 2
    private const val FAMILIAR_SHARE = 15
    private const val ARTIST_OWN_SONGS = 10
    private const val ARTIST_MIXES = 3
    private const val FLOW_DAYS = 90L
    private const val GOOD_RATING = 4

    /**
     * [similarSeed] et [similar] : titre de départ et voisins sonores déjà calculés par
     * l'analyse du son. Sans eux, le mix « Dans la lignée de… » est simplement absent.
     * [ratings] et [traits] (empreinte 2) nourrissent le « Flow du jour », absent sans eux.
     */
    fun build(
        songs: List<Song>,
        stats: Map<Long, PlayStatEntity>,
        favoriteIds: Set<Long>,
        day: Long,
        similarSeed: Song? = null,
        similar: List<Song> = emptyList(),
        ratings: Map<Long, Int> = emptyMap(),
        traits: Map<String, TrackTraits> = emptyMap(),
    ): List<DailyMix> {
        val pool = songs.filterNot { stats[it.id].isDisliked() }
        if (pool.isEmpty()) return emptyList()
        return buildList {
            add(daily(pool, stats, favoriteIds, day))
            add(flow(pool, stats, favoriteIds, ratings, traits, day))
            if (similarSeed != null) add(similarMix(similarSeed, similar, stats, day))
            addAll(artistMixes(pool, stats, day))
            add(discovery(pool, stats, day))
        }.filter { it.songs.size >= MIN_SIZE }
    }

    // --- Les mixs ----------------------------------------------------------------------

    private fun daily(
        pool: List<Song>,
        stats: Map<Long, PlayStatEntity>,
        favoriteIds: Set<Long>,
        day: Long,
    ): DailyMix {
        val (familiar, fresh) = pool.partition { it.id in favoriteIds || stats.plays(it) >= 2 }
        val random = Random(seed(day, 1))
        val picker = Picker()
        picker.takeFrom(familiar.shuffled(random), FAMILIAR_SHARE)
        picker.takeFrom(fresh.shuffled(random), MIX_SIZE)
        picker.takeFrom(familiar.shuffled(random), MIX_SIZE)
        return DailyMix(
            key = "daily",
            kind = DailyMixKind.DAILY,
            songs = picker.result.shuffled(random).spreadArtists(),
        )
    }

    /**
     * « Flow du jour » : ce que l'utilisateur aime (favoris, bien notés, écoutés ces
     * [FLOW_DAYS] derniers jours) parmi les titres analysés, enchaîné en vague par
     * [FlowEngine]. Filtré par [build] sous [MIN_SIZE] titres analysés.
     */
    private fun flow(
        pool: List<Song>,
        stats: Map<Long, PlayStatEntity>,
        favoriteIds: Set<Long>,
        ratings: Map<Long, Int>,
        traits: Map<String, TrackTraits>,
        day: Long,
    ): DailyMix {
        val cutoff = (day - FLOW_DAYS) * DAY_MS
        val candidates = pool.filter { song ->
            val t = traits[song.path] ?: return@filter false
            t.hasBpm && t.hasKey && (
                song.id in favoriteIds ||
                    (ratings[song.id] ?: 0) >= GOOD_RATING ||
                    (stats[song.id]?.lastPlayedAt ?: 0L) >= cutoff
                )
        }
        val picker = Picker()
        picker.takeFrom(candidates.shuffled(Random(seed(day, 3))), MIX_SIZE)
        val picked = picker.result
        val tracks = picked.mapIndexed { index, song -> song.toFlowTrack(index.toLong(), traits[song.path]) }
        val ordered = FlowEngine.order(tracks, startId = 0L, arc = FlowArc.WAVE).map { picked[it.toInt()] }
        val bpms = ordered.map { traits.getValue(it.path).bpm.roundToInt() }
        return DailyMix(
            key = "flow",
            kind = DailyMixKind.FLOW,
            songs = ordered,
            bpmStart = bpms.firstOrNull() ?: 0,
            bpmPeak = bpms.maxOrNull() ?: 0,
            bpmEnd = bpms.lastOrNull() ?: 0,
        )
    }

    private fun discovery(pool: List<Song>, stats: Map<Long, PlayStatEntity>, day: Long): DailyMix {
        val picker = Picker(maxPerAlbum = 1)
        picker.takeFrom(pool.filter { stats.plays(it) <= 1 }.shuffled(Random(seed(day, 2))), MIX_SIZE)
        return DailyMix(
            key = "discovery",
            kind = DailyMixKind.DISCOVERY,
            songs = picker.result.spreadArtists(),
        )
    }

    /** Un mix par artiste parmi les plus écoutés : ses titres, puis son genre. */
    private fun artistMixes(pool: List<Song>, stats: Map<Long, PlayStatEntity>, day: Long): List<DailyMix> {
        // Regroupés par artiste principal : « Grand Corps Malade ft. Suzane » nourrit le
        // mix de Grand Corps Malade au lieu d'en ouvrir un pour ce seul duo.
        val byArtist = pool
            .filter { it.displayArtist != Song.UNKNOWN_ARTIST }
            .groupBy { it.primaryArtist }
        val top = byArtist
            .mapValues { (_, list) -> list.sumOf { stats.plays(it) } }
            .filterValues { it > 0 }
            .entries
            .sortedByDescending { it.value }
            .take(ARTIST_MIXES)
            .map { it.key }

        return top.mapIndexed { index, artist ->
            val random = Random(seed(day, 10 + index))
            val own = byArtist.getValue(artist).shuffled(random).take(ARTIST_OWN_SONGS)
            val genres = own.mapNotNull { it.genre?.takeIf(String::isNotBlank)?.lowercase() }.toSet()
            val others = pool.filter { it.primaryArtist != artist }
            val (sameGenre, rest) = others.partition { it.genre?.lowercase() in genres }

            val picker = Picker()
            picker.result += own
            picker.takeFrom(sameGenre.shuffled(random), MIX_SIZE)
            picker.takeFrom(rest.shuffled(random), MIX_SIZE)
            DailyMix(
                key = "artist-$artist",
                kind = DailyMixKind.ARTIST,
                songs = picker.result.shuffled(random).spreadArtists(),
                artist = artist,
            )
        }
    }

    private fun similarMix(
        seed: Song,
        similar: List<Song>,
        stats: Map<Long, PlayStatEntity>,
        day: Long,
    ): DailyMix {
        val picker = Picker()
        picker.result += seed
        picker.takeFrom(similar.filterNot { it.id == seed.id || stats[it.id].isDisliked() }, MIX_SIZE)
        return DailyMix(
            key = "similar-${seed.id}-$day",
            kind = DailyMixKind.SIMILAR,
            songs = picker.result,
            seedTitle = seed.title,
        )
    }

    // --- Outils ------------------------------------------------------------------------

    /** Accumule des titres sans doublon, en limitant chaque artiste (et album, au besoin). */
    private class Picker(private val maxPerAlbum: Int = Int.MAX_VALUE) {
        val result = ArrayList<Song>(MIX_SIZE)

        fun takeFrom(candidates: List<Song>, upTo: Int) {
            for (song in candidates) {
                if (result.size >= upTo || result.size >= MIX_SIZE) return
                if (result.any { it.id == song.id }) continue
                if (result.count { it.displayArtist == song.displayArtist } >= MAX_PER_ARTIST) continue
                if (result.count { it.albumId == song.albumId } >= maxPerAlbum) continue
                result += song
            }
        }
    }

    /**
     * Évite deux titres du même artiste d'affilée quand c'est possible.
     *
     * À chaque place, parmi les titres d'un autre artiste que le précédent, on sert celui
     * dont l'artiste a le plus de titres en attente : le prendre au hasard laissait souvent
     * deux titres du même artiste pour la fin, forcés de se suivre.
     */
    private fun List<Song>.spreadArtists(): List<Song> {
        val remaining = toMutableList()
        val out = ArrayList<Song>(size)
        while (remaining.isNotEmpty()) {
            val last = out.lastOrNull()?.displayArtist
            val waiting = remaining.groupingBy { it.displayArtist }.eachCount()
            val index = remaining.indices
                .filter { remaining[it].displayArtist != last }
                .maxByOrNull { waiting.getValue(remaining[it].displayArtist) }
                ?: 0
            out += remaining.removeAt(index)
        }
        return out
    }

    /** L'artiste avant « feat. », « ft. », « & » ou une virgule. */
    private val Song.primaryArtist: String
        get() = displayArtist.split(COLLAB_SPLIT).first().trim().ifEmpty { displayArtist }

    private val COLLAB_SPLIT = Regex("""(?i)\s+(?:feat\.?|ft\.?|featuring|&)\s+|,\s*""")

    private fun Map<Long, PlayStatEntity>.plays(song: Song) = this[song.id]?.playCount ?: 0

    /** Même critère que « Souvent zappés » et que l'aléatoire de la bibliothèque. */
    private fun PlayStatEntity?.isDisliked() = this != null && skipCount >= 2 && skipCount > playCount

    private fun seed(day: Long, salt: Int): Long = day * 1_000 + salt
}
