package fr.synxio.player.data.repo

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.core.prefs.SettingsRepository
import fr.synxio.player.data.db.FavoriteEntity
import fr.synxio.player.data.db.PlayHistoryEntity
import fr.synxio.player.data.db.PlayStatEntity
import fr.synxio.player.data.db.PlaylistEntity
import fr.synxio.player.data.db.PlaylistSongEntity
import fr.synxio.player.data.model.BackupData
import fr.synxio.player.data.model.BackupFavorite
import fr.synxio.player.data.model.BackupPlayHistory
import fr.synxio.player.data.model.BackupRating
import fr.synxio.player.data.model.BackupPlayStat
import fr.synxio.player.data.model.BackupPlaylist
import fr.synxio.player.data.model.BackupPlaylistSong
import fr.synxio.player.data.model.BackupSettings
import fr.synxio.player.data.db.SynxioDatabase
import fr.synxio.player.di.ApplicationScope
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.buffer
import okio.sink
import okio.source
import fr.synxio.player.data.model.Song
import java.io.IOException
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository pour gérer la sauvegarde et la restauration des données.
 */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playlistRepository: PlaylistRepository,
    private val musicRepository: MusicRepository,
    private val favoriteDao: fr.synxio.player.data.db.FavoriteDao,
    private val playStatDao: fr.synxio.player.data.db.PlayStatDao,
    private val playHistoryDao: fr.synxio.player.data.db.PlayHistoryDao,
    private val songRatingDao: fr.synxio.player.data.db.SongRatingDao,
    private val podcastProgressDao: fr.synxio.player.data.db.PodcastProgressDao,
    private val bookmarkDao: fr.synxio.player.data.db.BookmarkDao,
    private val settingsRepository: SettingsRepository,
    private val database: SynxioDatabase,
    @ApplicationScope private val scope: CoroutineScope
) {

    /**
     * Lit un fichier de sauvegarde en refusant tout ce qui dépasse [MAX_BACKUP_BYTES] :
     * la taille annoncée est vérifiée d'abord, puis la lecture elle-même est bornée
     * (un fournisseur de contenu peut mentir ou ne pas connaître la taille).
     */
    private fun readBackupText(uri: Uri): String {
        val declared = runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        }.getOrNull()
        if (declared != null && declared > MAX_BACKUP_BYTES) {
            throw IOException(str(R.string.tools_backup_error_too_large))
        }
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IOException(str(R.string.tools_backup_error_open_input))
        return input.use { readCappedLocalized(it, MAX_BACKUP_BYTES) }.toString(Charsets.UTF_8)
    }

    /** Texte de l'app dans la langue choisie : ces messages d'erreur finissent dans la snackbar. */
    private fun str(@StringRes id: Int): String = AppLocale.localized(context).getString(id)

    /** [readCapped], avec un message lisible par l'utilisateur quand la limite est dépassée. */
    private fun readCappedLocalized(input: java.io.InputStream, maxBytes: Long): ByteArray =
        try {
            readCapped(input, maxBytes)
        } catch (e: TooLargeException) {
            throw IOException(str(R.string.tools_backup_error_too_large), e)
        }

    /** Lecture bornée dépassée : distinguée des autres erreurs d'E/S pour être traduite. */
    internal class TooLargeException : IOException("File too large")

    internal companion object {
        /** 20 Mo : très au-delà d'une sauvegarde réelle (quelques centaines de Ko). */
        const val MAX_BACKUP_BYTES = 20L * 1024 * 1024

        /** Lit au plus [maxBytes] octets ; au-delà, lève une IOException. */
        fun readCapped(input: java.io.InputStream, maxBytes: Long): ByteArray {
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxBytes) throw TooLargeException()
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }
    }

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    /**
     * Exporte toutes les données vers un fichier.
     */
    suspend fun exportToFile(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                // Collecter toutes les données
                // Lues en base, pas dans le flux de l'écran : celui-ci démarre vide et ne garde que
                // les titres présents dans la bibliothèque (carte SD retirée = playlist amputée).
                val playlistDao = database.playlistDao()
                val playlists = playlistDao.observePlaylists().first()
                val entriesByPlaylist = playlistDao.observeAllEntries().first().groupBy { it.playlistId }
                val favorites = favoriteDao.observeAll().first()
                val stats = playStatDao.observeAll().first()
                val history = playHistoryDao.observeAll().first()
                val ratings = songRatingDao.observeAll().first()
                val positions = podcastProgressDao.observeAll().first()
                val bookmarks = bookmarkDao.all()
                val settings = settingsRepository.settings.first()

                // Convertir en format BackupData
                val backupData = BackupData(
                    version = 1,
                    exportedAt = System.currentTimeMillis(),
                    playlists = playlists.map { playlist ->
                        BackupPlaylist(
                            id = playlist.id,
                            name = playlist.name,
                            createdAt = playlist.createdAt,
                            updatedAt = playlist.updatedAt,
                            songs = entriesByPlaylist[playlist.id].orEmpty()
                                .sortedBy { it.position }
                                .mapIndexed { index, entry ->
                                    BackupPlaylistSong(
                                        songId = entry.songId,
                                        songPath = entry.songPath,
                                        position = index
                                    )
                                }
                        )
                    },
                    favorites = favorites.map { favorite ->
                        BackupFavorite(
                            songId = favorite.songId,
                            songPath = favorite.songPath,
                            addedAt = favorite.addedAt
                        )
                    },
                    stats = stats.map { stat ->
                        BackupPlayStat(
                            songId = stat.songId,
                            songPath = stat.songPath,
                            playCount = stat.playCount,
                            skipCount = stat.skipCount,
                            lastPlayedAt = stat.lastPlayedAt,
                            totalListenedMs = stat.totalListenedMs
                        )
                    },
                    history = history.map { historyItem ->
                        BackupPlayHistory(
                            songId = historyItem.songId,
                            songPath = historyItem.songPath,
                            playedAt = historyItem.playedAt,
                            listenedMs = historyItem.listenedMs
                        )
                    },
                    ratings = ratings.map { rating ->
                        BackupRating(
                            songId = rating.songId,
                            songPath = rating.songPath,
                            stars = rating.stars,
                            updatedAt = rating.updatedAt,
                        )
                    },
                    // Les positions ne gardent que l'identifiant : le chemin vient de la bibliothèque.
                    positions = ListeningBackup.export(positions) { id -> musicRepository.songById(id)?.path },
                    bookmarks = ListeningBackup.export(bookmarks),
                    settings = BackupSettings(
                        themeMode = settings.themeMode.name,
                        accentSource = settings.accentSource.name,
                        nowPlayingSkin = settings.nowPlayingSkin.name,
                        primaryColor = settings.primaryColor.takeIf { it.isNotBlank() },
                        secondaryColor = settings.secondaryColor.takeIf { it.isNotBlank() }
                    )
                )

                // Écrire dans le fichier
                val jsonString = json.encodeToString(backupData)
                outputStream.bufferedWriter().use { writer ->
                    writer.write(jsonString)
                }
            } ?: throw IOException(str(R.string.tools_backup_error_open_output))
        }
    }

    /**
     * Importe les données depuis un fichier.
     */
    suspend fun importFromFile(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            run {
                // Taille plafonnée : un fichier énorme ne doit pas saturer la mémoire.
                val jsonString = readBackupText(uri)

                val backupData = json.decodeFromString<BackupData>(jsonString)

                // Noms déjà présents, lus avant la transaction : une playlist du même nom
                // n'est pas recréée lors d'un second import du même fichier.
                val existingNames = database.playlistDao().observePlaylists().first()
                    .map { it.name }
                    .toMutableSet()
                // Les ids MediaStore changent d'un téléphone à l'autre et après une réinstallation :
                // le chemin fait foi, l'id ne sert que si le chemin est inconnu et ne désigne pas
                // un autre fichier.
                val restoreLibrary = musicRepository.library.value
                val restoreSongs = restoreLibrary.songs + restoreLibrary.podcasts + restoreLibrary.audiobooks
                val songsById = restoreSongs.associateBy { it.id }
                val songsByPath = restoreSongs.associateBy { it.path }
                fun resolveId(id: Long, path: String): Long? {
                    songsByPath[path]?.let { return it.id }
                    val atId = songsById[id]
                    return if (atId == null || path.isBlank() || atId.path == path) id else null
                }

                // Base de données : tout ou rien. Une erreur au milieu de l'import
                // n'y laisse pas de données à moitié restaurées.
                database.withTransaction {

                // Restaurer les playlists
                backupData.playlists.forEach { backupPlaylist ->
                    if (!existingNames.add(backupPlaylist.name)) return@forEach
                    // Trouver les chansons correspondantes dans la bibliothèque
                    val songs = backupPlaylist.songs.sortedBy { it.position }.mapNotNull { backupSong ->
                        resolveId(backupSong.songId, backupSong.songPath)?.let(songsById::get)
                    }
                    playlistRepository.create(
                        name = backupPlaylist.name,
                        songs = songs
                    )
                }

                // Restaurer les favoris
                backupData.favorites.forEach { backupFavorite ->
                    favoriteDao.add(
                        FavoriteEntity(
                            songId = resolveId(backupFavorite.songId, backupFavorite.songPath) ?: return@forEach,
                            songPath = backupFavorite.songPath,
                            addedAt = backupFavorite.addedAt
                        )
                    )
                }

                // Restaurer les statistiques
                backupData.stats.forEach { backupStat ->
                    playStatDao.upsert(
                        PlayStatEntity(
                            songId = resolveId(backupStat.songId, backupStat.songPath) ?: return@forEach,
                            songPath = backupStat.songPath,
                            playCount = backupStat.playCount,
                            skipCount = backupStat.skipCount,
                            lastPlayedAt = backupStat.lastPlayedAt,
                            totalListenedMs = backupStat.totalListenedMs
                        )
                    )
                }

                // Restaurer l'historique
                backupData.history.forEach { backupHistory ->
                    playHistoryDao.add(
                        PlayHistoryEntity(
                            songId = resolveId(backupHistory.songId, backupHistory.songPath) ?: return@forEach,
                            songPath = backupHistory.songPath,
                            playedAt = backupHistory.playedAt,
                            listenedMs = backupHistory.listenedMs,
                            durationMs = 0 // On ne peut pas restaurer la durée
                        )
                    )
                }

                // Restaurer les notes (absentes des sauvegardes d'avant la 5.5)
                backupData.ratings.forEach { backupRating ->
                    songRatingDao.put(
                        fr.synxio.player.data.db.SongRatingEntity(
                            songId = resolveId(backupRating.songId, backupRating.songPath) ?: return@forEach,
                            songPath = backupRating.songPath,
                            stars = backupRating.stars.coerceIn(1, 5),
                            updatedAt = backupRating.updatedAt,
                        )
                    )
                }

                // Positions de reprise et signets : retrouvés par chemin, jamais en recul.
                val library = musicRepository.library.value
                val everySong = library.songs + library.podcasts + library.audiobooks
                val idByPath = everySong.associate { it.path to it.id }
                val knownIds = everySong.mapTo(HashSet()) { it.id }
                val existingPositions = podcastProgressDao.observeAll().first().associateBy { it.songId }
                podcastProgressDao.saveAll(
                    ListeningBackup.positionsToRestore(backupData.positions, existingPositions, idByPath::get, knownIds)
                )
                ListeningBackup.bookmarksToRestore(backupData.bookmarks, bookmarkDao.all(), idByPath::get, knownIds)
                    .forEach { bookmarkDao.insert(it) }

                } // fin de la transaction

                // Restaurer les réglages
                backupData.settings?.let { backupSettings ->
                    // Appliquer les réglages un par un
                    try {
                        val themeMode = fr.synxio.player.data.model.ThemeMode.valueOf(backupSettings.themeMode)
                        settingsRepository.setThemeMode(themeMode)
                    } catch (e: IllegalArgumentException) {
                        // Ignorer si le thème n'est pas valide
                    }

                    try {
                        val accentSource = fr.synxio.player.data.model.AccentSource.valueOf(backupSettings.accentSource)
                        settingsRepository.setAccentSource(accentSource)
                    } catch (e: IllegalArgumentException) {
                        // Ignorer si la source n'est pas valide
                    }

                    try {
                        val nowPlayingSkin = fr.synxio.player.data.model.NowPlayingSkin.valueOf(backupSettings.nowPlayingSkin)
                        settingsRepository.setNowPlayingSkin(nowPlayingSkin)
                    } catch (e: IllegalArgumentException) {
                        // Ignorer si le skin n'est pas valide
                    }

                    backupSettings.primaryColor?.let { color ->
                        try {
                            val themeColor = fr.synxio.player.data.model.ThemeColor.entries
                                .find { it.value == color }
                                ?: fr.synxio.player.data.model.ThemeColor.DEFAULT
                            settingsRepository.setPrimaryColor(themeColor.value)
                        } catch (e: Exception) {
                            // Ignorer
                        }
                    }

                    backupSettings.secondaryColor?.let { color ->
                        try {
                            val themeColor = fr.synxio.player.data.model.ThemeColor.entries
                                .find { it.value == color }
                                ?: fr.synxio.player.data.model.ThemeColor.entries[1]
                            settingsRepository.setSecondaryColor(themeColor.value)
                        } catch (e: Exception) {
                            // Ignorer
                        }
                    }
                }
            }
            Unit
        }
    }

    /**
     * Crée un nom de fichier de sauvegarde par défaut.
     */
    fun getDefaultBackupFilename(): String {
        val timestamp = System.currentTimeMillis()
        return "synxio_backup_$timestamp.synxio"
    }

    /**
     * Vérifie si un fichier est un fichier de sauvegarde Synxio valide.
     */
    suspend fun isValidBackupFile(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val backupData = json.decodeFromString<BackupData>(readBackupText(uri))
            // Vérifier que le fichier contient les champs attendus
            backupData.version == 1
        }.getOrDefault(false)
    }

    /**
     * Récupère les informations sur le fichier de sauvegarde.
     */
    suspend fun getBackupInfo(uri: Uri): Result<BackupInfo> = withContext(Dispatchers.IO) {
        runCatching {
            run {
                val backupData = json.decodeFromString<BackupData>(readBackupText(uri))

                // Compter les éléments
                val playlistCount = backupData.playlists.size
                val favoriteCount = backupData.favorites.size
                val statsCount = backupData.stats.size
                val historyCount = backupData.history.size

                // Formater la date
                val exportedDate = java.text.SimpleDateFormat.getDateTimeInstance()
                    .format(java.util.Date(backupData.exportedAt))

                BackupInfo(
                    uri = uri,
                    version = backupData.version,
                    exportedAt = exportedDate,
                    playlistCount = playlistCount,
                    favoriteCount = favoriteCount,
                    statsCount = statsCount,
                    historyCount = historyCount,
                    hasSettings = backupData.settings != null
                )
            }
        }
    }

    /**
     * Informations sur un fichier de sauvegarde.
     */
    data class BackupInfo(
        val uri: Uri,
        val version: Int,
        val exportedAt: String,
        val playlistCount: Int,
        val favoriteCount: Int,
        val statsCount: Int,
        val historyCount: Int,
        val hasSettings: Boolean
    ) {
        val totalItems: Int get() = playlistCount + favoriteCount + statsCount + historyCount
    }

    /**
     * Efface toutes les données locales.
     */
    suspend fun clearAllData(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            // Supprimer toutes les playlists
            playlistRepository.playlists.value.forEach { playlist ->
                playlistRepository.delete(playlist.id)
            }

            // Supprimer tous les favoris
            // first() et non first { isNotEmpty() } : sans favori, ce dernier ne rendait
            // jamais la main et la suite (stats, historique, réglages) n'était pas effacée.
            favoriteDao.observeAll().first().forEach { favorite ->
                favoriteDao.remove(favorite.songId)
            }

            // Supprimer toutes les statistiques
            playStatDao.clear()

            // Supprimer tout l'historique
            playHistoryDao.clear()

            // Réinitialiser les réglages aux valeurs par défaut
            settingsRepository.setThemeMode(fr.synxio.player.data.model.ThemeMode.SYSTEM)
            settingsRepository.setAccentSource(fr.synxio.player.data.model.AccentSource.ARTWORK)
            settingsRepository.setNowPlayingSkin(fr.synxio.player.data.model.NowPlayingSkin.IMMERSIVE)
        }
    }

    /**
     * Exporte [playlist] au format M3U8 (UTF-8, chemins absolus) dans [uri].
     * Le texte est produit par [M3u8Format.write], testé hors Android.
     */
    suspend fun exportPlaylistToM3u8(playlist: fr.synxio.player.data.model.Playlist, uri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // "wt" : on tronque, sinon un fichier plus court que l'ancien garderait sa fin.
                context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                    writer.write(M3u8Format.write(playlist.name, playlist.songs))
                } ?: throw IOException(str(R.string.tools_backup_error_open_output))
            }
        }

    /** Bilan d'un import M3U8 : titres retrouvés dans la bibliothèque sur entrées lues. */
    data class M3u8ImportReport(val playlistName: String, val found: Int, val total: Int)

    /**
     * Importe un fichier M3U/M3U8 et crée une playlist avec les titres retrouvés dans la
     * bibliothèque. La lecture est bornée (une playlist réelle pèse quelques Ko) et le nom
     * est rendu unique pour ne jamais fusionner avec une playlist existante.
     */
    suspend fun importM3u8File(uri: Uri, playlistName: String): Result<M3u8ImportReport> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: throw IOException(str(R.string.tools_backup_error_open_input))
                val text = input.use { readCappedLocalized(it, M3u8Format.MAX_BYTES) }.toString(Charsets.UTF_8)
                val parsed = M3u8Format.parse(text)
                if (parsed.entries.isEmpty()) throw IOException(str(R.string.tools_backup_error_m3u_empty))

                val library = musicRepository.library.value
                if (!library.hasScanned) {
                    throw IOException(str(R.string.tools_backup_error_library_loading))
                }
                val songs = M3u8Format.match(parsed.entries, library.songs)
                if (songs.isEmpty()) {
                    throw IOException(str(R.string.tools_backup_error_m3u_no_match))
                }
                val name = playlistRepository.uniqueName(
                    playlistName.trim().ifBlank { parsed.name ?: str(R.string.tools_backup_imported_playlist_default) }
                )
                playlistRepository.create(name, songs)
                M3u8ImportReport(name, songs.size, parsed.entries.size)
            }
        }
}

