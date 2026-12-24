package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/** Requests focus once when the composable enters the composition: the amount of a new transaction, a PIN. */
@Composable
fun Modifier.autoFocusOnce(): Modifier {
    val requester = remember { FocusRequester() }
    LaunchedEffect(requester) { requester.requestFocus() }
    return focusRequester(requester)
}

/** Marks the title of a section, so that a screen reader can jump between the sections of a screen. */
fun Modifier.sectionHeading(): Modifier = semantics { heading() }

/**
 * The header of a group that opens and closes: a button that tells a screen reader whether the group is open.
 * Put the padding after it, so that the whole padded header is the touch target.
 */
@Composable
fun Modifier.expandable(expanded: Boolean, onToggle: () -> Unit): Modifier {
    val state = stringResource(if (expanded) R.string.core_ui_expanded else R.string.core_ui_collapsed)
    return clickable(role = Role.Button, onClick = onToggle).semantics { stateDescription = state }
}
