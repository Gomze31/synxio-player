package fr.synxio.player.ui.screens.settings

import androidx.compose.runtime.Composable
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.design.RowGroup
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.core.prefs.Settings
import fr.synxio.player.ui.design.SwitchRow

/** Page Paroles : recherche en ligne et traduction automatique. */
@Immutable
data class LyricsSettingsState(val settings: Settings)

/** Actions de la page Paroles ; chacune ne fait rien par défaut. */
interface LyricsSettingsActions {
    fun onBack() {}
    fun setLyricsOnline(value: Boolean) {}
    fun setAutoTranslate(value: Boolean) {}
}

@Composable
fun LyricsSettingsScreen(state: LyricsSettingsState, actions: LyricsSettingsActions, modifier: Modifier = Modifier) {
    val s = state.settings
    val page = SettingsPage.LYRICS
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        // Une seule section : son titre redirait celui de la page.
        Spacer(Modifier.height(Space.l))
        RowGroup {
            SwitchRow(
                title = stringResource(R.string.settings_lyrics_online_title),
                subtitle = stringResource(R.string.settings_lyrics_online_subtitle),
                checked = s.lyricsOnlineEnabled,
                onCheckedChange = actions::setLyricsOnline,
            )
            SwitchRow(
                title = stringResource(R.string.settings_lyrics_translate_title),
                subtitle = stringResource(R.string.settings_lyrics_translate_subtitle),
                checked = s.autoTranslateLyrics,
                onCheckedChange = actions::setAutoTranslate,
            )
        }
    }
}
