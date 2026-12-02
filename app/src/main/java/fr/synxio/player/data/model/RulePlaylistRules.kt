package fr.synxio.player.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Ce sur quoi une règle porte. [operators] borne ce que l'éditeur a le droit de proposer :
 * « favori contient » ne doit jamais pouvoir être composé.
 *
 * `operators` est une propriété **calculée** et non un paramètre du constructeur : des
 * constantes top-level passées aux entrées d'enum seraient encore nulles si `RuleField`
 * est chargée avant les propriétés du fichier.
 */
enum class RuleField {
    TITLE,
    ARTIST,
    ALBUM,
    ALBUM_ARTIST,
    GENRE,
    FOLDER,
    FORMAT,
    YEAR,
    DURATION,
    PLAY_COUNT,
    SKIP_COUNT,
    BITRATE,
    LAST_PLAYED,
    DATE_ADDED,
    FAVORITE,
    /** Note de 0 (aucune) à 5 étoiles. */
    RATING,
    /** Tempo mesuré par l'analyse de fond (empreinte 2) ; titres non analysés exclus. */
    BPM,
    /** Énergie 0–100 (empreinte 2). */
    ENERGY,
    /** Tonalité : « la mineur », « 8A », ou « mineur » / « majeur » avec « contient ». */
    KEY;

    val operators: List<RuleOperator>
        get() = when (this) {
            TITLE, ARTIST, ALBUM, ALBUM_ARTIST, GENRE, FOLDER, FORMAT, KEY -> TEXT_OPS
            YEAR, DURATION, PLAY_COUNT, SKIP_COUNT, BITRATE, RATING, BPM, ENERGY -> NUMBER_OPS
            LAST_PLAYED, DATE_ADDED -> DATE_OPS
            FAVORITE -> BOOL_OPS
        }
}

enum class RuleOperator {
    CONTAINS,
    NOT_CONTAINS,
    EQUALS,
    NOT_EQUALS,
    STARTS_WITH,
    GREATER_THAN,
    LESS_THAN,
    IN_LAST_DAYS,
    NOT_IN_LAST_DAYS,
    IS_TRUE,
    IS_FALSE,
}

private val TEXT_OPS = listOf(
    RuleOperator.CONTAINS, RuleOperator.NOT_CONTAINS,
    RuleOperator.EQUALS, RuleOperator.NOT_EQUALS, RuleOperator.STARTS_WITH,
)
private val NUMBER_OPS = listOf(
    RuleOperator.EQUALS, RuleOperator.NOT_EQUALS,
    RuleOperator.GREATER_THAN, RuleOperator.LESS_THAN,
)
private val DATE_OPS = listOf(RuleOperator.IN_LAST_DAYS, RuleOperator.NOT_IN_LAST_DAYS)
private val BOOL_OPS = listOf(RuleOperator.IS_TRUE, RuleOperator.IS_FALSE)

@Serializable
data class SmartRule(
    val field: RuleField,
    val operator: RuleOperator,
    val value: String,
)

enum class SmartSort {
    TITLE,
    ARTIST,
    ALBUM,
    YEAR,
    DATE_ADDED,
    PLAY_COUNT,
    LAST_PLAYED,
    RANDOM,
    BPM,
    ENERGY,
    /** Enchaînement Flow (tempo, tonalité, énergie) après filtrage ; `descending` ignoré. */
    FLOW,
}

/**
 * Le jeu de règles d'une playlist créée par l'utilisateur.
 *
 * Toutes nos playlists sont créées par l'utilisateur — contrairement à l'ancienne
 * branche, il n'y a ici aucun preset à distinguer : `main` a déjà les siens dans
 * `SmartPlaylistRepository`.
 */
@Serializable
data class RulePlaylistRules(
    val rules: List<SmartRule> = emptyList(),
    /** true = toutes les règles (ET), false = au moins une (OU). */
    val matchAll: Boolean = true,
    val sort: SmartSort = SmartSort.TITLE,
    val descending: Boolean = false,
    val limit: Int? = null,
    /**
     * Groupe « l'un de » : un titre passe s'il remplit au moins une de ces alternatives,
     * en plus des [rules]. Vide = pas de contrainte. Sert aux genres multiples dictés
     * (« rock ou métal ») comme à l'éditeur manuel. Absent des JSON 5.x : défaut vide ;
     * dernier paramètre pour garder les constructions positionnelles existantes.
     */
    val anyOf: List<SmartRule> = emptyList(),
) {
    fun toJson(): String = JSON.encodeToString(serializer(), this)

    companion object {
        private val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        /**
         * Un JSON illisible (base éditée à la main, format changé entre deux versions)
         * ne doit pas faire planter l'écran des playlists : on retombe sur des règles
         * vides, l'utilisateur voit une playlist sans critère et peut la corriger.
         */
        fun fromJson(json: String): RulePlaylistRules =
            runCatching { JSON.decodeFromString(serializer(), json) }
                .getOrDefault(RulePlaylistRules())
    }
}
