package org.andrewdev.webwallet.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import org.andrewdev.webwallet.core.model.TransactionType

// Auth flow (docs/04 §1)

@Serializable data object SignInKey : NavKey

@Serializable data class TwoFactorKey(val challenge: String) : NavKey

@Serializable data class PendingDeletionKey(val deletionScheduledAt: String, val restoreToken: String) : NavKey

@Serializable data object RegisterKey : NavKey

/** Why the user is told to look at their mail: after a registration or a password reset request. */
enum class CheckMailPurpose { REGISTERED, RESET_PASSWORD }

@Serializable data class CheckMailKey(val email: String, val purpose: CheckMailPurpose) : NavKey

@Serializable data object ForgotPasswordKey : NavKey

@Serializable data class ResetPasswordKey(val token: String) : NavKey

@Serializable data class VerifyEmailKey(val token: String?) : NavKey

@Serializable data class RestoreAccountKey(val token: String) : NavKey

@Serializable data class UnsubscribeKey(val user: String, val token: String) : NavKey

// Lock (docs/04 §2)

enum class PinSetupMode { CREATE, CHANGE }

@Serializable data class PinSetupKey(val mode: PinSetupMode) : NavKey

// Main tabs (docs/02 §7)

@Serializable data object OverviewKey : NavKey

@Serializable data object TransactionsKey : NavKey

@Serializable data object BudgetKey : NavKey

@Serializable data object AccountsKey : NavKey

@Serializable data object MoreKey : NavKey

// Accounts

@Serializable data class AccountEditorKey(val id: Long? = null) : NavKey

@Serializable data class AccountTransactionsKey(val accountId: Long) : NavKey

@Serializable data class PayeeTransactionsKey(val payeeId: Long, val name: String) : NavKey

// Transactions

@Serializable
data class TransactionEditorKey(
    val id: Long? = null,
    val type: TransactionType? = null,
    val accountId: Long? = null,
    val categoryId: Long? = null,
    val payeeId: Long? = null,
    /** From the FAB: "Add another" after saving. */
    val fromFab: Boolean = false,
    /** A prefilled amount as a plain decimal, e.g. the difference to the bank balance. */
    val amount: String? = null,
) : NavKey

@Serializable data object TransferPairsKey : NavKey

// Recurring payments (docs/04 §6.4)

@Serializable data object RecurringListKey : NavKey

@Serializable data class RecurringEditorKey(val id: Long? = null) : NavKey

/** The transactions of a category in one month, opened from the budget; [month] is `yyyy-MM`. */
@Serializable data class CategoryTransactionsKey(val categoryId: Long, val name: String, val month: String) : NavKey

/** The expenses of the budget accounts without a category in one month (`yyyy-MM`), opened from the budget. */
@Serializable data class UncategorizedTransactionsKey(val month: String) : NavKey

/** An account's operations of one month (`yyyy-MM`), or only its transfers, opened from the budget. */
@Serializable
data class AccountMonthTransactionsKey(
    val accountId: Long,
    val name: String,
    val month: String,
    val transfersOnly: Boolean,
) : NavKey

// Reports (docs/04 §9)

@Serializable data object ReportsKey : NavKey

// Goals (docs/04 §10)

@Serializable data object GoalsKey : NavKey

@Serializable data class GoalEditorKey(val id: Long? = null) : NavKey

// Imports (docs/04 §13)
@Serializable data object ImportsKey : NavKey

/** The preview of a bank statement or a Zen Money export, by its server id. */
@Serializable data class ImportPreviewKey(val id: String) : NavKey

/** The preview of broker reports; it is held in memory by the repository. */
@Serializable data class BrokerPreviewKey(val id: String) : NavKey

// More and settings (docs/04 §8, §14)

@Serializable data object SettingsKey : NavKey

@Serializable data object ProfileSettingsKey : NavKey

@Serializable data object SecuritySettingsKey : NavKey

@Serializable data object AppLockSettingsKey : NavKey

@Serializable data object PrivacySettingsKey : NavKey

@Serializable data object AboutKey : NavKey

@Serializable data object NotificationsSettingsKey : NavKey

@Serializable data object CategoriesSettingsKey : NavKey

/** The category editor: an existing one, or a new one of the kind, under the group. */
@Serializable data class CategoryEditorKey(
    val id: Long? = null,
    val kind: String = "EXPENSE",
    val parentId: Long? = null,
) : NavKey

@Serializable data object RulesSettingsKey : NavKey

@Serializable data class RuleEditorKey(val id: Long? = null) : NavKey

@Serializable data object PayeesSettingsKey : NavKey

@Serializable data object TagsSettingsKey : NavKey

@Serializable data object DataSettingsKey : NavKey

/** Keeping a demo sandbox as an account: email, password and name. */
@Serializable data object ClaimDemoKey : NavKey

/** Sections that arrive with later milestones: the hub shows them as "coming soon". */
@Serializable data class ComingSoonKey(val section: String) : NavKey
