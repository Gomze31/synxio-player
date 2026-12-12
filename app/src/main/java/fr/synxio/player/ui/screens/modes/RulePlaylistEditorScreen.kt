package fr.synxio.player.ui.screens.modes

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.synxio.player.R
import fr.synxio.player.data.model.RuleField
import fr.synxio.player.data.model.RuleOperator
import fr.synxio.player.data.model.RulePlaylistRules
import fr.synxio.player.data.model.SmartRule
import fr.synxio.player.data.model.SmartSort
import fr.synxio.player.ui.design.CalmChip
import fr.synxio.player.ui.design.CalmTextField
import fr.synxio.player.ui.design.ChoiceRow
import fr.synxio.player.ui.design.IconAction
import fr.synxio.player.ui.design.LoadingList
import fr.synxio.player.ui.design.PrimaryButton
import fr.synxio.player.ui.design.SecondaryButton
import fr.synxio.player.ui.screens.tools.ChipFlow
import fr.synxio.player.ui.screens.tools.PickerOption
import fr.synxio.player.ui.screens.tools.PickerSheet
import fr.synxio.player.ui.screens.tools.ToolFooter
import fr.synxio.player.ui.screens.tools.ToolNote
import fr.synxio.player.ui.screens.tools.ToolPage
import fr.synxio.player.ui.screens.tools.ToolSection
import fr.synxio.player.ui.text.label
import fr.synxio.player.ui.theme.calm.CalmTheme
import fr.synxio.player.ui.theme.calm.Space
import fr.synxio.player.ui.theme.calm.tabular
import fr.synxio.player.ui.viewmodel.RulePlaylistEditorState
import fr.synxio.player.ui.viewmodel.RulePlaylistEditorViewModel

private val RuleField.isNumeric: Boolean
    get() = this != RuleField.FAVORITE && RuleOperator.CONTAINS !in operators

/** Erreur d'un critère (valeur manquante, nombre attendu), ou null. */
@StringRes
internal fun SmartRule.ruleError(): Int? = when {
    field == RuleField.FAVORITE -> null
    value.isBlank() -> R.string.library_rule_error_value
    field.isNumeric && value.trim().toLongOrNull() == null -> R.string.library_rule_error_number
    else -> null
}

/** Enregistrable : un nom, au moins un critère ou une alternative, et aucune valeur fautive. */
internal fun ruleFormValid(state: RulePlaylistEditorState): Boolean =
    state.canSave && (state.rules + state.anyOf).all { it.ruleError() == null }

@StringRes
private fun SmartRule.valueHint(): Int? =
    if (operator == RuleOperator.IN_LAST_DAYS || operator == RuleOperator.NOT_IN_LAST_DAYS) R.string.library_rule_hint_days else null

class RuleEditorActions(
    val onBack: () -> Unit = {},
    val onName: (String) -> Unit = {},
    val onMatchAll: (Boolean) -> Unit = {},
    /** Index, groupe « l'un de » (true) ou critères (false), nouvelle valeur. */
    val onField: (Int, Boolean, RuleField) -> Unit = { _, _, _ -> },
    val onOperator: (Int, Boolean, RuleOperator) -> Unit = { _, _, _ -> },
    val onValue: (Int, Boolean, String) -> Unit = { _, _, _ -> },
    val onRemove: (Int, Boolean) -> Unit = { _, _ -> },
    val onAddRule: () -> Unit = {},
    val onAddAnyOf: () -> Unit = {},
    val onSort: (SmartSort) -> Unit = {},
    val onDescending: (Boolean) -> Unit = {},
    val onLimit: (String) -> Unit = {},
    val onSave: () -> Unit = {},
)

/** Ce qu'une feuille de choix est en train de modifier. */
private sealed interface Picking {
    data class Field(val index: Int, val group: Boolean, val current: RuleField) : Picking
    data class Operator(val index: Int, val group: Boolean, val rule: SmartRule) : Picking
    data object Sort : Picking
}

/**
 * Éditeur de playlist à règles : nom, critères (tous ou au moins un), alternatives « l'un de »,
 * tri et limite. Les erreurs ne s'affichent qu'après une tentative d'enregistrement refusée ;
 * le nombre de titres trouvés se met à jour en direct.
 */
