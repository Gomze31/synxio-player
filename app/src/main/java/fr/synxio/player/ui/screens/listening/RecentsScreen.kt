package fr.synxio.player.ui.screens.listening

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.CalmTopBar
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Les titres ajoutés pendant une tranche d'ancienneté. */
@Immutable
data class RecentsSection(@StringRes val labelRes: Int, val songs: List<Song>)

/** Données de l'écran « Ajouts récents ». */
@Immutable
data class RecentsState(
    val loading: Boolean = false,
    val sections: List<RecentsSection> = emptyList(),
    val currentSongId: Long? = null,
) {
    /** Tous les titres, dans l'ordre d'affichage (la file que lance un appui). */
    val songs: List<Song> get() = sections.flatMap { it.songs }
}

class RecentsActions(
    val onBack: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onPlayAll: () -> Unit = {},
    val onPlaySong: (Song, List<Song>) -> Unit = { _, _ -> },
    val onSongMenu: (Song) -> Unit = {},
)

/**
 * Découpe par ancienneté d'ajout (date MediaStore, en secondes : l'apparition du fichier sur
 * l'appareil, jamais une « nouveauté »). On s'arrête à six mois : au-delà, « récent » ne veut
 * plus rien dire et l'écran ferait doublon avec la bibliothèque triée par date.
 */
internal fun recentSections(songs: List<Song>, nowSec: Long): List<RecentsSection> {
    val day = 24L * 3600
    val ranges = listOf(
        R.string.library_recents_range_today to day,
        R.string.library_recents_range_week to 7 * day,
        R.string.library_recents_range_month to 30 * day,
        R.string.library_recents_range_three_months to 90 * day,
        R.string.library_recents_range_six_months to 180 * day,
    )
    var remaining = songs
        .filter { it.dateAddedSec > 0 && nowSec - it.dateAddedSec <= 180 * day }
        .sortedByDescending { it.dateAddedSec }
    return buildList {
        ranges.forEach { (label, maxAge) ->
            val (inRange, rest) = remaining.partition { nowSec - it.dateAddedSec <= maxAge }
            if (inRange.isNotEmpty()) add(RecentsSection(label, inRange))
            remaining = rest
        }
    }
}

/**
 * « Ajouts récents » : barre de retour (Aléatoire reste à portée une fois les boutons défilés),
 * résumé, Aléatoire (action principale) et Tout lire, puis les titres par ancienneté. Chargement
 * en squelette statique ; rien de récent : état vide.
 */
@Composable
fun RecentsScreen(state: RecentsState, actions: RecentsActions, modifier: Modifier = Modifier) {
    val ordered = state.songs
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        CalmTopBar(
            title = stringResource(R.string.library_recents_title),
            onBack = actions.onBack,
            actions = {
                if (ordered.isNotEmpty()) {
                    IconAction(Icons.Rounded.Shuffle, stringResource(R.string.library_recents_shuffle_description), actions.onShuffle)
                }
            },
        )
        when {
            state.loading && ordered.isEmpty() -> LoadingList(rows = 8)
            ordered.isEmpty() -> Box(Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.library_recents_empty_title),
                    message = stringResource(R.string.library_recents_empty_subtitle),
                    icon = Icons.Rounded.NewReleases,
                )
            }
            else -> LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = Space.xxl),
            ) {
                item(key = "actions", contentType = "actions") {
                    Column(Modifier.padding(horizontal = Space.screen, vertical = Space.s), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                        Text(
                            stringResource(R.string.library_recents_count, songsCount(ordered.size)),
                            style = CalmTheme.type.caption.tabular(),
                            color = CalmTheme.colors.inkMuted,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                            PrimaryButton(stringResource(R.string.library_recents_shuffle), actions.onShuffle, icon = Icons.Rounded.Shuffle)
                            SecondaryButton(stringResource(R.string.library_action_play_all), actions.onPlayAll, icon = Icons.Rounded.PlayArrow)
                        }
                    }
                }
                state.sections.forEach { section ->
                    item(key = "header-${section.labelRes}", contentType = "header") {
                        SectionHeader(stringResource(section.labelRes))
                    }
                    items(section.songs, key = { it.id }, contentType = { "song" }) { song ->
                        TrackRow(
                            title = song.title,
                            subtitle = "${song.displayArtist} · ${song.durationMs.asDuration()}",
                            onClick = { actions.onPlaySong(song, ordered) },
                            onLongClick = { actions.onSongMenu(song) },
                            artworkModel = song.artworkUri,
                            isCurrent = song.id == state.currentSongId,
                            trailing = {
                                IconAction(Icons.Rounded.MoreVert, stringResource(R.string.lists_options_for, song.title), { actions.onSongMenu(song) })
                            },
                        )
                    }
                }
            }
        }
    }
}
