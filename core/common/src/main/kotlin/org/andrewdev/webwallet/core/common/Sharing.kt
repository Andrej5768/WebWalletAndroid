package org.andrewdev.webwallet.core.common

import kotlinx.coroutines.flow.SharingStarted

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * Sharing of the state of a screen: it is kept for five seconds without a collector, so that a rotation or a
 * short trip to another app does not load it again.
 */
val WhileUiSubscribed: SharingStarted = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS)
