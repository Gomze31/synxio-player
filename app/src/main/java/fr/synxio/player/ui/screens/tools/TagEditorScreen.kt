package fr.synxio.player.ui.screens.tools

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.data.repo.MetadataMatch
import fr.synxio.player.data.repo.TagEdit
import fr.synxio.player.ui.components.StarRating
import fr.synxio.player.ui.design.Artwork
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextField
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.SwitchRow
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.TagEditorUiState

/** Validation locale d'un champ numérique : ressource de l'erreur à afficher, ou null. */
@StringRes
internal fun tagNumberError(value: String?, allowSlash: Boolean): Int? {
    val v = value?.trim().orEmpty()
    if (v.isEmpty()) return null
    val ok = if (allowSlash) v.matches(Regex("""\d+(/\d+)?""")) else v.all(Char::isDigit)
    return when {
        ok -> null
        allowSlash -> R.string.tools_tageditor_error_number_slash
        else -> R.string.tools_tageditor_error_number
    }
}

class TagEditorActions(
    val onBack: () -> Unit = {},
    val onEdit: ((TagEdit) -> TagEdit) -> Unit = {},
    val onRate: (Int) -> Unit = {},
    val onSave: () -> Unit = {},
    val onSearchOnline: () -> Unit = {},
    val onRefine: (String) -> Unit = {},
    val onApplyMatch: (MetadataMatch, Boolean) -> Unit = { _, _ -> },
    val onDismissMatches: () -> Unit = {},
)

/**
 * Éditeur de tags d'un titre : les valeurs sont écrites dans le fichier lui-même, ce que
 * l'écran annonce avant la saisie. Un champ numérique invalide est signalé dès la frappe ; le
 * rappel global n'apparaît qu'après une tentative d'enregistrement refusée.
 */
