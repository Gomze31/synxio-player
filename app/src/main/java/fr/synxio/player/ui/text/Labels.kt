package fr.synxio.player.ui.text

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import fr.synxio.player.data.model.AccentSource
import fr.synxio.player.data.model.AlbumSort
import fr.synxio.player.data.model.ArtistSort
import fr.synxio.player.data.model.DayPart
import fr.synxio.player.data.model.EqCategory
import fr.synxio.player.data.model.EqCurve
import fr.synxio.player.data.model.FlowArc
import fr.synxio.player.data.model.LibraryTab
import fr.synxio.player.data.model.NowPlayingSkin
import fr.synxio.player.data.model.RecapPeriod
import fr.synxio.player.data.model.RuleField
import fr.synxio.player.data.model.RuleOperator
import fr.synxio.player.data.model.SmartSort
import fr.synxio.player.data.model.SongSort
import fr.synxio.player.data.model.StatsPeriod
import fr.synxio.player.data.model.TempoBand
import fr.synxio.player.data.model.TextSize
import fr.synxio.player.data.model.ThemeColor
import fr.synxio.player.data.model.ThemeMode

/**
 * Libellés des enums de `data/model`. Le modèle ne porte aucune phrase ; chaque `when` est
 * exhaustif : ajouter une valeur à un enum casse la compilation ici, jamais l'écran.
 */

