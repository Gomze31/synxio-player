package fr.synxio.player.ui.screens.player

import fr.synxio.player.ui.theme.calm.auroraPanel
import fr.synxio.player.core.util.asDuration
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import fr.synxio.player.core.util.normalizeForSearch
import fr.synxio.player.data.model.RepeatMode
import fr.synxio.player.ui.design.SearchField
import androidx.compose.foundation.background
import fr.synxio.player.ui.theme.calm.fadeEdges
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import fr.synxio.player.R
import fr.synxio.player.data.model.FlowArc
import fr.synxio.player.data.model.Song
import fr.synxio.player.ui.components.reorderHandle
import fr.synxio.player.ui.components.reorderItem
import fr.synxio.player.ui.components.rememberReorderState
import fr.synxio.player.ui.design.CalmTextButton
import fr.synxio.player.ui.design.EmptyState
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.design.TrackRow
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.text.resolve
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular

/**
 * File d'attente dans la feuille du lecteur. Glisser la poignée déplace une ligne ; balayer
 * une ligne vers la gauche la retire ; le menu de chaque ligne offre Monter, Descendre et
 * Retirer pour qui ne peut pas glisser (lecteur d'écran). La liste s'ouvre sur le titre en cours.
 */
@Composable
internal fun QueuePanel(state: PlayerState, actions: PlayerActions, modifier: Modifier = Modifier) {
    val c = CalmTheme.colors
    val queue = state.queue
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    fun closeSearch() {
        query = ""
        searching = false
    }
    BackHandler(enabled = searching) { closeSearch() }
    val remaining = remember(queue, state.queueIndex, state.shuffle, state.repeatMode) {
        remainingQueueDuration(state)
    }
    Column(modifier.fillMaxSize().auroraPanel(20.dp).testTag(PlayerTags.QUEUE)) {
        Row(
            Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s, top = Space.m, bottom = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.player_queue_title),
                    style = CalmTheme.type.title,
                    color = c.ink,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    pluralStringResource(R.plurals.common_songs_count, queue.size, queue.size),
                    style = CalmTheme.type.caption.tabular(),
                    color = c.inkMuted,
                )
            }
            if (searching) {
                IconAction(Icons.Rounded.Close, stringResource(R.string.queue_search_close), ::closeSearch)
            } else if (queue.isNotEmpty()) {
                IconAction(Icons.Rounded.Search, stringResource(R.string.queue_search), { searching = true })
                IconAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.player_queue_save_title), actions.onSaveQueue)
                CalmTextButton(stringResource(R.string.player_queue_clear), actions.onClearQueue)
            }
        }
        if (searching) {
            val focus = remember { FocusRequester() }
            val manager = LocalFocusManager.current
            SearchField(
                value = query, onValueChange = { query = it },
                placeholder = stringResource(R.string.queue_search_hint), label = stringResource(R.string.queue_search),
                focusRequester = focus, onSearch = { manager.clearFocus() },
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
            QueueResults(state, actions, query, ::closeSearch, Modifier.weight(1f))
            return@Column
        }
        if (remaining > 0) Text(
            stringResource(R.string.signature_time_left, remaining.asDuration()),
            modifier = Modifier.padding(start = Space.screen, bottom = Space.s),
            style = CalmTheme.type.caption.tabular(),
            color = c.inkMuted,
        )
        if (queue.size - state.queueIndex - 1 >= 2) FlowRow(state, actions)
        if (queue.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.player_queue_empty_title),
                message = stringResource(R.string.player_queue_empty_subtitle),
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                modifier = Modifier.weight(1f),
            )
        } else {
            QueueList(state, actions, Modifier.weight(1f))
        }
    }
}

/**
 * Flow : réordonne ce qui suit le titre en cours par tempo et tonalité. Le bouton bascule
 * (second toucher : l'ordre d'avant) ; l'icône voisine choisit l'arc.
 */
