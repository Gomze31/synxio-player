package fr.synxio.player.ui.text

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.AppLocale
import java.util.Locale

/** Formats à ressources : remplacent `pluralSongs`, `pluralAlbums`, `asLongDuration`, `asFileSize`. */

@Composable
fun songsCount(n: Int): String = pluralStringResource(R.plurals.common_songs_count, n, n)

fun songsCount(context: Context, n: Int): String =
    context.resources.getQuantityString(R.plurals.common_songs_count, n, n)

@Composable
fun albumsCount(n: Int): String = pluralStringResource(R.plurals.common_albums_count, n, n)

fun albumsCount(context: Context, n: Int): String =
    context.resources.getQuantityString(R.plurals.common_albums_count, n, n)

@Composable
fun longDuration(ms: Long): String = longDuration(LocalContext.current, ms)

fun longDuration(context: Context, ms: Long): String {
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> context.getString(R.string.common_duration_hours_minutes, hours, minutes)
        hours > 0 -> context.getString(R.string.common_duration_hours, hours)
        else -> context.getString(R.string.common_duration_minutes, minutes)
    }
}

@Composable
fun fileSize(bytes: Long): String = fileSize(LocalContext.current, bytes)

fun fileSize(context: Context, bytes: Long): String {
    if (bytes < 1024) return context.getString(R.string.common_size_bytes, bytes)
    val locale: Locale = AppLocale.current()
    val kb = bytes / 1024.0
    if (kb < 1024) return context.getString(R.string.common_size_kb, String.format(locale, "%.0f", kb))
    val mb = kb / 1024.0
    if (mb < 1024) return context.getString(R.string.common_size_mb, String.format(locale, "%.1f", mb))
    return context.getString(R.string.common_size_gb, String.format(locale, "%.2f", mb / 1024.0))
}
