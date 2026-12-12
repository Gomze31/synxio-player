package fr.synxio.player.data.model

/** Critères de tri disponibles pour la liste des titres. */
enum class SongSort {
    TITLE,
    ARTIST,
    ALBUM,
    DURATION,
    DATE_ADDED,
    DATE_MODIFIED,
    YEAR,
    TRACK,
    SIZE,
    PLAY_COUNT;
}

enum class AlbumSort {
    TITLE,
    ARTIST,
    YEAR,
    SONG_COUNT,
    DATE_ADDED;
}

enum class ArtistSort {
    NAME,
    ALBUM_COUNT,
    SONG_COUNT;
}

/** Comment la file d'attente réagit en fin de morceau / fin de file. */
enum class RepeatMode { OFF, ALL, ONE }

/** Rendu du plein écran « Lecture en cours ». */
enum class NowPlayingSkin {
    IMMERSIVE,
    VINYL,
    CARD,
    MINIMAL;
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED;
}

enum class AccentSource {
    ARTWORK,
    WALLPAPER,
    SYNXIO,
    CUSTOM;
}

enum class LibraryTab {
    SONGS,
    ALBUMS,
    ARTISTS,
    GENRES,
    FOLDERS,
    PODCASTS,
    // « Ambiances » et non « Radios » : l'onglet Radios de la barre basse désigne déjà
    // les webradios, deux sens pour un même mot désorientaient.
    RADIOS,
    PLAYLISTS
}

/**
 * Puce de la Bibliothèque (nom de `LibraryChip`) qui correspond à l'onglet : depuis la 7.0,
 * Podcasts vit dans Livres audio et les Ambiances dans Radios.
 */
val LibraryTab.libraryChipKey: String
    get() = when (this) {
        LibraryTab.SONGS -> "SONGS"
        LibraryTab.ALBUMS -> "ALBUMS"
        LibraryTab.ARTISTS -> "ARTISTS"
        LibraryTab.GENRES -> "GENRES"
        LibraryTab.FOLDERS -> "FOLDERS"
        LibraryTab.PODCASTS -> "AUDIOBOOKS"
        LibraryTab.RADIOS -> "RADIOS"
        LibraryTab.PLAYLISTS -> "PLAYLISTS"
    }
