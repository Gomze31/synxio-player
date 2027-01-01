package fr.synxio.player.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        PlaylistRevision::class,
        FavoriteEntity::class,
        PlayStatEntity::class,
        QueueEntity::class,
        PlaybackStateEntity::class,
        LyricsCacheEntity::class,
        ExcludedFolderEntity::class,
        PlayHistoryEntity::class,
        ArtworkColorEntity::class,
        DeviceProfileEntity::class,
        LyricsOffsetEntity::class,
        LoudnessEntity::class,
        AudioFeatureEntity::class,
        RulePlaylistEntity::class,
        PodcastProgressEntity::class,
        AudiobookFolderEntity::class,
        TrackMetaEntity::class,
        OnlineLookupEntity::class,
        AlarmEntity::class,
        SongRatingEntity::class,
        ShowSpeedEntity::class,
        BookmarkEntity::class,
        LibrarySongEntity::class,
        DisplacedSong::class,
        LibraryScanStateEntity::class,
    ],
    version = 19,
    exportSchema = true,
)
abstract class SynxioDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playStatDao(): PlayStatDao
    abstract fun queueDao(): QueueDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun excludedFolderDao(): ExcludedFolderDao
    abstract fun playHistoryDao(): PlayHistoryDao
    abstract fun artworkColorDao(): ArtworkColorDao
    abstract fun deviceProfileDao(): DeviceProfileDao
    abstract fun lyricsOffsetDao(): LyricsOffsetDao
    abstract fun loudnessDao(): LoudnessDao
    abstract fun audioFeatureDao(): AudioFeatureDao
    abstract fun rulePlaylistDao(): RulePlaylistDao
    abstract fun podcastProgressDao(): PodcastProgressDao
    abstract fun audiobookFolderDao(): AudiobookFolderDao
    abstract fun trackMetaDao(): TrackMetaDao
    abstract fun onlineLookupDao(): OnlineLookupDao
    abstract fun alarmDao(): AlarmDao
    abstract fun songRatingDao(): SongRatingDao
    abstract fun showSpeedDao(): ShowSpeedDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun librarySongDao(): LibrarySongDao
    abstract fun relocationDao(): RelocationDao

    companion object {
        const val NAME = "synxio.db"
    }
}
