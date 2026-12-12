package fr.synxio.player.ui.screens.modes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.core.util.asDuration
import fr.synxio.player.data.model.RulePlaylistRules
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTextField
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.screens.tools.ChipFlow
import fr.synxio.player.ui.screens.tools.ToolFooter
import fr.synxio.player.ui.screens.tools.ToolNote
import fr.synxio.player.ui.screens.tools.ToolPage
import fr.synxio.player.ui.screens.tools.ToolSection
import fr.synxio.player.ui.text.songsCount
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.AppViewModel
import fr.synxio.player.ui.viewmodel.NaturalPlaylistState
import fr.synxio.player.ui.viewmodel.NaturalPlaylistViewModel
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column as ColumnLayout

private val EXAMPLES = listOf(
    R.string.library_natural_example_1,
    R.string.library_natural_example_2,
    R.string.library_natural_example_3,
    R.string.library_natural_example_4,
    R.string.library_natural_example_5,
    R.string.library_natural_example_6,
)

class NaturalActions(
    val onBack: () -> Unit = {},
    val onText: (String) -> Unit = {},
    val onToggleClause: (Int) -> Unit = {},
    val onPlay: () -> Unit = {},
    val onPlayFlow: () -> Unit = {},
    val onPlaySong: (Song) -> Unit = {},
    val onSave: () -> Unit = {},
)

/**
 * Playlist en langage naturel : on écrit ce qu'on veut entendre, l'écran montre ce qu'il a
 * compris (chaque clause se retire d'un toucher), ce qu'il a ignoré, et un aperçu des titres.
 */
@Composable
fun NaturalPlaylistScreen(state: NaturalPlaylistState, actions: NaturalActions, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    ToolPage(stringResource(R.string.library_natural_title), actions.onBack, modifier) {
        LazyColumn(Modifier.weight(1f).imePadding()) {
            item(key = "field") {
                CalmTextField(
                    value = state.text,
                    onValueChange = actions.onText,
                    label = stringResource(R.string.library_natural_placeholder),
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
                )
            }
            if (state.understood.isEmpty()) {
                item(key = "examples") {
                    ToolSection(
                        stringResource(if (state.text.isBlank()) R.string.library_natural_examples_label else R.string.library_natural_examples_retry),
                    )
                    ChipFlow {
                        EXAMPLES.forEach { res ->
                            val example = stringResource(res)
                            CalmChip(example, false, { actions.onText(example) }, role = Role.Button)
                        }
                    }
                    Ignored(state.ignored)
                }
            } else {
                item(key = "understood") {
                    ToolSection(stringResource(R.string.library_natural_understood))
                    ChipFlow {
                        state.understood.forEachIndexed { index, clause ->
                            CalmChip(clause.label, index !in state.removed, { actions.onToggleClause(index) }, role = Role.Checkbox)
                        }
                    }
                    Ignored(state.ignored)
                }
                item(key = "count") {
                    ColumnLayout(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) {
                        Text(
                            if (state.count == 0) stringResource(R.string.library_natural_no_match)
                            else "${songsCount(state.count)} · ${state.durationMs.asDuration()}",
                            style = CalmTheme.type.title.tabular(),
                            color = c.ink,
                            modifier = Modifier.semantics { heading() },
                        )
                        if (state.needsAnalysis) {
                            Text(stringResource(R.string.library_natural_needs_analysis), style = CalmTheme.type.caption, color = c.inkMuted)
                        }
                    }
                }
                items(state.preview, key = { it.id }) { song ->
                    TrackRow(
                        title = song.title,
                        subtitle = song.displayArtist,
                        onClick = { actions.onPlaySong(song) },
                        artworkModel = song.artworkUri,
                        duration = song.durationMs.asDuration(),
                    )
                }
                if (state.count > state.preview.size) {
                    item(key = "more") { ToolNote(stringResource(R.string.library_natural_more, state.count - state.preview.size)) }
                }
            }
        }
        ToolFooter {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                SecondaryButton(stringResource(R.string.common_action_play), actions.onPlay, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow)
                SecondaryButton(stringResource(R.string.library_natural_play_flow), actions.onPlayFlow, Modifier.weight(1f), icon = Icons.Rounded.AutoAwesome)
            }
            PrimaryButton(
                stringResource(R.string.common_action_save),
                actions.onSave,
                Modifier.fillMaxWidth(),
                enabled = state.hasRules,
                icon = Icons.Rounded.Save,
            )
        }
    }
}

/** Mots que l'analyse n'a pas su lire : montrés, sans action, pour reformuler. */
@Composable
private fun Ignored(words: List<String>) {
    if (words.isEmpty()) return
    Text(
        stringResource(R.string.library_natural_ignored),
        style = CalmTheme.type.label,
        color = CalmTheme.colors.inkMuted,
        modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.m),
    )
    ToolNote(words.joinToString(", "))
}

/** Route : lecture immédiate, en enchaînement fluide, ou enregistrement en playlist à règles. */
@Composable
fun NaturalPlaylistRoute(
    viewModel: AppViewModel,
    onBack: () -> Unit,
    onSave: (name: String, rules: RulePlaylistRules) -> Unit,
    modifier: Modifier = Modifier,
) {
    val natural: NaturalPlaylistViewModel = hiltViewModel()
    val state by natural.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val noMatch = stringResource(R.string.library_natural_no_match_message)
    NaturalPlaylistScreen(
        state = state,
        actions = NaturalActions(
            onBack = onBack,
            onText = natural::setText,
            onToggleClause = natural::toggleClause,
            onPlay = { if (state.songs.isEmpty()) viewModel.showMessage(noMatch) else viewModel.play(state.songs) },
            onPlayFlow = {
                if (state.songs.isEmpty()) viewModel.showMessage(noMatch)
                else scope.launch { viewModel.play(natural.flowSongs()) }
            },
            onPlaySong = { viewModel.playSong(it, state.songs) },
            onSave = { onSave(state.suggestedName, state.rules) },
        ),
        modifier = modifier,
    )
}