@StringRes fun SongSort.labelRes(): Int = when (this) {
    SongSort.TITLE -> R.string.enum_songsort_title
    SongSort.ARTIST -> R.string.enum_songsort_artist
    SongSort.ALBUM -> R.string.enum_songsort_album
    SongSort.DURATION -> R.string.enum_songsort_duration
    SongSort.DATE_ADDED -> R.string.enum_songsort_date_added
    SongSort.DATE_MODIFIED -> R.string.enum_songsort_date_modified
    SongSort.YEAR -> R.string.enum_songsort_year
    SongSort.TRACK -> R.string.enum_songsort_track
    SongSort.SIZE -> R.string.enum_songsort_size
    SongSort.PLAY_COUNT -> R.string.enum_songsort_play_count
}
@Composable fun SongSort.label(): String = stringResource(labelRes())
fun SongSort.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun AlbumSort.labelRes(): Int = when (this) {
    AlbumSort.TITLE -> R.string.enum_albumsort_title
    AlbumSort.ARTIST -> R.string.enum_albumsort_artist
    AlbumSort.YEAR -> R.string.enum_albumsort_year
    AlbumSort.SONG_COUNT -> R.string.enum_albumsort_song_count
    AlbumSort.DATE_ADDED -> R.string.enum_albumsort_date_added
}
@Composable fun AlbumSort.label(): String = stringResource(labelRes())
fun AlbumSort.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun ArtistSort.labelRes(): Int = when (this) {
    ArtistSort.NAME -> R.string.enum_artistsort_name
    ArtistSort.ALBUM_COUNT -> R.string.enum_artistsort_album_count
    ArtistSort.SONG_COUNT -> R.string.enum_artistsort_song_count
}
@Composable fun ArtistSort.label(): String = stringResource(labelRes())
fun ArtistSort.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun NowPlayingSkin.labelRes(): Int = when (this) {
    NowPlayingSkin.IMMERSIVE -> R.string.enum_skin_immersive
    NowPlayingSkin.VINYL -> R.string.enum_skin_vinyl
    NowPlayingSkin.CARD -> R.string.enum_skin_card
    NowPlayingSkin.MINIMAL -> R.string.enum_skin_minimal
}
@Composable fun NowPlayingSkin.label(): String = stringResource(labelRes())
fun NowPlayingSkin.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.enum_thememode_system
    ThemeMode.LIGHT -> R.string.enum_thememode_light
    ThemeMode.DARK -> R.string.enum_thememode_dark
    ThemeMode.AMOLED -> R.string.enum_thememode_amoled
}
@Composable fun ThemeMode.label(): String = stringResource(labelRes())
fun ThemeMode.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun AccentSource.labelRes(): Int = when (this) {
    AccentSource.ARTWORK -> R.string.enum_accent_artwork
    AccentSource.WALLPAPER -> R.string.enum_accent_wallpaper
    AccentSource.SYNXIO -> R.string.enum_accent_synxio
    AccentSource.CUSTOM -> R.string.enum_accent_custom
}
@Composable fun AccentSource.label(): String = stringResource(labelRes())
fun AccentSource.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun LibraryTab.labelRes(): Int = when (this) {
    LibraryTab.SONGS -> R.string.enum_librarytab_songs
    LibraryTab.ALBUMS -> R.string.enum_librarytab_albums
    LibraryTab.ARTISTS -> R.string.enum_librarytab_artists
    LibraryTab.GENRES -> R.string.enum_librarytab_genres
    LibraryTab.FOLDERS -> R.string.enum_librarytab_folders
    LibraryTab.PODCASTS -> R.string.enum_librarytab_podcasts
    LibraryTab.RADIOS -> R.string.enum_librarytab_radios
    LibraryTab.PLAYLISTS -> R.string.enum_librarytab_playlists
}
@Composable fun LibraryTab.label(): String = stringResource(labelRes())
fun LibraryTab.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun StatsPeriod.labelRes(): Int = when (this) {
    StatsPeriod.TODAY -> R.string.enum_statsperiod_today
    StatsPeriod.WEEK -> R.string.enum_statsperiod_week
    StatsPeriod.MONTH -> R.string.enum_statsperiod_month
    StatsPeriod.YEAR -> R.string.enum_statsperiod_year
    StatsPeriod.ALL_TIME -> R.string.enum_statsperiod_all_time
}
@Composable fun StatsPeriod.label(): String = stringResource(labelRes())
fun StatsPeriod.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun TextSize.labelRes(): Int = when (this) {
    TextSize.SMALL -> R.string.enum_textsize_small
    TextSize.NORMAL -> R.string.enum_textsize_normal
    TextSize.LARGE -> R.string.enum_textsize_large
    TextSize.XLARGE -> R.string.enum_textsize_xlarge
}
@Composable fun TextSize.label(): String = stringResource(labelRes())
fun TextSize.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun ThemeColor.labelRes(): Int = when (this) {
    ThemeColor.DEFAULT -> R.string.enum_themecolor_default
    ThemeColor.RED -> R.string.enum_themecolor_red
    ThemeColor.PINK -> R.string.enum_themecolor_pink
    ThemeColor.PURPLE -> R.string.enum_themecolor_purple
    ThemeColor.DEEP_PURPLE -> R.string.enum_themecolor_deep_purple
    ThemeColor.INDIGO -> R.string.enum_themecolor_indigo
    ThemeColor.BLUE -> R.string.enum_themecolor_blue
    ThemeColor.LIGHT_BLUE -> R.string.enum_themecolor_light_blue
    ThemeColor.CYAN -> R.string.enum_themecolor_cyan
    ThemeColor.TEAL -> R.string.enum_themecolor_teal
    ThemeColor.GREEN -> R.string.enum_themecolor_green
    ThemeColor.LIGHT_GREEN -> R.string.enum_themecolor_light_green
    ThemeColor.LIME -> R.string.enum_themecolor_lime
    ThemeColor.YELLOW -> R.string.enum_themecolor_yellow
    ThemeColor.AMBER -> R.string.enum_themecolor_amber
    ThemeColor.ORANGE -> R.string.enum_themecolor_orange
    ThemeColor.DEEP_ORANGE -> R.string.enum_themecolor_deep_orange
    ThemeColor.BROWN -> R.string.enum_themecolor_brown
    ThemeColor.GREY -> R.string.enum_themecolor_grey
    ThemeColor.BLUE_GREY -> R.string.enum_themecolor_blue_grey
    ThemeColor.BLACK -> R.string.enum_themecolor_black
}
@Composable fun ThemeColor.label(): String = stringResource(labelRes())
fun ThemeColor.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun RuleField.labelRes(): Int = when (this) {
    RuleField.TITLE -> R.string.enum_rulefield_title
    RuleField.ARTIST -> R.string.enum_rulefield_artist
    RuleField.ALBUM -> R.string.enum_rulefield_album
    RuleField.ALBUM_ARTIST -> R.string.enum_rulefield_album_artist
    RuleField.GENRE -> R.string.enum_rulefield_genre
    RuleField.FOLDER -> R.string.enum_rulefield_folder
    RuleField.FORMAT -> R.string.enum_rulefield_format
    RuleField.YEAR -> R.string.enum_rulefield_year
    RuleField.DURATION -> R.string.enum_rulefield_duration
    RuleField.PLAY_COUNT -> R.string.enum_rulefield_play_count
    RuleField.SKIP_COUNT -> R.string.enum_rulefield_skip_count
    RuleField.BITRATE -> R.string.enum_rulefield_bitrate
    RuleField.LAST_PLAYED -> R.string.enum_rulefield_last_played
    RuleField.DATE_ADDED -> R.string.enum_rulefield_date_added
    RuleField.FAVORITE -> R.string.enum_rulefield_favorite
    RuleField.RATING -> R.string.enum_rulefield_rating
    RuleField.BPM -> R.string.enum_rulefield_bpm
    RuleField.ENERGY -> R.string.enum_rulefield_energy
    RuleField.KEY -> R.string.enum_rulefield_key
}
@Composable fun RuleField.label(): String = stringResource(labelRes())
fun RuleField.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun RuleOperator.labelRes(): Int = when (this) {
    RuleOperator.CONTAINS -> R.string.enum_ruleop_contains
    RuleOperator.NOT_CONTAINS -> R.string.enum_ruleop_not_contains
    RuleOperator.EQUALS -> R.string.enum_ruleop_equals
    RuleOperator.NOT_EQUALS -> R.string.enum_ruleop_not_equals
    RuleOperator.STARTS_WITH -> R.string.enum_ruleop_starts_with
    RuleOperator.GREATER_THAN -> R.string.enum_ruleop_greater_than
    RuleOperator.LESS_THAN -> R.string.enum_ruleop_less_than
    RuleOperator.IN_LAST_DAYS -> R.string.enum_ruleop_in_last_days
    RuleOperator.NOT_IN_LAST_DAYS -> R.string.enum_ruleop_not_in_last_days
    RuleOperator.IS_TRUE -> R.string.enum_ruleop_is_true
    RuleOperator.IS_FALSE -> R.string.enum_ruleop_is_false
}
@Composable fun RuleOperator.label(): String = stringResource(labelRes())
fun RuleOperator.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun SmartSort.labelRes(): Int = when (this) {
    SmartSort.TITLE -> R.string.enum_smartsort_title
    SmartSort.ARTIST -> R.string.enum_smartsort_artist
    SmartSort.ALBUM -> R.string.enum_smartsort_album
    SmartSort.YEAR -> R.string.enum_smartsort_year
    SmartSort.DATE_ADDED -> R.string.enum_smartsort_date_added
    SmartSort.PLAY_COUNT -> R.string.enum_smartsort_play_count
    SmartSort.LAST_PLAYED -> R.string.enum_smartsort_last_played
    SmartSort.RANDOM -> R.string.enum_smartsort_random
    SmartSort.BPM -> R.string.enum_smartsort_bpm
    SmartSort.ENERGY -> R.string.enum_smartsort_energy
    SmartSort.FLOW -> R.string.enum_smartsort_flow
}
@Composable fun SmartSort.label(): String = stringResource(labelRes())
fun SmartSort.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun RecapPeriod.labelRes(): Int = when (this) {
    RecapPeriod.MONTH -> R.string.enum_recapperiod_month
    RecapPeriod.YEAR -> R.string.enum_recapperiod_year
}
@Composable fun RecapPeriod.label(): String = stringResource(labelRes())
fun RecapPeriod.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun DayPart.labelRes(): Int = when (this) {
    DayPart.MORNING -> R.string.enum_daypart_morning
    DayPart.AFTERNOON -> R.string.enum_daypart_afternoon
    DayPart.EVENING -> R.string.enum_daypart_evening
    DayPart.NIGHT -> R.string.enum_daypart_night
}
@Composable fun DayPart.label(): String = stringResource(labelRes())
fun DayPart.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun TempoBand.labelRes(): Int = when (this) {
    TempoBand.SLOW -> R.string.enum_tempoband_slow
    TempoBand.MEDIUM -> R.string.enum_tempoband_medium
    TempoBand.FAST -> R.string.enum_tempoband_fast
}
@Composable fun TempoBand.label(): String = stringResource(labelRes())
fun TempoBand.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun FlowArc.labelRes(): Int = when (this) {
    FlowArc.STEADY -> R.string.enum_flowarc_steady
    FlowArc.RISE -> R.string.enum_flowarc_rise
    FlowArc.WAVE -> R.string.enum_flowarc_wave
}
@Composable fun FlowArc.label(): String = stringResource(labelRes())
fun FlowArc.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

@StringRes fun EqCategory.labelRes(): Int = when (this) {
    EqCategory.SIGNATURE -> R.string.enum_eqcategory_signature
    EqCategory.HEADPHONES -> R.string.enum_eqcategory_headphones
    EqCategory.CONTENT -> R.string.enum_eqcategory_content
}
@Composable fun EqCategory.label(): String = stringResource(labelRes())
fun EqCategory.label(context: Context): String = AppLocale.localized(context).getString(labelRes())

/** Complément affiché après le libellé du mode (AMOLED seulement). */
@StringRes fun ThemeMode.hintRes(): Int? = when (this) {
    ThemeMode.AMOLED -> R.string.enum_thememode_amoled_hint
    else -> null
}

@Composable fun EqCurve.name(): String = stringResource(nameRes)
@Composable fun EqCurve.description(): String = stringResource(descriptionRes)
