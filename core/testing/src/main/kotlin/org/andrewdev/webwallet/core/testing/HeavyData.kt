package org.andrewdev.webwallet.core.testing

import org.andrewdev.webwallet.core.model.Account
import org.andrewdev.webwallet.core.model.AccountAmount
import org.andrewdev.webwallet.core.model.AccountSummary
import org.andrewdev.webwallet.core.model.AccountType
import org.andrewdev.webwallet.core.model.BudgetMonth
import org.andrewdev.webwallet.core.model.BudgetRow
import org.andrewdev.webwallet.core.model.Category
import org.andrewdev.webwallet.core.model.CategoryKind
import org.andrewdev.webwallet.core.model.CategoryNature
import org.andrewdev.webwallet.core.model.CurrencyCode
import org.andrewdev.webwallet.core.model.DebtPerson
import org.andrewdev.webwallet.core.model.EnvelopeAmount
import org.andrewdev.webwallet.core.model.ImportAccount
import org.andrewdev.webwallet.core.model.ImportOperation
import org.andrewdev.webwallet.core.model.ImportPreview
import org.andrewdev.webwallet.core.model.ImportResult
import org.andrewdev.webwallet.core.model.ImportSource
import org.andrewdev.webwallet.core.model.IncomeRow
import org.andrewdev.webwallet.core.model.MonobankConnection
import org.andrewdev.webwallet.core.model.MonobankLink
import org.andrewdev.webwallet.core.model.MonobankSchedule
import org.andrewdev.webwallet.core.model.Named
import org.andrewdev.webwallet.core.model.Occurrence
import org.andrewdev.webwallet.core.model.OccurrenceStatus
import org.andrewdev.webwallet.core.model.OffBudgetAccount
import org.andrewdev.webwallet.core.model.OutsidePlan
import org.andrewdev.webwallet.core.model.Payee
import org.andrewdev.webwallet.core.model.Tag
import org.andrewdev.webwallet.core.model.Transaction
import org.andrewdev.webwallet.core.model.TransactionSource
import org.andrewdev.webwallet.core.model.TransactionType
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth

/**
 * A heavy profile for tests and screenshots, the opposite of a tidy demo: many accounts in several currencies
 * with names that do not fit a row, a bank with ten cards and jars, thirty import rows without a category, amounts
 * from a kopeck to seven digits. Every name and figure is invented.
 *
 * The dates hang on [TODAY], which the screenshot tests also give the screens as "today", so that an image does
 * not change with the calendar.
 */
@Suppress("MagicNumber")
object HeavyData {

    val TODAY: LocalDate = LocalDate.of(2026, 11, 18)
    val MONTH: YearMonth = YearMonth.from(TODAY)

    /** When the cached data of a stale screen was fetched: 14:02 in Kyiv. */
    val FETCHED_AT: Instant = Instant.parse("2026-11-18T12:02:00Z")

    private val UAH = CurrencyCode.UAH
    private val USD = CurrencyCode.USD
    private val EUR = CurrencyCode.EUR
    private val PLN = CurrencyCode("PLN")

    /** The smallest and the largest amount a screen has to show whole. */
    const val SMALLEST = "0.01"
    const val LARGEST = "1234567.89"

    // --- accounts