@Composable
fun TagEditorScreen(state: TagEditorUiState, rating: Int, actions: TagEditorActions, modifier: Modifier = Modifier) {
    val song = state.song
    ToolPage(stringResource(R.string.tools_tageditor_title), actions.onBack, modifier) {
        when {
            state.loading -> LoadingList(rows = 6)
            song == null -> CenteredFill {
                EmptyState(title = stringResource(R.string.tools_tageditor_song_not_found), icon = Icons.Rounded.MusicOff)
            }
            else -> {
                val edit = state.edit
                val yearError = tagNumberError(edit.year, allowSlash = false)?.let { stringResource(it) }
                val trackError = tagNumberError(edit.track, allowSlash = true)?.let { stringResource(it) }
                val discError = tagNumberError(edit.disc, allowSlash = true)?.let { stringResource(it) }
                var triedInvalid by rememberSaveable { mutableStateOf(false) }
                val formValid = yearError == null && trackError == null && discError == null
                Column(
                    Modifier
                        .weight(1f)
                        // Bord à bord : sans cela le clavier recouvre les derniers champs.
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                ) {
                    FileHeader(song.artworkUri, song.fileName, song.folderPath)
                    InfoLine(Icons.Rounded.Info, null, stringResource(R.string.tools_tageditor_notice))
                    SearchOnline(state, actions.onSearchOnline)
                    ToolSection(stringResource(R.string.tools_tageditor_group_song))
                    Fields {
                        TagField(R.string.enum_fixfield_title, edit.title) { v -> actions.onEdit { it.copy(title = v) } }
                        TagField(R.string.enum_fixfield_artist, edit.artist) { v -> actions.onEdit { it.copy(artist = v) } }
                        TagField(R.string.enum_fixfield_genre, edit.genre) { v -> actions.onEdit { it.copy(genre = v) } }
                        Text(
                            stringResource(R.string.tools_tageditor_field_rating),
                            style = CalmTheme.type.label,
                            color = CalmTheme.colors.inkMuted,
                            modifier = Modifier.padding(top = Space.s),
                        )
                        StarRating(rating = rating, onRate = actions.onRate)
                    }
                    ToolSection(stringResource(R.string.enum_fixfield_album))
                    Fields {
                        TagField(R.string.enum_fixfield_album, edit.album) { v -> actions.onEdit { it.copy(album = v) } }
                        TagField(R.string.enum_fixfield_album_artist, edit.albumArtist) { v -> actions.onEdit { it.copy(albumArtist = v) } }
                        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                            TagField(R.string.enum_fixfield_year, edit.year, Modifier.weight(1f), number = true, error = yearError) { v ->
                                actions.onEdit { it.copy(year = v) }
                            }
                            TagField(R.string.tools_tageditor_field_track, edit.track, Modifier.weight(1f), number = true, error = trackError) { v ->
                                actions.onEdit { it.copy(track = v) }
                            }
                            TagField(R.string.tools_tageditor_field_disc, edit.disc, Modifier.weight(1f), number = true, error = discError) { v ->
                                actions.onEdit { it.copy(disc = v) }
                            }
                        }
                        if (triedInvalid && !formValid) {
                            Text(
                                stringResource(R.string.tools_tageditor_error_form),
                                style = CalmTheme.type.caption,
                                color = CalmTheme.colors.danger,
                                modifier = Modifier.padding(top = Space.xs).semantics { liveRegion = LiveRegionMode.Assertive },
                            )
                        }
                    }
                    ToolSection(stringResource(R.string.tools_tageditor_group_notes))
                    Fields {
                        TagField(R.string.tools_tageditor_field_comment, edit.comment) { v -> actions.onEdit { it.copy(comment = v) } }
                        TagField(R.string.tools_tageditor_field_lyrics, edit.lyrics, singleLine = false) { v ->
                            actions.onEdit { it.copy(lyrics = v) }
                        }
                    }
                    Spacer(Modifier.height(Space.l))
                }
                ToolFooter {
                    // Pendant l'écriture, le bouton reste en place mais s'éteint : un second
                    // toucher ne relance rien, et le libellé dit ce qui se passe.
                    PrimaryButton(
                        text = stringResource(if (state.saving) R.string.tools_tageditor_saving else R.string.common_action_save),
                        onClick = { if (formValid) actions.onSave() else triedInvalid = true },
                        enabled = !state.saving,
                        icon = Icons.Rounded.Save,
                        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
    }
    if (state.matches.isNotEmpty()) {
        MatchSheet(state.matches, actions.onApplyMatch, actions.onRefine, actions.onDismissMatches)
    }
}

/** Le fichier qu'on réécrit : pochette, nom, dossier. */
@Composable
private fun FileHeader(artwork: Any?, fileName: String, folder: String) {
    val c = CalmTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artwork, 72.dp, contentDescription = stringResource(R.string.tools_tageditor_artwork_description))
        Spacer(Modifier.width(Space.l))
        Column(Modifier.weight(1f)) {
            Text(fileName, style = CalmTheme.type.title, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(folder, style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Les fichiers rippés ont des tags approximatifs : on va chercher la fiche officielle. */
@Composable
private fun SearchOnline(state: TagEditorUiState, onSearch: () -> Unit) {
    val busy = state.searching || state.fetchingArtwork
    if (busy) {
        ToolProgress(
            label = stringResource(if (state.fetchingArtwork) R.string.tools_tageditor_downloading else R.string.tools_tageditor_searching),
            fraction = null,
        )
    } else {
        SecondaryButton(
            stringResource(R.string.tools_tageditor_search_action),
            onSearch,
            icon = Icons.Rounded.CloudDownload,
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
        )
    }
}

@Composable
private fun Fields(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.screen), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        content()
    }
}

@Composable
private fun TagField(
    @StringRes label: Int,
    value: String?,
    modifier: Modifier = Modifier,
    number: Boolean = false,
    singleLine: Boolean = true,
    error: String? = null,
    onChange: (String) -> Unit,
) {
    CalmTextField(
        value = value.orEmpty(),
        onValueChange = onChange,
        label = stringResource(label),
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        error = error,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
    )
}

/** Fiches trouvées en ligne : pochette, titre, fiabilité ; un toucher applique la fiche. */
@Composable
private fun MatchSheet(
    matches: List<MetadataMatch>,
    onSelect: (MetadataMatch, Boolean) -> Unit,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var withArtwork by remember { mutableStateOf(true) }
    var query by rememberSaveable { mutableStateOf("") }
    val c = CalmTheme.colors
    CalmSheet(onDismiss = onDismiss, title = stringResource(R.string.tools_tageditor_matches_title)) {
        SwitchRow(stringResource(R.string.tools_tageditor_matches_with_artwork), withArtwork, { withArtwork = it })
        Row(Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s), verticalAlignment = Alignment.CenterVertically) {
            CalmTextField(query, { query = it }, stringResource(R.string.tools_tageditor_matches_refine), Modifier.weight(1f))
            IconAction(Icons.Rounded.Search, stringResource(R.string.tools_tageditor_matches_search), { if (query.isNotBlank()) onSearch(query) })
        }
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
            matches.forEach { match ->
                val applyLabel = stringResource(R.string.tools_tageditor_matches_apply)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = applyLabel, role = Role.Button) { onSelect(match, withArtwork) }
                        .padding(horizontal = Space.screen, vertical = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(match.artworkUrl, 56.dp)
                    Spacer(Modifier.width(Space.m))
                    Column(Modifier.weight(1f)) {
                        Text(match.title, style = CalmTheme.type.bodyStrong, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${match.artist} · ${match.album}", style = CalmTheme.type.caption, color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${match.durationSec / 60}:${"%02d".format(match.durationSec % 60)} · " +
                                stringResource(R.string.tools_tageditor_matches_confidence, match.confidence),
                            style = CalmTheme.type.caption.tabular(),
                            color = if (match.confidence >= 80) c.ink else c.inkMuted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Space.l))
    }
}
