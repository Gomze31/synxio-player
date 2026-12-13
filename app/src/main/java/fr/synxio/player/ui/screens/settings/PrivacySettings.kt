package fr.synxio.player.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R

/** Page Confidentialité et données : sauvegarde, historique, mises à jour, caches, à propos. */
@Immutable
data class PrivacySettingsState(val versionName: String, val versionCode: Int)

/** Actions de la page Confidentialité et données ; chacune ne fait rien par défaut. */
interface PrivacySettingsActions {
    fun onBack() {}
    fun openBackup() {}
    fun openHistory() {}
    fun clearCaches() {}
    fun openAbout() {}
}

/**
 * [updates] : section des mises à jour fournie par la saveur (`StoreScreens.UpdateSettingsSection`),
 * vide dans la version Play.
 */
@Composable
fun PrivacySettingsScreen(
    state: PrivacySettingsState,
    actions: PrivacySettingsActions,
    modifier: Modifier = Modifier,
    updates: @Composable () -> Unit = {},
) {
    val page = SettingsPage.PRIVACY
    SettingsPageScaffold(stringResource(page.titleRes), actions::onBack, modifier) {
        SettingsSection(page, "backup") {
            LinkRow(
                title = stringResource(R.string.settings_backup_title),
                subtitle = stringResource(R.string.settings_backup_subtitle),
                onClick = actions::openBackup,
            )
            LinkRow(
                title = stringResource(R.string.settings_history_title),
                subtitle = stringResource(R.string.settings_history_subtitle),
                onClick = actions::openHistory,
            )

            updates()
        }

        SettingsSection(page, "maintenance") {
            LinkRow(
                title = stringResource(R.string.settings_caches_title),
                subtitle = stringResource(R.string.settings_caches_subtitle),
                onClick = actions::clearCaches,
            )
        }

        SettingsSection(page, "about") {
            LinkRow(
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_about_subtitle, state.versionName, state.versionCode),
                onClick = actions::openAbout,
            )
        }
    }
}