    val accounts: List<Account> = listOf(
        account(1, "Зарплатна картка для щоденних витрат", AccountType.CARD, UAH, "48215.37", operations = 1840),
        account(2, "Спільна сімейна картка на продукти й дім", AccountType.CARD, UAH, SMALLEST, operations = 920),
        account(3, "Валютна картка для подорожей і підписок", AccountType.CARD, USD, "1250.00", "51875.00"),
        account(4, "Єврова картка для покупок за кордоном", AccountType.CARD, EUR, "312.48", "14217.84"),
        // No rate for the zloty: the totals of the screens leave it out and say so
        account(5, "Злотовий рахунок для відряджень у Краків", AccountType.CARD, PLN, "2400.00", inBase = null),
        account(6, "Рахунок ФОП третьої групи для надходжень", AccountType.FOP, UAH, LARGEST, operations = 310),
        account(7, "Валютний рахунок ФОП для оплат клієнтів", AccountType.FOP, USD, "18400.00", "763600.00"),
        account(8, "Готівка в гаманці та вдома у шухляді", AccountType.CASH, UAH, "3650.00"),
        account(9, "Готівкові долари на непередбачений день", AccountType.CASH, USD, "700.00", "29050.00"),
        account(
            10,
            "Кредитна картка з пільговим періодом",
            AccountType.CREDIT_CARD,
            UAH,
            "-27840.15",
            limit = "100000",
        ),
        account(
            11,
            "Картка розстрочки на техніку та меблі",
            AccountType.CREDIT_CARD,
            UAH,
            "-63999.99",
            limit = "75000",
        ),
        account(12, "Подушка безпеки на шість місяців життя", AccountType.SAVINGS, UAH, "420000.00", rate = "13.5"),
        account(13, "Накопичення на перший внесок за житло", AccountType.SAVINGS, USD, "23150.75", "960756.13"),
        account(14, "Строковий депозит до наступної весни", AccountType.DEPOSIT, UAH, "250000.00", rate = "14"),
        account(15, "Кредит на автомобіль, залишок до сплати", AccountType.LOAN, UAH, "-386420.60", limit = "600000"),
        account(16, "Позика знайомому до кінця цього року", AccountType.DEBT, UAH, "15000.00"),
        account(17, "Брокерський рахунок з індексними фондами", AccountType.INVESTMENT, USD, "41320.44", "1714798.26"),
        account(18, "Військові облігації з погашенням у 2027", AccountType.INVESTMENT, UAH, "180000.00"),
    )

    val archivedAccount: Account =
        account(19, "Стара зарплатна картка, закрита торік", AccountType.CARD, UAH, "0.00").copy(archived = true)

    /** What the backend would answer for these accounts: the zloty has no rate and is left out of every figure. */
    val summary: AccountSummary by lazy {
        val converted = accounts.filter { it.balanceInBase != null }
        val available = converted.filter { it.type in MONEY_AT_HAND }.sumOf { it.balanceInBase ?: BigDecimal.ZERO }
        AccountSummary(
            currency = UAH,
            netWorth = converted.sumOf { it.balanceInBase ?: BigDecimal.ZERO },
            available = available,
            availableWithCredit = available + accounts.sumOf { it.availableCredit ?: BigDecimal.ZERO },
            readyToAssign = budget.readyToAssign,
            unconvertedCurrencies = listOf("PLN"),
        )
    }

    private val MONEY_AT_HAND = setOf(AccountType.CARD, AccountType.CASH, AccountType.FOP)

    /** People by what they are to the user, not by name: nobody real can be recognised in an image. */
    val debts: List<DebtPerson> = listOf(
        DebtPerson(701, "Сусід з третього поверху, за спільний ремонт", BigDecimal("4200.00"), UAH, 6, TODAY),
        DebtPerson(702, "Колега з відділу продажів", BigDecimal("-1850.50"), UAH, 3, TODAY.minusDays(9)),
        DebtPerson(703, "Двоюрідний брат", BigDecimal("300.00"), USD, 1, TODAY.minusDays(40)),
    )

    // --- catalog

    val categories: List<Category> = listOf(
        category(
            1,
            "Їжа",
            "utensils",
            category(2, "Продукти", "shopping-cart", parent = 1),
            category(3, "Кав’ярні та ресторани", "coffee", parent = 1),
            category(4, "Доставка їжі додому та в офіс", null, parent = 1),
        ),
        category(
            5,
            "Житло",
            "home",
            category(6, "Оренда квартири", null, parent = 5),
            category(7, "Комунальні послуги та інтернет", "zap", parent = 5),
            category(8, "Ремонт, меблі й побутова техніка", null, parent = 5),
        ),
        category(
            9,
            "Транспорт",
            "car",
            category(10, "Пальне", "fuel", parent = 9),
            category(11, "Громадський транспорт і таксі", "bus", parent = 9),
        ),
        category(
            12,
            "Здоров’я",
            "heart-pulse",
            category(13, "Аптека", "pill", parent = 12),
            category(14, "Лікарі, аналізи та стоматологія", null, parent = 12),
        ),
        category(15, "Розваги, кіно, концерти та підписки", "film"),
        category(16, "Одяг і взуття", "shirt"),
        category(17, "Діти: школа, гуртки та кишенькові", "baby"),
        category(18, "Подарунки та благодійність", "gift"),
        category(19, "Подорожі", "plane"),
        category(20, "Техніка та електроніка", "smartphone"),
        category(21, "Податки та збори ФОП", "landmark"),
        category(22, "Інше, що не має власної категорії", null),
        category(30, "Зарплата", "wallet", kind = CategoryKind.INCOME),
        category(31, "Дохід ФОП від клієнтів", "briefcase", kind = CategoryKind.INCOME),
        category(32, "Кешбек і відсотки за депозитами", "percent", kind = CategoryKind.INCOME),
    )

