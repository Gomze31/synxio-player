package fr.synxio.player.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import fr.synxio.player.ui.text.fileSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.BuildConfig
import fr.synxio.player.R
import fr.synxio.player.ui.components.BrandButton
import fr.synxio.player.ui.components.GlassCard
import fr.synxio.player.ui.components.enterCascade
import fr.synxio.player.ui.components.pressBounce
import fr.synxio.player.ui.theme.EyebrowTextStyle
import fr.synxio.player.ui.theme.LocalGlowEffects
import fr.synxio.player.ui.theme.Radius
import fr.synxio.player.ui.theme.Space
import fr.synxio.player.ui.theme.SynxioShape
import fr.synxio.player.ui.theme.SynxioTheme
import fr.synxio.player.ui.theme.TabularNumbers
import fr.synxio.player.ui.theme.glass
import fr.synxio.player.ui.theme.glowShadow
import fr.synxio.player.ui.theme.synxioTopBarColors
import fr.synxio.player.ui.viewmodel.DiagnosticsViewModel

/**
 * À propos : la vitrine de l'app. Logo posé sur la signature, nom en grand, version, puis
 * ce qu'il faut savoir sur les données et où trouver le code.
 *
 * Les liens ne s'affichent que si le dépôt de publication est connu à la compilation :
 * un lien vers nulle part serait pire que pas de lien.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val uriHandler = LocalUriHandler.current
    val repo = BuildConfig.UPDATE_REPO.trim()
    val diagnosticsViewModel: DiagnosticsViewModel = hiltViewModel()
    val diagnostic by diagnosticsViewModel.summary.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmExport by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val exportTitle = stringResource(R.string.onboarding_about_export_title)

    LaunchedEffect(exportTitle) {
        diagnosticsViewModel.shareIntents.collect { intent ->
            runCatching { context.startActivity(Intent.createChooser(intent, exportTitle)) }
                .onFailure { diagnosticsViewModel.reportShareFailure(it) }
        }
    }

    if (confirmExport) {
        AlertDialog(
            onDismissRequest = { confirmExport = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(exportTitle) },
            text = { Text(stringResource(R.string.onboarding_about_export_message)) },
            confirmButton = {
                BrandButton(
                    text = stringResource(R.string.onboarding_about_export_action),
                    onClick = { confirmExport = false; diagnosticsViewModel.export() },
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmExport = false }) { Text(stringResource(R.string.common_action_cancel)) }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.onboarding_about_clear_title)) },
            text = { Text(stringResource(R.string.onboarding_about_clear_message)) },
            confirmButton = {
                BrandButton(
                    text = stringResource(R.string.onboarding_about_clear_action),
                    onClick = { confirmClear = false; diagnosticsViewModel.clear() },
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.common_action_cancel)) }
            },
        )
    }
    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                colors = synxioTopBarColors(),
                // Le titre est porté par la vitrine en dessous : la barre reste muette.
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.onboarding_action_back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.gutter)
                .padding(bottom = Space.xxxl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AboutHero(Modifier.enterCascade(0, key = "about-hero"))

            Spacer(Modifier.height(Space.xxl))

            AboutGroupTitle(stringResource(R.string.onboarding_about_group_essentials), Modifier.enterCascade(1, key = "about-t1"))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .enterCascade(2, key = "about-c1"),
                contentPadding = Space.xs,
            ) {
                Column {
                    AboutLine(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.onboarding_about_privacy_title),
                        text = stringResource(R.string.onboarding_about_privacy_text),
                    )
                    AboutDivider()
                    AboutLine(
                        icon = Icons.Rounded.Code,
                        title = stringResource(R.string.onboarding_about_open_source_title),
                        text = stringResource(R.string.onboarding_about_open_source_text),
                    )
                }
            }

            Spacer(Modifier.height(Space.xl))

            AboutGroupTitle(stringResource(R.string.onboarding_about_group_links), Modifier.enterCascade(3, key = "about-t2"))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .enterCascade(4, key = "about-c2"),
                contentPadding = Space.xs,
            ) {
                Column {
                    if (repo.isNotBlank()) {
                        AboutLine(
                            icon = Icons.Rounded.Code,
                            title = stringResource(R.string.onboarding_about_source_title),
                            text = "github.com/$repo",
                            onClick = { runCatching { uriHandler.openUri("https://github.com/$repo") } },
                        )
                        AboutDivider()
                        AboutLine(
                            icon = Icons.Rounded.NewReleases,
                            title = stringResource(R.string.onboarding_about_release_notes_title),
                            text = stringResource(R.string.onboarding_about_release_notes_text),
                            onClick = { runCatching { uriHandler.openUri("https://github.com/$repo/releases") } },
                        )
                        AboutDivider()
                    }
                    AboutLine(
                        icon = Icons.Rounded.Lyrics,
                        title = stringResource(R.string.onboarding_about_lyrics_title),
                        text = stringResource(R.string.onboarding_about_lyrics_text),
                        onClick = { runCatching { uriHandler.openUri("https://lrclib.net") } },
                    )
                }
            }

            Spacer(Modifier.height(Space.xl))

            AboutGroupTitle(stringResource(R.string.onboarding_about_group_diagnostics), Modifier.enterCascade(5, key = "about-t3"))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .enterCascade(6, key = "about-c3"),
                contentPadding = Space.xs,
            ) {
                Column {
                    val crashes = if (diagnostic.crashCount == 0) {
                        stringResource(R.string.onboarding_about_crashes_none)
                    } else {
                        pluralStringResource(R.plurals.onboarding_about_crashes_count, diagnostic.crashCount, diagnostic.crashCount)
                    }
                    AboutLine(
                        icon = Icons.Rounded.BugReport,
                        title = stringResource(R.string.onboarding_about_log_title),
                        text = stringResource(R.string.onboarding_about_log_text, fileSize(diagnostic.logBytes), crashes),
                    )
                    AboutDivider()
                    AboutLine(
                        icon = Icons.Rounded.Share,
                        title = stringResource(R.string.onboarding_about_export_action),
                        text = stringResource(R.string.onboarding_about_export_row_text),
                        onClick = { confirmExport = true },
                    )
                    AboutDivider()
                    AboutLine(
                        icon = Icons.Rounded.DeleteSweep,
                        title = stringResource(R.string.onboarding_about_clear_action),
                        text = stringResource(R.string.onboarding_about_clear_row_text),
                        onClick = { confirmClear = true },
                    )
                }
            }
        }
    }
}

/**
 * Vitrine : logo sur un disque à la signature qui éclaire la scène, « Synxio » en
 * display rempli du dégradé, puis la version dans une pilule de verre.
 */
