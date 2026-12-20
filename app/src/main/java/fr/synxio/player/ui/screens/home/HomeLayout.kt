package fr.synxio.player.ui.screens.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import fr.synxio.player.R
import fr.synxio.player.ui.design.CalmSheet
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space

internal enum class HomeSection(@StringRes val title: Int) {
    FLOW(R.string.home_flow_title),
    RESUME(R.string.home_resume_title),
    BOOK(R.string.home_book_title),
    MIXES(R.string.home_mixes_title),
    PLAYLISTS(R.string.aurora_playlists),
    ALBUMS(R.string.aurora_albums),
    ARTISTS(R.string.aurora_artists),
    MEMORIES(R.string.home_memories_title),
    ADDED(R.string.home_added_title),
    RECENT(R.string.home_recent_title),
    WEEK(R.string.home_week_title),
}

internal data class SectionChoice(val kind: HomeSection, val visible: Boolean = true)

// Un signe moins masque la section sans perdre sa place. Les futures sections arrivent en fin.
internal fun homeSections(encoded: String): List<SectionChoice> {
    val sections = encoded.split(',').mapNotNull { token ->
        val kind = HomeSection.entries.find { it.name == token.removePrefix("-") } ?: return@mapNotNull null
        SectionChoice(kind, !token.startsWith("-"))
    }
    return (sections + HomeSection.entries.map { SectionChoice(it) }).distinctBy { it.kind }
}

internal fun List<SectionChoice>.encodedLayout(): String =
    if (this == homeSections("")) "" else joinToString(",") { (if (it.visible) "" else "-") + it.kind.name }

@Composable
internal fun HomeLayoutSheet(initial: String, dismiss: () -> Unit, save: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(initial) }
    val sections = homeSections(draft)
    fun move(index: Int, to: Int) {
        if (to in sections.indices) {
            draft = sections.toMutableList().apply { add(to, removeAt(index)) }.encodedLayout()
        }
    }
    CalmSheet(onDismiss = dismiss, title = stringResource(R.string.layout_home)) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            itemsIndexed(sections, key = { _, section -> section.kind.name }) { index, section ->
                val label = stringResource(section.kind.title)
                val c = CalmTheme.colors
                val motion = if (CalmTheme.reduceMotion) Modifier else Modifier.animateItem()
                Row(motion.fillMaxWidth().padding(horizontal = Space.screen), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, Modifier.weight(1f), style = CalmTheme.type.body,
                        color = if (section.visible) c.ink else c.inkMuted)
                    IconAction(
                        Icons.Rounded.KeyboardArrowUp, "${stringResource(R.string.reorder_move_up)} · $label",
                        { move(index, index - 1) }, enabled = index > 0,
                    )
                    IconAction(
                        Icons.Rounded.KeyboardArrowDown, "${stringResource(R.string.reorder_move_down)} · $label",
                        { move(index, index + 1) }, enabled = index < sections.lastIndex,
                    )
                    IconAction(
                        if (section.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        stringResource(if (section.visible) R.string.layout_hide else R.string.layout_show, label),
                        { draft = sections.map { if (it == section) it.copy(visible = !it.visible) else it }.encodedLayout() },
                        tint = if (section.visible) c.accent else c.inkMuted,
                    )
                }
            }
            item {
                CalmTextButton(stringResource(R.string.layout_reset), { draft = "" }, Modifier.fillMaxWidth())
            }
        }
        PrimaryButton(stringResource(R.string.common_action_save), { save(draft); dismiss() },
            Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s))
    }
}
