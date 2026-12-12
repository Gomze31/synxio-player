package fr.synxio.player.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import fr.synxio.player.R
import fr.synxio.player.data.repo.Mood
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.NavRow
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SectionHeader
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

private val Mood.icon: ImageVector
    get() = when (this) {
        Mood.SPORT -> Icons.Rounded.FitnessCenter
        Mood.RELAXATION -> Icons.Rounded.Spa
        Mood.FOCUS -> Icons.Rounded.Psychology
    }

/**
 * Catégorie « Ambiances » des Radios : une radio tirée de la bibliothèque selon le son des
 * titres. Il faut d'abord analyser la bibliothèque ; ensuite les ambiances, la course au tempo
 * (avec un podomètre) et de quoi compléter l'analyse des titres ajoutés depuis.
 */
@Composable
internal fun MoodsContent(moods: MoodsState, actions: RadiosActions, modifier: Modifier) {
    when {
        moods.totalSongs == 0 -> EmptyState(
            title = stringResource(R.string.library_songs_empty_title),
            message = stringResource(R.string.library_moods_empty_subtitle),
            icon = Icons.Rounded.AutoAwesome,
            modifier = modifier,
        )
        !moods.ready -> AnalysisRequired(moods, actions.onAnalyse, modifier)
        else -> LazyColumn(modifier, contentPadding = PaddingValues(bottom = Space.xxl)) {
            item(key = "title") {
                SectionHeader(stringResource(R.string.library_moods_title))
                Text(
                    stringResource(R.string.library_moods_subtitle),
                    style = CalmTheme.type.caption,
                    color = CalmTheme.colors.inkMuted,
                    modifier = Modifier.padding(horizontal = Space.screen).padding(bottom = Space.s),
                )
            }
            if (moods.showRun) {
                item(key = "run") {
                    NavRow(
                        icon = Icons.AutoMirrored.Rounded.DirectionsRun,
                        title = stringResource(R.string.library_run_title),
                        subtitle = stringResource(R.string.library_run_subtitle),
                        onClick = actions.onOpenRun,
                    )
                }
            }
            items(Mood.entries, key = { it.name }) { mood ->
                NavRow(
                    icon = mood.icon,
                    title = stringResource(mood.labelRes),
                    subtitle = stringResource(mood.descriptionRes),
                    onClick = { actions.onMood(mood) },
                )
            }
            // Des titres ajoutés depuis la dernière analyse ne seraient jamais proposés : on
            // laisse compléter sans bloquer l'accès aux ambiances.
            if (moods.pending > 0) {
                item(key = "pending") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s, top = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            pluralStringResource(R.plurals.library_moods_pending, moods.pending, moods.pending),
                            style = CalmTheme.type.caption.tabular(),
                            color = CalmTheme.colors.inkMuted,
                            modifier = Modifier.weight(1f),
                        )
                        CalmTextButton(stringResource(R.string.library_moods_complete), actions.onAnalyse)
                    }
                }
            }
        }
    }
}

/** Pourquoi les ambiances ne sont pas encore là, et le bouton qui lance l'analyse. Défilant en grande police. */
@Composable
private fun AnalysisRequired(moods: MoodsState, onAnalyse: () -> Unit, modifier: Modifier) {
    val c = CalmTheme.colors
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.xxl, vertical = Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s, Alignment.CenterVertically),
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = c.inkFaint, modifier = Modifier.padding(bottom = Space.s))
        Text(
            stringResource(R.string.library_moods_analysis_title),
            style = CalmTheme.type.title,
            color = c.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.library_moods_analysis_body), style = CalmTheme.type.body, color = c.inkMuted, textAlign = TextAlign.Center)
        if (moods.running) {
            Text(
                stringResource(R.string.library_moods_analysis_progress, moods.done, moods.total),
                style = CalmTheme.type.label.tabular(),
                color = c.accent,
                modifier = Modifier.padding(top = Space.m),
            )
        } else {
            Text(
                stringResource(R.string.library_moods_analysis_already, moods.analysedCount, moods.totalSongs),
                style = CalmTheme.type.label.tabular(),
                color = c.inkMuted,
                modifier = Modifier.padding(top = Space.m),
            )
            PrimaryButton(
                stringResource(R.string.library_moods_analysis_start),
                onAnalyse,
                Modifier.padding(top = Space.s),
                icon = Icons.Rounded.AutoAwesome,
            )
        }
    }
}
