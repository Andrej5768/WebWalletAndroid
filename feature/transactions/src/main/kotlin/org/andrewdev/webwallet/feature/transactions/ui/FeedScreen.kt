package org.andrewdev.webwallet.feature.transactions.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Landmark
import com.composables.icons.lucide.ListFilter
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import org.andrewdev.webwallet.core.data.TransferPair
import org.andrewdev.webwallet.core.designsystem.component.WwFilterChip
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme
import org.andrewdev.webwallet.core.model.Category
import org.andrewdev.webwallet.core.model.PeriodPreset
import org.andrewdev.webwallet.core.model.Transaction
import org.andrewdev.webwallet.core.model.TransactionType
import org.andrewdev.webwallet.core.network.ApiError
import org.andrewdev.webwallet.core.ui.Amount
import org.andrewdev.webwallet.core.ui.AmountTone
import org.andrewdev.webwallet.core.ui.BackButton
import org.andrewdev.webwallet.core.ui.BottomSheetMenu
import org.andrewdev.webwallet.core.ui.CategoryIcon
import org.andrewdev.webwallet.core.ui.ConfirmDialog
import org.andrewdev.webwallet.core.ui.EmptyState
import org.andrewdev.webwallet.core.ui.ErrorState
import org.andrewdev.webwallet.core.ui.HeadingWithAmounts
import org.andrewdev.webwallet.core.ui.IconTile
import org.andrewdev.webwallet.core.ui.MenuItem
import org.andrewdev.webwallet.core.ui.SkeletonList
import org.andrewdev.webwallet.core.ui.StackedAmounts
import org.andrewdev.webwallet.core.ui.StaleBanner
import org.andrewdev.webwallet.core.ui.TwoSidedText
import org.andrewdev.webwallet.core.ui.WarnCard
import org.andrewdev.webwallet.core.ui.autoFocusOnce
import org.andrewdev.webwallet.core.ui.formatters
import org.andrewdev.webwallet.core.ui.rememberErrorReporter
import org.andrewdev.webwallet.core.ui.rowStacks
import org.andrewdev.webwallet.core.ui.sectionHeading
import org.andrewdev.webwallet.feature.transactions.DayGroup
import org.andrewdev.webwallet.feature.transactions.DebtDirection
import org.andrewdev.webwallet.feature.transactions.FeedFilters
import org.andrewdev.webwallet.feature.transactions.FeedRow
import org.andrewdev.webwallet.feature.transactions.FeedUiState
import org.andrewdev.webwallet.feature.transactions.FeedViewModel
import org.andrewdev.webwallet.feature.transactions.PlannedActions
import org.andrewdev.webwallet.feature.transactions.PlannedUiState
import org.andrewdev.webwallet.feature.transactions.PlannedViewModel
import org.andrewdev.webwallet.feature.transactions.R
import java.time.YearMonth

/** How the feed was opened: the plain tab, one account, or one payee (the person of a debt). */
sealed interface FeedScope {
    data object All : FeedScope

    data class Account(val accountId: Long) : FeedScope

    data class Payee(val payeeId: Long, val name: String) : FeedScope

    /** The expenses of the budget accounts without a category in one month (`yyyy-MM`), from the budget. */
    data class Uncategorized(val month: String) : FeedScope

    /** One account in one month (`yyyy-MM`), everything or only its transfers, from the budget. */
    data class AccountMonth(
        val accountId: Long,
        val name: String,
        val month: String,
        val transfersOnly: Boolean,
    ) : FeedScope

    /** One category in one month (`yyyy-MM`), from the budget. */
    data class Category(val categoryId: Long, val name: String, val month: String) : FeedScope
}

class FeedActions(
    val openEditor: (id: Long) -> Unit,
    val newTransaction: () -> Unit,
    val openTransferPairs: () -> Unit,
    val openRecurring: () -> Unit,
    val editRecurring: (id: Long) -> Unit,
    val back: () -> Unit,
)

