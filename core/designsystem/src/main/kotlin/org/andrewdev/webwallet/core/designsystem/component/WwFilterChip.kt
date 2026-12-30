package org.andrewdev.webwallet.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.andrewdev.webwallet.core.designsystem.theme.WwTheme

/**
 * The filter chip of the app. Material fills a selected chip with the secondary container, which here is one step
 * from the page (1.05:1) while an unselected chip has a border, so the chosen one looked the weakest. A selected
 * chip is told apart three ways: the accent tint, an accent border and an accent label.
 */
@Composable
fun WwFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = WwTheme.colors.accentText,
        ),
        border = if (selected) {
            BorderStroke(1.dp, WwTheme.colors.accentText)
        } else {
            FilterChipDefaults.filterChipBorder(enabled = enabled, selected = false)
        },
    )
}