    val tags: List<Tag> = listOf(
        Tag(1, "відрядження", "blue"),
        Tag(2, "спільні витрати", "green"),
        Tag(3, "повернуть", "orange"),
        Tag(4, "подарунки", null),
    )

    /** Shops and services that do not exist. */
    private val PAYEE_NAMES = listOf(
        "Продукти біля дому «Повний кошик»",
        "Кав’ярня «Ранкова зміна» на розі",
        "Аптека «Здоров’я поруч», цілодобова",
        "АЗС на об’їзній",
        "Інтернет-магазин електроніки «Вольт і Ват»",
        "Керуюча компанія будинку",
        "Спортзал «Сила звички»",
        "Таксі",
        "Кінотеатр «Зоряний зал»",
        "Ринок",
        "Дитячий гурток робототехніки «Гвинтик»",
        "Книгарня",
    )

    val payees: List<Payee> = PAYEE_NAMES.mapIndexed { index, name -> Payee(100L + index, name, 40L - index) }

    private val COMMENTS = listOf(
        null,
        "Оплата за товари та послуги згідно з рахунком № 4417 від 12 листопада, без ПДВ",
        null,
        "на двох",
        null,
        "Повернення частини коштів за скасоване замовлення, решта надійде окремим платежем",
    )

    private val AMOUNTS = listOf(
        SMALLEST, "89.00", "1249.90", "350.00", "12.50", "48215.37", "2999.00", LARGEST, "640.50", "75.25", "18000.00",
    )

    // --- transactions

    /**
     * An expense of one account and an income of another, the same amount on the same day: what a transfer between
     * two cards looks like after a bank sync, before the feed offers to merge the two.
     */
    val transferHalves: Pair<Transaction, Transaction> =
        transaction(1104, TransactionType.EXPENSE, 1, 1, "7300.00") to
            transaction(1105, TransactionType.INCOME, 1, 2, "7300.00")

    /** Forty-six operations over two weeks: every type, long payees and comments, both ends of the amounts. */
    val transactions: List<Transaction> = List(40) { index ->
        val income = index % 9 == 4
        transaction(
            id = 1000L + index,
            type = if (income) TransactionType.INCOME else TransactionType.EXPENSE,
            daysAgo = index / 3L,
            accountId = accounts[index % 4].id,
            amount = AMOUNTS[index % AMOUNTS.size],
            currency = accounts[index % 4].currency,
            // Every third one has no category, as after a bank sync
            categoryId = when {
                index % 3 == 1 -> null
                income -> 30
                else -> EXPENSE_LEAVES[index % EXPENSE_LEAVES.size]
            },
            payee = payees[index % payees.size].let { Named(it.id, it.name) },
            comment = COMMENTS[index % COMMENTS.size],
            tagIds = if (index % 5 == 0) listOf(1L, 2L) else emptyList(),
            source = if (index % 4 == 3) TransactionSource.MANUAL else TransactionSource.MONOBANK,
        )
    } + listOf(
        transaction(1100, TransactionType.TRANSFER, 0, 1, "5000.00", toAccountId = 12, comment = "у подушку"),
        transaction(1101, TransactionType.TRANSFER, 2, 1, "41500.00", toAccountId = 3, toAmount = "1000.00"),
        transaction(1102, TransactionType.TRANSFER, 5, 1, "2000.00", toAccountId = 16),
        transaction(1103, TransactionType.EXPENSE, 1, 8, "120.00", comment = "готівкою, без чека"),
    ) + transferHalves.toList()

    /** Planned payments around today: one overdue, the others ahead, the last one a transfer. */
    val occurrences: List<Occurrence> = listOf(
        occurrence(901, "Оренда квартири за листопад, переказ власниці", -3, "22000.00", categoryId = 6),
        occurrence(902, "Абонемент у спортзал «Сила звички» на місяць", 2, "1249.90", categoryId = 15),
        occurrence(903, "Зарплата", 7, "64000.00", TransactionType.INCOME, categoryId = 30),
        occurrence(904, "Внесок за кредит на автомобіль", 12, "18000.00", TransactionType.TRANSFER, toAccountId = 15),
    )

