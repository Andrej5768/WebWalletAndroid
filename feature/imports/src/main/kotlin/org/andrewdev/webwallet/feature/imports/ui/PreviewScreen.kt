package org.andrewdev.webwallet.feature.imports.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import org.andrewdev.webwallet.core.designsystem.component.WwFilterChip
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.model.Category
import org.andrewdev.webwallet.core.model.CategoryKind
import org.andrewdev.webwallet.core.model.ImportOperation
import org.andrewdev.webwallet.core.model.ImportResult
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.ui.EmptyState
import org.andrewdev.webwallet.core.ui.ErrorState
import org.andrewdev.webwallet.core.ui.SkeletonList
import org.andrewdev.webwallet.core.ui.WarnCard
import org.andrewdev.webwallet.core.ui.WwCard
import org.andrewdev.webwallet.core.ui.message
import org.andrewdev.webwallet.core.ui.sectionHeading
import org.andrewdev.webwallet.feature.imports.ImportPreviewViewModel
import org.andrewdev.webwallet.feature.imports.PreviewFilter
import org.andrewdev.webwallet.feature.imports.PreviewUiState
import org.andrewdev.webwallet.feature.imports.R
import org.andrewdev.webwallet.feature.imports.RowEdit

private const val LOAD_AHEAD = 10

@Composable
fun ImportPreviewRoute(
    id: String,
    onClose: () -> Unit,
    openTransactions: () -> Unit,
    viewModel: ImportPreviewViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(id) { viewModel.load(id) }
    val leave = {
        viewModel.discard()
        onClose()
    }
    // Leaving a preview drops it on the server; once it is imported there is nothing left to guard.
    BackHandler(
        enabled = !state.confirming && state.result == null,
    ) { if (state.selecting) viewModel.clearSelection() else leave() }
    val result = state.result
    if (result != null) {
        ResultScreen(
            title = stringResource(R.string.feature_imports_result_title),
            stats = bankStats(result),
            warnings = result.warnings,
            linkText = stringResource(R.string.feature_imports_result_to_transactions),
            onLink = openTransactions,
            onClose = onClose,
        )
        return
    }
    PreviewScreen(
        state = state,
        onBack = leave,
        viewModel = viewModel,
    )
}

/** The preview as dense rows under pinned filters (docs/04 §13.3a). */
@Composable
internal fun PreviewScreen(state: PreviewUiState, onBack: () -> Unit, viewModel: ImportPreviewViewModel) {
    var bulkCategory by remember { mutableStateOf(false) }
    var bulkTag by remember { mutableStateOf(false) }
    // Keys, not operations: an open sheet shows the row as it is now.
    var details by rememberSaveable { mutableStateOf<String?>(null) }
    var categoryFor by rememberSaveable { mutableStateOf<String?>(null) }
    val categoryNames = remember(state.categories) {
        state.categories.flatMap { it.flatten() }.associate { it.id to it.name }
    }
    Scaffold(
        topBar = { PreviewTopBar(state, onBack, viewModel) },
        bottomBar = {
            if (state.first != null && !state.expired) {
                Surface(tonalElevation = Spacing.xs) {
                    if (state.selecting) {
                        BulkBar(
                            enabled = state.selected.isNotEmpty(),
                            onCategory = { bulkCategory = true },
                            onTag = { bulkTag = true },
                            onExclude = viewModel::excludeSelected,
                        )
                    } else {
                        ImportBar(state, viewModel::confirm)
                    }
                }
            }
        },
    ) { padding ->
        when {
            state.expired -> EmptyState(
                title = stringResource(R.string.feature_imports_preview_expired),
                modifier = Modifier.padding(padding),
            )
            state.loading -> SkeletonList(rows = 6, modifier = Modifier.padding(padding))
            state.error != null && state.first == null -> ErrorState(state.error, onRetry = viewModel::retry)
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                FilterBar(state, viewModel::setFilter)
                PreviewList(
                    state = state,
                    categoryNames = categoryNames,
                    onLoadMore = viewModel::loadMore,
                    onSelect = viewModel::toggleSelected,
                    onDetails = { details = it },
                    onCategory = { categoryFor = it },
                )
            }
        }
    }
    state.operations.firstOrNull { it.key == details }?.let { operation ->
        val edit = state.edits.editOf(operation)
        val name = categoryOf(operation, edit, categoryNames)
        OperationSheet(
            operation = operation,
            edit = edit,
            category = if (name != null && edit.categoryId == null) {
                stringResource(R.string.feature_imports_new_category, name)
            } else {
                name
            },
            state = state,
            onChange = { patch -> viewModel.change(operation, patch) },
            onCategory = { categoryFor = operation.key },
            onDismiss = { details = null },
        )
    }
    state.operations.firstOrNull { it.key == categoryFor }?.let { operation ->
        CategorySheet(
            edit = state.edits.editOf(operation),
            categories = state.categories,
            onPick = { id -> viewModel.change(operation) { it.copy(categoryId = id, categoryChanged = true) } },
            onDismiss = { categoryFor = null },
        )
    }
    BulkSheets(
        state = state,
        category = bulkCategory,
        tag = bulkTag,
        onApply = viewModel::applyBulk,
        onDismiss = {
            bulkCategory = false
            bulkTag = false
        },
    )
}