/**
 * Lecture et écriture du format M3U8, sans dépendance Android pour être testées en JVM.
 */
internal object M3u8Format {
    /** 2 Mo : une playlist de plusieurs milliers de titres tient dans quelques centaines de Ko. */
    const val MAX_BYTES = 2L * 1024 * 1024

    data class Parsed(val name: String?, val entries: List<String>)

    /** Texte M3U8 étendu : en-tête, nom de playlist, puis `#EXTINF` + chemin par titre. */
    fun write(playlistName: String, songs: List<Song>): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#PLAYLIST:${playlistName.singleLine()}")
        songs.forEach { song ->
            appendLine("#EXTINF:${song.durationMs / 1000},${song.displayArtist.singleLine()} - ${song.title.singleLine()}")
            appendLine(song.path)
        }
    }

    /**
     * Extrait le nom (`#PLAYLIST:`) et les entrées (lignes non commentées). Tolère le BOM,
     * les fins de ligne Windows, les séparateurs `\` et les URI `file://` encodées.
     */
    fun parse(text: String): Parsed {
        var name: String? = null
        val entries = mutableListOf<String>()
        text.removePrefix(BOM).lineSequence().forEach { raw ->
            val line = raw.trim()
            when {
                line.isEmpty() -> Unit
                line.startsWith("#PLAYLIST:") -> name = line.removePrefix("#PLAYLIST:").trim().ifBlank { null }
                line.startsWith("#") -> Unit
                else -> entries += normalize(line)
            }
        }
        return Parsed(name, entries)
    }

    /**
     * Associe chaque entrée à un titre de [library]. Chemin exact d'abord ; sinon, parmi les
     * titres de même nom de fichier, celui dont le chemin partage le plus de dossiers finaux
     * avec l'entrée : une playlist venue d'un autre appareil (`/sdcard/Music/…` contre
     * `/storage/emulated/0/Music/…`) ou relative (`Artiste/titre.mp3`) retrouve ainsi le
     * bon fichier. Les entrées introuvables sont ignorées et l'ordre est conservé.
     */
    fun match(entries: List<String>, library: List<Song>): List<Song> {
        val byPath = library.associateBy { it.path }
        val byFileName = library.groupBy { it.fileName.lowercase() }
        return entries.mapNotNull { entry ->
            byPath[entry] ?: run {
                val segments = entry.lowercase().split('/').filter { it.isNotEmpty() && it != "." }
                val candidates = byFileName[segments.lastOrNull()].orEmpty()
                when {
                    candidates.size == 1 -> candidates.first()
                    // Plusieurs fichiers du même nom (« 01.mp3 ») : on exige au moins le
                    // dossier parent en commun, sinon on prendrait un titre au hasard.
                    else -> candidates
                        .map { it to commonSuffix(segments, it.path.lowercase().split('/')) }
                        .filter { it.second >= 2 }
                        .maxByOrNull { it.second }
                        ?.first
                }
            }
        }.distinctBy { it.id }
    }

    private fun commonSuffix(a: List<String>, b: List<String>): Int {
        var n = 0
        while (n < a.size && n < b.size && a[a.size - 1 - n] == b[b.size - 1 - n]) n++
        return n
    }

    private fun normalize(entry: String): String {
        val path = entry.replace('\\', '/')
        if (!path.startsWith("file:", ignoreCase = true)) return path
        // file:///chemin, file://hôte/chemin ou file:/chemin → /chemin
        val withoutScheme = path.substring("file:".length)
        val absolute = if (withoutScheme.startsWith("//")) {
            "/" + withoutScheme.removePrefix("//").substringAfter('/', "")
        } else withoutScheme
        // "+" est littéral dans une URI de fichier : on le protège du décodage de formulaire.
        return runCatching { URLDecoder.decode(absolute.replace("+", "%2B"), "UTF-8") }.getOrDefault(absolute)
    }

    private fun String.singleLine(): String = replace('\n', ' ').replace('\r', ' ')

    // Échappé : un BOM littéral au milieu d'un fichier source est rejeté par le lint.
    private val BOM = Char(0xFEFF).toString()
}