@Composable
fun RulePlaylistEditorScreen(state: RulePlaylistEditorState, isEdit: Boolean, actions: RuleEditorActions, modifier: Modifier = Modifier) {
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    val title = stringResource(if (isEdit) R.string.library_rule_editor_edit_title else R.string.library_rules_new_rule)
    ToolPage(title, actions.onBack, modifier) {
        if (state.loading) {
            LoadingList(Modifier.weight(1f), rows = 4)
        } else {
            LazyColumn(Modifier.weight(1f).imePadding()) {
                item(key = "name") {
                    ToolSection(stringResource(R.string.playlist_sheet_name))
                    CalmTextField(
                        value = state.name,
                        onValueChange = actions.onName,
                        label = stringResource(R.string.library_rule_name_label),
                        error = if (showErrors && state.name.isBlank()) stringResource(R.string.library_playlist_name_required) else null,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen),
                    )
                }
                item(key = "match") {
                    ToolSection(stringResource(R.string.library_rule_match_title))
                    ChipFlow {
                        CalmChip(stringResource(R.string.library_rule_match_all), state.matchAll, { actions.onMatchAll(true) })
                        CalmChip(stringResource(R.string.library_rule_match_any), !state.matchAll, { actions.onMatchAll(false) })
                    }
                }
                item(key = "rules-title") {
                    ToolSection(stringResource(R.string.library_rule_criteria_title))
                    if (state.rules.isEmpty()) {
                        val missing = showErrors && state.anyOf.isEmpty()
                        Text(
                            stringResource(if (missing) R.string.library_rule_error_no_criteria else R.string.library_rule_criteria_empty),
                            style = CalmTheme.type.body,
                            color = if (missing) CalmTheme.colors.danger else CalmTheme.colors.inkMuted,
                            modifier = Modifier.padding(horizontal = Space.screen),
                        )
                    }
                }
                itemsIndexed(state.rules, key = { i, _ -> "rule-$i" }) { index, rule ->
                    RuleBlock(stringResource(R.string.library_rule_criterion_n, index + 1), rule, showErrors, index, false, actions) { picking = it }
                }
                item(key = "add-rule") {
                    SecondaryButton(
                        stringResource(R.string.library_rule_add_criterion),
                        actions.onAddRule,
                        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
                        icon = Icons.Rounded.Add,
                    )
                }
                item(key = "anyof-title") {
                    ToolSection(stringResource(R.string.library_rule_anyof_title))
                    ToolNote(stringResource(R.string.library_rule_anyof_help))
                }
                itemsIndexed(state.anyOf, key = { i, _ -> "anyof-$i" }) { index, rule ->
                    val letter = ('A' + index).toString()
                    RuleBlock(stringResource(R.string.library_rule_alternative_n, letter), rule, showErrors, index, true, actions) { picking = it }
                }
                item(key = "add-anyof") {
                    SecondaryButton(
                        stringResource(R.string.library_rule_add_alternative),
                        actions.onAddAnyOf,
                        Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.s),
                        icon = Icons.Rounded.Add,
                    )
                }
                item(key = "sort") {
                    ToolSection(stringResource(R.string.library_rule_sort_title))
                    ChoiceRow(stringResource(R.string.library_rule_sort_by), state.sort.label(), { picking = Picking.Sort })
                    ChipFlow {
                        CalmChip(stringResource(R.string.library_rule_sort_ascending), !state.descending, { actions.onDescending(false) })
                        CalmChip(stringResource(R.string.library_rule_sort_descending), state.descending, { actions.onDescending(true) })
                    }
                }
                item(key = "limit") {
                    ToolSection(stringResource(R.string.library_rule_limit_title))
                    CalmTextField(
                        value = state.limitText,
                        onValueChange = actions.onLimit,
                        label = stringResource(R.string.library_rule_limit_label),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen),
                    )
                    ToolNote(stringResource(R.string.library_rule_limit_help))
                }
            }
        }
        HorizontalDivider(color = CalmTheme.colors.hairline)
        ToolFooter {
            Text(
                pluralStringResource(R.plurals.library_rule_matches, state.matchCount, state.matchCount),
                style = CalmTheme.type.bodyStrong.tabular(),
                color = CalmTheme.colors.ink,
            )
            PrimaryButton(
                stringResource(R.string.common_action_save),
                { if (ruleFormValid(state)) actions.onSave() else showErrors = true },
                Modifier.fillMaxWidth(),
                enabled = !state.loading,
                icon = Icons.Rounded.Check,
            )
        }
    }
    when (val p = picking) {
        is Picking.Field -> PickerSheet(
            title = stringResource(R.string.library_rule_field),
            options = RuleField.entries.map { PickerOption(it, it.label()) },
            selected = p.current,
            onSelect = { picking = null; actions.onField(p.index, p.group, it) },
            onDismiss = { picking = null },
        )
        is Picking.Operator -> PickerSheet(
            title = stringResource(R.string.library_rule_condition),
            options = p.rule.field.operators.map { PickerOption(it, it.label()) },
            selected = p.rule.operator,
            onSelect = { picking = null; actions.onOperator(p.index, p.group, it) },
            onDismiss = { picking = null },
        )
        Picking.Sort -> PickerSheet(
            title = stringResource(R.string.library_rule_sort_by),
            options = SmartSort.entries.map { PickerOption(it, it.label()) },
            selected = state.sort,
            onSelect = { picking = null; actions.onSort(it) },
            onDismiss = { picking = null },
        )
        null -> Unit
    }
}