    // --- Monobank

    val monobank = MonobankConnection(
        clientName = "Клієнт банку з дуже довгим повним іменем",
        connectedAt = OffsetDateTime.parse("2026-03-02T09:15:00+02:00"),
        schedule = MonobankSchedule(),
        lastError = null,
        nextRequestAt = null,
        // Far ahead of any run, so the card never says a synchronization is running
        nextSyncAt = OffsetDateTime.parse("2099-01-01T08:00:00+02:00"),
        links = listOf(
            link(1, "Чорна картка для щоденних витрат *4417", UAH, accounts[0], "48215.37"),
            link(2, "Біла картка для покупок онлайн *9032", UAH, accounts[1], "120.51", "120.50"),
            link(3, "Доларова картка для подорожей *7781", USD, accounts[2], "1265.00", "15.00"),
            link(4, "Єврова картка для оплат у Європі *2209", EUR, accounts[3], "312.48"),
            link(5, "Картка ФОП для надходжень клієнтів *6650", UAH, accounts[5], "1234567.90", SMALLEST),
            link(6, "Дитяча картка на кишенькові гроші *1184", UAH, null, "640.00"),
            link(7, "Банка «На відпустку в Карпатах узимку»", UAH, accounts[11], "420000.00"),
            link(8, "Банка «Подушка безпеки на пів року»", UAH, null, LARGEST),
            link(9, "Банка «Ремонт кухні та нова техніка»", UAH, accounts[13], "236500.00", "-13500.00"),
            link(10, "Банка «Подарунки рідним до зимових свят»", UAH, null, SMALLEST),
        ),
    )

    // --- import preview

    /** Thirty rows without a category, then a few of every other kind a preview has. */
    val importOperations: List<ImportOperation> = List(30) { index ->
        importOperation(
            key = "new-$index",
            type = if (index % 7 == 3) TransactionType.INCOME else TransactionType.EXPENSE,
            daysAgo = index / 4L,
            amount = AMOUNTS[index % AMOUNTS.size],
            payee = PAYEE_NAMES[index % PAYEE_NAMES.size],
            comment = COMMENTS[index % COMMENTS.size],
        )
    } + listOf(
        importOperation("known-1", TransactionType.EXPENSE, 8, "412.30", PAYEE_NAMES[0], categoryId = 2),
        importOperation("known-2", TransactionType.EXPENSE, 8, "1890.00", PAYEE_NAMES[3], categoryId = 10),
        importOperation("known-3", TransactionType.INCOME, 9, "64000.00", "Роботодавець", categoryId = 30),
        importOperation("created-1", TransactionType.EXPENSE, 9, "560.00", PAYEE_NAMES[8], categoryName = "Кіно"),
        importOperation("transfer-1", TransactionType.TRANSFER, 10, "5000.00", null, toAccount = accounts[11]),
        importOperation("duplicate-1", TransactionType.EXPENSE, 10, "89.00", PAYEE_NAMES[1], duplicate = true),
        importOperation("duplicate-2", TransactionType.EXPENSE, 11, "350.00", PAYEE_NAMES[7], duplicate = true),
    )

    /** The whole statement as the one page of its preview. */
    val importPreview = ImportPreview(
        id = "preview-heavy",
        source = ImportSource.MONOBANK,
        expiresAt = OffsetDateTime.parse("2099-01-01T09:00:00+02:00"),
        summary = ImportResult(
            transactionsImported = importOperations.count { !it.duplicate },
            transactionsMatched = 0,
            transactionsSkipped = importOperations.count { it.duplicate },
            accountsCreated = 0,
            accountsUpdated = 1,
            categoriesCreated = 1,
            payeesCreated = 4,
            budgetsImported = 0,
            // As the backend words it: its warnings are not translated yet
            warnings = listOf("The closing balance differs from the statement header"),
        ),
        operations = importOperations,
        page = 0,
        totalItems = importOperations.size.toLong(),
        totalPages = 1,
    )

    // --- budget