/** Narrows the feed to what the screen was opened for. */
private fun FeedViewModel.preset(scope: FeedScope) = when (scope) {
    is FeedScope.Account -> presetAccount(scope.accountId)
    is FeedScope.Payee -> presetPayee(scope.payeeId)
    is FeedScope.Category -> presetCategory(scope.categoryId, YearMonth.parse(scope.month))
    is FeedScope.Uncategorized -> presetSlice(FeedFilters.ofUncategorized(YearMonth.parse(scope.month)))
    is FeedScope.AccountMonth -> presetSlice(
        FeedFilters.ofAccount(scope.accountId, YearMonth.parse(scope.month), scope.transfersOnly),
    )
    FeedScope.All -> Unit
}

/**
 * [header] and [barActions] turn the feed of an account into the account screen (docs/04 §5.1a): what is above
 * the list and in the top bar belongs to the account and comes from its feature; [barActions] gets the way to
 * report an error on this screen. With a header the screen also has its own button for a new transaction. The
 * header is told when the title of the top bar did not fit, so that it can say the name in full.
 */
@Composable
fun FeedRoute(
    scope: FeedScope,
    actions: FeedActions,
    viewModel: FeedViewModel = hiltViewModel(),
    plannedViewModel: PlannedViewModel = hiltViewModel(),
    header: (@Composable (titleCut: Boolean) -> Unit)? = null,
    barActions: (@Composable (report: (ApiError) -> Unit) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val planned by plannedViewModel.uiState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val base by viewModel.base.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val accounts by viewModel.accountsList.collectAsStateWithLifecycle()
    val payees by viewModel.payees.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    LaunchedEffect(scope) { viewModel.preset(scope) }
    val snackbar = remember { SnackbarHostState() }
    val report = rememberErrorReporter(snackbar)
    val title = when (scope) {
        FeedScope.All -> stringResource(R.string.feature_transactions_title)
        is FeedScope.Account -> accounts.firstOrNull {
            it.id == scope.accountId
        }?.name ?: stringResource(R.string.feature_transactions_title)
        is FeedScope.Payee -> scope.name
        is FeedScope.Category -> scope.name
        is FeedScope.Uncategorized -> stringResource(R.string.feature_transactions_uncategorized)
        is FeedScope.AccountMonth -> scope.name
    }
    FeedScreen(
        title = title,
        scoped = scope != FeedScope.All,
        state = state,
        filters = filters,
        base = base,
        ownAccountId = when (scope) {
            is FeedScope.Account -> scope.accountId
            is FeedScope.AccountMonth -> scope.accountId
            else -> null
        },
        query = query,
        snackbar = snackbar,
        actions = actions,
        onQueryChange = viewModel::setQuery,
        onFilters = viewModel::setFilters,
        onResetFilters = viewModel::resetFilters,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onCategorize = { transaction, categoryId -> viewModel.categorize(transaction, categoryId, report) },
        onDelete = { viewModel.delete(it, report) },
        onMerge = { viewModel.mergePair(it, report) },
        onDismissPair = { viewModel.dismissPair(it, report) },
        filterOptions = FilterOptions(accounts, (state as? FeedUiState.Content)?.categories.orEmpty(), payees, tags),
        // The planned payments belong to the whole feed: a filter or a period narrows it to something else
        planned = planned.takeIf { scope == FeedScope.All && filters == FeedFilters() && query.isBlank() },
        plannedActions = PlannedActions(
            confirm = { occurrence, date, amount -> plannedViewModel.confirm(occurrence, date, amount, report) },
            link = { occurrence, id -> plannedViewModel.link(occurrence, id, report) },
            skip = { plannedViewModel.skip(it, report) },
            candidates = plannedViewModel::candidates,
            editSeries = actions.editRecurring,
            toggleExpanded = plannedViewModel::toggleExpanded,
        ),
        header = header,
        barActions = barActions?.let { { it(report) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("CyclomaticComplexMethod", "LongMethod")
fun FeedScreen(
    title: String,
    scoped: Boolean,
    state: FeedUiState,
    filters: FeedFilters,
    query: String,
    snackbar: SnackbarHostState,
    actions: FeedActions,
    onQueryChange: (String) -> Unit,
    onFilters: (FeedFilters) -> Unit,
    onResetFilters: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onCategorize: (Transaction, Long) -> Unit,
    onDelete: (Long) -> Unit,
    onMerge: (TransferPair) -> Unit,
    onDismissPair: (TransferPair) -> Unit,
    filterOptions: FilterOptions,
    planned: PlannedUiState? = null,
    plannedActions: PlannedActions? = null,
    header: (@Composable (titleCut: Boolean) -> Unit)? = null,
    barActions: (@Composable () -> Unit)? = null,
    base: FeedFilters = FeedFilters(),
    ownAccountId: Long? = null,
) {
    val changed = filters.changesFrom(base)
    var titleCut by remember { mutableStateOf(false) }
    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    var menu by remember { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var categorizing by remember { mutableStateOf<Transaction?>(null) }
    var deleting by remember { mutableStateOf<Long?>(null) }
    Scaffold(
        topBar = {
            if (searching) {
                SearchBar(query, onQueryChange, onClose = {
                    onQueryChange("")
                    searching = false
                })
            } else {
                TopAppBar(
                    title = {
                        Text(
                            title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { titleCut = it.hasVisualOverflow },
                        )
                    },
                    navigationIcon = {
                        if (scoped) {
                            BackButton(onClick = actions.back)
                        }
                    },
                    actions = {
                        IconButton(onClick = { searching = true }) {
                            Icon(
                                Lucide.Search,
                                contentDescription = stringResource(R.string.feature_transactions_search),
                            )
                        }
                        IconButton(onClick = { showFilters = true }) {
                            BadgedBox(
                                // The accent, not the red of an error: a chosen filter is not a problem
                                badge = {
                                    if (changed > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) { Text(changed.toString()) }
                                    }
                                },
                            ) {
                                Icon(
                                    Lucide.ListFilter,
                                    contentDescription = stringResource(R.string.feature_transactions_filters),
                                )
                            }
                        }
                        barActions?.invoke()
                        if (!scoped) {
                            IconButton(onClick = { menu = true }) {
                                Icon(
                                    Lucide.EllipsisVertical,
                                    contentDescription = stringResource(R.string.feature_transactions_menu),
                                )
                            }
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (header != null) {
                FloatingActionButton(onClick = actions.newTransaction) {
                    Icon(Lucide.Plus, contentDescription = stringResource(R.string.feature_transactions_add))
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (state) {
                FeedUiState.Loading -> SkeletonList(rows = 6)
                is FeedUiState.Error -> ErrorState(state.error, onRetry = onRefresh)
                is FeedUiState.Content -> PullToRefreshBox(
                    isRefreshing = state.refreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    FeedList(
                        state = state,
                        query = query,
                        filtered = changed > 0,
                        resetKey = filters,
                        ownAccountId = ownAccountId,
                        actions = actions,
                        onRefresh = onRefresh,
                        onLoadMore = onLoadMore,
                        onCategorize = { categorizing = it },
                        onDelete = { deleting = it },
                        onMerge = onMerge,
                        onDismissPair = onDismissPair,
                        planned = planned?.takeIf { !it.isEmpty },
                        plannedActions = plannedActions,
                        header = header?.let { { it(titleCut) } },
                    )
                }
            }
        }
    }
    if (showFilters) {
        FilterSheet(
            filters,
            filterOptions,
            lockAccount = scoped,
            onApply = {
                onFilters(it)
                showFilters = false
            },
            onReset = {
                onResetFilters()
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
    if (menu) {
        BottomSheetMenu(
            title = null,
            items = listOf(
                MenuItem(stringResource(R.string.feature_transactions_recurring_title), Lucide.Clock) {
                    actions.openRecurring()
                },
                MenuItem(stringResource(R.string.feature_transactions_transfer_pairs), Lucide.ArrowLeftRight) {
                    actions.openTransferPairs()
                },
            ),
            onDismiss = { menu = false },
        )
    }
    categorizing?.let { transaction ->
        val content = state as? FeedUiState.Content
        CategoryPickerSheet(
            title = stringResource(
                R.string.feature_transactions_choose_category_for,
                transaction.payee?.name ?: stringResource(R.string.feature_transactions_no_payee),
            ),
            categories = content?.categories.orEmpty().filter {
                it.kind.name == if (transaction.type == TransactionType.INCOME) "INCOME" else "EXPENSE"
            },
            onPick = { category ->
                onCategorize(transaction, category.id)
                categorizing = null
            },
            onDismiss = { categorizing = null },
        )
    }
    deleting?.let { id ->
        ConfirmDialog(
            title = stringResource(R.string.feature_transactions_delete_title),
            body = stringResource(R.string.feature_transactions_delete_warning),
            confirmText = stringResource(R.string.feature_transactions_delete),
            destructive = true,
            onConfirm = {
                onDelete(id)
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    TopAppBar(
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.feature_transactions_search_placeholder)) },
                singleLine = true,
                // The feed already follows the text, so the key only puts the keyboard away
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .autoFocusOnce(),
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onClose,
            ) {
                Icon(
                    Lucide.ArrowLeft,
                    contentDescription = stringResource(R.string.feature_transactions_close_search),
                )
            }
        },
        actions = {
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                ) {
                    Icon(
                        Lucide.X,
                        contentDescription = stringResource(R.string.feature_transactions_clear_search),
                    )
                }
            }
        },
    )
}

@Composable
fun PeriodChips(selected: PeriodPreset, onPick: (PeriodPreset) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        items(PeriodPreset.entries, key = { it.name }) { preset ->
            WwFilterChip(
                selected = preset == selected,
                onClick = { onPick(preset) },
                label = { Text(presetName(preset)) },
            )
        }
    }
}

@Composable
fun presetName(preset: PeriodPreset): String = stringResource(
    when (preset) {
        PeriodPreset.MONTH -> R.string.feature_transactions_presets_month
        PeriodPreset.PREV_MONTH -> R.string.feature_transactions_presets_prev_month
        PeriodPreset.QUARTER -> R.string.feature_transactions_presets_quarter
        PeriodPreset.YEAR -> R.string.feature_transactions_presets_year
        PeriodPreset.TWELVE_MONTHS -> R.string.feature_transactions_presets_twelve_months
        PeriodPreset.ALL -> R.string.feature_transactions_presets_all
        PeriodPreset.CUSTOM -> R.string.feature_transactions_presets_custom
    },
)

@Composable
@Suppress("CyclomaticComplexMethod")
private fun FeedList(
    state: FeedUiState.Content,
    query: String,
    filtered: Boolean,
    resetKey: Any,
    ownAccountId: Long?,
    actions: FeedActions,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onCategorize: (Transaction) -> Unit,
    onDelete: (Long) -> Unit,
    onMerge: (TransferPair) -> Unit,
    onDismissPair: (TransferPair) -> Unit,
    planned: PlannedUiState? = null,
    plannedActions: PlannedActions? = null,
    header: (@Composable () -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            info.visibleItemsInfo.lastOrNull()?.index ?: 0 >= info.totalItemsCount - LOAD_MORE_AHEAD
        }
    }
    LaunchedEffect(nearEnd, state.hasMore) {
        snapshotFlow { nearEnd }.collect { if (it && state.hasMore) onLoadMore() }
    }
    // Other filters are another list: it starts from its newest day, not from where the old one was left
    var shownKey by remember { mutableStateOf(resetKey) }
    LaunchedEffect(resetKey) {
        if (resetKey != shownKey) {
            shownKey = resetKey
            listState.scrollToItem(0)
        }
    }
    if (state.isEmpty) {
        Column(modifier = Modifier.fillMaxSize()) {
            header?.invoke()
            if (state.stale) StaleBanner(state.fetchedAt, state.offline, onRefresh)
            if (planned != null && plannedActions != null) PlannedGroup(planned, plannedActions)
            if (query.isNotBlank()) {
                EmptyState(title = stringResource(R.string.feature_transactions_search_empty, query))
            } else {
                EmptyState(
                    title = stringResource(R.string.feature_transactions_empty_title),
                    body = stringResource(
                        if (filtered) {
                            R.string.feature_transactions_empty_text
                        } else {
                            R.string.feature_transactions_empty_first
                        },
                    ),
                    action = stringResource(R.string.feature_transactions_add),
                    onAction = actions.newTransaction,
                )
            }
        }
        return
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
        if (header != null) item(key = "header") { header() }
        if (state.stale) item { StaleBanner(state.fetchedAt, state.offline, onRefresh) }
        if (planned != null && plannedActions != null) item(key = "planned") { PlannedGroup(planned, plannedActions) }
        state.days.forEach { day ->
            item(key = "day:${day.date}") { DayHeader(day) }
            items(day.transactions, key = { it.id }) { transaction ->
                val row = state.rows[transaction.id] ?: return@items
                TransactionRow(
                    row,
                    onClick = { actions.openEditor(transaction.id) },
                    onCategorize = { onCategorize(transaction) },
                    onLongClick = { onDelete(transaction.id) },
                    ownAccountId = ownAccountId,
                )
                row.pair?.let { pair ->
                    PairHint(
                        row,
                        state.rows[pair.incomeId]?.account?.name,
                        pair,
                        onMerge = { onMerge(pair) },
                        onDismiss = { onDismissPair(pair) },
                    )
                }
            }
        }
        item {
            Box(modifier = Modifier.fillMaxWidth().padding(Spacing.lg), contentAlignment = Alignment.Center) {
                if (state.loadingMore) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else if (!state.hasMore) {
                    Text(
                        pluralStringResource(
                            R.plurals.feature_transactions_count,
                            state.totalItems.toInt(),
                            state.totalItems.toInt(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private const val LOAD_MORE_AHEAD = 8

@Composable
private fun DayHeader(day: DayGroup) {
    val f = formatters
    // Where the totals of the day leave the date too little room ("Сьогод / ні" at large text), they go under it
    HeadingWithAmounts(
        heading = {
            Text(
                f.date.dayHeader(
                    day.date,
                    f.today,
                    stringResource(R.string.feature_transactions_today),
                    stringResource(R.string.feature_transactions_yesterday),
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.sectionHeading(),
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        day.totals.forEach { (currency, amount) ->
            Amount(amount, currency, style = WwTheme.type.amountS, tone = AmountTone.BySign, signed = true)
        }
    }
}

/**
 * A row of the feed (docs/04 §6.1): the icon, the payee or category, the details line and the signed amount.
 * A long press asks to delete the transaction where [onLongClick] is given. On the screen of an account
 * ([ownAccountId]) the row does not repeat that account: a transfer names the other side and carries the sign it
 * has for this account.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionRow(
    row: FeedRow,
    onClick: () -> Unit,
    onCategorize: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    ownAccountId: Long? = null,
) {
    val transaction = row.transaction
    val chooseCategory = stringResource(R.string.feature_transactions_choose_category)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = onLongClick?.let { stringResource(R.string.feature_transactions_delete) },
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Box(
            modifier = if (row.canQuickCategorize) {
                Modifier
                    .touchOutset(TILE_TOUCH_OUTSET)
                    .clickable(role = Role.Button, onClick = onCategorize)
                    .semantics { contentDescription = chooseCategory }
                    .padding(TILE_TOUCH_OUTSET)
            } else {
                Modifier
            },
        ) {
            when {
                transaction.isTransfer -> IconTile(
                    Lucide.ArrowLeftRight,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    container = MaterialTheme.colorScheme.surfaceVariant,
                )
                else -> CategoryIcon(row.category)
            }
        }
        val stacked = rowStacks()
        Column(modifier = Modifier.weight(1f)) {
            RowTitle(row, ownAccountId)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                if (transaction.isImported) {
                    Icon(
                        Lucide.Landmark,
                        contentDescription = stringResource(R.string.feature_transactions_imported_glyph),
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (transaction.recurring != null) {
                    Icon(
                        Lucide.Clock,
                        contentDescription = stringResource(R.string.feature_transactions_recurring_glyph),
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // What the operation is and where it happened are cut apart: a long category must not push the
                // account out of the line. Tags and the note are its end and go first
                val details = rowSubtitle(row, ownAccountId)
                val style = MaterialTheme.typography.bodySmall
                val color = MaterialTheme.colorScheme.onSurfaceVariant
                if (details.second != null) {
                    TwoSidedText(
                        first = details.first,
                        second = details.second.orEmpty(),
                        separator = " · ",
                        style = style,
                        color = color,
                        tail = details.third,
                    )
                } else {
                    Text(
                        details.first,
                        style = style,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (stacked) StackedAmounts { TransactionAmounts(transaction, ownAccountId) }
        }
        if (!stacked) {
            Column(horizontalAlignment = Alignment.End) { TransactionAmounts(transaction, ownAccountId) }
        }
    }
}

/**
 * The first line of a row. A transfer in a list of many accounts names both of them, and each keeps its share of
 * the width: cut as one text, "from → to" lost the arrow and where the money went.
 */
@Composable
private fun RowTitle(row: FeedRow, ownAccountId: Long?) {
    val t = row.transaction
    val style = MaterialTheme.typography.titleSmall
    val bothSides = t.isTransfer && row.debt == null && ownAccountId != t.accountId && ownAccountId != t.toAccountId
    if (!bothSides) {
        Text(rowTitle(row, ownAccountId), style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    TwoSidedText(row.account?.name.orEmpty(), row.toAccount?.name.orEmpty(), separator = " → ", style = style)
}

/**
 * The signed amount, and for a transfer between currencies also what arrived. On the screen of an account a
 * transfer shows the side of that account only: what left it or what came, with the sign, still in ink.
 */
@Composable
private fun TransactionAmounts(transaction: Transaction, ownAccountId: Long?) {
    if (transaction.isTransfer && ownAccountId != null) {
        val arrives = transaction.toAccountId == ownAccountId
        Amount(
            if (arrives) transaction.toAmount ?: transaction.amount else transaction.amount.negate(),
            (if (arrives) transaction.toCurrency ?: transaction.currency else transaction.currency).code,
            signed = true,
        )
        return
    }
    Amount(
        transaction.signedAmount,
        transaction.currency.code,
        tone = AmountTone.ByType(transaction.type),
        signed = !transaction.isTransfer,
    )
    val toAmount = transaction.toAmount
    val toCurrency = transaction.toCurrency
    val foreign = toAmount != null && toCurrency != null && toCurrency != transaction.currency
    if (transaction.isTransfer && foreign) {
        Amount(
            toAmount,
            toCurrency.code,
            style = WwTheme.type.amountS,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The 40dp tile gets a 48dp touch area out of the row's own padding. */
private val TILE_TOUCH_OUTSET = 4.dp

/**
 * Lets what follows be larger than its place in the layout by [by] on every side: a bigger touch area that does
 * not move the neighbours.
 */
private fun Modifier.touchOutset(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * extra, vertical = 2 * extra))
    layout(placeable.width - 2 * extra, placeable.height - 2 * extra) { placeable.place(-extra, -extra) }
}

@Composable
private fun rowTitle(row: FeedRow, ownAccountId: Long?): String {
    val t = row.transaction
    val payee = t.payee
    return when {
        row.debt != null -> payee?.name ?: stringResource(R.string.feature_transactions_no_payee)
        t.isTransfer && ownAccountId == t.toAccountId -> "← ${row.account?.name.orEmpty()}"
        t.isTransfer && ownAccountId == t.accountId -> "→ ${row.toAccount?.name.orEmpty()}"
        t.isTransfer -> "${row.account?.name.orEmpty()} → ${row.toAccount?.name.orEmpty()}"
        payee != null -> payee.name
        row.category != null -> row.category.name
        t.adjustment -> stringResource(R.string.feature_transactions_adjustment)
        else -> stringResource(R.string.feature_transactions_no_payee)
    }
}

@Composable
@Suppress("CyclomaticComplexMethod")
private fun rowSubtitle(row: FeedRow, ownAccountId: Long?): Triple<String, String?, String?> {
    val t = row.transaction
    val f = formatters
    val parts = mutableListOf<String>()
    when {
        row.debt == DebtDirection.GAVE -> parts += stringResource(R.string.feature_transactions_debt_gave)
        row.debt == DebtDirection.RECEIVED -> parts += stringResource(R.string.feature_transactions_debt_received)
        t.isTransfer -> {
            val fee = t.toAmount?.let { if (t.toCurrency == t.currency && it < t.amount) t.amount - it else null }
            parts += if (fee != null) {
                stringResource(R.string.feature_transactions_transfer_fee, f.money.format(fee, t.currency.code))
            } else {
                stringResource(R.string.feature_transactions_form_type_transfer)
            }
        }
        t.adjustment -> parts += stringResource(R.string.feature_transactions_adjustment)
        t.splits.size > 1 -> parts += stringResource(R.string.feature_transactions_split, t.splits.size.toString())
        t.payee != null && row.category != null -> parts += row.category.name
        // Also without a payee: the "?" tile alone does not say what is missing
        row.category == null -> parts += stringResource(R.string.feature_transactions_uncategorized)
    }
    val account = row.account?.name?.takeIf { !t.isTransfer && t.accountId != ownAccountId }
    val extras = listOfNotNull(
        row.tags.takeIf { it.isNotEmpty() }?.joinToString(" ") { "#" + it.name },
        t.comment?.takeIf { it.isNotBlank() },
    ).joinToString(" · ").ifEmpty { null }
    // What it is, where it happened, and what may follow them. Without an account (a transfer, the screen of an
    // account) the tags and the note are the second side themselves
    val what = parts.joinToString(" · ")
    return if (account != null) Triple(what, account, extras) else Triple(what, extras, null)
}

/** "Looks like a transfer to …" under an expense the backend paired with an income (docs/04 §6.1). */
@Composable
private fun PairHint(
    row: FeedRow,
    toAccountName: String?,
    pair: TransferPair,
    onMerge: () -> Unit,
    onDismiss: () -> Unit,
) {
    val f = formatters
    val detail = when {
        pair.exact -> stringResource(R.string.feature_transactions_pair_exact)
        pair.difference.signum() < 0 -> stringResource(
            R.string.feature_transactions_pair_less,
            f.money.format(pair.difference.abs(), row.transaction.currency.code),
        )
        else -> stringResource(
            R.string.feature_transactions_pair_more,
            f.money.format(pair.difference, row.transaction.currency.code),
        )
    }
    Column(modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs)) {
        WarnCard(
            // The row above already names the account the money left
            text = stringResource(R.string.feature_transactions_pair_text, toAccountName ?: "…", detail),
        )
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_transactions_pair_dismiss)) }
            TextButton(onClick = onMerge) { Text(stringResource(R.string.feature_transactions_pair_merge)) }
        }
    }
}

/** The categories of one kind as a list with their icons, for the quick action and the filter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryPickerSheet(
    title: String,
    categories: List<Category>,
    onPick: (Category) -> Unit,
    onDismiss: () -> Unit,
    allowNone: (() -> Unit)? = null,
    /** What choosing nothing is called: "No category" for a transaction, "All categories" for a filter. */
    noneLabel: String = stringResource(R.string.feature_transactions_uncategorized),
) {
    val flat = remember(categories) {
        categories.flatMap { parent -> listOf(parent) + parent.children }.filter { !it.archived }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.sectionHeading().padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        )
        LazyColumn(contentPadding = PaddingValues(bottom = Spacing.xxl)) {
            if (allowNone != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { allowNone() }.padding(
                            horizontal = Spacing.lg,
                            vertical = Spacing.sm,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        CategoryIcon(null, size = 32.dp)
                        Text(noneLabel)
                    }
                }
            }
            flat.forEach { category ->
                item(key = category.id) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPick(category) }
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                            .padding(start = if (category.parentId != null) Spacing.xxl else 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        CategoryIcon(category, size = 32.dp)
                        Text(category.name)
                    }
                }
            }
        }
    }
}
