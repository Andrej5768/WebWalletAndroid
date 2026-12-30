package org.andrewdev.webwallet.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import org.andrewdev.webwallet.core.designsystem.theme.Spacing
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme

/**
 * The state of a thing in a word or two ("On track", "Overdue"): a pill that is read, never tapped. A Material chip
 * in its place has a border and a touch box and looks like the filter chips it sits near. [warn] is for a state
 * that asks for attention; the neutral one does not compete with the sums beside it.
 */
@Composable
fun StatusLabel(text: String, modifier: Modifier = Modifier, warn: Boolean = false) {
    Text(
        text,
        modifier = modifier
            .background(
                if (warn) WwTheme.colors.warnBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                CircleShape,
            )
            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
        style = MaterialTheme.typography.labelLarge,
        color = if (warn) WwTheme.colors.warnText else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