/** The category of one row: the categories of its kind and "Without category". */
@Composable
private fun CategorySheet(edit: RowEdit, categories: List<Category>, onPick: (Long?) -> Unit, onDismiss: () -> Unit) {
    val kind = if (edit.type == TransactionType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
    PickerSheet(
        title = stringResource(R.string.feature_imports_bulk_category),
        options = listOf(PickerOption<Long?>(null, stringResource(R.string.feature_imports_uncategorized))) +
            categoryOptions(categories, kind),
        selected = edit.categoryId,
        onPick = onPick,
        onDismiss = onDismiss,
    )
}

/** A category or a tag for every selected row. */
@Composable
private fun BulkSheets(
    state: PreviewUiState,
    category: Boolean,
    tag: Boolean,
    onApply: (Long?, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    if (category) {
        PickerSheet(
            title = stringResource(R.string.feature_imports_bulk_category),
            options = categoryOptions(state.categories, null),
            selected = null,
            onPick = { id -> id?.let { onApply(it, null) } },
            onDismiss = onDismiss,
        )
    }
    if (tag) {
        TagDialog(
            known = state.tags.map { it.name },
            onAdd = { onApply(null, it) },
            onDismiss = onDismiss,
        )
    }
}

/** "Select" is in the bar so the selection is found without knowing about the long press. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreviewTopBar(state: PreviewUiState, onBack: () -> Unit, viewModel: ImportPreviewViewModel) {
    TopAppBar(
        title = {
            Text(
                if (state.selecting) {
                    stringResource(R.string.feature_imports_selected, state.selected.size)
                } else {
                    stringResource(R.string.feature_imports_preview_title)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = if (state.selecting) viewModel::clearSelection else onBack) {
                Icon(
                    if (state.selecting) Lucide.X else Lucide.ArrowLeft,
                    contentDescription = stringResource(
                        if (state.selecting) {
                            org.andrewdev.webwallet.core.ui.R.string.core_ui_cancel
                        } else {
                            org.andrewdev.webwallet.core.ui.R.string.core_ui_back
                        },
                    ),
                )
            }
        },
        actions = {
            if (state.selecting) {
                TextButton(onClick = viewModel::selectVisible) {
                    Text(stringResource(R.string.feature_imports_select_all))
                }
            } else if (state.first != null && !state.expired) {
                TextButton(onClick = viewModel::startSelection) {
                    Text(stringResource(R.string.feature_imports_select))
                }
            }
        },
    )
}

/** The filters stay above the list and say how many operations each one keeps. */
@Composable
private fun FilterBar(state: PreviewUiState, onFilter: (PreviewFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        PreviewFilter.entries.forEach { filter ->
            val name = stringResource(
                when (filter) {
                    PreviewFilter.ALL -> R.string.feature_imports_filter_all
                    PreviewFilter.UNCATEGORIZED -> R.string.feature_imports_filter_uncategorized
                    PreviewFilter.EXCLUDED -> R.string.feature_imports_filter_excluded
                    PreviewFilter.DUPLICATES -> R.string.feature_imports_filter_duplicates
                },
            )
            // The numbers agree with the import button: what it takes without a category, what it leaves out
            val count = when (filter) {
                PreviewFilter.ALL -> state.total
                PreviewFilter.UNCATEGORIZED -> state.edits.uncategorizedToImport.toLong()
                PreviewFilter.EXCLUDED -> state.edits.excludedCount.toLong()
                PreviewFilter.DUPLICATES -> state.duplicates
            }
            // Nothing is left out until the user does it, so the chip comes with the first excluded row
            if (filter == PreviewFilter.EXCLUDED && count == 0L && state.filter != filter) return@forEach
            WwFilterChip(
                selected = state.filter == filter,
                onClick = { onFilter(filter) },
                label = { Text("$name $count") },
            )
        }
    }
}

@Composable
private fun PreviewList(
    state: PreviewUiState,
    categoryNames: Map<Long, String>,
    onLoadMore: () -> Unit,
    onSelect: (String) -> Unit,
    onDetails: (String) -> Unit,
    onCategory: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - LOAD_AHEAD
        }
    }
    LaunchedEffect(nearEnd, state.pagesLoaded) { if (nearEnd) onLoadMore() }
    // Another filter is another list: it starts from its top
    var shownFilter by remember { mutableStateOf(state.filter) }
    LaunchedEffect(state.filter) {
        if (state.filter != shownFilter) {
            shownFilter = state.filter
            listState.scrollToItem(0)
        }
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        item { PreviewNotes(state) }
        items(state.visible, key = { it.key }) { operation ->
            val edit = state.edits.editOf(operation)
            val name = categoryOf(operation, edit, categoryNames)
            PreviewRow(
                operation = operation,
                edit = edit,
                // A category the import will create is marked, as a new account is
                category = if (name != null && edit.categoryId == null) {
                    stringResource(R.string.feature_imports_category_new, name)
                } else {
                    name
                },
                selection = if (state.selecting) operation.key in state.selected else null,
                onClick = { if (state.selecting) onSelect(operation.key) else onDetails(operation.key) },
                onLongClick = { onSelect(operation.key) },
                onCategory = { onCategory(operation.key) },
            )
        }
        if (state.loadingMore) item { SkeletonList(rows = 2) }
    }
}