@Composable
private fun FlowRow(state: PlayerState, actions: PlayerActions) {
    val c = CalmTheme.colors
    var arcMenu by remember { mutableStateOf(false) }
    // Onde : Flow est une carte tonale, à part de la liste qu'elle réordonne.
    val card = fr.synxio.design.Signature.Control
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Space.m, end = Space.m, top = Space.xs, bottom = Space.s)
            .clip(card)
            .background(c.surface.copy(alpha = 0.72f), card)
            .padding(start = Space.l, end = Space.xs, top = Space.s, bottom = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (state.flowActive) stringResource(R.string.player_queue_flow_arc, state.flowArc.label())
                else stringResource(R.string.player_action_flow),
                style = CalmTheme.type.label,
                color = c.ink,
            )
            Text(
                when {
                    state.flowActive && state.flowReason != null ->
                        stringResource(R.string.player_np_flow_reason, state.flowReason.resolve())
                    state.flowActive -> stringResource(R.string.player_queue_flow_active)
                    else -> stringResource(R.string.player_queue_flow_hint)
                },
                style = CalmTheme.type.caption,
                color = c.inkMuted,
                maxLines = 2,
            )
        }
        SecondaryButton(
            stringResource(if (state.flowActive) R.string.player_queue_flow_restore else R.string.player_action_flow),
            actions.onToggleFlow,
        )
        Box {
            IconAction(Icons.Rounded.Tune, stringResource(R.string.player_queue_flow_choose_arc), { arcMenu = true })
            DropdownMenu(expanded = arcMenu, onDismissRequest = { arcMenu = false }, containerColor = c.surfaceRaised) {
                FlowArc.entries.forEach { arc ->
                    DropdownMenuItem(
                        text = { Text(arc.label(), style = CalmTheme.type.body) },
                        leadingIcon = if (state.flowActive && arc == state.flowArc) {
                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                        } else null,
                        onClick = { arcMenu = false; actions.onFlowArc(arc) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueList(state: PlayerState, actions: PlayerActions, modifier: Modifier) {
    val c = CalmTheme.colors
    val reduceMotion = CalmTheme.reduceMotion
    val queue = state.queue
    // Clés stables malgré les doublons (« id#rang d'apparition ») : un index changerait à chaque
    // déplacement et la ligne ne serait plus suivie.
    val keys = remember(queue) { queueKeys(queue) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (state.queueIndex - 1).coerceIn(0, (queue.size - 1).coerceAtLeast(0)),
    )
    val keyed = remember(queue, keys) { keys.zip(queue) }
    val reorder = rememberReorderState(listState = listState, source = keyed, keyOf = { it.first }, onCommit = actions.onMoveInQueue)
    LazyColumn(state = listState, modifier = modifier.fillMaxWidth().fadeEdges(top = 12.dp, bottom = 40.dp)) {
        itemsIndexed(reorder.items, key = { _, item -> item.first }) { index, (key, song) ->
            val first = state.queueIndex + 1
            val end = first + state.priorityCount
            val priority = index in first until end
            if (index == first || index == end) {
                val title = if (priority) R.string.queue_move_next else R.string.queue_following
                Text(stringResource(title), style = CalmTheme.type.bodyStrong,
                    color = if (priority) c.accent else c.inkMuted,
                    modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s))
            }
            val dragged = reorder.draggingKey == key
            val dismiss = rememberSwipeToDismissBoxState(
                confirmValueChange = { value ->
                    if (value == SwipeToDismissBoxValue.EndToStart) {
                        keys.indexOf(key).takeIf { it >= 0 }?.let(actions.onRemoveFromQueue)
                        true
                    } else false
                },
            )
            SwipeToDismissBox(
                state = dismiss,
                enableDismissFromStartToEnd = false,
                gesturesEnabled = !dragged,
                backgroundContent = {
                    Box(
                        Modifier.fillMaxSize().background(c.surfaceSunken).padding(horizontal = Space.xl),
                        contentAlignment = Alignment.CenterEnd,
                    ) { Icon(Icons.Rounded.Close, contentDescription = null, tint = c.danger) }
                },
                modifier = (if (reduceMotion || dragged) {
                    Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
                } else {
                    Modifier.animateItem()
                }).reorderItem(reorder, key),
            ) {
                QueueRow(
                    song = song,
                    index = index,
                    isCurrent = keys.getOrNull(state.queueIndex) == key,
                    dragged = dragged,
                    priority = priority,
                    canChange = index != state.queueIndex,
                    onChange = { position ->
                        if (position < state.queueIndex) actions.onMoveInQueue(position, end - 1)
                        else actions.onChangePriority(position)
                    },
                    canMoveUp = index > 0 && index != first && index != end,
                    canMoveDown = index < queue.lastIndex && index + 1 != first && index + 1 != end,
                    modifier = Modifier.reorderHandle(reorder, key),
                    onClick = { keys.indexOf(key).takeIf { it >= 0 }?.let(actions.onSkipTo) },
                    onMove = actions.onMoveInQueue,
                    onRemove = actions.onRemoveFromQueue,
                )
            }
        }
    }
}

@Composable
private fun QueueRow(
    song: Song,
    index: Int,
    isCurrent: Boolean,
    dragged: Boolean,
    priority: Boolean,
    canChange: Boolean,
    onChange: (Int) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = CalmTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    TrackRow(
        title = song.title,
        subtitle = song.displayArtist,
        onClick = onClick,
        artworkModel = song.artworkUri,
        isCurrent = isCurrent,
        modifier = Modifier.background(when {
            dragged -> c.surfaceRaised
            isCurrent -> androidx.compose.ui.graphics.lerp(c.background, c.accent, 0.10f)
            else -> c.background
        }),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.DragHandle,
                    contentDescription = stringResource(R.string.player_queue_move_item, song.title),
                    tint = if (dragged) c.accent else c.inkMuted,
                    modifier = Modifier.size(Space.touchTarget).then(modifier).padding(Space.m),
                )
                Box {
                    IconAction(Icons.Rounded.MoreVert, stringResource(R.string.player_queue_item_options, song.title), { menuOpen = true })
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = c.surfaceRaised) {
                        if (canChange) {
                            DropdownMenuItem(
                                text = { Text(stringResource(if (priority) R.string.queue_return else R.string.queue_move_next),
                                    style = CalmTheme.type.body) },
                                onClick = { menuOpen = false; onChange(index) },
                            )
                        }
                        if (canMoveUp) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reorder_move_up), style = CalmTheme.type.body) },
                                onClick = { menuOpen = false; onMove(index, index - 1) },
                            )
                        }
                        if (canMoveDown) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.reorder_move_down), style = CalmTheme.type.body) },
                                onClick = { menuOpen = false; onMove(index, index + 1) },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.player_queue_remove_item), style = CalmTheme.type.body) },
                            onClick = { menuOpen = false; onRemove(index) },
                        )
                    }
                }
            }
        },
    )
}