    private val budgetRows: List<BudgetRow> = listOf(
        budgetRow(
            1,
            "Їжа",
            budgetRow(2, "Продукти", "14000.00", "-15240.35", parent = 1),
            budgetRow(3, "Кав’ярні та ресторани", "4000.00", "-3999.99", parent = 1),
            budgetRow(4, "Доставка їжі додому та в офіс", "1500.00", "-420.00", parent = 1),
        ),
        budgetRow(
            5,
            "Житло",
            budgetRow(6, "Оренда квартири", "22000.00", "-22000.00", parent = 5),
            budgetRow(7, "Комунальні послуги та інтернет", "4800.00", "-5120.40", parent = 5),
            budgetRow(8, "Ремонт, меблі й побутова техніка", LARGEST, "-63999.99", parent = 5),
        ),
        budgetRow(
            9,
            "Транспорт",
            budgetRow(10, "Пальне", "6000.00", "-4310.00", parent = 9),
            budgetRow(11, "Громадський транспорт і таксі", "1200.00", "-1860.00", parent = 9),
        ),
        budgetRow(
            12,
            "Здоров’я",
            budgetRow(13, "Аптека", "1500.00", "-640.50", parent = 12),
            budgetRow(14, "Лікарі, аналізи та стоматологія", "3000.00", "0.00", parent = 12),
        ),
        budgetRow(15, "Розваги, кіно, концерти та підписки", "2500.00", "-2499.99"),
        budgetRow(16, "Одяг і взуття", "0.00", "-3200.00"),
        budgetRow(17, "Діти: школа, гуртки та кишенькові", "5200.00", "-5200.00"),
        budgetRow(18, "Подарунки та благодійність", "3000.00", "-$SMALLEST"),
        budgetRow(19, "Подорожі", "18000.00", "0.00"),
        budgetRow(20, "Техніка та електроніка", "0.00", "0.00"),
        budgetRow(21, "Податки та збори ФОП", "9800.00", "-9800.00"),
        budgetRow(22, "Інше, що не має власної категорії", "1000.00", "-1249.90"),
    )

    private val incomeRows = listOf(
        incomeRow(30, "Зарплата", "64000.00", "64000.00"),
        incomeRow(31, "Дохід ФОП від клієнтів", "1335000.00", LARGEST),
        incomeRow(32, "Кешбек і відсотки за депозитами", "0.00", SMALLEST),
    )
    private val UNCATEGORIZED_INCOME = BigDecimal("32250.00")
    private const val DEPOSIT_NAME = "Депозит «Накопичувальний на відпустку та непередбачені витрати»"
    private val monthIncome = incomeRows.sumOf { it.received } + UNCATEGORIZED_INCOME

    /**
     * Every row of "Outside the plan" at once, with the longest names and the largest sums: money moved to three
     * accounts and back from one, spending without a category, two envelopes overspent the month before, and two
     * accounts outside the budget with income and spending of their own.
     */
    val outsidePlan = OutsidePlan(
        uncategorizedSpending = BigDecimal("151.00"),
        movedOut = BigDecimal("1348600.00"), // LARGEST + 113988.00 + 44.11
        movedOutTo = listOf(
            AccountAmount(41, DEPOSIT_NAME, BigDecimal(LARGEST)),
            AccountAmount(42, "Interactive Brokers", BigDecimal("113988.00")),
            AccountAmount(43, "ОВДП", BigDecimal("44.11")),
        ),
        movedIn = BigDecimal("6.97"),
        movedInFrom = listOf(AccountAmount(41, DEPOSIT_NAME, BigDecimal("6.97"))),
        carriedOverspending = BigDecimal("11330.00"),
        overspentEnvelopes = listOf(
            EnvelopeAmount(11, "Продукти", BigDecimal("11000.00")),
            EnvelopeAmount(12, "Кав’ярні та ресторани", BigDecimal("330.00")),
        ),
        offBudgetIncome = BigDecimal("1247476.98"), // LARGEST + 12909.09
        offBudgetSpending = BigDecimal("1249101.37"), // LARGEST + 390.00 + 14143.48
        offBudgetAccounts = listOf(
            OffBudgetAccount(41, DEPOSIT_NAME, BigDecimal(LARGEST), BigDecimal(LARGEST)),
            OffBudgetAccount(42, "Interactive Brokers", BigDecimal("12909.09"), BigDecimal("390.00")),
            OffBudgetAccount(43, "ОВДП", BigDecimal.ZERO, BigDecimal("14143.48")),
        ),
    )

