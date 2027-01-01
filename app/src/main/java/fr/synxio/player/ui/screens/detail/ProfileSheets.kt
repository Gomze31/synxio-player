package fr.synxio.player.ui.screens.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.model.BookSeries
import fr.synxio.player.data.model.ListeningShortcut
import fr.synxio.player.ui.design.*
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.viewmodel.AppViewModel
import kotlin.math.roundToInt

@Composable
internal fun ProfileSheets(viewModel: AppViewModel) {
    val panel by viewModel.profilePanel.collectAsStateWithLifecycle()
    val next by viewModel.nextVolume.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val books by viewModel.audiobooks.collectAsStateWithLifecycle()
    val progress by viewModel.bookProgress.collectAsStateWithLifecycle()
    val dismiss = { viewModel.profilePanel.value = null }
    when (panel) {
        "shortcuts" -> ProfileList(
            stringResource(R.string.profile_title), stringResource(R.string.profile_new), false, profiles.shortcuts,
            { it.name }, { it.book?.substringAfterLast('/') ?: playlists.firstOrNull { list ->
                list.id == it.playlist
            }?.name.orEmpty() }, { viewModel.removeShortcut(it.name) }, dismiss,
        ) { shortcut, name, close -> ShortcutEditor(viewModel, shortcut, name, close) }
        "series" -> ProfileList(
            stringResource(R.string.series_title), stringResource(R.string.series_new), true, profiles.series,
            { it.name }, { stringResource(R.string.series_count, it.volumes.size, it.progress(progress)) },
            { viewModel.removeSeries(it.name) }, dismiss,
        ) { series, name, close ->
            SeriesEditor(series, name, books.map { it.folderPath }.distinct(), { viewModel.saveSeries(it, series?.name) }, close)
        }
        else -> next?.let { path ->
            val files = books.filter { it.folderPath == path }
            if (files.isNotEmpty()) ConfirmSheet(
                stringResource(R.string.series_next), path.substringAfterLast('/'), stringResource(R.string.series_play),
                { viewModel.nextVolume.value = null }, {
                    viewModel.nextVolume.value = null
                    viewModel.resumeBook(files)
                },
            )
        }
    }
}

@Composable
private fun <T> ProfileList(
    title: String,
    create: String,
    isSeries: Boolean,
    values: List<T>,
    name: (T) -> String,
    subtitle: @Composable (T) -> String,
    delete: (T) -> Unit,
    dismiss: () -> Unit,
    editor: @Composable (T?, String, () -> Unit) -> Unit,
) {
    var selected by remember { mutableStateOf<T?>(null) }
    var naming by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<String?>(null) }
    val item = selected
    val change = editing
    val close = { selected = null; editing = null; naming = false; removing = false }
    when {
        change != null -> editor(item, change, close)
        naming -> NameSheet(create, stringResource(R.string.profile_continue), item?.let(name).orEmpty(), close, {
            editing = it.trim().take(60)
        }, label = stringResource(if (isSeries) R.string.series_name else R.string.profile_name))
        removing && item != null -> ConfirmSheet(
            name(item), stringResource(if (isSeries) R.string.series_delete_hint else R.string.profile_remove_hint),
            stringResource(R.string.profile_delete), close, { delete(item); close() }, destructive = true,
        )
        item != null -> OptionsSheet(name(item), listOf(
            SheetOption(stringResource(R.string.profile_edit)) { naming = true },
            SheetOption(stringResource(R.string.profile_delete)) { removing = true },
        ), close)
        else -> CalmSheet(onDismiss = dismiss, title = title) {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(values, key = { name(it) }) { row ->
                    TrackRow(name(row), subtitle(row), { selected = row })
                }
            }
            PrimaryButton(create, { naming = true }, Modifier.fillMaxWidth().padding(Space.screen))
        }
    }
}

