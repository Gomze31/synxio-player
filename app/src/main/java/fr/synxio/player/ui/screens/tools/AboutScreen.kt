package fr.synxio.player.ui.screens.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.synxio.player.R
import fr.synxio.player.ui.design.ConfirmSheet
import fr.synxio.player.ui.design.SettingRow
import fr.synxio.player.ui.text.fileSize
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Radii
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/** Liens de l'écran À propos, dans leur ordre d'affichage. */
enum class AboutLink { SOURCE, LICENSE, RELEASE_NOTES, LYRICS }

class AboutLinkItem(val kind: AboutLink, val url: String)

/**
 * Liens affichés : code et licence seulement si le dépôt est connu (un lien vers nulle part
 * serait pire que pas de lien), notes de version seulement là où l'app se met à jour depuis
 * GitHub — jamais dans la version Play.
 */
internal fun aboutLinks(repo: String, selfUpdate: Boolean): List<AboutLinkItem> {
    val r = repo.trim()
    val base = "https://github.com/$r"
    return buildList {
        if (r.isNotEmpty()) {
            add(AboutLinkItem(AboutLink.SOURCE, base))
            add(AboutLinkItem(AboutLink.LICENSE, "$base/blob/main/LICENSE"))
            if (selfUpdate) add(AboutLinkItem(AboutLink.RELEASE_NOTES, "$base/releases"))
        }
        add(AboutLinkItem(AboutLink.LYRICS, "https://lrclib.net"))
    }
}

data class AboutState(
    val versionName: String,
    val repo: String,
    val selfUpdate: Boolean,
    val logBytes: Long,
    val crashCount: Int,
)

class AboutActions(
    val onBack: () -> Unit = {},
    val onOpenUrl: (String) -> Unit = {},
    val onExportDiagnostic: () -> Unit = {},
    val onClearDiagnostic: () -> Unit = {},
)

/** À propos : logo, nom, version, puis l'essentiel sur les données, les liens et le diagnostic local. */
@Composable
fun AboutScreen(state: AboutState, actions: AboutActions, modifier: Modifier = Modifier) {
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    if (showLicenses) {
        LicensePage(modifier, actions.onOpenUrl) { showLicenses = false }
        return
    }
    var confirmExport by rememberSaveable { mutableStateOf(false) }
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    ToolPage(stringResource(R.string.you_about), actions.onBack, modifier) {
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            Hero(state.versionName)
            ToolSection(stringResource(R.string.onboarding_about_group_essentials))
            InfoLine(Icons.Rounded.Lock, stringResource(R.string.onboarding_about_privacy_title), stringResource(R.string.onboarding_about_privacy_text))
            InfoLine(Icons.Rounded.Code, stringResource(R.string.onboarding_about_open_source_title), stringResource(R.string.onboarding_about_open_source_text))
            SettingRow(
                title = stringResource(R.string.legal_title),
                subtitle = stringResource(R.string.legal_summary),
                onClick = { showLicenses = true },
            )
            ToolSection(stringResource(R.string.onboarding_about_group_links))
            aboutLinks(state.repo, state.selfUpdate).forEach { link ->
                val (title, subtitle) = when (link.kind) {
                    AboutLink.SOURCE -> stringResource(R.string.onboarding_about_source_title) to "github.com/${state.repo.trim()}"
                    AboutLink.LICENSE -> stringResource(R.string.onboarding_about_license_title) to stringResource(R.string.onboarding_about_license_text)
                    AboutLink.RELEASE_NOTES -> stringResource(R.string.onboarding_about_release_notes_title) to stringResource(R.string.onboarding_about_release_notes_text)
                    AboutLink.LYRICS -> stringResource(R.string.onboarding_about_lyrics_title) to stringResource(R.string.onboarding_about_lyrics_text)
                }
                SettingRow(title = title, subtitle = subtitle, onClick = { actions.onOpenUrl(link.url) }, trailing = { ExternalIcon() })
            }
            ToolSection(stringResource(R.string.onboarding_about_group_diagnostics))
            val crashes = if (state.crashCount == 0) stringResource(R.string.onboarding_about_crashes_none)
            else pluralStringResource(R.plurals.onboarding_about_crashes_count, state.crashCount, state.crashCount)
            InfoLine(
                Icons.Rounded.BugReport,
                stringResource(R.string.onboarding_about_log_title),
                stringResource(R.string.onboarding_about_log_text, fileSize(state.logBytes), crashes),
            )
            SettingRow(
                title = stringResource(R.string.onboarding_about_export_title),
                subtitle = stringResource(R.string.onboarding_about_export_row_text),
                onClick = { confirmExport = true },
            )
            SettingRow(
                title = stringResource(R.string.onboarding_about_clear_title),
                subtitle = stringResource(R.string.onboarding_about_clear_row_text),
                onClick = { confirmClear = true },
            )
            Spacer(Modifier.height(Space.xxl))
        }
    }
    if (confirmExport) {
        ConfirmSheet(
            title = stringResource(R.string.onboarding_about_export_title),
            message = stringResource(R.string.onboarding_about_export_message),
            confirmLabel = stringResource(R.string.onboarding_about_export_action),
            onDismiss = { confirmExport = false },
            onConfirm = { confirmExport = false; actions.onExportDiagnostic() },
        )
    }
    if (confirmClear) {
        ConfirmSheet(
            title = stringResource(R.string.onboarding_about_clear_title),
            message = stringResource(R.string.onboarding_about_clear_message),
            confirmLabel = stringResource(R.string.onboarding_about_clear_action),
            onDismiss = { confirmClear = false },
            onConfirm = { confirmClear = false; actions.onClearDiagnostic() },
            destructive = true,
        )
    }
}

@Composable
private fun Hero(versionName: String) {
    val c = CalmTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(96.dp).clip(RoundedCornerShape(Radii.large)).background(c.surfaceRaised),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                colorFilter = ColorFilter.tint(c.ink),
                modifier = Modifier.size(96.dp),
            )
        }
        Spacer(Modifier.height(Space.l))
        Text(
            stringResource(R.string.app_name),
            style = CalmTheme.type.display,
            color = c.ink,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.onboarding_about_version, versionName),
            style = CalmTheme.type.label.tabular(),
            color = c.inkMuted,
        )
        Spacer(Modifier.height(Space.m))
        Text(
            stringResource(R.string.onboarding_about_tagline),
            style = CalmTheme.type.body,
            color = c.inkMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ExternalIcon() {
    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = CalmTheme.colors.inkMuted, modifier = Modifier.size(18.dp))
}