    /** More is planned than came in, so the month is in the red and several envelopes are overspent. */
    val budget = BudgetMonth(
        month = MONTH,
        currency = UAH,
        outsidePlan = outsidePlan,
        readyToAssign = monthIncome - outsidePlan.movedOut + outsidePlan.movedIn - budgetRows.sumOf { it.assigned } -
            outsidePlan.uncategorizedSpending - outsidePlan.carriedOverspending,
        inflow = monthIncome - outsidePlan.movedOut + outsidePlan.movedIn,
        assigned = budgetRows.sumOf { it.assigned },
        activity = budgetRows.sumOf { it.activity },
        available = budgetRows.sumOf { it.available },
        rows = budgetRows,
        unconvertedCurrencies = listOf("PLN"),
        plannedIncome = incomeRows.sumOf { it.planned },
        income = monthIncome,
        uncategorizedIncome = UNCATEGORIZED_INCOME,
        incomeRows = incomeRows,
    )

    /** The same categories before anything is planned, received or spent: what a new month looks like. */
    val emptyBudget: BudgetMonth = budget.copy(
        readyToAssign = BigDecimal.ZERO,
        inflow = BigDecimal.ZERO,
        assigned = BigDecimal.ZERO,
        activity = BigDecimal.ZERO,
        available = BigDecimal.ZERO,
        rows = budgetRows.map { it.withoutMoney() },
        plannedIncome = BigDecimal.ZERO,
        income = BigDecimal.ZERO,
        uncategorizedIncome = BigDecimal.ZERO,
        outsidePlan = OutsidePlan(),
        unconvertedCurrencies = emptyList(),
        incomeRows = budget.incomeRows.map {
            it.copy(
                planned = BigDecimal.ZERO,
                received = BigDecimal.ZERO,
                ownPlanned = BigDecimal.ZERO,
                ownReceived = BigDecimal.ZERO,
            )
        },
    )

    // --- builders

    private fun BudgetRow.withoutMoney(): BudgetRow = copy(
        assigned = BigDecimal.ZERO,
        activity = BigDecimal.ZERO,
        available = BigDecimal.ZERO,
        ownAssigned = BigDecimal.ZERO,
        ownActivity = BigDecimal.ZERO,
        ownAvailable = BigDecimal.ZERO,
        children = children.map { it.withoutMoney() },
    )

    /** Subcategories and the parents that have none: what a transaction can carry. */
    private val EXPENSE_LEAVES: List<Long>
        get() = categories.filter { it.kind == CategoryKind.EXPENSE }
            .flatMap { parent -> parent.children.ifEmpty { listOf(parent) } }
            .map { it.id }

    @Suppress("LongParameterList")
    private fun account(
        id: Long,
        name: String,
        type: AccountType,
        currency: CurrencyCode,
        balance: String,
        inBase: String? = balance,
        limit: String? = null,
        rate: String? = null,
        operations: Long = 12,
    ) = Account(
        id = id,
        name = name,
        type = type,
        currency = currency,
        balance = BigDecimal(balance),
        balanceInBase = inBase?.let(::BigDecimal),
        openingBalance = BigDecimal.ZERO,
        creditLimit = limit?.let(::BigDecimal),
        availableCredit = limit?.let { BigDecimal(it) + BigDecimal(balance) },
        interestRate = rate?.let(::BigDecimal),
        inBudget = type.inBudgetByDefault,
        archived = false,
        sortOrder = id.toInt(),
        operations = operations,
    )

    private fun category(
        id: Long,
        name: String,
        icon: String?,
        vararg children: Category,
        parent: Long? = null,
        kind: CategoryKind = CategoryKind.EXPENSE,
    ) = Category(
        id = id,
        name = name,
        kind = kind,
        parentId = parent,
        icon = icon,
        color = null,
        nature = if (parent == null) CategoryNature.NEEDS else CategoryNature.INHERIT,
        archived = false,
        sortOrder = id.toInt(),
        children = children.toList(),
    )

    @Suppress("LongParameterList")
    private fun transaction(
        id: Long,
        type: TransactionType,
        daysAgo: Long,
        accountId: Long,
        amount: String,
        currency: CurrencyCode = UAH,
        categoryId: Long? = null,
        payee: Named? = null,
        comment: String? = null,
        toAccountId: Long? = null,
        toAmount: String? = null,
        tagIds: List<Long> = emptyList(),
        source: TransactionSource = TransactionSource.MANUAL,
    ) = Transaction(
        id = id,
        type = type,
        date = TODAY.minusDays(daysAgo),
        accountId = accountId,
        amount = BigDecimal(amount),
        currency = currency,
        toAccountId = toAccountId,
        toAmount = toAmount?.let(::BigDecimal),
        toCurrency = toAccountId?.let { to -> accounts.first { it.id == to }.currency },
        categoryId = categoryId,
        payee = payee,
        comment = comment,
        tagIds = tagIds,
        splits = emptyList(),
        originalAmount = null,
        originalCurrency = null,
        source = source,
        adjustment = false,
        recurring = null,
        createdAt = OffsetDateTime.parse("2026-11-01T10:00:00+02:00"),
    )

