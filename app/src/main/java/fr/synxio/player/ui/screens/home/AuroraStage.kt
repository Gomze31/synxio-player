package fr.synxio.player.ui.screens.home

import fr.synxio.player.ui.theme.calm.AuroraPalette
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.synxio.design.SignatureMark
import fr.synxio.player.R
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

@Composable
internal fun AuroraMasthead(greeting: String, actions: HomeActions) {
    val c = CalmTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = Space.screen, end = 6.dp).heightIn(min = 68.dp),
        verticalAlignment = Alignment.CenterVertically) {
        val window = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize
        val sidebar = window.width >= 1060.dp && window.height >= 540.dp
        if (!sidebar) SignatureMark(Modifier.size(35.dp), c.accent)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            val compact = window.width < 360.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f
            Text(when {
                sidebar -> greeting
                compact -> "Synxio"
                else -> "Synxio Player"
            }, style = CalmTheme.type.title, color = c.ink, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
            if (!sidebar) Text(greeting, style = CalmTheme.type.caption, color = c.inkMuted)
        }
        val wide = androidx.compose.ui.platform.LocalWindowInfo.current.containerDpSize.width >= 840.dp
        Row(Modifier.clip(RoundedCornerShape(14.dp)).background(c.surfaceRaised)
            .clickable(role = Role.Button, onClick = actions.onSearch)
            .heightIn(min = 48.dp).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, stringResource(R.string.aurora_search), tint = c.ink, modifier = Modifier.size(22.dp))
            if (wide) Text(stringResource(R.string.aurora_hint), Modifier.padding(horizontal = 8.dp),
                color = c.inkMuted, style = CalmTheme.type.caption)
        }
        actions.onEditHome?.let { IconAction(Icons.Rounded.Tune, stringResource(R.string.layout_home), it) }
        IconAction(Icons.Rounded.Settings, stringResource(R.string.nav_settings), actions.onOpenSettings)
    }
}

@Composable
internal fun StageBanner(start: () -> Unit, title: String? = null, subtitle: String? = null, explore: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(22.dp)
    val night = AuroraPalette.Night
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = 6.dp)
        .clip(shape).background(night).border(1.dp, AuroraPalette.StageEdge, shape)
        .clickable(role = Role.Button, onClickLabel = title ?: stringResource(R.string.aurora_shuffle), onClick = start)) {
        val roomy = maxWidth > 465.dp
        Image(painterResource(R.drawable.aurora_stage), null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
        Box(Modifier.matchParentSize().background(AuroraPalette.Spotlight))
        Column(Modifier.fillMaxWidth().heightIn(min = if (roomy) 240.dp else 192.dp)
            .padding(if (roomy) 28.dp else 18.dp), verticalArrangement = Arrangement.Center) {
            Text("SYNXIO", style = CalmTheme.type.overline.copy(letterSpacing = 3.sp), color = AuroraPalette.Lilac)
            Spacer(Modifier.height(6.dp))
            val type = if (roomy) CalmTheme.type.display else CalmTheme.type.headline.copy(fontSize = 26.sp, lineHeight = 29.sp)
            Text(title ?: stringResource(R.string.aurora_headline), style = type, color = Color.White)
            if (title == null) Text(stringResource(R.string.aurora_promise), style = type, color = AuroraPalette.Ice)
            if (subtitle != null) Text(subtitle, Modifier.fillMaxWidth(.65f), style = CalmTheme.type.label,
                color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(16.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.clip(RoundedCornerShape(14.dp)).background(AuroraPalette.Action).clickable(role = Role.Button, onClick = start)
                    .heightIn(min = 48.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Text(stringResource(if (title == null) R.string.aurora_shuffle else R.string.design_play),
                        style = CalmTheme.type.label, color = Color.White)
                }
                if (explore != null) Box(Modifier.clip(RoundedCornerShape(14.dp)).background(night.copy(.78f))
                    .border(1.dp, Color.White.copy(.65f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = explore).heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.signature_explore_flow), color = Color.White, style = CalmTheme.type.label)
                }
            }
        }
    }
}
