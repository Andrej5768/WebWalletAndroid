package org.andrewdev.webwallet.feature.imports

import org.andrewdev.webwallet.core.model.MonobankLink

/** How a bank card or jar stands against the ledger; also the order of the list (docs/04 §13.1b). */
enum class LinkState { DIFFERS, LINKED, UNLINKED }

/** The list of bank cards and jars, kept free of Android for the tests. */
object MonobankLinks {

    fun state(link: MonobankLink): LinkState = when {
        link.accountId == null -> LinkState.UNLINKED
        (link.difference?.signum() ?: 0) != 0 -> LinkState.DIFFERS
        else -> LinkState.LINKED
    }

    /** What needs attention first, the cards that are not synced last; the bank's order within each group. */
    fun ordered(links: List<MonobankLink>): List<MonobankLink> = links.sortedBy { state(it) }
}