/** What the file brings besides its operations: warnings, new accounts and categories, transfers to merge. */
@Composable
private fun PreviewNotes(state: PreviewUiState) {
    val summary = state.first?.summary ?: return
    val pairs = state.edits.possiblePairs
    val notes = listOf(summary.accountsCreated, summary.categoriesCreated, pairs, summary.warnings.size)
    if (notes.all { it == 0 }) return
    Column(
        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        createdNote(summary.accountsCreated, summary.categoriesCreated)?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (pairs > 0) {
            Text(
                stringResource(R.string.feature_imports_preview_pairs, pairs, state.edits.chosenPairs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        summary.warnings.forEach { WarnCard(it) }
    }
    HorizontalDivider()
}

/** "The import will create 3 accounts and 6 categories": one sentence for what appears besides the operations. */
@Composable
private fun createdNote(accounts: Int, categories: Int): String? {
    val parts = listOfNotNull(
        accounts.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.feature_imports_created_accounts, it, it) },
        categories.takeIf { it > 0 }?.let {
            pluralStringResource(R.plurals.feature_imports_created_categories, it, it)
        },
    )
    return when (parts.size) {
        0 -> null
        1 -> stringResource(R.string.feature_imports_will_create, parts[0])
        else -> stringResource(R.string.feature_imports_will_create_both, parts[0], parts[1])
    }
}

/** The import button says how many operations it takes and how many of them still have no category. */
@Composable
private fun ImportBar(state: PreviewUiState, onConfirm: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(Spacing.md)) {
        if (state.showErrors && state.edits.withoutTransferAccount > 0) {
            Text(
                stringResource(R.string.feature_imports_transfers_incomplete, state.edits.withoutTransferAccount),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        state.confirmError?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
        val count = state.importCount.coerceAtLeast(0)
        val uncategorized = state.edits.uncategorizedToImport
        Button(
            onClick = onConfirm,
            enabled = count > 0 && !state.confirming,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.confirming) CircularProgressIndicator(Modifier.padding(end = Spacing.sm))
            val text = pluralStringResource(R.plurals.feature_imports_submit, count, count)
            Text(
                if (uncategorized > 0) {
                    text + " · " + stringResource(R.string.feature_imports_submit_uncategorized, uncategorized)
                } else {
                    text
                },
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** What can be done with the selected rows at once; wraps when the font is large. */
@Composable
private fun BulkBar(enabled: Boolean, onCategory: () -> Unit, onTag: () -> Unit, onExclude: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(onClick = onCategory, enabled = enabled) {
            Text(stringResource(R.string.feature_imports_bulk_category))
        }
        TextButton(onClick = onTag, enabled = enabled) { Text(stringResource(R.string.feature_imports_bulk_tag)) }
        TextButton(onClick = onExclude, enabled = enabled) {
            Text(stringResource(R.string.feature_imports_bulk_exclude))
        }
    }
}

/** The category a row shows: the chosen one, else the one the import would give or create; null when none. */
private fun categoryOf(operation: ImportOperation, edit: RowEdit, names: Map<Long, String>): String? = when {
    edit.categoryId != null -> names[edit.categoryId]
    !edit.categoryChanged -> operation.categoryName
    else -> null
}

/** Categories of one kind (or all) as a tree: parents first, their subcategories indented below. */
internal fun categoryOptions(categories: List<Category>, kind: CategoryKind?): List<PickerOption<Long?>> =
    categories.filter { kind == null || it.kind == kind }
        .flatMap { it.flatten() }
        .filter { !it.archived }
        .map { PickerOption(it.id, it.name, indent = it.parentId != null) }

/** A tag by name: one of the known tags or a new one, created on confirm. */
@Composable
internal fun TagDialog(known: List<String>, onAdd: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val matches = known.filter { name.isNotBlank() && it.contains(name.trim(), ignoreCase = true) }.take(MAX_TAG_HINTS)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_imports_add_tag)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.feature_imports_tag_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    (if (name.isBlank()) known.take(MAX_TAG_HINTS) else matches).forEach { tag ->
                        WwFilterChip(selected = false, onClick = {
                            onAdd(tag)
                            onDismiss()
                        }, label = { Text(tag) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onAdd(name.trim())
                onDismiss()
            }) { Text(stringResource(R.string.feature_imports_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_imports_cancel)) } },
    )
}

private const val MAX_TAG_HINTS = 8

@Composable
private fun bankStats(result: ImportResult): List<Pair<String, Int>> = listOf(
    stringResource(R.string.feature_imports_result_imported) to result.transactionsImported,
    stringResource(R.string.feature_imports_result_matched) to result.transactionsMatched,
    stringResource(R.string.feature_imports_result_skipped) to result.transactionsSkipped,
    stringResource(R.string.feature_imports_result_accounts_created) to result.accountsCreated,
    stringResource(R.string.feature_imports_result_accounts_updated) to result.accountsUpdated,
    stringResource(R.string.feature_imports_result_categories_created) to result.categoriesCreated,
    stringResource(R.string.feature_imports_result_payees_created) to result.payeesCreated,
    stringResource(R.string.feature_imports_result_budgets_imported) to result.budgetsImported,
)

/** What an import did: a tile per count, the warnings, and the way to the imported data. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(
    title: String,
    stats: List<Pair<String, Int>>,
    warnings: List<String>,
    linkText: String?,
    onLink: () -> Unit,
    onClose: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Lucide.X, contentDescription = stringResource(R.string.feature_imports_result_close))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                maxItemsInEachRow = 2,
            ) {
                stats.forEach { (label, value) ->
                    WwCard(Modifier.weight(1f)) {
                        Column(Modifier.padding(Spacing.md)) {
                            Text(value.toString(), style = MaterialTheme.typography.headlineSmall)
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (warnings.isNotEmpty()) {
                Text(
                    stringResource(R.string.feature_imports_result_warnings),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.sectionHeading(),
                )
                warnings.forEach { WarnCard(it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedButton(onClick = onClose) { Text(stringResource(R.string.feature_imports_result_close)) }
                if (linkText != null) Button(onClick = onLink) { Text(linkText) }
            }
        }
    }
}