@Composable
private fun ShortcutEditor(viewModel: AppViewModel, old: ListeningShortcut?, name: String, dismiss: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val books by viewModel.audiobooks.collectAsStateWithLifecycle()
    val paths = remember(books) { books.map { it.folderPath }.distinct() }
    var source by remember { mutableStateOf(old ?: ListeningShortcut(name, equalizer = settings.equalizerEnabled,
        bands = settings.equalizerBands)) }
    var choosing by remember { mutableStateOf(!source.valid()) }
    if (choosing) {
        CalmSheet(onDismiss = dismiss, title = stringResource(R.string.profile_source)) {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(playlists.filter { it.songs.isNotEmpty() }, key = { it.id }) { list ->
                    TrackRow(list.name, stringResource(R.string.library_playlist_label), {
                        source = source.copy(playlist = list.id, book = null)
                        choosing = false
                    })
                }
                items(paths) { path ->
                    TrackRow(path.substringAfterLast('/'), stringResource(R.string.aurora_book), {
                        source = source.copy(playlist = null, book = path, shuffle = false)
                        choosing = false
                    })
                }
            }
        }
        return
    }
    val label = source.book?.takeIf { it in paths }?.substringAfterLast('/') ?:
        playlists.firstOrNull { it.id == source.playlist }?.name
    CalmSheet(onDismiss = dismiss, title = name) {
        val button = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)
        SecondaryButton(label ?: stringResource(R.string.profile_missing), { choosing = true }, button)
        if (source.book == null) SwitchRow(stringResource(R.string.profile_shuffle), source.shuffle, {
            source = source.copy(shuffle = it)
        })
        SwitchRow(stringResource(R.string.profile_eq), source.equalizer, {
            source = source.copy(equalizer = it, bands = settings.equalizerBands)
        })
        SliderRow(stringResource(R.string.profile_speed), source.speed, {
            source = source.copy(speed = (it * 4).roundToInt() / 4f)
        }, "${source.speed}×", valueRange = 0.5f..2f, steps = 5)
        SliderRow(stringResource(R.string.profile_timer), source.minutes.toFloat(), {
            source = source.copy(minutes = it.roundToInt())
        }, if (source.minutes == 0) stringResource(R.string.profile_off) else "${source.minutes} min",
            valueRange = 0f..180f, steps = 35)
        PrimaryButton(stringResource(R.string.profile_save), {
            viewModel.saveShortcut(source.copy(name = name), old?.name)
            dismiss()
        }, button, enabled = label != null && source.valid())
    }
}

@Composable
private fun SeriesEditor(old: BookSeries?, name: String, paths: List<String>, save: (BookSeries) -> Unit, dismiss: () -> Unit) {
    var volumes by remember { mutableStateOf(old?.volumes.orEmpty()) }
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        CalmSheet(onDismiss = { picking = false }, title = stringResource(R.string.series_add)) {
            LazyColumn(Modifier.weight(1f, fill = false)) {
                items(paths.filterNot { it in volumes }) { path ->
                    TrackRow(path.substringAfterLast('/'), null, { volumes = volumes + path; picking = false })
                }
            }
        }
        return
    }
    CalmSheet(onDismiss = dismiss, title = name) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            itemsIndexed(volumes, key = { _, path -> path }) { index, path ->
                val title = "${index + 1}. ${path.substringAfterLast('/')}"
                if (path !in paths) Text(stringResource(R.string.series_missing),
                    Modifier.padding(horizontal = Space.screen), color = CalmTheme.colors.inkMuted)
                Text(title, Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                    color = CalmTheme.colors.ink, style = CalmTheme.type.bodyStrong)
                Row(Modifier.padding(horizontal = Space.screen)) {
                    if (index > 0) CalmTextButton(stringResource(R.string.series_up), {
                        volumes = volumes.toMutableList().apply { add(index - 1, removeAt(index)) }
                    })
                    if (index < volumes.lastIndex) CalmTextButton(stringResource(R.string.series_down), {
                        volumes = volumes.toMutableList().apply { add(index + 1, removeAt(index)) }
                    })
                    CalmTextButton(stringResource(R.string.series_remove), { volumes = volumes - path })
                }
            }
        }
        val button = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s)
        SecondaryButton(stringResource(R.string.series_add), { picking = true }, button, enabled = paths.any { it !in volumes })
        PrimaryButton(stringResource(R.string.profile_save), {
            save(BookSeries(name, volumes))
            dismiss()
        }, button, enabled = volumes.isNotEmpty())
    }
}