/** Un critère : titre et retrait, champ et condition par feuille de choix, valeur saisie. */
@Composable
private fun RuleBlock(
    title: String,
    rule: SmartRule,
    showErrors: Boolean,
    index: Int,
    group: Boolean,
    actions: RuleEditorActions,
    onPick: (Picking) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
        Row(Modifier.fillMaxWidth().padding(start = Space.screen, end = Space.s), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = CalmTheme.type.bodyStrong,
                color = CalmTheme.colors.ink,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconAction(Icons.Rounded.Close, stringResource(R.string.library_rule_remove, title), { actions.onRemove(index, group) })
        }
        ChoiceRow(stringResource(R.string.library_rule_field), rule.field.label(), { onPick(Picking.Field(index, group, rule.field)) })
        ChoiceRow(stringResource(R.string.library_rule_condition), rule.operator.label(), { onPick(Picking.Operator(index, group, rule)) })
        if (rule.field != RuleField.FAVORITE) {
            val error = if (showErrors) rule.ruleError()?.let { stringResource(it) } else null
            val hint = rule.valueHint()?.let { stringResource(it) }
            CalmTextField(
                value = rule.value,
                onValueChange = { actions.onValue(index, group, it) },
                label = stringResource(R.string.library_rule_value),
                error = error,
                keyboardOptions = KeyboardOptions(keyboardType = if (rule.field.isNumeric) KeyboardType.Number else KeyboardType.Text),
                modifier = Modifier.fillMaxWidth().padding(horizontal = Space.screen),
            )
            if (error == null && hint != null) ToolNote(hint)
        }
    }
}

/** Route de l'éditeur : charge la playlist (ou le brouillon dicté) et se ferme une fois enregistrée. */
@Composable
fun RulePlaylistEditorRoute(
    ruleId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    draft: Pair<String, RulePlaylistRules>? = null,
) {
    val viewModel: RulePlaylistEditorViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(ruleId) { viewModel.load(ruleId, draft) }
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    RulePlaylistEditorScreen(
        state = state,
        isEdit = ruleId > 0,
        actions = RuleEditorActions(
            onBack = onBack,
            onName = viewModel::setName,
            onMatchAll = viewModel::setMatchAll,
            onField = { i, group, field -> viewModel.updateField(i, field, group = group) },
            onOperator = { i, group, op -> viewModel.updateOperator(i, op, group = group) },
            onValue = { i, group, value -> viewModel.updateValue(i, value, group = group) },
            onRemove = { i, group -> if (group) viewModel.removeAnyOf(i) else viewModel.removeRule(i) },
            onAddRule = viewModel::addRule,
            onAddAnyOf = viewModel::addAnyOf,
            onSort = viewModel::setSort,
            onDescending = viewModel::setDescending,
            onLimit = viewModel::setLimitText,
            onSave = viewModel::save,
        ),
        modifier = modifier,
    )
}