@Composable
private fun AboutHero(modifier: Modifier = Modifier) {
    val colors = SynxioTheme.colors
    val glow = LocalGlowEffects.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Space.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (glow) {
                // Halo large et diffus : la pochette « allume » le fond, le logo aussi.
                Box(
                    Modifier
                        .size(220.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(colors.brandEnd.copy(alpha = 0.30f), Color.Transparent)
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .glowShadow(RoundedCornerShape(Radius.xl), colors.brandEnd, elevation = 30.dp)
                    .clip(RoundedCornerShape(Radius.xl))
                    .background(colors.brandBrush),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.onBrand),
                    modifier = Modifier.size(112.dp),
                )
            }
        }

        Spacer(Modifier.height(Space.lg))
        Text(
            stringResource(R.string.onboarding_about_hero_eyebrow),
            style = EyebrowTextStyle,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            "Synxio",
            style = MaterialTheme.typography.displayLarge.copy(brush = colors.brandBrushHorizontal),
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Space.md))
        Text(
            stringResource(R.string.onboarding_about_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.labelLarge.merge(TabularNumbers),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .clip(SynxioShape.pill)
                .glass(SynxioShape.pill, strength = 0.6f)
                .padding(horizontal = Space.lg, vertical = Space.sm),
        )
        Spacer(Modifier.height(Space.lg))
        Text(
            stringResource(R.string.onboarding_about_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AboutGroupTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title.uppercase(),
        style = EyebrowTextStyle,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Space.xs, bottom = Space.sm)
            .semantics { heading() },
    )
}

@Composable
private fun AboutDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 64.dp, end = Space.md),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )
}

/**
 * Ligne d'information, cliquable quand elle mène quelque part (lien externe signalé par
 * une flèche sortante, pour qu'on sache qu'on quitte l'app).
 */
@Composable
private fun AboutLine(
    icon: ImageVector,
    title: String,
    text: String,
    onClick: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val openLabel = stringResource(R.string.onboarding_about_open)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Space.touchTarget)
            .clip(SynxioShape.cardSm)
            .then(
                if (onClick != null) {
                    Modifier
                        .pressBounce(0.98f)
                        .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onClick)
                } else Modifier
            )
            .padding(horizontal = Space.md, vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(Space.md))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        if (onClick != null) {
            Spacer(Modifier.width(Space.sm))
            Icon(
                Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
