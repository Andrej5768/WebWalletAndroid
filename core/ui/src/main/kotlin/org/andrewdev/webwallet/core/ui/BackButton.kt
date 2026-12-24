package org.andrewdev.webwallet.core.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Lucide

/** The arrow of a top bar that leaves the screen; a screen reader announces it as "Back". */
@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(Lucide.ArrowLeft, contentDescription = stringResource(R.string.core_ui_back))
    }
}