    @Suppress("LongParameterList")
    private fun occurrence(
        recurringId: Long,
        name: String,
        inDays: Long,
        amount: String,
        type: TransactionType = TransactionType.EXPENSE,
        categoryId: Long? = null,
        toAccountId: Long? = null,
    ) = Occurrence(
        recurringId = recurringId,
        name = name,
        date = TODAY.plusDays(inDays),
        status = OccurrenceStatus.PENDING,
        overdue = inDays < 0,
        type = type,
        accountId = accounts[0].id,
        amount = BigDecimal(amount),
        currency = UAH,
        toAccountId = toAccountId,
        toAmount = null,
        categoryId = categoryId,
        payee = null,
        autoCreate = false,
        variableAmount = false,
        transactionId = null,
    )

    /** [difference] is the bank's balance minus the ledger's; without an [account] the card is not followed. */
    private fun link(
        id: Long,
        title: String,
        currency: CurrencyCode,
        account: Account?,
        bank: String,
        difference: String = "0.00",
    ) = MonobankLink(
        id = id,
        title = title,
        currency = currency,
        accountId = account?.id,
        accountName = account?.name,
        balance = account?.let { BigDecimal(bank) - BigDecimal(difference) },
        bankBalance = BigDecimal(bank),
        difference = account?.let { BigDecimal(difference) },
        syncedUntil = account?.let { OffsetDateTime.parse("2026-11-18T07:40:00+02:00") },
    )

    @Suppress("LongParameterList")
    private fun importOperation(
        key: String,
        type: TransactionType,
        daysAgo: Long,
        amount: String,
        payee: String?,
        comment: String? = null,
        categoryId: Long? = null,
        categoryName: String? = null,
        toAccount: Account? = null,
        duplicate: Boolean = false,
    ) = ImportOperation(
        key = key,
        date = TODAY.minusDays(daysAgo),
        type = type,
        amount = BigDecimal(amount),
        currency = UAH.code,
        account = ImportAccount(accounts[0].id, accounts[0].name, UAH.code, created = false),
        toAccount = toAccount?.let { ImportAccount(it.id, it.name, it.currency.code, created = false) },
        payee = payee,
        comment = comment,
        categoryId = categoryId,
        categoryName = categoryName,
        tagIds = emptyList(),
        duplicate = duplicate,
        transferSuggestions = emptyList(),
    )

    /** A category with its own plan and spending, or a parent that sums its [children]. */
    private fun budgetRow(
        id: Long,
        name: String,
        assigned: String,
        activity: String,
        parent: Long? = null,
    ): BudgetRow {
        val available = BigDecimal(assigned) + BigDecimal(activity)
        return BudgetRow(
            categoryId = id,
            name = name,
            parentId = parent,
            archived = false,
            assigned = BigDecimal(assigned),
            activity = BigDecimal(activity),
            available = available,
            ownAssigned = BigDecimal(assigned),
            ownActivity = BigDecimal(activity),
            ownAvailable = available,
        )
    }

    private fun budgetRow(id: Long, name: String, vararg children: BudgetRow) = BudgetRow(
        categoryId = id,
        name = name,
        parentId = null,
        archived = false,
        assigned = children.sumOf { it.assigned },
        activity = children.sumOf { it.activity },
        available = children.sumOf { it.available },
        ownAssigned = BigDecimal.ZERO,
        ownActivity = BigDecimal.ZERO,
        ownAvailable = BigDecimal.ZERO,
        children = children.toList(),
    )

    private fun incomeRow(id: Long, name: String, planned: String, received: String) = IncomeRow(
        categoryId = id,
        name = name,
        parentId = null,
        archived = false,
        planned = BigDecimal(planned),
        received = BigDecimal(received),
        ownPlanned = BigDecimal(planned),
        ownReceived = BigDecimal(received),
    )
}