/** Clé de chaque ligne : « id#rang », stable même quand un titre figure deux fois dans la file. */
internal fun queueKeys(queue: List<Song>): List<String> {
    val seen = HashMap<Long, Int>()
    return queue.map { song ->
        val n = seen.getOrDefault(song.id, 0)
        seen[song.id] = n + 1
        "${song.id}#$n"
    }
}

/** Déplacer un élément antérieur décale aussi le titre en cours d’une place. */
internal fun nextQueueIndex(state: PlayerState, from: Int): Int? {
    val now = state.queueIndex
    if (state.shuffle || state.repeatMode == RepeatMode.ONE || now !in state.queue.indices ||
        from !in state.queue.indices || from == now || from == now + 1
    ) return null
    return if (from < now) now else now + 1
}

internal fun queueMatches(index: List<String>, query: String): List<Int> {
    val terms = query.normalizeForSearch().split(Regex("\\s+")).filter { it.isNotBlank() }
    return index.indices.filter { position -> terms.all { it in index[position] } }
}

@Composable
private fun QueueResults(
    state: PlayerState,
    actions: PlayerActions,
    query: String,
    close: () -> Unit,
    modifier: Modifier,
) {
    val queue = state.queue
    val index = remember(queue) {
        queue.map { "${it.title} ${it.displayArtist} ${it.displayAlbum}".normalizeForSearch() }
    }
    val matches = remember(index, query) { queueMatches(index, query) }
    val scroll = rememberLazyListState()
    LaunchedEffect(query) { scroll.scrollToItem(0) }
    Column(modifier.fillMaxWidth()) {
        Text(
            if (matches.isEmpty()) stringResource(R.string.queue_search_empty)
            else pluralStringResource(R.plurals.common_songs_count, matches.size, matches.size),
            style = CalmTheme.type.caption, color = CalmTheme.colors.inkMuted,
            modifier = Modifier.padding(horizontal = Space.screen, vertical = Space.s),
        )
        LazyColumn(state = scroll, modifier = Modifier.weight(1f)) {
            items(matches.size) { row ->
                val position = matches[row]
                val song = queue[position]
                val earlier = position < state.queueIndex
                val target = earlier || position > state.queueIndex + state.priorityCount
                TrackRow(
                    title = song.title,
                    subtitle = "${position + 1}  ·  ${song.displayArtist}",
                    artworkModel = song.artworkUri,
                    isCurrent = position == state.queueIndex,
                    onClick = { close(); actions.onSkipTo(position) },
                    trailing = {
                        if (target) {
                            IconAction(Icons.AutoMirrored.Rounded.QueueMusic,
                                stringResource(R.string.queue_move_next_song, song.title),
                                {
                                    close()
                                    if (earlier) actions.onMoveInQueue(position, state.queueIndex + state.priorityCount)
                                    else actions.onChangePriority(position)
                                })
                        }
                    },
                )
            }
        }
    }
}
